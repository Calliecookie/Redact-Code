package pe.redactcode.perfiles

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GeneradorPerfilArranque {
    @get:Rule
    val reglaPerfil = BaselineProfileRule()

    private val paqueteObjetivo = "pe.redactcode.aplicacion"

    @Before
    fun limpiarEstado() {
        val dispositivo = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
        dispositivo.executeShellCommand("pm clear $paqueteObjetivo")
    }

    @Test
    fun generarPerfil() {
        reglaPerfil.collect(
            packageName = paqueteObjetivo,
        ) {
            pressHome()
            startActivityAndWait()
            pasarBienvenidaSiAparece(device)
            abrirProyectoYDesplazarEditor(device)
            abrirPanelRedactAI(device)
        }
    }

    private fun pasarBienvenidaSiAparece(dispositivo: UiDevice) {
        val botonOmitir = dispositivo.wait(Until.findObject(By.text("Omitir")), 3_000)
        if (botonOmitir != null) {
            botonOmitir.click()
            val campoNombre = dispositivo.wait(
                Until.findObject(By.clazz("android.widget.EditText").hasDescendant(By.text("¿Cómo te llamamos?"))),
                3_000
            ) ?: dispositivo.wait(Until.findObject(By.clazz("android.widget.EditText")), 2_000)
            if (campoNombre != null) {
                campoNombre.text = "Perfil"
            }
            var botonEmpezar = dispositivo.wait(Until.findObject(By.text("Empezar")), 2_000)
            if (botonEmpezar == null) {
                dispositivo.findObject(By.scrollable(true))?.scroll(Direction.DOWN, 0.8f)
                botonEmpezar = dispositivo.wait(Until.findObject(By.text("Empezar")), 2_000)
            }
            botonEmpezar?.click()
            val permitirNotificaciones = dispositivo.wait(
                Until.findObject(By.res("com.android.permissioncontroller:id/permission_allow_button")),
                2_000
            )
            permitirNotificaciones?.click()
        }
    }

    private fun abrirProyectoYDesplazarEditor(dispositivo: UiDevice) {
        exigir(dispositivo, By.textContains("¿Qué vamos a construir hoy?"), "Inicio no apareció", 10_000)

        val continuar = dispositivo.wait(Until.findObject(By.text("Abrir proyecto")), 3_000)
        if (continuar != null) {
            continuar.click()
        } else {
            crearProyecto(dispositivo)
        }

        if (!dispositivo.wait(Until.hasObject(By.descContains("Editor de código")), 5_000)) {
            exigir(dispositivo, By.desc("Archivo main.py"), "main.py no apareció en el explorador", 5_000).click()
        }

        val editor = exigir(dispositivo, By.descContains("Editor de código"), "El editor no apareció", 10_000)
        editor.setGestureMargin(dispositivo.displayWidth / 5)
        editor.fling(Direction.DOWN)
        editor.fling(Direction.UP)
        dispositivo.waitForIdle()
    }

    private fun crearProyecto(dispositivo: UiDevice) {
        exigir(dispositivo, By.text("Crea tu primer proyecto"), "Inicio no ofrece continuar ni crear un proyecto", 5_000).click()
        exigir(dispositivo, By.desc("Nuevo proyecto"), "Proyectos no apareció", 5_000).click()
        exigir(dispositivo, By.clazz("android.widget.EditText"), "El campo del nombre no apareció", 5_000).text = "ProyectoPerfil"
        exigir(dispositivo, By.text("Crear"), "El botón Crear no apareció", 5_000).click()
    }

    private fun abrirPanelRedactAI(dispositivo: UiDevice) {
        exigir(dispositivo, By.desc("Abrir panel de archivos"), "El botón del panel lateral no apareció", 5_000).click()
        tocarCuandoEsteQuieto(dispositivo, By.desc("Agente de código"), "La pestaña del agente no apareció")
        exigir(dispositivo, By.textStartsWith("El agente propone cambios"), "El panel de Redact AI no apareció", 5_000)
        dispositivo.waitForIdle()
    }

    private fun tocarCuandoEsteQuieto(dispositivo: UiDevice, selector: BySelector, mensaje: String) {
        dispositivo.waitForIdle()
        var objeto = exigir(dispositivo, selector, mensaje, 5_000)
        var anterior = objeto.visibleBounds
        var intentos = 0
        while (intentos < 20) {
            Thread.sleep(250)
            objeto = exigir(dispositivo, selector, mensaje, 5_000)
            if (objeto.visibleBounds == anterior) break
            anterior = objeto.visibleBounds
            intentos++
        }
        objeto.click()
    }

    private fun exigir(dispositivo: UiDevice, selector: BySelector, mensaje: String, tiempoMs: Long): UiObject2 {
        val objeto = dispositivo.wait(Until.findObject(selector), tiempoMs)
        assertNotNull(mensaje, objeto)
        return objeto!!
    }
}
