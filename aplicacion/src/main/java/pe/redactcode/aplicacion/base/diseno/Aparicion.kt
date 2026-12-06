package pe.redactcode.aplicacion.base.diseno

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

object AparicionRedact {
    val retardo = 30.milliseconds
    const val MAXIMO_ESCALONADOS = 8
    val desplazamiento = 8.dp
}

class EstadoCascada internal constructor(
    activaInicial: Boolean,
    private val estadoLista: LazyListState?
) {
    var activa by mutableStateOf(activaInicial)
        internal set

    fun puedeAnimarInicialmente(): Boolean = Snapshot.withoutReadObservation {
        activa && (
            estadoLista == null ||
                (
                    !estadoLista.isScrollInProgress &&
                        estadoLista.firstVisibleItemIndex == 0 &&
                        estadoLista.firstVisibleItemScrollOffset == 0
                    )
            )
    }
}

@Composable
fun rememberEstadoCascada(
    estadoLista: LazyListState? = null,
    listo: Boolean = true
): EstadoCascada {
    val movimiento = Redact.movimiento
    var yaMostrada by rememberSaveable { mutableStateOf(false) }
    val estado = remember(estadoLista) { EstadoCascada(!yaMostrada && movimiento.animaciones, estadoLista) }
    if (!movimiento.animaciones) {
        estado.activa = false
    }
    if (estadoLista != null) {
        LaunchedEffect(estadoLista, estado) {
            if (!estado.activa) return@LaunchedEffect
            snapshotFlow {
                estadoLista.isScrollInProgress ||
                    estadoLista.firstVisibleItemIndex > 0 ||
                    estadoLista.firstVisibleItemScrollOffset > 0
            }.collect { desplazo ->
                if (desplazo) {
                    yaMostrada = true
                    estado.activa = false
                }
            }
        }
    }
    LaunchedEffect(listo, movimiento.animaciones) {
        if (!movimiento.animaciones) {
            yaMostrada = true
            estado.activa = false
        } else if (listo && estado.activa) {
            delay(AparicionRedact.retardo * AparicionRedact.MAXIMO_ESCALONADOS + 100.milliseconds)
            yaMostrada = true
            estado.activa = false
        }
    }
    return estado
}

@Composable
fun Modifier.aparicion(indice: Int, activa: Boolean = true): Modifier {
    val movimiento = Redact.movimiento
    val desplazamientoPx = if (movimiento.reducirMovimiento) {
        0f
    } else {
        with(LocalDensity.current) { AparicionRedact.desplazamiento.toPx() }
    }
    val dentroDelLimite = indice in 0 until AparicionRedact.MAXIMO_ESCALONADOS
    val debeAnimar = activa && movimiento.animaciones && dentroDelLimite
    var yaAparecio by rememberSaveable { mutableStateOf(false) }
    val progreso = remember { Animatable(if (yaAparecio || !debeAnimar) 1f else 0f) }
    LaunchedEffect(movimiento.animaciones) {
        if (!movimiento.animaciones) {
            yaAparecio = true
            progreso.snapTo(1f)
            return@LaunchedEffect
        }
        if (progreso.value < 1f) {
            yaAparecio = true
            if (!movimiento.reducirMovimiento) {
                delay(AparicionRedact.retardo * indice.coerceIn(0, AparicionRedact.MAXIMO_ESCALONADOS - 1))
            }
            progreso.animateTo(1f, movimiento.estandar())
        }
        yaAparecio = true
    }
    return this.graphicsLayer {
        val avance = progreso.value.coerceIn(0f, 1f)
        alpha = avance
        translationY = (1f - avance) * desplazamientoPx
    }
}
