package pe.redactcode.perfiles

import android.content.Intent
import android.view.KeyEvent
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
import org.junit.Test
import org.junit.runner.RunWith
import java.util.regex.Pattern

@RunWith(AndroidJUnit4::class)
class PruebaHumoOptimizada {
    private val paqueteObjetivo = "pe.redactcode.aplicacion"
    private lateinit var dispositivo: UiDevice
    private var tecladoHardwarePrevio: String? = null

    @Before
    fun preparar() {
        val argumento = InstrumentationRegistry.getArguments().getString("redact.prueba")
        Assume.assumeTrue("humo" == argumento)
        dispositivo = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
        tecladoHardwarePrevio = dispositivo.executeShellCommand("settings get secure show_ime_with_hard_keyboard").trim()
        dispositivo.executeShellCommand("pm clear $paqueteObjetivo")
        borrarCopiasDescargas()
        dispositivo.waitForIdle()
        val contexto = InstrumentationRegistry.getInstrumentation().context
        val intento = contexto.packageManager.getLaunchIntentForPackage(paqueteObjetivo)
            ?: Intent().setClassName(paqueteObjetivo, "$paqueteObjetivo.ActividadPrincipal")
        intento.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        contexto.startActivity(intento)
        dispositivo.wait(Until.hasObject(By.pkg(paqueteObjetivo).depth(0)), 10_000)
    }

    @After
    fun limpiar() {
        val argumento = InstrumentationRegistry.getArguments().getString("redact.prueba")
        if ("humo" == argumento && ::dispositivo.isInitialized) {
            borrarCopiasDescargas()
            val previo = tecladoHardwarePrevio
            if (previo == "0" || previo == "1") {
                dispositivo.executeShellCommand("settings put secure show_ime_with_hard_keyboard $previo")
            }
        }
    }

    private fun borrarCopiasDescargas() {
        dispositivo.executeShellCommand("find /sdcard/Download -maxdepth 1 -name redact_code_copia_* -delete")
    }

    @Test
    fun recorridoCompletoHumo() {
        completarBienvenidaYVerificarInicio()
        crearProyectoPythonYEjecutarConEntrada()
        crearYEjecutarArchivoJavaScript()
        verificarValidacionEnVivoPythonYJavaScript()
        verificarTerminalPythonYNode()
        exportarBorrarYRestaurarCopia()
        verificarTecladoInteligenteYAmpliarSeleccion()
        verificarTecladoSeCierraAlVolver()
        abrirAjustesYVerificarVersion()
    }

    private fun completarBienvenidaYVerificarInicio() {
        val omitir = esperarObjeto(By.text("Omitir"), 10_000)
        omitir.click()
        val campoNombre = esperarObjeto(By.clazz("android.widget.EditText"), 5_000)
        campoNombre.text = "Prueba"
        var empezar = dispositivo.wait(Until.findObject(By.text("Empezar")), 2_000)
        if (empezar == null) {
            dispositivo.findObject(By.scrollable(true))?.scroll(Direction.DOWN, 0.8f)
            empezar = esperarObjeto(By.text("Empezar"), 5_000)
        }
        empezar.click()
        dispositivo.wait(
            Until.findObject(By.res("com.android.permissioncontroller:id/permission_allow_button")),
            3_000
        )?.click()
        val inicio = esperarObjeto(By.textContains("¿Qué vamos a construir hoy?"), 10_000)
        assertNotNull(inicio)
    }

    private fun crearProyectoPythonYEjecutarConEntrada() {
        val crearPrimero = dispositivo.wait(Until.findObject(By.text("Crea tu primer proyecto")), 3_000)
        if (crearPrimero != null) {
            crearPrimero.click()
        } else {
            esperarObjeto(By.text("Proyectos"), 5_000).click()
        }
        esperarObjeto(By.desc("Nuevo proyecto"), 5_000).click()
        escribirEnCampo("ProyectoHumo")
        esperarObjeto(By.text("Crear"), 5_000).click()
        esperarObjeto(By.desc("Archivo main.py"), 8_000).click()
        val editor = esperarObjeto(By.desc("Editor de código Python"), 8_000)
        assertNotNull(editor)
        reemplazarCodigoEnEditor(editor, "print(\"HOLA:\" + input())")
        esperarObjeto(By.desc("Ejecutar"), 5_000).click()
        val campoEntrada = esperarObjeto(By.clazz("android.widget.EditText"), 10_000)
        campoEntrada.text = "Ana"
        esperarObjeto(By.desc("Volver a ejecutar"), 5_000).click()
        val finalizado = esperarObjeto(By.text("Finalizado correctamente"), 15_000)
        assertNotNull(finalizado)
        val salida = esperarObjeto(By.textContains("HOLA:Ana"), 5_000)
        assertNotNull(salida)
    }

    private fun crearYEjecutarArchivoJavaScript() {
        abrirOpcionMenu("Nuevo archivo")
        val campoNombre = esperarObjeto(By.clazz("android.widget.EditText"), 5_000)
        campoNombre.text = "app.js"
        esperarObjeto(By.text("Aceptar"), 5_000).click()
        val editorJs = esperarObjeto(By.desc("Editor de código JavaScript"), 8_000)
        assertNotNull(editorJs)
        reemplazarCodigoEnEditor(editorJs, "console.log(\"JS_HUMO_OK\")")
        esperarObjeto(By.desc("Ejecutar"), 5_000).click()
        val finalizado = esperarObjeto(By.text("Finalizado correctamente"), 15_000)
        assertNotNull(finalizado)
        val salida = esperarObjeto(By.textContains("JS_HUMO_OK"), 5_000)
        assertNotNull(salida)
    }

    private fun verificarValidacionEnVivoPythonYJavaScript() {
        val editorJs = esperarObjeto(By.desc("Editor de código JavaScript"), 5_000)
        reemplazarCodigoEnEditor(editorJs, "const x = ;")
        val errorJs = esperarObjeto(By.text("1 error"), 6_000)
        assertNotNull(errorJs)
        reemplazarCodigoEnEditor(editorJs, "console.log(\"JS_TERM_OK\")")
        assertNotNull(esperarObjeto(By.text("Sin errores"), 6_000))
        guardarSiModificado()

        esperarObjeto(By.descContains("Pestaña main.py"), 5_000).click()
        val editorPy = esperarObjeto(By.desc("Editor de código Python"), 5_000)
        reemplazarCodigoEnEditor(editorPy, "def (")
        val errorPy = esperarObjeto(By.text("1 error"), 6_000)
        assertNotNull(errorPy)
        reemplazarCodigoEnEditor(editorPy, "print(\"PY_TERM_OK\")")
        assertNotNull(esperarObjeto(By.text("Sin errores"), 6_000))
        guardarSiModificado()
    }

    private fun verificarTerminalPythonYNode() {
        var pestanaTerminal = dispositivo.wait(Until.findObject(By.text("Terminal")), 2_000)
        if (pestanaTerminal == null) {
            esperarObjeto(By.descContains("Abrir problemas"), 5_000).click()
            pestanaTerminal = esperarObjeto(By.text("Terminal"), 5_000)
        }
        pestanaTerminal.click()
        esperarObjeto(By.text("sh 1"), 10_000)
        dispositivo.wait(Until.findObject(By.descContains("Asa del panel")), 2_000)?.click()
        dispositivo.waitForIdle()
        val vistaTerminal = dispositivo.wait(Until.findObject(By.descContains("Terminal sh")), 5_000)
        if (vistaTerminal != null) {
            vistaTerminal.click()
        } else {
            assertTrue(esperarObjeto(By.desc("Ver como texto"), 3_000).isEnabled)
            dispositivo.click(dispositivo.displayWidth / 2, dispositivo.displayHeight / 2)
        }
        dispositivo.waitForIdle()
        Thread.sleep(800)
        escribirTextoPorTeclas("python main.py")
        dispositivo.pressKeyCode(KeyEvent.KEYCODE_ENTER)
        Thread.sleep(3_000)
        escribirTextoPorTeclas("node app.js")
        dispositivo.pressKeyCode(KeyEvent.KEYCODE_ENTER)
        Thread.sleep(3_000)
        esperarObjeto(By.desc("Ver como texto"), 5_000).click()
        val contenido = esperarObjeto(By.desc("Contenido de la terminal"), 5_000).text
        assertTrue("Salida python faltante en terminal: $contenido", contenido.contains("PY_TERM_OK"))
        assertTrue("Salida node faltante en terminal: $contenido", contenido.contains("JS_TERM_OK"))
        esperarObjeto(By.desc("Opciones del panel"), 5_000).click()
        esperarObjeto(By.text("Cerrar panel"), 5_000).click()
        dispositivo.wait(Until.gone(By.desc("Opciones del panel")), 5_000)
        dispositivo.waitForIdle()
    }

    private fun exportarBorrarYRestaurarCopia() {
        abrirOpcionMenu("Abrir ajustes")
        esperarObjeto(By.text("Archivos"), 5_000).click()
        desplazarHastaTexto("Exportar copia").click()
        confirmarGuardarDocumentoSaf()
        assertNotNull(esperarObjeto(By.textContains("Copia creada"), 10_000))

        regresarAProyectos()
        esperarObjeto(By.desc("Opciones de ProyectoHumo"), 5_000).click()
        esperarObjeto(By.text("Eliminar"), 5_000).click()
        esperarObjeto(By.text("Eliminar"), 5_000).click()
        assertTrue(dispositivo.wait(Until.gone(By.text("ProyectoHumo")), 5_000))

        val mas = dispositivo.wait(Until.findObject(By.text("Más")), 3_000)
        if (mas != null) {
            mas.click()
            esperarObjeto(By.text("Ajustes"), 5_000).click()
        } else {
            esperarObjeto(By.text("Inicio"), 3_000).click()
            esperarObjeto(By.text("Ajustes"), 5_000).click()
        }
        esperarObjeto(By.text("Archivos"), 5_000).click()
        desplazarHastaTexto("Restaurar copia").click()
        seleccionarCopiaSaf()
        assertNotNull(esperarObjeto(By.textContains("Restaurados"), 10_000))

        regresarAProyectos()
        assertNotNull(esperarObjeto(By.textContains("ProyectoHumo (restaurado)"), 8_000))
    }

    private fun verificarTecladoInteligenteYAmpliarSeleccion() {
        dispositivo.executeShellCommand("settings put secure show_ime_with_hard_keyboard 1")
        try {
            esperarObjeto(By.textContains("ProyectoHumo (restaurado)"), 5_000).click()
            dispositivo.waitForIdle()
            Thread.sleep(400)
            esperarObjeto(By.desc("Archivo main.py"), 8_000).click()
            val editor = esperarObjeto(By.desc("Editor de código Python"), 8_000)
            reemplazarCodigoEnEditor(editor, "print(\"hola mundo\")")
            dispositivo.pressKeyCode(KeyEvent.KEYCODE_ENTER)
            escribirTextoPorTeclas("valor = 1")
            Thread.sleep(300)
            if (!tecladoAbierto()) {
                editor.click()
            }
            assertTrue("El teclado no se abrió al escribir en main.py", esperarEstadoTeclado(true))
            assertTrue(
                "El teclado no se ocultó tras la espera de inactividad",
                esperarEstadoTeclado(false, 13_000)
            )
            val pildora = esperarObjeto(By.descContains("Seguir escribiendo"), 5_000)
            pildora.click()
            assertTrue(
                "El teclado no volvió a abrirse al tocar Seguir escribiendo",
                esperarEstadoTeclado(true, 5_000)
            )

            val editorActual = esperarObjeto(By.desc("Editor de código Python"), 5_000)
            val limites = editorActual.visibleBounds
            val toqueX = limites.left + (limites.width() * 0.30f).toInt()
            val toqueY = limites.top + 36
            dispositivo.executeShellCommand("input swipe $toqueX $toqueY $toqueX $toqueY 700")

            val nivelAntes = esperarObjeto(By.descContains("Nivel de selección:"), 5_000).contentDescription
            esperarObjeto(By.desc("Ampliar selección"), 5_000).click()
            Thread.sleep(400)
            val nivelDespues = esperarObjeto(By.descContains("Nivel de selección:"), 5_000).contentDescription
            assertTrue(
                "La selección no se amplió: antes=$nivelAntes despues=$nivelDespues",
                nivelDespues != nivelAntes
            )
            assertTrue(
                "Reducir selección no se habilitó tras ampliar",
                esperarObjeto(By.desc("Reducir selección"), 5_000).isEnabled
            )

            guardarSiModificado()
            esperarObjeto(By.desc("Volver a proyectos"), 5_000).click()
            assertNotNull(esperarObjeto(By.desc("Nuevo proyecto"), 5_000))
        } finally {
            val previo = tecladoHardwarePrevio
            if (previo == "0" || previo == "1") {
                dispositivo.executeShellCommand("settings put secure show_ime_with_hard_keyboard $previo")
            }
        }
    }

    private fun verificarTecladoSeCierraAlVolver() {
        dispositivo.executeShellCommand("settings put secure show_ime_with_hard_keyboard 1")
        try {
            esperarObjeto(By.textContains("ProyectoHumo (restaurado)"), 5_000).click()
            dispositivo.waitForIdle()
            Thread.sleep(400)
            esperarObjeto(By.desc("Archivo main.py"), 8_000).click()
            val editor = esperarObjeto(By.desc("Editor de código Python"), 8_000)
            editor.click()
            assertTrue("El teclado no se abrió al tocar el editor", esperarEstadoTeclado(true))
            esperarObjeto(By.desc("Volver a proyectos"), 5_000).click()
            assertNotNull(esperarObjeto(By.desc("Nuevo proyecto"), 5_000))
            assertTrue("El teclado siguió abierto al volver a Proyectos", esperarEstadoTeclado(false))
        } finally {
            val previo = tecladoHardwarePrevio
            if (previo == "0" || previo == "1") {
                dispositivo.executeShellCommand("settings put secure show_ime_with_hard_keyboard $previo")
            }
        }
    }

    private fun tecladoAbierto(): Boolean =
        dispositivo.executeShellCommand("dumpsys input_method").contains("mInputShown=true")

    private fun esperarEstadoTeclado(abierto: Boolean, tiempoMs: Long = 4_000): Boolean {
        val limite = System.currentTimeMillis() + tiempoMs
        while (System.currentTimeMillis() < limite) {
            if (tecladoAbierto() == abierto) return true
            Thread.sleep(100)
        }
        return tecladoAbierto() == abierto
    }

    private fun abrirAjustesYVerificarVersion() {
        val mas = dispositivo.wait(Until.findObject(By.text("Más")), 3_000)
        if (mas != null) {
            mas.click()
        } else {
            esperarObjeto(By.text("Inicio"), 3_000).click()
        }
        esperarObjeto(By.text("Ajustes"), 5_000).click()
        desplazarHastaTexto("Acerca de").click()
        val version = esperarObjeto(By.textContains("Redact Code 3.0"), 5_000)
        assertNotNull(version)
    }

    private fun guardarSiModificado() {
        val botonGuardar = dispositivo.wait(Until.findObject(By.desc("Guardar")), 500)
        if (botonGuardar != null && botonGuardar.isEnabled) {
            botonGuardar.click()
            Thread.sleep(300)
            return
        }
        val masOpciones = dispositivo.wait(Until.findObject(By.desc("Más opciones")), 2_000) ?: return
        masOpciones.click()
        val opcionGuardar = dispositivo.wait(Until.findObject(By.text("Guardar")), 1_500)
        if (opcionGuardar != null) {
            opcionGuardar.click()
            Thread.sleep(300)
        } else {
            dispositivo.pressBack()
            dispositivo.waitForIdle()
        }
    }

    private fun reemplazarCodigoEnEditor(editor: UiObject2, texto: String) {
        editor.click()
        dispositivo.waitForIdle()
        dispositivo.pressKeyCode(KeyEvent.KEYCODE_A, KeyEvent.META_CTRL_ON)
        Thread.sleep(150)
        dispositivo.pressKeyCode(KeyEvent.KEYCODE_DEL)
        Thread.sleep(150)
        escribirCodigoConAutocierre(texto)
        Thread.sleep(300)
    }

    private fun escribirCodigoConAutocierre(texto: String) {
        var enComillas = false
        for (caracter in texto) {
            when (caracter) {
                '"' -> {
                    if (enComillas) {
                        dispositivo.pressKeyCode(KeyEvent.KEYCODE_DPAD_RIGHT)
                        enComillas = false
                    } else {
                        enviarCaracter('"')
                        enComillas = true
                    }
                }
                ')' -> dispositivo.pressKeyCode(KeyEvent.KEYCODE_DPAD_RIGHT)
                else -> enviarCaracter(caracter)
            }
            Thread.sleep(30)
        }
    }

    private fun escribirTextoPorTeclas(texto: String) {
        for (caracter in texto) {
            enviarCaracter(caracter)
            Thread.sleep(25)
        }
    }

    private fun enviarCaracter(caracter: Char) {
        when (caracter) {
            in 'a'..'z' -> dispositivo.pressKeyCode(KeyEvent.KEYCODE_A + (caracter - 'a'))
            in 'A'..'Z' -> dispositivo.pressKeyCode(KeyEvent.KEYCODE_A + (caracter - 'A'), KeyEvent.META_SHIFT_ON)
            in '0'..'9' -> dispositivo.pressKeyCode(KeyEvent.KEYCODE_0 + (caracter - '0'))
            ' ' -> dispositivo.pressKeyCode(KeyEvent.KEYCODE_SPACE)
            '.' -> dispositivo.pressKeyCode(KeyEvent.KEYCODE_PERIOD)
            '(' -> dispositivo.pressKeyCode(KeyEvent.KEYCODE_9, KeyEvent.META_SHIFT_ON)
            ')' -> dispositivo.pressKeyCode(KeyEvent.KEYCODE_0, KeyEvent.META_SHIFT_ON)
            '"' -> dispositivo.pressKeyCode(KeyEvent.KEYCODE_APOSTROPHE, KeyEvent.META_SHIFT_ON)
            ':' -> dispositivo.pressKeyCode(KeyEvent.KEYCODE_SEMICOLON, KeyEvent.META_SHIFT_ON)
            ';' -> dispositivo.pressKeyCode(KeyEvent.KEYCODE_SEMICOLON)
            '+' -> dispositivo.pressKeyCode(KeyEvent.KEYCODE_EQUALS, KeyEvent.META_SHIFT_ON)
            '=' -> dispositivo.pressKeyCode(KeyEvent.KEYCODE_EQUALS)
            '_' -> dispositivo.pressKeyCode(KeyEvent.KEYCODE_MINUS, KeyEvent.META_SHIFT_ON)
            '-' -> dispositivo.pressKeyCode(KeyEvent.KEYCODE_MINUS)
            else -> dispositivo.executeShellCommand("input text $caracter")
        }
    }

    private fun confirmarGuardarDocumentoSaf() {
        val boton = dispositivo.wait(Until.findObject(By.text(Pattern.compile("(?i)save|guardar"))), 8_000)
            ?: dispositivo.wait(Until.findObject(By.res("com.google.android.documentsui:id/confirm_button")), 2_000)
            ?: dispositivo.wait(Until.findObject(By.res("com.android.documentsui:id/confirm_button")), 2_000)
        assertNotNull("Boton guardar SAF no encontrado", boton)
        boton!!.click()
    }

    private fun seleccionarCopiaSaf() {
        var archivo = dispositivo.wait(Until.findObject(By.textContains("redact_code_copia_")), 4_000)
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
            archivo = dispositivo.wait(Until.findObject(By.textContains("redact_code_copia_")), 6_000)
        }
        assertNotNull("Archivo de copia no encontrado en SAF", archivo)
        archivo!!.click()
    }

    private fun desplazarHastaTexto(texto: String): UiObject2 {
        var encontrado = dispositivo.wait(Until.findObject(By.text(texto)), 1_500)
        var intentos = 0
        while (encontrado == null && intentos < 6) {
            dispositivo.findObject(By.scrollable(true))?.scroll(Direction.DOWN, 0.7f)
            encontrado = dispositivo.wait(Until.findObject(By.text(texto)), 1_000)
            intentos++
        }
        assertNotNull("Texto no encontrado: $texto", encontrado)
        return encontrado!!
    }

    private fun regresarAProyectos() {
        var intentos = 0
        while (intentos < 8) {
            val botonNuevoProyecto = dispositivo.findObject(By.desc("Nuevo proyecto"))
            val pestanaProyectos = dispositivo.findObject(By.text("Proyectos"))
            if (botonNuevoProyecto != null) return
            if (pestanaProyectos != null && dispositivo.findObject(By.text("Inicio")) != null) {
                pestanaProyectos.click()
                if (dispositivo.wait(Until.findObject(By.desc("Nuevo proyecto")), 3_000) != null) return
            }
            dispositivo.pressBack()
            dispositivo.waitForIdle()
            Thread.sleep(400)
            intentos++
        }
        esperarObjeto(By.desc("Nuevo proyecto"), 5_000)
    }

    private fun abrirOpcionMenu(texto: String) {
        esperarObjeto(By.desc("Más opciones"), 8_000).click()
        val opcion = dispositivo.wait(Until.findObject(By.text(texto)), 8_000) ?: run {
            dispositivo.wait(Until.findObject(By.desc("Más opciones")), 3_000)?.click()
            esperarObjeto(By.text(texto), 8_000)
        }
        opcion.click()
    }

    private fun escribirEnCampo(texto: String) {
        esperarObjeto(By.clazz("android.widget.EditText"), 5_000)
        try {
            esperarObjeto(By.clazz("android.widget.EditText"), 5_000).text = texto
        } catch (obsoleto: StaleObjectException) {
            dispositivo.waitForIdle()
            esperarObjeto(By.clazz("android.widget.EditText"), 5_000).text = texto
        }
    }

    private fun esperarObjeto(selector: BySelector, tiempoMs: Long): UiObject2 {
        val objeto = dispositivo.wait(Until.findObject(selector), tiempoMs)
        assertNotNull("Elemento no encontrado: $selector", objeto)
        return objeto!!
    }
}
