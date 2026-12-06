package pe.redactcode.aplicacion.base.diseno

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

enum class TipoHaptica { Ninguna, Suave, Confirmar, Rechazar, Seleccion }

internal fun TipoHaptica.aTipoCompose(): HapticFeedbackType? = when (this) {
    TipoHaptica.Ninguna -> null
    TipoHaptica.Suave -> HapticFeedbackType.ContextClick
    TipoHaptica.Confirmar -> HapticFeedbackType.Confirm
    TipoHaptica.Rechazar -> HapticFeedbackType.Reject
    TipoHaptica.Seleccion -> HapticFeedbackType.SegmentTick
}

internal val AnilloFocoVisible = SemanticsPropertyKey<Boolean>("AnilloFocoVisible")
internal var SemanticsPropertyReceiver.anilloFocoVisible by AnilloFocoVisible

object AnilloFocoRedact {
    val grosor: Dp = 2.dp
    val separacion: Dp = 2.dp
}

@Composable
fun Modifier.anilloFoco(forma: Shape): Modifier {
    var enfocado by remember { mutableStateOf(false) }
    return this
        .onFocusChanged { enfocado = it.hasFocus }
        .dibujarAnilloFoco(forma, enfocado)
}

@Composable
internal fun Modifier.dibujarAnilloFoco(forma: Shape, visible: Boolean): Modifier {
    val color = Redact.colores.acento
    return this
        .semantics { anilloFocoVisible = visible }
        .drawWithContent {
            drawContent()
            if (visible) {
                val grosorPx = AnilloFocoRedact.grosor.toPx()
                val desfase = AnilloFocoRedact.separacion.toPx() + grosorPx / 2f
                val contorno = forma.createOutline(
                    Size(size.width + 2f * desfase, size.height + 2f * desfase),
                    layoutDirection,
                    this
                )
                translate(-desfase, -desfase) {
                    drawOutline(contorno, color, style = Stroke(grosorPx))
                }
            }
        }
}

object PulsableRedact {
    const val ESCALA_PRESIONADO = 0.96f
    const val OPACIDAD_DESHABILITADO = 0.4f
    val objetivoMinimo: Dp = 48.dp
    val objetivoMinimoGrande: Dp = 56.dp
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Modifier.pulsable(
    alPulsar: () -> Unit,
    habilitado: Boolean = true,
    rol: Role = Role.Button,
    etiqueta: String? = null,
    haptica: TipoHaptica = TipoHaptica.Suave,
    alMantener: (() -> Unit)? = null,
    formaFoco: Shape? = null
): Modifier {
    val movimiento = Redact.movimiento
    val minimo = if (Redact.objetivosGrandes) PulsableRedact.objetivoMinimoGrande else PulsableRedact.objetivoMinimo
    val fuente = remember { MutableInteractionSource() }
    val enfocado by fuente.collectIsFocusedAsState()
    val forma = formaFoco ?: Redact.formas.celda
    val escala = remember { Animatable(1f) }
    val alfaReducido = remember { Animatable(1f) }
    LaunchedEffect(fuente, habilitado, movimiento) {
        if (!habilitado) {
            escala.snapTo(1f)
            alfaReducido.snapTo(1f)
            return@LaunchedEffect
        }
        val alcance = this
        val presiones = ArrayList<PressInteraction.Press>(2)
        var animacionActual: Job? = null
        fuente.interactions.collect { interaccion ->
            when (interaccion) {
                is PressInteraction.Press -> presiones.add(interaccion)
                is PressInteraction.Release -> presiones.remove(interaccion.press)
                is PressInteraction.Cancel -> presiones.remove(interaccion.press)
                else -> return@collect
            }
            val activo = presiones.isNotEmpty()
            animacionActual?.cancel()
            animacionActual = alcance.launch {
                if (movimiento.reducirMovimiento) {
                    escala.snapTo(1f)
                    alfaReducido.animateTo(if (activo) 0.78f else 1f, movimiento.duracion())
                } else {
                    alfaReducido.snapTo(1f)
                    escala.animateTo(
                        targetValue = if (activo) PulsableRedact.ESCALA_PRESIONADO else 1f,
                        animationSpec = if (activo) movimiento.rapido() else movimiento.rebote()
                    )
                }
            }
        }
    }
    val respuesta = LocalHapticFeedback.current
    val tipoHaptico = if (LocalVibracionRedact.current) haptica.aTipoCompose() else null
    val alActivar = {
        if (tipoHaptico != null) respuesta.performHapticFeedback(tipoHaptico)
        alPulsar()
    }
    val interaccion = if (alMantener != null) {
        Modifier.combinedClickable(
            interactionSource = fuente,
            indication = null,
            enabled = habilitado,
            role = rol,
            onLongClick = alMantener,
            onClick = alActivar
        )
    } else {
        Modifier.clickable(
            interactionSource = fuente,
            indication = null,
            enabled = habilitado,
            role = rol,
            onClick = alActivar
        )
    }
    return this
        .graphicsLayer {
            val s = escala.value
            scaleX = s
            scaleY = s
            alpha = if (habilitado) alfaReducido.value else PulsableRedact.OPACIDAD_DESHABILITADO
        }
        .then(if (etiqueta != null) Modifier.semantics { contentDescription = etiqueta } else Modifier)
        .then(interaccion)
        .objetivoTactilMinimo(minimo)
        .dibujarAnilloFoco(forma, enfocado)
}

private fun Modifier.objetivoTactilMinimo(minimo: Dp): Modifier = layout { medible, restricciones ->
    val colocable = medible.measure(restricciones)
    val minimoPx = minimo.roundToPx()
    val ancho = restricciones.constrainWidth(maxOf(colocable.width, minimoPx))
    val alto = restricciones.constrainHeight(maxOf(colocable.height, minimoPx))
    layout(ancho, alto) {
        colocable.place((ancho - colocable.width) / 2, (alto - colocable.height) / 2)
    }
}
