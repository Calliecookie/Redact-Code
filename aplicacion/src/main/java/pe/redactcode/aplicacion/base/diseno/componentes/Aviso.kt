package pe.redactcode.aplicacion.base.diseno.componentes

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import pe.redactcode.aplicacion.base.diseno.Redact
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds

enum class TipoAviso { Informativo, Exito, Aviso, Error }

@Immutable
data class DatosAviso(
    val mensaje: String,
    val tipo: TipoAviso = TipoAviso.Informativo,
    val duracionMs: Long = AvisosRedact.DURACION_DEFECTO_MS
)

object AvisosRedact {
    const val DURACION_DEFECTO_MS = 2_500L
    val sombra: Dp = 12.dp
    val tamanoIcono: Dp = 20.dp
    val umbralDeslizarArriba: Dp = 24.dp
    const val UMBRAL_VELOCIDAD_ARRIBA_PX = -400f
}

@Stable
class EstadoAvisos {
    private val cola = ArrayDeque<DatosAviso>()

    var actual by mutableStateOf<DatosAviso?>(null)
        internal set

    fun mostrar(
        mensaje: String,
        tipo: TipoAviso = TipoAviso.Informativo,
        duracionMs: Long = AvisosRedact.DURACION_DEFECTO_MS
    ) {
        val nuevo = DatosAviso(mensaje, tipo, duracionMs)
        if (actual == null) {
            actual = nuevo
        } else {
            cola.addLast(nuevo)
        }
    }

    fun descartar() {
        actual = if (cola.isEmpty()) null else cola.removeFirst()
    }

    fun limpiar() {
        cola.clear()
        actual = null
    }
}

@Composable
fun rememberEstadoAvisos(): EstadoAvisos = remember { EstadoAvisos() }

@Composable
fun ContenedorAvisos(
    estado: EstadoAvisos,
    modifier: Modifier = Modifier
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val movimiento = Redact.movimiento
    val forma = Redact.formas.capsula
    val aviso = estado.actual
    val alcance = rememberCoroutineScope()
    val desplazamientoY = remember { Animatable(0f) }
    val umbralPx = with(LocalDensity.current) { AvisosRedact.umbralDeslizarArriba.toPx() }

    LaunchedEffect(aviso) {
        desplazamientoY.snapTo(0f)
        if (aviso != null) {
            delay(aviso.duracionMs.milliseconds)
            estado.descartar()
        }
    }

    val entrada = when {
        !movimiento.animaciones -> EnterTransition.None
        movimiento.reducirMovimiento -> fadeIn(movimiento.duracion())
        else -> slideInVertically(movimiento.rebote()) { -it * 2 } + fadeIn(movimiento.estandar())
    }
    val salida = when {
        !movimiento.animaciones -> ExitTransition.None
        movimiento.reducirMovimiento -> fadeOut(movimiento.duracion())
        else -> slideOutVertically(movimiento.estandar()) { -it * 2 } + fadeOut(movimiento.estandar())
    }

    Box(
        modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)),
        contentAlignment = Alignment.TopCenter
    ) {
        AnimatedVisibility(
            visible = aviso != null,
            enter = entrada,
            exit = salida
        ) {
            if (aviso != null) {
                val (icono, colorEstado) = when (aviso.tipo) {
                    TipoAviso.Informativo -> Icons.Rounded.Info to colores.acento
                    TipoAviso.Exito -> Icons.Rounded.CheckCircle to colores.exito
                    TipoAviso.Aviso -> Icons.Rounded.Warning to colores.aviso
                    TipoAviso.Error -> Icons.Rounded.Error to colores.error
                }
                val modoRegion = if (aviso.tipo == TipoAviso.Error) LiveRegionMode.Assertive else LiveRegionMode.Polite

                Row(
                    Modifier
                        .padding(top = espacio.ocho, start = espacio.dieciseis, end = espacio.dieciseis)
                        .offset { IntOffset(0, desplazamientoY.value.roundToInt()) }
                        .shadow(AvisosRedact.sombra, forma)
                        .clip(forma)
                        .background(colores.celda, forma)
                        .border(1.dp, colores.separador, forma)
                        .draggable(
                            state = rememberDraggableState { delta ->
                                alcance.launch {
                                    desplazamientoY.snapTo((desplazamientoY.value + delta).coerceAtMost(0f))
                                }
                            },
                            orientation = Orientation.Vertical,
                            onDragStopped = { velocidad ->
                                if (desplazamientoY.value < -umbralPx || velocidad < AvisosRedact.UMBRAL_VELOCIDAD_ARRIBA_PX) {
                                    estado.descartar()
                                } else {
                                    desplazamientoY.animateTo(0f, movimiento.rebote())
                                }
                            }
                        )
                        .semantics(mergeDescendants = true) { liveRegion = modoRegion }
                        .padding(horizontal = espacio.dieciseis, vertical = espacio.doce),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconoRedact(icono, colorEstado, AvisosRedact.tamanoIcono)
                    Spacer(Modifier.width(espacio.ocho))
                    BasicText(
                        aviso.mensaje,
                        style = tipos.subtitulo.copy(color = colores.texto, fontWeight = FontWeight.Medium)
                    )
                }
            }
        }
    }
}
