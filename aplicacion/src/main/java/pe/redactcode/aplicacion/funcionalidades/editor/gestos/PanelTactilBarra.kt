package pe.redactcode.aplicacion.funcionalidades.editor.gestos

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput

const val ESPERA_PANEL_TACTIL_MS = 500L

@Composable
fun Modifier.panelTactilPorPulsacionLarga(
    activo: Boolean,
    alAbrir: (extendiendo: Boolean) -> Unit,
    alDeslizar: (dx: Float, dy: Float, dtMs: Long, extendiendo: Boolean) -> Unit,
    alCambiarExtension: (extendiendo: Boolean) -> Unit = {},
    alCerrar: () -> Unit,
    esperaMs: Long = ESPERA_PANEL_TACTIL_MS
): Modifier {
    val abrir by rememberUpdatedState(alAbrir)
    val deslizar by rememberUpdatedState(alDeslizar)
    val cambiarExtension by rememberUpdatedState(alCambiarExtension)
    val cerrar by rememberUpdatedState(alCerrar)
    if (!activo) return this
    return this.pointerInput(activo, esperaMs) {
        awaitEachGesture {
            val bajada = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val soltoAntes = withTimeoutOrNull(esperaMs) {
                esperarSoltarOMover(bajada.id, bajada.position, viewConfiguration.touchSlop)
            }
            if (soltoAntes != null) return@awaitEachGesture

            var abierto = false
            try {
                val iniciales = currentEvent.changes.filter { it.pressed }
                val posiciones = HashMap<PointerId, Offset>()
                if (iniciales.isEmpty()) {
                    posiciones[bajada.id] = bajada.position
                } else {
                    iniciales.forEach { posiciones[it.id] = it.position }
                }
                var extendiendoActual = posiciones.size >= 2
                var tiempoAnterior = iniciales.firstOrNull()?.uptimeMillis ?: bajada.uptimeMillis

                abierto = true
                abrir(extendiendoActual)

                while (true) {
                    val evento = awaitPointerEvent(PointerEventPass.Initial)
                    evento.changes.forEach { it.consume() }
                    val presionados = evento.changes.filter { it.pressed }
                    if (presionados.isEmpty()) break

                    val extendiendo = presionados.size >= 2
                    if (extendiendo != extendiendoActual) {
                        extendiendoActual = extendiendo
                        cambiarExtension(extendiendo)
                    }

                    var mejorDx = 0f
                    var mejorDy = 0f
                    var mejorDistSq = -1f
                    var tiempoActual = tiempoAnterior

                    val idsActuales = HashSet<PointerId>(presionados.size)
                    for (cambio in presionados) {
                        idsActuales.add(cambio.id)
                        if (cambio.uptimeMillis > tiempoActual) {
                            tiempoActual = cambio.uptimeMillis
                        }
                        val prev = posiciones[cambio.id]
                        if (prev != null) {
                            val dx = cambio.position.x - prev.x
                            val dy = cambio.position.y - prev.y
                            val distSq = dx * dx + dy * dy
                            if (distSq > mejorDistSq) {
                                mejorDistSq = distSq
                                mejorDx = dx
                                mejorDy = dy
                            }
                        }
                        posiciones[cambio.id] = cambio.position
                    }
                    posiciones.keys.retainAll(idsActuales)

                    val dtMs = (tiempoActual - tiempoAnterior).coerceAtLeast(1L)
                    tiempoAnterior = tiempoActual
                    if (mejorDx != 0f || mejorDy != 0f) {
                        deslizar(mejorDx, mejorDy, dtMs, extendiendoActual)
                    }
                }
            } finally {
                if (abierto) cerrar()
            }
        }
    }
}

private suspend fun AwaitPointerEventScope.esperarSoltarOMover(id: PointerId, origen: Offset, tolerancia: Float) {
    while (true) {
        val evento = awaitPointerEvent(PointerEventPass.Initial)
        val cambio = evento.changes.firstOrNull { it.id == id } ?: return
        if (cambio.changedToUpIgnoreConsumed()) return
        if ((cambio.position - origen).getDistance() > tolerancia) return
    }
}
