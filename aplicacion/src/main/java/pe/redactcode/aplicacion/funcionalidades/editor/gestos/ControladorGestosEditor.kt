package pe.redactcode.aplicacion.funcionalidades.editor.gestos

import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.MotionEvent
import io.github.rosemoe.sora.event.LongPressEvent
import io.github.rosemoe.sora.util.IntPair
import io.github.rosemoe.sora.widget.CodeEditor
import pe.redactcode.nucleo.edicion.RangoTexto
import java.util.Collections
import java.util.WeakHashMap

data class PosicionTexto(val linea: Int, val columna: Int)

fun posicionDesdeEmpaquetado(valor: Long): PosicionTexto =
    PosicionTexto(IntPair.getFirst(valor), IntPair.getSecond(valor))

class ControladorGestosEditor(
    val detector: DetectorDobleToqueMantenido = DetectorDobleToqueMantenido()
) {
    var activado: Boolean = false
        set(valor) {
            if (!valor) reiniciar()
            field = valor
        }

    var alTomarTexto: (linea: Int, columna: Int) -> Unit = { _, _ -> }
    var alMoverDedo: (x: Float, y: Float) -> Unit = { _, _ -> }
    var alAlternarModo: () -> Unit = {}
    var alSoltar: (linea: Int, columna: Int, x: Float, y: Float) -> Unit = { _, _, _, _ -> }
    var alCancelar: () -> Unit = {}

    var seleccionPreviaAlTomar: RangoTexto? = null
        private set
    var dedoInicialX: Float = 0f
        private set
    var dedoInicialY: Float = 0f
        private set

    internal var enviarCancelacionAlEditor: (MotionEvent) -> Unit = {}

    private val manejador = Handler(Looper.getMainLooper())
    private val conectados: MutableSet<CodeEditor> = Collections.newSetFromMap(WeakHashMap())
    private var editorActual: CodeEditor? = null
    private var ultimoX = 0f
    private var ultimoY = 0f
    private var instanteBajada = 0L
    private var punteroPrincipalId = MotionEvent.INVALID_POINTER_ID

    private val comprobarToma = Runnable {
        val editor = editorActual ?: return@Runnable
        if (!detector.comprobarTiempo(SystemClock.uptimeMillis())) return@Runnable
        dedoInicialX = ultimoX
        dedoInicialY = ultimoY
        val cancelacion = MotionEvent.obtain(
            instanteBajada, SystemClock.uptimeMillis(), MotionEvent.ACTION_CANCEL, ultimoX, ultimoY, 0
        )
        try {
            enviarCancelacionAlEditor(cancelacion)
        } finally {
            cancelacion.recycle()
        }
        val posicion = posicionBajoDedo(editor, ultimoX, ultimoY)
        alTomarTexto(posicion.linea, posicion.columna)
    }

    fun posicionBajoDedo(editor: CodeEditor, x: Float, y: Float): PosicionTexto =
        posicionDesdeEmpaquetado(editor.getPointPositionOnScreen(x - editor.left, y - editor.top))

    fun cancelarActivo() {
        reiniciar()
    }

    fun procesar(evento: MotionEvent, editor: CodeEditor): Boolean {
        if (!activado) return false
        conectar(editor)
        editorActual = editor
        when (evento.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                manejador.removeCallbacks(comprobarToma)
                punteroPrincipalId = evento.getPointerId(0)
                ultimoX = evento.x
                ultimoY = evento.y
                instanteBajada = evento.eventTime
                val fasePrevia = detector.fase
                if (fasePrevia != DetectorDobleToqueMantenido.Fase.ENTRE_TOQUES) {
                    seleccionPreviaAlTomar = capturarSeleccionBajoDedo(editor, evento.x, evento.y)
                }
                detector.alBajar(evento.x, evento.y, evento.eventTime)
                if (detector.enSegundaPulsacion) {
                    manejador.postDelayed(comprobarToma, detector.umbralMantenerMs)
                } else {
                    seleccionPreviaAlTomar = capturarSeleccionBajoDedo(editor, evento.x, evento.y)
                }
                return false
            }
            MotionEvent.ACTION_MOVE -> {
                if (detector.tomado) {
                    val indice = evento.findPointerIndex(punteroPrincipalId)
                    val x = if (indice >= 0) evento.getX(indice) else evento.x
                    val y = if (indice >= 0) evento.getY(indice) else evento.y
                    ultimoX = x
                    ultimoY = y
                    alMoverDedo(x, y)
                    return true
                }
                ultimoX = evento.x
                ultimoY = evento.y
                detector.alMover(evento.x, evento.y)
                if (!detector.enSegundaPulsacion) manejador.removeCallbacks(comprobarToma)
                return false
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                if (detector.tomado) {
                    alAlternarModo()
                    return true
                }
                manejador.removeCallbacks(comprobarToma)
                detector.alCancelar()
                return false
            }
            MotionEvent.ACTION_POINTER_UP -> {
                if (detector.tomado) {
                    val indiceAccion = evento.actionIndex
                    if (evento.getPointerId(indiceAccion) == punteroPrincipalId) {
                        val x = evento.getX(indiceAccion)
                        val y = evento.getY(indiceAccion)
                        ultimoX = x
                        ultimoY = y
                        val posicion = posicionBajoDedo(editor, x, y)
                        detector.alSubir(evento.eventTime)
                        punteroPrincipalId = MotionEvent.INVALID_POINTER_ID
                        alSoltar(posicion.linea, posicion.columna, x, y)
                    }
                    return true
                }
                return false
            }
            MotionEvent.ACTION_UP -> {
                manejador.removeCallbacks(comprobarToma)
                if (detector.tomado) {
                    val indice = evento.findPointerIndex(punteroPrincipalId)
                    val x = if (indice >= 0) evento.getX(indice) else evento.x
                    val y = if (indice >= 0) evento.getY(indice) else evento.y
                    ultimoX = x
                    ultimoY = y
                    val posicion = posicionBajoDedo(editor, x, y)
                    detector.alSubir(evento.eventTime)
                    punteroPrincipalId = MotionEvent.INVALID_POINTER_ID
                    alSoltar(posicion.linea, posicion.columna, x, y)
                    return true
                }
                punteroPrincipalId = MotionEvent.INVALID_POINTER_ID
                detector.alSubir(evento.eventTime)
                return false
            }
            MotionEvent.ACTION_CANCEL -> {
                manejador.removeCallbacks(comprobarToma)
                punteroPrincipalId = MotionEvent.INVALID_POINTER_ID
                val estabaTomado = detector.tomado
                detector.alCancelar()
                if (estabaTomado) alCancelar()
                return estabaTomado
            }
        }
        return detector.tomado
    }

    private fun capturarSeleccionBajoDedo(editor: CodeEditor, x: Float, y: Float): RangoTexto? {
        val cursor = editor.cursor
        if (!cursor.isSelected) return null
        val pos = posicionBajoDedo(editor, x, y)
        val contenido = editor.text
        if (pos.linea !in 0 until contenido.lineCount) return null
        val col = pos.columna.coerceIn(0, contenido.getColumnCount(pos.linea))
        val indice = contenido.getCharIndex(pos.linea, col)
        return if (indice in cursor.left..cursor.right) {
            RangoTexto(cursor.left, cursor.right)
        } else {
            null
        }
    }

    private fun reiniciar() {
        manejador.removeCallbacks(comprobarToma)
        punteroPrincipalId = MotionEvent.INVALID_POINTER_ID
        if (detector.alCancelar()) alCancelar()
    }

    private fun conectar(editor: CodeEditor) {
        if (!conectados.add(editor)) return
        editor.subscribeAlways(LongPressEvent::class.java) { evento ->
            if (activado && detector.enSegundaPulsacion) evento.intercept()
        }
    }
}
