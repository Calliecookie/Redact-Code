package pe.redactcode.aplicacion

import android.app.Application
import android.content.Context
import android.os.Looper
import android.os.SystemClock
import android.view.MotionEvent
import androidx.test.core.app.ApplicationProvider
import io.github.rosemoe.sora.util.IntPair
import io.github.rosemoe.sora.widget.CodeEditor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import pe.redactcode.aplicacion.funcionalidades.editor.gestos.ContenedorGestosEditor
import pe.redactcode.aplicacion.funcionalidades.editor.gestos.ControladorGestosEditor
import pe.redactcode.aplicacion.funcionalidades.editor.gestos.DetectorDobleToqueMantenido
import pe.redactcode.aplicacion.funcionalidades.editor.gestos.DetectorDobleToqueMantenido.Fase
import pe.redactcode.aplicacion.funcionalidades.editor.gestos.PosicionTexto
import pe.redactcode.aplicacion.funcionalidades.editor.gestos.posicionDesdeEmpaquetado
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class GestosEditorTest {
    private fun detector() = DetectorDobleToqueMantenido(
        umbralMantenerMs = 400L,
        ventanaDobleToqueMs = 300L,
        toleranciaPx = 20f,
        distanciaDobleToquePx = 100f
    )

    private fun dobleToque(d: DetectorDobleToqueMantenido, x: Float = 50f, y: Float = 60f) {
        d.alBajar(x, y, 0L)
        d.alSubir(80L)
        d.alBajar(x + 5f, y + 5f, 200L)
    }

    @Test
    fun unSoloToqueNoTomaNada() {
        val d = detector()
        d.alBajar(10f, 10f, 0L)
        assertEquals(Fase.PRIMER_TOQUE, d.fase)
        assertFalse(d.comprobarTiempo(1_000L))
        d.alSubir(90L)
        assertEquals(Fase.ENTRE_TOQUES, d.fase)
        assertFalse(d.comprobarTiempo(1_000L))
        assertFalse(d.tomado)
    }

    @Test
    fun dobleToqueSostenidoTomaAlLlegarAlUmbral() {
        val d = detector()
        dobleToque(d)
        assertEquals(Fase.SEGUNDA_PULSACION, d.fase)
        assertTrue(d.enSegundaPulsacion)
        assertFalse(d.comprobarTiempo(599L))
        assertFalse(d.tomado)
        assertTrue(d.comprobarTiempo(600L))
        assertTrue(d.tomado)
    }

    @Test
    fun segundaPulsacionQueSeSueltaAntesDelUmbralNoToma() {
        val d = detector()
        dobleToque(d)
        assertFalse(d.alSubir(450L))
        assertEquals(Fase.REPOSO, d.fase)
        assertFalse(d.comprobarTiempo(900L))
    }

    @Test
    fun moverseMasAllaDeLaToleranciaDescartaElGesto() {
        val d = detector()
        dobleToque(d)
        assertFalse(d.alMover(80f, 60f))
        assertEquals(Fase.REPOSO, d.fase)
        assertFalse(d.comprobarTiempo(900L))
    }

    @Test
    fun movimientoDentroDeLaToleranciaConservaElGesto() {
        val d = detector()
        dobleToque(d)
        d.alMover(60f, 66f)
        assertEquals(Fase.SEGUNDA_PULSACION, d.fase)
        assertTrue(d.comprobarTiempo(600L))
    }

    @Test
    fun segundoToqueFueraDeLaVentanaNoCuentaComoDobleToque() {
        val d = detector()
        d.alBajar(50f, 60f, 0L)
        d.alSubir(80L)
        d.alBajar(50f, 60f, 500L)
        assertEquals(Fase.PRIMER_TOQUE, d.fase)
        assertFalse(d.enSegundaPulsacion)
    }

    @Test
    fun segundoToqueDemasiadoRapidoNoCuentaComoDobleToque() {
        val d = detector()
        d.alBajar(50f, 60f, 0L)
        d.alSubir(10L)
        d.alBajar(50f, 60f, 30L)
        assertEquals(Fase.PRIMER_TOQUE, d.fase)
        assertFalse(d.enSegundaPulsacion)
    }

    @Test
    fun segundoToqueLejosNoCuentaComoDobleToque() {
        val d = detector()
        d.alBajar(50f, 60f, 0L)
        d.alSubir(80L)
        d.alBajar(400f, 60f, 200L)
        assertEquals(Fase.PRIMER_TOQUE, d.fase)
    }

    @Test
    fun unPrimerToqueLargoNoArmaElDobleToque() {
        val d = detector()
        d.alBajar(50f, 60f, 0L)
        d.alSubir(450L)
        assertEquals(Fase.REPOSO, d.fase)
        d.alBajar(50f, 60f, 500L)
        assertEquals(Fase.PRIMER_TOQUE, d.fase)
    }

    @Test
    fun soltarTrasTomarAvisaYVuelveAReposo() {
        val d = detector()
        dobleToque(d)
        d.comprobarTiempo(700L)
        assertTrue(d.alMover(200f, 300f))
        assertTrue(d.alSubir(900L))
        assertEquals(Fase.REPOSO, d.fase)
    }

    @Test
    fun cancelarTrasTomarAvisaYVuelveAReposo() {
        val d = detector()
        dobleToque(d)
        d.comprobarTiempo(700L)
        assertTrue(d.alCancelar())
        assertEquals(Fase.REPOSO, d.fase)
        assertFalse(d.alCancelar())
    }

    @Test
    fun milisegundosParaTomarDescuentaLoTranscurrido() {
        val d = detector()
        assertEquals(-1L, d.milisegundosParaTomar(0L))
        dobleToque(d)
        assertEquals(400L, d.milisegundosParaTomar(200L))
        assertEquals(150L, d.milisegundosParaTomar(450L))
        assertEquals(0L, d.milisegundosParaTomar(900L))
    }

    @Test
    fun elUmbralSeAjustaEnTiempoDeEjecucion() {
        val d = detector()
        d.umbralMantenerMs = 800L
        dobleToque(d)
        assertFalse(d.comprobarTiempo(700L))
        assertTrue(d.comprobarTiempo(1_000L))
    }

    @Test
    fun laPosicionEmpaquetadaSeConvierteEnLineaYColumna() {
        assertEquals(PosicionTexto(7, 12), posicionDesdeEmpaquetado(IntPair.pack(7, 12)))
        assertEquals(PosicionTexto(0, 0), posicionDesdeEmpaquetado(IntPair.pack(0, 0)))
    }

    private val contexto: Context get() = ApplicationProvider.getApplicationContext()

    private fun editorConTexto(texto: String): CodeEditor {
        val editor = CodeEditor(contexto)
        editor.setText(texto)
        editor.layout(0, 0, 1080, 1800)
        return editor
    }

    private fun evento(accion: Int, x: Float, y: Float, instante: Long) =
        MotionEvent.obtain(instante, instante, accion, x, y, 0)

    @Test
    fun conLaClaseApagadaNoConsumeNiNotificaNada() {
        val controlador = ControladorGestosEditor()
        var avisos = 0
        controlador.alTomarTexto = { _, _ -> avisos++ }
        controlador.alMoverDedo = { _, _ -> avisos++ }
        controlador.alSoltar = { _, _, _, _ -> avisos++ }
        controlador.alCancelar = { avisos++ }
        val editor = editorConTexto("uno\ndos\ntres")
        val ahora = SystemClock.uptimeMillis()
        assertFalse(controlador.activado)
        listOf(
            evento(MotionEvent.ACTION_DOWN, 100f, 100f, ahora),
            evento(MotionEvent.ACTION_UP, 100f, 100f, ahora + 60),
            evento(MotionEvent.ACTION_DOWN, 100f, 100f, ahora + 150)
        ).forEach { assertFalse(controlador.procesar(it, editor)) }
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(2))
        assertEquals(0, avisos)
    }

    @Test
    fun conLaClaseActivadaElDobleToqueSostenidoLlegaConLineaYColumna() {
        val controlador = ControladorGestosEditor()
        controlador.activado = true
        var tomada: PosicionTexto? = null
        var cancelaciones = 0
        controlador.alTomarTexto = { linea, columna -> tomada = PosicionTexto(linea, columna) }
        controlador.enviarCancelacionAlEditor = { if (it.actionMasked == MotionEvent.ACTION_CANCEL) cancelaciones++ }
        val editor = editorConTexto("uno\ndos\ntres")
        val x = 150f
        val y = editor.rowHeight * 1.5f
        val inicio = SystemClock.uptimeMillis()
        assertFalse(controlador.procesar(evento(MotionEvent.ACTION_DOWN, x, y, inicio), editor))
        assertFalse(controlador.procesar(evento(MotionEvent.ACTION_UP, x, y, inicio + 60), editor))
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(100))
        val segunda = SystemClock.uptimeMillis()
        assertFalse(controlador.procesar(evento(MotionEvent.ACTION_DOWN, x, y, segunda), editor))
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(300))
        assertEquals(null, tomada)
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(200))
        assertEquals(1, cancelaciones)
        assertEquals(1, tomada?.linea)
        assertTrue(controlador.procesar(evento(MotionEvent.ACTION_MOVE, x + 30f, y + 30f, segunda + 600), editor))
        var soltada: PosicionTexto? = null
        controlador.alSoltar = { linea, columna, _, _ -> soltada = PosicionTexto(linea, columna) }
        assertTrue(controlador.procesar(evento(MotionEvent.ACTION_UP, x, y, segunda + 700), editor))
        assertEquals(1, soltada?.linea)
    }

    @Test
    fun apagarLaClaseDuranteElGestoLoCancela() {
        val controlador = ControladorGestosEditor()
        controlador.activado = true
        var cancelado = 0
        controlador.alCancelar = { cancelado++ }
        controlador.enviarCancelacionAlEditor = {}
        val editor = editorConTexto("uno\ndos")
        val inicio = SystemClock.uptimeMillis()
        controlador.procesar(evento(MotionEvent.ACTION_DOWN, 100f, 50f, inicio), editor)
        controlador.procesar(evento(MotionEvent.ACTION_UP, 100f, 50f, inicio + 60), editor)
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(100))
        controlador.procesar(evento(MotionEvent.ACTION_DOWN, 100f, 50f, SystemClock.uptimeMillis()), editor)
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(500))
        assertTrue(controlador.detector.tomado)
        controlador.activado = false
        assertEquals(1, cancelado)
        assertFalse(controlador.detector.tomado)
    }

    @Test
    fun elContenedorSinControladorSeComportaComoUnFrameLayout() {
        val contenedor = ContenedorGestosEditor(contexto)
        val editor = editorConTexto("uno")
        contenedor.addView(editor)
        contenedor.layout(0, 0, 1080, 1800)
        val ahora = SystemClock.uptimeMillis()
        contenedor.dispatchTouchEvent(evento(MotionEvent.ACTION_DOWN, 50f, 50f, ahora))
        contenedor.dispatchTouchEvent(evento(MotionEvent.ACTION_UP, 50f, 50f, ahora + 40))
        assertEquals(null, contenedor.controlador)
    }
}
