package pe.redactcode.aplicacion

import android.app.Application
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import io.github.rosemoe.sora.widget.CodeEditor
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import pe.redactcode.aplicacion.base.diseno.PaletaRedact
import pe.redactcode.aplicacion.base.diseno.TemaRedact
import pe.redactcode.aplicacion.base.preferencias.PreferenciasUsuario
import pe.redactcode.aplicacion.base.preferencias.RepositorioPreferencias
import pe.redactcode.aplicacion.funcionalidades.ajustes.secciones.ControlesTecladoGestos
import pe.redactcode.aplicacion.funcionalidades.editor.BarraSimbolos
import pe.redactcode.aplicacion.funcionalidades.editor.ControladorEditores
import pe.redactcode.aplicacion.funcionalidades.editor.coloresEsquemaEditor
import pe.redactcode.aplicacion.funcionalidades.editor.gestos.AcumuladorJoystickCursor
import pe.redactcode.aplicacion.funcionalidades.editor.gestos.BarraSeleccionConstantes
import pe.redactcode.aplicacion.funcionalidades.editor.gestos.BarraSeleccionInteligente
import pe.redactcode.aplicacion.funcionalidades.editor.gestos.ESPERA_PANEL_TACTIL_MS
import pe.redactcode.aplicacion.funcionalidades.editor.gestos.GestorJoystickCursor
import pe.redactcode.aplicacion.funcionalidades.editor.gestos.calcularDesfaseVerticalBarraSeleccion
import pe.redactcode.aplicacion.funcionalidades.editor.gestos.calcularFactorAceleracionJoystick
import pe.redactcode.nucleo.modelo.Lenguaje

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "w390dp-h844dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class JoystickSeleccionTest {
    @get:Rule
    val compose = createComposeRule()

    private val contexto: Context get() = ApplicationProvider.getApplicationContext()

    private fun crearEditor(
        texto: String,
        lenguaje: Lenguaje = Lenguaje.PYTHON,
        prefs: PreferenciasUsuario = PreferenciasUsuario()
    ): Pair<ControladorEditores, CodeEditor> {
        val controlador = ControladorEditores(contexto)
        val editor = controlador.obtener(
            clave = "prueba.py",
            texto = texto,
            lenguaje = lenguaje,
            preferencias = prefs,
            colores = coloresEsquemaEditor(PaletaRedact.Oscuro)
        )
        editor.layout(0, 0, 1080, 1800)
        return controlador to editor
    }

    @Test
    fun toqueCortoYDesplazamientoHorizontalDeBarraSimbolosSiguenFuncionando() {
        val (controlador, editor) = crearEditor("hola")
        editor.setSelection(0, 4)
        var abierto = 0

        compose.setContent {
            TemaRedact(oscuro = true, animaciones = false) {
                BarraSimbolos(
                    controlador = controlador,
                    lenguaje = Lenguaje.PYTHON,
                    modifier = Modifier.testTag("barra"),
                    alAbrirPanelTactil = { abierto++ }
                )
            }
        }
        compose.waitForIdle()

        compose.onNodeWithContentDescription("Insertar {").performClick()
        compose.waitForIdle()
        assertEquals(0, abierto)
        assertTrue(editor.text.toString().contains("{"))

        compose.onNodeWithTag("barra").performTouchInput {
            swipeLeft(startX = right - 10f, endX = left + 10f, durationMillis = 120L)
        }
        compose.waitForIdle()
        compose.onNodeWithTag("barra").performTouchInput {
            swipeLeft(startX = right - 10f, endX = left + 10f, durationMillis = 120L)
        }
        compose.waitForIdle()
        compose.onNodeWithTag("barra").performTouchInput {
            swipeLeft(startX = right - 10f, endX = left + 10f, durationMillis = 120L)
        }
        compose.waitForIdle()
        assertEquals(0, abierto)
        compose.onNodeWithContentDescription("Insertar %").assertIsDisplayed()
    }

    @Test
    fun mantenerBarraAbrePanelTactilMueveCursorYAlSoltarVuelveASimbolos() {
        val lineas = (1..10).joinToString("\n") { "linea_${it}_abcdefghij1234567890" }
        val (controlador, editor) = crearEditor(lineas)
        editor.setSelection(0, 0)
        var aperturas = 0
        var cierres = 0

        compose.setContent {
            TemaRedact(oscuro = true, animaciones = false) {
                BarraSimbolos(
                    controlador = controlador,
                    lenguaje = Lenguaje.PYTHON,
                    modifier = Modifier.testTag("barra"),
                    alAbrirPanelTactil = { aperturas++ },
                    alCerrarPanelTactil = { cierres++ }
                )
            }
        }
        compose.waitForIdle()

        compose.onNodeWithTag("barra").performTouchInput {
            down(0, center)
            advanceEventTime(ESPERA_PANEL_TACTIL_MS + 80L)
            moveBy(0, Offset(120f, 0f), delayMillis = 60L)
            moveBy(0, Offset(0f, 90f), delayMillis = 60L)
        }
        compose.waitForIdle()

        assertEquals(1, aperturas)
        assertEquals(0, cierres)
        assertTrue(editor.cursor.leftLine > 0 || editor.cursor.leftColumn > 0)
        val textoEsperado = "Línea ${editor.cursor.leftLine + 1} · Col ${editor.cursor.leftColumn + 1}"
        compose.onNodeWithText(textoEsperado).assertIsDisplayed()

        compose.onNodeWithTag("barra").performTouchInput {
            up(0)
        }
        compose.waitForIdle()

        assertEquals(1, cierres)
        assertEquals(lineas, editor.text.toString())
        compose.onNodeWithText(textoEsperado).assertDoesNotExist()
        compose.onNodeWithContentDescription("Insertar {").assertIsDisplayed()
    }

    @Test
    fun panelTactilConDosDedosExtiendeLaSeleccion() {
        val texto = "uno dos tres cuatro cinco seis"
        val (controlador, editor) = crearEditor(texto)
        editor.setSelection(0, 4)

        compose.setContent {
            TemaRedact(oscuro = true, animaciones = false) {
                BarraSimbolos(
                    controlador = controlador,
                    lenguaje = Lenguaje.PYTHON,
                    modifier = Modifier.testTag("barra")
                )
            }
        }
        compose.waitForIdle()

        compose.onNodeWithTag("barra").performTouchInput {
            down(0, center)
            advanceEventTime(ESPERA_PANEL_TACTIL_MS + 80L)
            down(1, center + Offset(40f, 0f))
            moveBy(0, Offset(140f, 0f), delayMillis = 60L)
        }
        compose.waitForIdle()

        compose.onNodeWithText("Selección").assertIsDisplayed()
        assertTrue(editor.cursor.isSelected)
        assertTrue(editor.cursor.right > 4)

        compose.onNodeWithTag("barra").performTouchInput {
            up(1)
            up(0)
        }
        compose.waitForIdle()
    }

    @Test
    fun conJoystickApagadoMantenerLaBarraNoAbreElPanel() {
        val (controlador, _) = crearEditor("hola", prefs = PreferenciasUsuario(barraJoystick = false))
        var aperturas = 0

        compose.setContent {
            TemaRedact(oscuro = true, animaciones = false) {
                BarraSimbolos(
                    controlador = controlador,
                    lenguaje = Lenguaje.PYTHON,
                    modifier = Modifier.testTag("barra"),
                    alAbrirPanelTactil = { aperturas++ }
                )
            }
        }
        compose.waitForIdle()

        compose.onNodeWithTag("barra").performTouchInput {
            down(0, center)
            advanceEventTime(ESPERA_PANEL_TACTIL_MS + 200L)
            up(0)
        }
        compose.waitForIdle()

        assertEquals(0, aperturas)
        compose.onNodeWithText("Línea 1 · Col 1").assertDoesNotExist()
    }

    @Test
    fun aceleracionYMoverDiezColumnasYCincoLineasConGestorJoystick() {
        assertEquals(1f, calcularFactorAceleracionJoystick(50f), 0.001f)
        assertTrue(calcularFactorAceleracionJoystick(500f) > 2.5f)
        assertEquals(4f, calcularFactorAceleracionJoystick(1500f), 0.001f)

        val lento = AcumuladorJoystickCursor()
        val rapido = AcumuladorJoystickCursor()
        val pasosLento = lento.procesar(dxPx = 40f, dyPx = 0f, dtMs = 100L, densidad = 1f)
        val pasosRapido = rapido.procesar(dxPx = 40f, dyPx = 0f, dtMs = 10L, densidad = 1f)
        assertTrue(pasosRapido.deltaColumnas > pasosLento.deltaColumnas)

        val codigo = (1..8).joinToString("\n") { "0123456789abcdefghij" }
        val (controlador, editor) = crearEditor(codigo)
        editor.setSelection(0, 0)
        val gestor = GestorJoystickCursor(controlador)
        gestor.alAbrir(extendiendo = false)
        assertTrue(gestor.moverCursorPorPasos(deltaLineas = 0, deltaColumnas = 10, extendiendo = false))
        assertTrue(gestor.moverCursorPorPasos(deltaLineas = 5, deltaColumnas = 0, extendiendo = false))
        assertEquals(5, editor.cursor.leftLine)
        assertEquals(10, editor.cursor.leftColumn)
        assertEquals(6, gestor.estado.linea)
        assertEquals(11, gestor.estado.columna)

        gestor.alCambiarExtension(true)
        assertTrue(gestor.moverCursorPorPasos(deltaLineas = 0, deltaColumnas = 4, extendiendo = true))
        assertTrue(editor.cursor.isSelected)
        assertEquals("abcd", editor.text.subSequence(editor.cursor.left, editor.cursor.right).toString())
        gestor.alCerrar()
        assertFalse(gestor.estado.activo)
    }

    @Test
    fun barraSeleccionAmpliarYReducirRecorrenNivelesYCopiaAlPortapapeles() {
        val codigo = """
            def saludar(nombre):
                if nombre:
                    print("hola mundo")
                return True
        """.trimIndent()
        val (controlador, editor) = crearEditor(codigo, Lenguaje.PYTHON)
        val inicioHola = codigo.indexOf("hola")
        controlador.seleccionarRango(inicioHola, inicioHola + 4)

        compose.setContent {
            TemaRedact(oscuro = true, animaciones = false) {
                Box(Modifier.size(390.dp, 640.dp)) {
                    BarraSeleccionInteligente(
                        activa = true,
                        controlador = controlador,
                        lenguaje = Lenguaje.PYTHON,
                        vibracionGestos = true
                    )
                }
            }
        }
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(BarraSeleccionConstantes.ESPERA_CALCULO_MS + 50L)
        compose.waitUntil(3_000L) {
            compose.onAllNodesWithText("Palabra").fetchSemanticsNodes().isNotEmpty()
        }
        compose.waitForIdle()

        compose.onNodeWithContentDescription("Reducir selección")
            .assertIsDisplayed()
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
            .assertIsNotEnabled()
        compose.onNodeWithContentDescription("Ampliar selección")
            .assertIsDisplayed()
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
        compose.onNodeWithContentDescription("Copiar selección")
            .assertIsDisplayed()
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
        compose.onNodeWithText("Palabra").assertIsDisplayed()

        val recorridos = mutableListOf(controlador.seleccionActiva())
        val etiquetas = mutableListOf("Palabra")
        var pasos = 0
        while (pasos < 12) {
            val textoAntes = controlador.seleccionActiva()
            if (textoAntes == codigo) break
            compose.onNodeWithText("Ampliar").performClick()
            compose.waitForIdle()
            val textoDespues = controlador.seleccionActiva()
            assertTrue(textoDespues.length > textoAntes.length)
            recorridos.add(textoDespues)
            pasos++
        }

        assertEquals(codigo, controlador.seleccionActiva())
        assertTrue(recorridos.contains("hola mundo"))
        assertTrue(recorridos.contains("\"hola mundo\""))
        assertTrue(recorridos.contains("(\"hola mundo\")"))
        assertTrue(recorridos.any { it.contains("if nombre:") && !it.startsWith("def saludar") })
        compose.onNodeWithContentDescription("Ampliar selección").assertIsNotEnabled()

        compose.onNodeWithText("Copiar").performClick()
        compose.waitForIdle()
        val portapapeles = contexto.getSystemService(ClipboardManager::class.java)
        assertEquals(codigo, portapapeles?.primaryClip?.getItemAt(0)?.text?.toString())

        for (i in recorridos.lastIndex - 1 downTo 0) {
            compose.onNodeWithText("Reducir").performClick()
            compose.waitForIdle()
            assertEquals(recorridos[i], controlador.seleccionActiva())
        }

        assertEquals("hola", controlador.seleccionActiva())
        assertEquals(1, etiquetas.size)
        compose.onNodeWithText("Palabra").assertIsDisplayed()
        compose.onNodeWithContentDescription("Reducir selección").assertIsNotEnabled()
        assertEquals(inicioHola, editor.cursor.left)
    }

    @Test
    fun conSeleccionInteligenteApagadaNoApareceLaBarra() {
        val codigo = "print(\"hola\")"
        val (controlador, _) = crearEditor(codigo, Lenguaje.PYTHON)
        val ini = codigo.indexOf("hola")
        controlador.seleccionarRango(ini, ini + 4)

        compose.setContent {
            TemaRedact(oscuro = true, animaciones = false) {
                Box(Modifier.size(390.dp, 640.dp)) {
                    BarraSeleccionInteligente(
                        activa = false,
                        controlador = controlador,
                        lenguaje = Lenguaje.PYTHON,
                        vibracionGestos = true
                    )
                }
            }
        }
        compose.waitForIdle()

        compose.onNodeWithText("Ampliar").assertDoesNotExist()
        compose.onNodeWithText("Reducir").assertDoesNotExist()
        compose.onNodeWithText("Copiar").assertDoesNotExist()
    }

    @Test
    fun barraSeleccionEvitaSolaparseConElMenuDeSora() {
        val yConSoraArriba = calcularDesfaseVerticalBarraSeleccion(
            seleccionArribaPx = 300f,
            seleccionAbajoPx = 340f,
            altoContenedorPx = 1200f,
            altoBarraPx = 120f,
            margenPx = 20f,
            margenAsasPx = 80f,
            menuSoraArribaPx = 100f,
            menuSoraAbajoPx = 220f,
            menuSoraVisible = true
        )
        assertTrue(yConSoraArriba >= 340)

        val yConSoraAbajo = calcularDesfaseVerticalBarraSeleccion(
            seleccionArribaPx = 20f,
            seleccionAbajoPx = 60f,
            altoContenedorPx = 1200f,
            altoBarraPx = 120f,
            margenPx = 20f,
            margenAsasPx = 80f,
            menuSoraArribaPx = 80f,
            menuSoraAbajoPx = 200f,
            menuSoraVisible = true
        )
        assertTrue(yConSoraAbajo >= 200)
    }

    @Test
    fun ajustesYPreferenciasDeJoystickYSeleccionInteligenteFuncionan() = runBlocking {
        var prefs by mutableStateOf(PreferenciasUsuario())
        compose.setContent {
            TemaRedact(oscuro = true, animaciones = false) {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    ControlesTecladoGestos(
                        p = prefs,
                        alCambiarOcultar = { prefs = prefs.copy(ocultarTecladoInactivo = it) },
                        alCambiarEspera = { prefs = prefs.copy(esperaTecladoSegundos = it) },
                        alCambiarBoton = { prefs = prefs.copy(botonSeguirEscribiendo = it) },
                        alCambiarVibracion = { prefs = prefs.copy(vibracionGestos = it) },
                        alCambiarBarraJoystick = { prefs = prefs.copy(barraJoystick = it) },
                        alCambiarSeleccionInteligente = { prefs = prefs.copy(seleccionInteligente = it) }
                    )
                }
            }
        }
        compose.waitForIdle()

        compose.onNodeWithText("Barra de símbolos como joystick").performScrollTo().assertIsDisplayed().performClick()
        compose.waitForIdle()
        assertFalse(prefs.barraJoystick)

        compose.onNodeWithText("Selección inteligente").performScrollTo().assertIsDisplayed().performClick()
        compose.waitForIdle()
        assertFalse(prefs.seleccionInteligente)

        val repo = RepositorioPreferencias(contexto)
        repo.restablecer()
        val defecto = repo.actuales()
        assertTrue(defecto.barraJoystick)
        assertTrue(defecto.seleccionInteligente)

        repo.barraJoystick(false)
        repo.seleccionInteligente(false)
        val actualizadas = repo.actuales()
        assertFalse(actualizadas.barraJoystick)
        assertFalse(actualizadas.seleccionInteligente)
        repo.restablecer()
    }
}
