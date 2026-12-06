package pe.redactcode.aplicacion.funcionalidades.editor.gestos

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.rosemoe.sora.event.SelectionChangeEvent
import pe.redactcode.aplicacion.funcionalidades.editor.ControladorEditores
import kotlin.math.abs
import kotlin.math.hypot

object JoystickCursorConstantes {
    const val PASO_COLUMNA_DP = 10f
    const val PASO_LINEA_DP = 18f
    const val VELOCIDAD_BASE_DP_S = 120f
    const val VELOCIDAD_MEDIA_DP_S = 400f
    const val VELOCIDAD_MAXIMA_DP_S = 900f
    const val FACTOR_MEDIA = 2.5f
    const val FACTOR_MAXIMA = 4.0f
    const val DT_MINIMO_MS = 4L
    const val DT_MAXIMO_MS = 100L
}

@Immutable
data class PasosJoystick(
    val deltaLineas: Int,
    val deltaColumnas: Int
)

@Immutable
data class EstadoJoystickCursor(
    val activo: Boolean = false,
    val extendiendoSeleccion: Boolean = false,
    val linea: Int = 1,
    val columna: Int = 1
)

fun calcularFactorAceleracionJoystick(velocidadDpPorSegundo: Float): Float {
    val v = velocidadDpPorSegundo.coerceAtLeast(0f)
    return when {
        v <= JoystickCursorConstantes.VELOCIDAD_BASE_DP_S -> 1f
        v <= JoystickCursorConstantes.VELOCIDAD_MEDIA_DP_S -> {
            val t = (v - JoystickCursorConstantes.VELOCIDAD_BASE_DP_S) /
                (JoystickCursorConstantes.VELOCIDAD_MEDIA_DP_S - JoystickCursorConstantes.VELOCIDAD_BASE_DP_S)
            1f + t * (JoystickCursorConstantes.FACTOR_MEDIA - 1f)
        }
        v <= JoystickCursorConstantes.VELOCIDAD_MAXIMA_DP_S -> {
            val t = (v - JoystickCursorConstantes.VELOCIDAD_MEDIA_DP_S) /
                (JoystickCursorConstantes.VELOCIDAD_MAXIMA_DP_S - JoystickCursorConstantes.VELOCIDAD_MEDIA_DP_S)
            JoystickCursorConstantes.FACTOR_MEDIA + t * (JoystickCursorConstantes.FACTOR_MAXIMA - JoystickCursorConstantes.FACTOR_MEDIA)
        }
        else -> JoystickCursorConstantes.FACTOR_MAXIMA
    }
}

class AcumuladorJoystickCursor {
    private var acumX = 0f
    private var acumY = 0f

    fun reiniciar() {
        acumX = 0f
        acumY = 0f
    }

    fun procesar(dxPx: Float, dyPx: Float, dtMs: Long, densidad: Float): PasosJoystick {
        val escala = densidad.coerceAtLeast(0.5f)
        val dxDp = dxPx / escala
        val dyDp = dyPx / escala
        val dtSegundos = dtMs.coerceIn(
            JoystickCursorConstantes.DT_MINIMO_MS,
            JoystickCursorConstantes.DT_MAXIMO_MS
        ) / 1000f
        val velocidad = hypot(dxDp.toDouble(), dyDp.toDouble()).toFloat() / dtSegundos
        val factor = calcularFactorAceleracionJoystick(velocidad)

        if ((dxDp > 0f && acumX < 0f) || (dxDp < 0f && acumX > 0f)) acumX = 0f
        if ((dyDp > 0f && acumY < 0f) || (dyDp < 0f && acumY > 0f)) acumY = 0f

        val ejeHorizontalDominante = abs(dxDp) > abs(dyDp) * 2.5f
        val ejeVerticalDominante = abs(dyDp) > abs(dxDp) * 2.5f

        acumX += (if (ejeVerticalDominante) dxDp * 0.35f else dxDp) * factor
        acumY += (if (ejeHorizontalDominante) dyDp * 0.35f else dyDp) * factor

        val pasosColumna = (acumX / JoystickCursorConstantes.PASO_COLUMNA_DP).toInt()
        val pasosLinea = (acumY / JoystickCursorConstantes.PASO_LINEA_DP).toInt()

        acumX -= pasosColumna * JoystickCursorConstantes.PASO_COLUMNA_DP
        acumY -= pasosLinea * JoystickCursorConstantes.PASO_LINEA_DP

        return PasosJoystick(deltaLineas = pasosLinea, deltaColumnas = pasosColumna)
    }
}

class GestorJoystickCursor(private val controladorEditores: ControladorEditores) {
    var estado by mutableStateOf(EstadoJoystickCursor())
        private set

    private val acumulador = AcumuladorJoystickCursor()
    private var anclaIndice: Int? = null
    private var movilIndice: Int = 0
    private var columnaObjetivo: Int? = null

    fun alAbrir(extendiendo: Boolean) {
        acumulador.reiniciar()
        columnaObjetivo = null
        controladorEditores.teclado.dedoTocando = true
        val editor = controladorEditores.editorActivo
        if (editor == null) {
            anclaIndice = null
            movilIndice = 0
            estado = EstadoJoystickCursor(activo = true, extendiendoSeleccion = extendiendo, linea = 1, columna = 1)
            return
        }
        val cursor = editor.cursor
        if (extendiendo) {
            anclaIndice = cursor.left
            movilIndice = cursor.right
            estado = EstadoJoystickCursor(
                activo = true,
                extendiendoSeleccion = true,
                linea = cursor.rightLine + 1,
                columna = cursor.rightColumn + 1
            )
        } else {
            anclaIndice = null
            movilIndice = cursor.left
            estado = EstadoJoystickCursor(
                activo = true,
                extendiendoSeleccion = false,
                linea = cursor.leftLine + 1,
                columna = cursor.leftColumn + 1
            )
        }
    }

    fun alCambiarExtension(extendiendo: Boolean) {
        if (!estado.activo) return
        val editor = controladorEditores.editorActivo
        if (extendiendo) {
            if (anclaIndice == null && editor != null) {
                val cursor = editor.cursor
                anclaIndice = cursor.left
                movilIndice = cursor.right
            }
        } else {
            anclaIndice = null
        }
        estado = estado.copy(extendiendoSeleccion = extendiendo)
    }

    fun alDeslizar(
        dxPx: Float,
        dyPx: Float,
        dtMs: Long,
        densidad: Float,
        extendiendo: Boolean
    ): Boolean {
        if (!estado.activo) return false
        if (extendiendo != estado.extendiendoSeleccion) {
            alCambiarExtension(extendiendo)
        }
        val pasos = acumulador.procesar(dxPx, dyPx, dtMs, densidad)
        if (pasos.deltaLineas == 0 && pasos.deltaColumnas == 0) return false
        return moverCursorPorPasos(pasos.deltaLineas, pasos.deltaColumnas, extendiendo)
    }

    fun moverCursorPorPasos(
        deltaLineas: Int,
        deltaColumnas: Int,
        extendiendo: Boolean
    ): Boolean {
        val editor = controladorEditores.editorActivo ?: return false
        val contenido = editor.text
        val cursor = editor.cursor

        var indiceActual = if (extendiendo) {
            if (anclaIndice == null) {
                anclaIndice = cursor.left
                movilIndice = cursor.right
            }
            movilIndice.coerceIn(0, contenido.length)
        } else {
            anclaIndice = null
            cursor.left.coerceIn(0, contenido.length)
        }

        if (deltaColumnas != 0) {
            indiceActual = (indiceActual + deltaColumnas).coerceIn(0, contenido.length)
            val posHoriz = contenido.indexer.getCharPosition(indiceActual)
            columnaObjetivo = posHoriz.column
        }

        val posBase = contenido.indexer.getCharPosition(indiceActual)
        var lineaFinal = posBase.line
        var columnaFinal = posBase.column

        if (deltaLineas != 0) {
            val objetivo = columnaObjetivo ?: posBase.column
            columnaObjetivo = objetivo
            lineaFinal = (posBase.line + deltaLineas).coerceIn(0, (contenido.lineCount - 1).coerceAtLeast(0))
            columnaFinal = objetivo.coerceAtMost(contenido.getColumnCount(lineaFinal))
        }

        val nuevoIndice = contenido.getCharIndex(lineaFinal, columnaFinal)
        movilIndice = nuevoIndice

        if (extendiendo) {
            val ancla = (anclaIndice ?: nuevoIndice).coerceIn(0, contenido.length)
            val ini = minOf(ancla, nuevoIndice)
            val fin = maxOf(ancla, nuevoIndice)
            if (ini == fin) {
                val p = contenido.indexer.getCharPosition(ini)
                editor.setSelection(p.line, p.column, true, SelectionChangeEvent.CAUSE_KEYBOARD_OR_CODE)
            } else {
                val pIni = contenido.indexer.getCharPosition(ini)
                val pFin = contenido.indexer.getCharPosition(fin)
                editor.setSelectionRegion(
                    pIni.line,
                    pIni.column,
                    pFin.line,
                    pFin.column,
                    true,
                    SelectionChangeEvent.CAUSE_KEYBOARD_OR_CODE
                )
            }
        } else {
            editor.setSelection(lineaFinal, columnaFinal, true, SelectionChangeEvent.CAUSE_KEYBOARD_OR_CODE)
        }

        controladorEditores.sincronizarEstadoCursor()
        estado = estado.copy(
            linea = lineaFinal + 1,
            columna = columnaFinal + 1,
            extendiendoSeleccion = extendiendo
        )
        return true
    }

    fun alCerrar() {
        controladorEditores.teclado.dedoTocando = false
        acumulador.reiniciar()
        anclaIndice = null
        columnaObjetivo = null
        estado = estado.copy(activo = false, extendiendoSeleccion = false)
    }
}
