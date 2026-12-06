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
import org.junit.Assert.assertNotNull
import org.junit.Assume
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MedicionNavegacion {
    @get:Rule
    val reglaMedicion = MacrobenchmarkRule()

    private val paqueteObjetivo = "pe.redactcode.aplicacion"
    private lateinit var dispositivo: UiDevice

    @Before
    fun preparar() {
        Assume.assumeTrue("navegacion" == InstrumentationRegistry.getArguments().getString("redact.prueba"))
        dispositivo = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
    }

    @Test
    fun navegacion() {
        prepararProyecto()
        reglaMedicion.measureRepeated(
            packageName = paqueteObjetivo,
            metrics = listOf(FrameTimingMetric()),
            compilationMode = CompilationMode.None(),
            iterations = 5,
            setupBlock = {
                pressHome()
                startActivityAndWait()
                val pestanaInicio = device.wait(Until.findObject(By.text("Inicio")), 5_000)
                if (pestanaInicio != null) {
                    if (device.findObject(By.textContains("¿Qué vamos a construir hoy?")) == null) {
                        pestanaInicio.click()
                    }
                } else {
                    device.wait(Until.findObject(By.desc("Cerrar panel lateral")), 2_000)?.click()
                    device.wait(Until.findObject(By.desc("Volver a proyectos")), 2_000)?.click()
                    device.wait(Until.findObject(By.text("Inicio")), 5_000)?.click()
                }
                device.wait(Until.hasObject(By.textContains("¿Qué vamos a construir hoy?")), 10_000)
                device.waitForIdle()
            }
        ) {
            repeat(2) {
                pulsarEn(device, By.text("Proyectos"), 5_000)
                esperarEn(device, By.desc("Nuevo proyecto"), 5_000)
                pulsarEn(device, By.text("Aprender"), 5_000)
                esperarEn(device, By.text("Tu perfil de aprendizaje"), 5_000)
                pulsarEn(device, By.text("Práctica"), 5_000)
                esperarEn(device, By.text("Retos"), 5_000)
                pulsarEn(device, By.text("Más"), 5_000)
                esperarEn(device, By.text("Mentor de programación"), 5_000)
                pulsarEn(device, By.text("Inicio"), 5_000)
                esperarEn(device, By.textContains("¿Qué vamos a construir hoy?"), 5_000)
            }
            pulsarEn(device, By.text("Proyectos"), 5_000)
            pulsarEn(device, By.text("ProyectoNav"), 5_000)
            pulsarEn(device, By.desc("Archivo main.py"), 10_000)
            esperarEn(device, By.desc("Editor de código Python"), 10_000)
            pulsarEn(device, By.desc("Volver a proyectos"), 5_000)
            esperarEn(device, By.desc("Nuevo proyecto"), 8_000)
            device.waitForIdle()
            Thread.sleep(250)
            pulsarEn(device, By.desc("Nuevo proyecto"), 5_000)
            esperarEn(device, By.desc("Cerrar"), 5_000)
            pulsarEn(device, By.desc("Cerrar"), 5_000)
            device.wait(Until.gone(By.desc("Cerrar")), 5_000)
            esperarEn(device, By.desc("Nuevo proyecto"), 5_000)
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
        escribirEnCampo("ProyectoNav")
        esperar(By.text("Crear"), 5_000).click()
        esperar(By.desc("Archivo main.py"), 10_000).click()
        esperar(By.desc("Editor de código Python"), 10_000)
        pulsarEn(dispositivo, By.desc("Volver a proyectos"), 5_000)
        esperar(By.desc("Nuevo proyecto"), 8_000)
        pulsarEn(dispositivo, By.text("Inicio"), 5_000)
        esperar(By.textContains("¿Qué vamos a construir hoy?"), 5_000)
    }

    private fun escribirEnCampo(texto: String) {
        try {
            esperar(By.clazz("android.widget.EditText"), 5_000).text = texto
        } catch (_: StaleObjectException) {
            dispositivo.waitForIdle()
            esperar(By.clazz("android.widget.EditText"), 5_000).text = texto
        }
    }

    private fun esperar(selector: BySelector, tiempoMs: Long): UiObject2 =
        esperarEn(dispositivo, selector, tiempoMs)

    private fun esperarEn(objetivo: UiDevice, selector: BySelector, tiempoMs: Long): UiObject2 {
        val objeto = objetivo.wait(Until.findObject(selector), tiempoMs)
        assertNotNull("Elemento no encontrado: $selector", objeto)
        return objeto!!
    }

    private fun pulsarEn(objetivo: UiDevice, selector: BySelector, tiempoMs: Long) {
        var intento = 0
        while (true) {
            try {
                esperarEn(objetivo, selector, tiempoMs).click()
                return
            } catch (error: StaleObjectException) {
                intento++
                if (intento >= 4) throw error
                Thread.sleep(100)
                objetivo.waitForIdle()
            }
        }
    }
}
