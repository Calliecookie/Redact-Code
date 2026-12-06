package pe.redactcode.aplicacion

import android.app.Application
import android.content.Context
import android.os.Looper
import android.os.SystemClock
import android.view.MotionEvent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import io.github.rosemoe.sora.widget.CodeEditor
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import pe.redactcode.aplicacion.base.diseno.PaletaRedact
import pe.redactcode.aplicacion.base.diseno.TemaRedact
import pe.redactcode.aplicacion.base.diseno.TipoHaptica
import pe.redactcode.aplicacion.base.preferencias.AccionSoltarTexto
import pe.redactcode.aplicacion.base.preferencias.PreferenciasUsuario
import pe.redactcode.aplicacion.base.preferencias.RepositorioPreferencias
import pe.redactcode.aplicacion.funcionalidades.ajustes.secciones.ControlesTecladoGestos
import pe.redactcode.aplicacion.funcionalidades.editor.ControladorEditores
import pe.redactcode.aplicacion.funcionalidades.editor.coloresEsquemaEditor
import pe.redactcode.aplicacion.funcionalidades.editor.gestos.CapaArrastreTexto
import pe.redactcode.aplicacion.funcionalidades.editor.gestos.CapaArrastreTextoVisual
import pe.redactcode.aplicacion.funcionalidades.editor.gestos.ControladorGestosEditor
import pe.redactcode.aplicacion.funcionalidades.editor.gestos.EstadoArrastreTexto
import pe.redactcode.aplicacion.funcionalidades.editor.gestos.GestorArrastreTexto
import pe.redactcode.aplicacion.funcionalidades.editor.gestos.aplicarPlanEnEditor
import pe.redactcode.aplicacion.funcionalidades.editor.gestos.calcularVelocidadAutoDesplazamiento
import pe.redactcode.nucleo.edicion.ModoArrastreTexto
import pe.redactcode.nucleo.edicion.RangoTexto
import pe.redactcode.nucleo.edicion.planificarArrastreTexto
import pe.redactcode.nucleo.modelo.Lenguaje
import java.time.Duration
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "w390dp-h844dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ArrastrarTextoTest {
    @get:Rule
    val compose = createComposeRule()

    private val contexto: Context get() = ApplicationProvider.getApplicationContext()

    private fun crearEditor(texto: String, lenguaje: Lenguaje = Lenguaje.PYTHON): Pair<ControladorEditores, CodeEditor> {
        val controlador = ControladorEditores(contexto)
        val editor = controlador.obtener(
            clave = "prueba.py",
            texto = texto,
            lenguaje = lenguaje,
            preferencias = PreferenciasUsuario(),
            colores = coloresEsquemaEditor(PaletaRedact.Oscuro)
        )
        editor.layout(0, 0, 1080, 1800)
        return controlador to editor
    }

    private fun evento(accion: Int, x: Float, y: Float, instante: Long): MotionEvent =
        MotionEvent.obtain(instante, instante, accion, x, y, 0)

    private fun eventoSegundoDedo(x1: Float, y1: Float, x2: Float, y2: Float, instante: Long): MotionEvent {
        val props = arrayOf(
            MotionEvent.PointerProperties().apply { id = 0; toolType = MotionEvent.TOOL_TYPE_FINGER },
            MotionEvent.PointerProperties().apply { id = 1; toolType = MotionEvent.TOOL_TYPE_FINGER }
        )
        val coords = arrayOf(
            MotionEvent.PointerCoords().apply { x = x1; y = y1; pressure = 1f; size = 1f },
            MotionEvent.PointerCoords().apply { x = x2; y = y2; pressure = 1f; size = 1f }
        )
        val accion = MotionEvent.ACTION_POINTER_DOWN or (1 shl MotionEvent.ACTION_POINTER_INDEX_SHIFT)
        return MotionEvent.obtain(instante, instante, accion, 2, props, coords, 0, 0, 1f, 1f, 0, 0, 0, 0)
    }

    private fun puntoEn(editor: CodeEditor, linea: Int, columna: Int): Pair<Float, Float> {
        val x = editor.getCharOffsetX(linea, columna)
        val y = editor.getCharOffsetY(linea, columna) - editor.rowHeight * 0.5f
        return x to y
    }

    private fun tomarEn(controladorGestos: ControladorGestosEditor, editor: CodeEditor, x: Float, y: Float) {
        val t0 = SystemClock.uptimeMillis()
        controladorGestos.procesar(evento(MotionEvent.ACTION_DOWN, x, y, t0), editor)
        controladorGestos.procesar(evento(MotionEvent.ACTION_UP, x, y, t0 + 50), editor)
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(100))
        val t1 = SystemClock.uptimeMillis()
        controladorGestos.procesar(evento(MotionEvent.ACTION_DOWN, x, y, t1), editor)
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(controladorGestos.detector.umbralMantenerMs + 50))
    }

    @Test
    fun moverYCopiarSeDeshacenConUnSoloDeshacer() {
        val inicial = "alfa beta gamma delta"
        val (controlador, editor) = crearEditor(inicial, Lenguaje.TEXTO)

        val planMoverAntes = planificarArrastreTexto(
            texto = inicial,
            origen = RangoTexto(inicial.indexOf("gamma"), inicial.indexOf("gamma") + 5),
            destino = 0,
            modo = ModoArrastreTexto.MOVER,
            lenguaje = Lenguaje.TEXTO,
            ajustarSangria = true
        )
        assertTrue(aplicarPlanEnEditor(editor, planMoverAntes))
        assertEquals(planMoverAntes.texto, editor.text.toString())
        assertTrue(editor.canUndo())
        controlador.deshacer()
        assertEquals(inicial, editor.text.toString())

        val planMoverDespues = planificarArrastreTexto(
            texto = inicial,
            origen = RangoTexto(0, 4),
            destino = inicial.length,
            modo = ModoArrastreTexto.MOVER,
            lenguaje = Lenguaje.TEXTO,
            ajustarSangria = true
        )
        assertTrue(aplicarPlanEnEditor(editor, planMoverDespues))
        assertEquals(planMoverDespues.texto, editor.text.toString())
        controlador.deshacer()
        assertEquals(inicial, editor.text.toString())

        val planCopiar = planificarArrastreTexto(
            texto = inicial,
            origen = RangoTexto(0, 4),
            destino = inicial.length,
            modo = ModoArrastreTexto.COPIAR,
            lenguaje = Lenguaje.TEXTO,
            ajustarSangria = true
        )
        assertTrue(aplicarPlanEnEditor(editor, planCopiar))
        assertEquals("alfa beta gamma deltaalfa", editor.text.toString())
        controlador.deshacer()
        assertEquals(inicial, editor.text.toString())

        controlador.liberarTodo()
    }

    @Test
    fun copiarTresLineasPythonConSangriaSeDeshaceEnUnToque() {
        val inicial = listOf(
            "def correr():",
            "    if True:",
            "        pass",
            "a = 1",
            "b = 2",
            "print(a + b)"
        ).joinToString("\n")
        val (controlador, editor) = crearEditor(inicial, Lenguaje.PYTHON)
        val plan = planificarArrastreTexto(
            texto = inicial,
            origen = RangoTexto(inicial.indexOf("a = 1"), inicial.length),
            destino = inicial.indexOf("        pass") + "        pass".length,
            modo = ModoArrastreTexto.COPIAR,
            lenguaje = Lenguaje.PYTHON,
            ajustarSangria = true,
            anchoTab = 4
        )
        assertTrue(aplicarPlanEnEditor(editor, plan))
        assertTrue(editor.text.toString().contains("        a = 1\n        b = 2\n        print(a + b)"))
        controlador.deshacer()
        assertEquals(inicial, editor.text.toString())
        controlador.liberarTodo()
    }

    @Test
    fun preguntarMuestraMenuYCancelarNoCambiaElTexto() {
        val inicial = "primero\nsegundo\ntercero"
        val (controlador, editor) = crearEditor(inicial, Lenguaje.TEXTO)
        val gestos = ControladorGestosEditor().apply { activado = true }
        val gestor = GestorArrastreTexto(controlador, gestos).apply {
            accionSoltar = AccionSoltarTexto.PREGUNTAR
            lenguaje = Lenguaje.TEXTO
        }
        val (x0, y0) = puntoEn(editor, 0, 3)
        val (x2, y2) = puntoEn(editor, 2, 3)
        editor.setSelectionRegion(0, 0, 0, 7)

        compose.setContent {
            TemaRedact(oscuro = true, animaciones = false) {
                Box(Modifier.size(360.dp, 600.dp)) {
                    CapaArrastreTexto(gestor = gestor, fondoEditor = Color.Black)
                }
            }
        }
        compose.waitForIdle()

        tomarEn(gestos, editor, x0, y0)
        assertTrue(gestor.estado.activo)
        val ahora = SystemClock.uptimeMillis()
        gestos.procesar(evento(MotionEvent.ACTION_MOVE, x2, y2, ahora + 20), editor)
        gestos.procesar(evento(MotionEvent.ACTION_UP, x2, y2, ahora + 40), editor)
        compose.waitForIdle()

        assertNotNull(gestor.estado.menuPreguntar)
        compose.onNodeWithText("Mover").assertIsDisplayed().assertHeightIsAtLeast(48.dp)
        compose.onNodeWithText("Copiar").assertIsDisplayed().assertHeightIsAtLeast(48.dp)
        compose.onNodeWithText("Cancelar").assertIsDisplayed().assertHeightIsAtLeast(48.dp)

        compose.onNodeWithText("Cancelar").performClick()
        compose.waitForIdle()
        assertNull(gestor.estado.menuPreguntar)
        assertEquals(inicial, editor.text.toString())

        editor.setSelectionRegion(0, 0, 0, 7)
        tomarEn(gestos, editor, x0, y0)
        val t2 = SystemClock.uptimeMillis()
        gestos.procesar(evento(MotionEvent.ACTION_MOVE, x2, y2, t2 + 20), editor)
        gestos.procesar(evento(MotionEvent.ACTION_UP, x2, y2, t2 + 40), editor)
        compose.waitForIdle()

        compose.onNodeWithText("Copiar").performClick()
        compose.waitForIdle()
        assertNull(gestor.estado.menuPreguntar)
        assertTrue(editor.text.toString().length > inicial.length)
        controlador.deshacer()
        assertEquals(inicial, editor.text.toString())
        controlador.liberarTodo()
    }

    @Test
    fun conDobleToqueApagadoElGestoNoHaceNada() {
        val inicial = "uno dos tres"
        val (controlador, editor) = crearEditor(inicial, Lenguaje.TEXTO)
        val gestos = ControladorGestosEditor().apply { activado = false }
        val gestor = GestorArrastreTexto(controlador, gestos)
        val x = 100f
        val y = editor.rowHeight * 0.5f
        val t0 = SystemClock.uptimeMillis()
        assertFalse(gestos.procesar(evento(MotionEvent.ACTION_DOWN, x, y, t0), editor))
        assertFalse(gestos.procesar(evento(MotionEvent.ACTION_UP, x, y, t0 + 50), editor))
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(100))
        val t1 = SystemClock.uptimeMillis()
        assertFalse(gestos.procesar(evento(MotionEvent.ACTION_DOWN, x, y, t1), editor))
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1))
        assertFalse(gestos.detector.tomado)
        assertFalse(gestor.estado.activo)
        assertEquals(inicial, editor.text.toString())
        controlador.liberarTodo()
    }

    @Test
    fun segundoDedoAlternaEntreMoverYCopiarConVibracionSuave() {
        val inicial = "hola mundo\notra linea"
        val (controlador, editor) = crearEditor(inicial, Lenguaje.TEXTO)
        val gestos = ControladorGestosEditor().apply { activado = true }
        val vibraciones = mutableListOf<TipoHaptica>()
        val gestor = GestorArrastreTexto(controlador, gestos).apply {
            accionSoltar = AccionSoltarTexto.MOVER
            alVibrar = { vibraciones.add(it) }
        }
        val (x0, y0) = puntoEn(editor, 0, 2)
        editor.setSelectionRegion(0, 0, 0, 4)

        tomarEn(gestos, editor, x0, y0)
        assertTrue(gestor.estado.activo)
        assertEquals(ModoArrastreTexto.MOVER, gestor.estado.modo)
        assertTrue(controlador.teclado.arrastrandoTexto)
        assertEquals(listOf(TipoHaptica.Seleccion), vibraciones)

        val t = SystemClock.uptimeMillis()
        assertTrue(gestos.procesar(eventoSegundoDedo(x0, y0, 300f, 300f, t), editor))
        assertEquals(ModoArrastreTexto.COPIAR, gestor.estado.modo)
        assertEquals(listOf(TipoHaptica.Seleccion, TipoHaptica.Suave), vibraciones)

        assertTrue(gestos.procesar(eventoSegundoDedo(x0, y0, 300f, 300f, t + 50), editor))
        assertEquals(ModoArrastreTexto.MOVER, gestor.estado.modo)

        gestor.cancelarDesdeAtras()
        assertFalse(gestor.estado.activo)
        assertFalse(controlador.teclado.arrastrandoTexto)
        assertEquals(inicial, editor.text.toString())
        controlador.liberarTodo()
    }

    @Test
    fun soltarSobreElOriginalOFueraDelEditorCancela() {
        val inicial = "primero\nsegundo"
        val (controlador, editor) = crearEditor(inicial, Lenguaje.TEXTO)
        val gestos = ControladorGestosEditor().apply { activado = true }
        val gestor = GestorArrastreTexto(controlador, gestos)
        val (x0, y0) = puntoEn(editor, 0, 3)

        editor.setSelectionRegion(0, 0, 0, 7)
        tomarEn(gestos, editor, x0, y0)
        assertTrue(gestor.estado.activo)
        val t1 = SystemClock.uptimeMillis()
        gestos.procesar(evento(MotionEvent.ACTION_UP, x0, y0, t1 + 20), editor)
        assertFalse(gestor.estado.activo)
        assertTrue(gestor.estado.cancelandoAnimacion)
        assertEquals(inicial, editor.text.toString())

        editor.setSelectionRegion(0, 0, 0, 7)
        tomarEn(gestos, editor, x0, y0)
        assertTrue(gestor.estado.activo)
        val t2 = SystemClock.uptimeMillis()
        gestos.procesar(evento(MotionEvent.ACTION_MOVE, x0, -40f, t2 + 20), editor)
        assertTrue(gestor.estado.fueraDelEditor)
        gestos.procesar(evento(MotionEvent.ACTION_UP, x0, -40f, t2 + 40), editor)
        assertFalse(gestor.estado.activo)
        assertTrue(gestor.estado.cancelandoAnimacion)
        assertEquals(inicial, editor.text.toString())
        controlador.liberarTodo()
    }

    @Test
    fun velocidadAutoDesplazamientoAumentaAlAcercarseAlBorde() {
        assertEquals(0f, calcularVelocidadAutoDesplazamiento(500f, 1000f, 64f, 20f), 0.001f)
        assertEquals(0f, calcularVelocidadAutoDesplazamiento(-5f, 1000f, 64f, 20f), 0.001f)
        assertEquals(0f, calcularVelocidadAutoDesplazamiento(1005f, 1000f, 64f, 20f), 0.001f)

        val cercaArriba = calcularVelocidadAutoDesplazamiento(5f, 1000f, 64f, 20f)
        val lejosArriba = calcularVelocidadAutoDesplazamiento(55f, 1000f, 64f, 20f)
        assertTrue(cercaArriba < 0f && lejosArriba < 0f)
        assertTrue(abs(cercaArriba) > abs(lejosArriba))

        val cercaAbajo = calcularVelocidadAutoDesplazamiento(995f, 1000f, 64f, 20f)
        val lejosAbajo = calcularVelocidadAutoDesplazamiento(945f, 1000f, 64f, 20f)
        assertTrue(cercaAbajo > 0f && lejosAbajo > 0f)
        assertTrue(cercaAbajo > lejosAbajo)
    }

    @Test
    fun copiaFlotanteMuestraInsigniaYVistaPreviaDeTresLineas() {
        val estado = EstadoArrastreTexto(
            activo = true,
            textoTomado = "a\nb\nc\nd",
            vistaPrevia = "a\nb\nc…",
            modo = ModoArrastreTexto.COPIAR,
            dedoX = 200f,
            dedoY = 300f,
            destinoValido = true,
            destinoX = 120f,
            destinoArriba = 240f,
            destinoAltoFila = 40f
        )
        compose.setContent {
            TemaRedact(oscuro = true, animaciones = false) {
                Box(Modifier.size(360.dp, 600.dp)) {
                    CapaArrastreTextoVisual(
                        estado = estado,
                        fondoEditor = Color.Black,
                        alElegirMover = {},
                        alElegirCopiar = {},
                        alCancelarMenu = {},
                        alTerminarCancelacion = {}
                    )
                }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithText("Copiar").assertIsDisplayed()
        compose.onNodeWithText("a\nb\nc…").assertIsDisplayed()
        compose.onNodeWithContentDescription("Arrastrando texto en modo Copiar").assertIsDisplayed()
    }

    @Test
    fun ajustesTecladoGestosMuestraOpcionesDeArrastreYDeshabilitaAlApagar() {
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
                        alCambiarDobleToque = { prefs = prefs.copy(dobleToqueMantener = it) },
                        alCambiarAlSoltar = { prefs = prefs.copy(alSoltarTexto = it) },
                        alCambiarTiempoTomar = { prefs = prefs.copy(tiempoTomarMs = it) },
                        alCambiarAjustarSangria = { prefs = prefs.copy(ajustarSangriaAlSoltar = it) }
                    )
                }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithText("Doble toque y mantener").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Al soltar").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Preguntar").performScrollTo().performClick()
        compose.waitForIdle()
        assertEquals(AccionSoltarTexto.PREGUNTAR, prefs.alSoltarTexto)

        compose.onNodeWithText("400 ms").performScrollTo().assertIsDisplayed()
        compose.onNodeWithContentDescription("Tiempo para tomar")
            .performScrollTo()
            .assert(SemanticsMatcher.keyIsDefined(SemanticsActions.SetProgress))
            .performSemanticsAction(SemanticsActions.SetProgress) { it(650f) }
        compose.waitForIdle()
        assertEquals(650, prefs.tiempoTomarMs)

        compose.onNodeWithText("Ajustar sangría al soltar").performScrollTo().performClick()
        compose.waitForIdle()
        assertFalse(prefs.ajustarSangriaAlSoltar)

        compose.onNodeWithText("Doble toque y mantener").performScrollTo().performClick()
        compose.waitForIdle()
        assertFalse(prefs.dobleToqueMantener)

        compose.onNodeWithContentDescription("Tiempo para tomar")
            .performScrollTo()
            .assert(SemanticsMatcher.keyNotDefined(SemanticsActions.SetProgress))
        compose.onNodeWithText("Ajustar sangría al soltar").performScrollTo().assertIsNotEnabled()
        compose.onNodeWithText("Copiar").performScrollTo().performClick()
        compose.waitForIdle()
        assertEquals(AccionSoltarTexto.PREGUNTAR, prefs.alSoltarTexto)
    }

    @Test
    fun preferenciasDeArrastreSeGuardanYLimitanEnRango() = runBlocking {
        val repo = RepositorioPreferencias(contexto)
        repo.restablecer()
        val defecto = repo.actuales()
        assertTrue(defecto.dobleToqueMantener)
        assertEquals(AccionSoltarTexto.MOVER, defecto.alSoltarTexto)
        assertEquals(400, defecto.tiempoTomarMs)
        assertTrue(defecto.ajustarSangriaAlSoltar)

        repo.dobleToqueMantener(false)
        repo.alSoltarTexto(AccionSoltarTexto.PREGUNTAR)
        repo.tiempoTomarMs(100)
        repo.ajustarSangriaAlSoltar(false)
        val bajadas = repo.actuales()
        assertFalse(bajadas.dobleToqueMantener)
        assertEquals(AccionSoltarTexto.PREGUNTAR, bajadas.alSoltarTexto)
        assertEquals(250, bajadas.tiempoTomarMs)
        assertFalse(bajadas.ajustarSangriaAlSoltar)

        repo.tiempoTomarMs(1200)
        assertEquals(800, repo.actuales().tiempoTomarMs)
        repo.restablecer()
    }
}
