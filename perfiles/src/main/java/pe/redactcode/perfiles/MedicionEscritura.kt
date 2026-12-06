package pe.redactcode.perfiles

import android.content.Intent
import android.view.KeyEvent
import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.StaleObjectException
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import org.junit.Assert.assertNotNull
import org.junit.Assume
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.regex.Pattern

@RunWith(AndroidJUnit4::class)
class MedicionEscritura {
    @get:Rule
    val reglaMedicion = MacrobenchmarkRule()

    private val paqueteObjetivo = "pe.redactcode.aplicacion"
    private lateinit var dispositivo: UiDevice

    @Before
    fun preparar() {
        Assume.assumeTrue("escritura" == InstrumentationRegistry.getArguments().getString("redact.prueba"))
        dispositivo = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
    }

    @Test
    fun escribirYDesplazarArchivoLargo() {
        prepararArchivoLargo()
        reglaMedicion.measureRepeated(
            packageName = paqueteObjetivo,
            metrics = listOf(FrameTimingMetric()),
            compilationMode = CompilationMode.None(),
            iterations = 5,
            setupBlock = {
                pressHome()
                startActivityAndWait()
                val continuar = device.wait(Until.findObject(By.text("Abrir proyecto")), 4_000)
                    ?: device.wait(Until.findObject(By.text("CONTINUAR")), 1_000)
                if (continuar != null) {
                    continuar.click()
                } else {
                    device.wait(Until.findObject(By.desc("Cerrar panel lateral")), 2_000)?.click()
                }
                device.wait(Until.hasObject(By.desc("Editor de código Python")), 10_000)
            },
        ) {
            val editor = device.wait(Until.findObject(By.desc("Editor de código Python")), 5_000)
            assertNotNull("Editor de código Python no encontrado", editor)
            editor!!.click()
            repeat(200) { device.pressKeyCode(KeyEvent.KEYCODE_A) }
            val editorActual = device.findObject(By.desc("Editor de código Python")) ?: editor
            val limites = editorActual.visibleBounds
            val x = limites.centerX()
            val margen = (limites.height() / 5).coerceAtLeast(10)
            val yInicio = limites.bottom - margen
            val yFin = limites.top + margen
            repeat(10) {
                device.swipe(x, yInicio, x, yFin, 200)
            }
        }
    }

    private fun prepararArchivoLargo() {
        dispositivo.executeShellCommand("pm clear $paqueteObjetivo")
        dispositivo.waitForIdle()
        val contexto = InstrumentationRegistry.getInstrumentation().context
        val intento = contexto.packageManager.getLaunchIntentForPackage(paqueteObjetivo)
            ?: Intent().setClassName(paqueteObjetivo, "$paqueteObjetivo.ActividadPrincipal")
        intento.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        contexto.startActivity(intento)
        dispositivo.wait(Until.hasObject(By.pkg(paqueteObjetivo).depth(0)), 10_000)
        dispositivo.waitForIdle()
        esperar(By.text("Omitir"), 10_000).click()
        if (dispositivo.wait(Until.findObject(By.text("Tu perfil")), 3_000) == null) {
            dispositivo.wait(Until.findObject(By.text("Omitir")), 1_000)?.click()
            esperar(By.text("Tu perfil"), 5_000)
        }
        escribirEnCampo("Medición")
        var empezar = dispositivo.wait(Until.findObject(By.text("Empezar")), 2_000)
        if (empezar == null) {
            dispositivo.findObject(By.scrollable(true))?.scroll(Direction.DOWN, 0.8f)
            empezar = esperar(By.text("Empezar"), 5_000)
        }
        empezar.click()
        dispositivo.wait(
            Until.findObject(By.res("com.android.permissioncontroller:id/permission_allow_button")),
            3_000
        )?.click()
        esperar(By.text("Crea tu primer proyecto"), 10_000).click()
        esperar(By.desc("Más opciones"), 8_000).click()
        esperar(By.text("Importar proyecto desde ZIP"), 8_000).click()
        seleccionarZipSaf()
        esperar(By.desc("Archivo main.py"), 15_000).click()
        esperar(By.desc("Editor de código Python"), 10_000)
    }

    private fun seleccionarZipSaf() {
        var archivo = dispositivo.wait(Until.findObject(By.textContains("escritura_2000")), 4_000)
        if (archivo == null) {
            val botonDescargas = dispositivo.wait(
                Until.findObject(By.text(Pattern.compile("(?i)downloads|descargas"))),
                2_000
            )
            if (botonDescargas != null) {
                botonDescargas.click()
            } else {
                val abrirRaices = dispositivo.wait(
                    Until.findObject(By.desc(Pattern.compile("(?i).*roots.*|.*raices.*|.*raíces.*|.*drawer.*"))),
                    2_000
                )
                if (abrirRaices != null) {
                    abrirRaices.click()
                    dispositivo.wait(
                        Until.findObject(By.text(Pattern.compile("(?i)downloads|descargas"))),
                        3_000
                    )?.click()
                }
            }
            archivo = dispositivo.wait(Until.findObject(By.textContains("escritura_2000")), 3_000)
            var intentos = 0
            while (archivo == null && intentos < 8) {
                val lista = dispositivo.findObject(By.res(Pattern.compile(".*dir_list")))
                    ?: dispositivo.findObject(By.clazz("androidx.recyclerview.widget.RecyclerView"))
                    ?: dispositivo.findObject(By.scrollable(true))
                lista?.scroll(Direction.DOWN, 0.7f)
                archivo = dispositivo.wait(Until.findObject(By.textContains("escritura_2000")), 1_500)
                intentos++
            }
        }
        assertNotNull("Archivo escritura_2000.zip no encontrado en SAF", archivo)
        archivo!!.click()
    }

    private fun escribirEnCampo(texto: String) {
        try {
            esperar(By.clazz("android.widget.EditText"), 5_000).text = texto
        } catch (_: StaleObjectException) {
            dispositivo.waitForIdle()
            esperar(By.clazz("android.widget.EditText"), 5_000).text = texto
        }
    }

    private fun esperar(selector: BySelector, tiempoMs: Long): UiObject2 {
        val objeto = dispositivo.wait(Until.findObject(selector), tiempoMs)
        assertNotNull("Elemento no encontrado: $selector", objeto)
        return objeto!!
    }
}
