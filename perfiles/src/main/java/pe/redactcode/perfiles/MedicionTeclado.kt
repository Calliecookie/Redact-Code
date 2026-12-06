package pe.redactcode.perfiles

import android.content.Intent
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
import org.junit.After
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assume
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MedicionTeclado {
    @get:Rule
    val reglaMedicion = MacrobenchmarkRule()

    private val paqueteObjetivo = "pe.redactcode.aplicacion"
    private lateinit var dispositivo: UiDevice
    private var tecladoHardwarePrevio: String? = null

    @Before
    fun preparar() {
        Assume.assumeTrue("teclado" == InstrumentationRegistry.getArguments().getString("redact.prueba"))
        dispositivo = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
        tecladoHardwarePrevio = dispositivo.executeShellCommand("settings get secure show_ime_with_hard_keyboard").trim()
        dispositivo.executeShellCommand("settings put secure show_ime_with_hard_keyboard 1")
    }

    @After
    fun restaurar() {
        val previo = tecladoHardwarePrevio ?: return
        if (previo == "0" || previo == "1") {
            dispositivo.executeShellCommand("settings put secure show_ime_with_hard_keyboard $previo")
        }
    }

    @Test
    fun teclado() {
        prepararProyecto()
        reglaMedicion.measureRepeated(
            packageName = paqueteObjetivo,
            metrics = listOf(FrameTimingMetric()),
            compilationMode = CompilationMode.None(),
            iterations = 8,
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
                val umbralAbierto = device.displayHeight * 3 / 4
                val barraInicial = device.wait(Until.findObject(By.desc("Insertar sangría")), 3_000)
                if (barraInicial != null && barraInicial.visibleBounds.top < umbralAbierto) {
                    device.pressBack()
                    val limiteCierre = System.currentTimeMillis() + 3_000
                    while (System.currentTimeMillis() < limiteCierre) {
                        val yActual = device.findObject(By.desc("Insertar sangría"))?.visibleBounds?.top
                        if (yActual != null && yActual >= umbralAbierto) break
                        Thread.sleep(50)
                    }
                }
                device.waitForIdle()
                Thread.sleep(300)
            },
        ) {
            val editor = device.wait(Until.findObject(By.desc("Editor de código Python")), 5_000)
            assertNotNull("Editor de código Python no encontrado", editor)
            val barraTecla = device.wait(Until.findObject(By.desc("Insertar sangría")), 5_000)
            assertNotNull("Barra de símbolos no encontrada", barraTecla)
            val yInicial = barraTecla!!.visibleBounds.top
            editor!!.click()
            var movida = false
            var yAnterior = yInicial
            var estables = 0
            val limite = System.currentTimeMillis() + 3_500
            while (System.currentTimeMillis() < limite) {
                val actual = device.findObject(By.desc("Insertar sangría"))?.visibleBounds?.top
                if (actual != null && actual < yInicial - 100) {
                    movida = true
                    if (actual == yAnterior) {
                        estables++
                        if (estables >= 4) break
                    } else {
                        estables = 0
                    }
                    yAnterior = actual
                } else {
                    estables = 0
                }
                Thread.sleep(40)
            }
            assertTrue("El teclado y la barra de teclas no subieron", movida)
            Thread.sleep(200)
        }
    }

    private fun prepararProyecto() {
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
        esperar(By.desc("Nuevo proyecto"), 8_000).click()
        escribirEnCampo("ProyectoTeclado")
        esperar(By.text("Crear"), 5_000).click()
        esperar(By.desc("Archivo main.py"), 10_000).click()
        esperar(By.desc("Editor de código Python"), 10_000)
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
