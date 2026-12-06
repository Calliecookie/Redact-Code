package pe.redactcode.aplicacion.base.diseno.componentes

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import pe.redactcode.aplicacion.base.diseno.LocalAltoContrasteRedact
import pe.redactcode.aplicacion.base.diseno.LocalVibracionRedact
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.anilloFoco
import pe.redactcode.aplicacion.base.diseno.rememberCristalDisponible

object DeslizadorRedact {
    val pista: Dp = 6.dp
    val perilla: Dp = 28.dp
    val altoMinimo: Dp = 48.dp
    val sombra: Dp = 2.dp
    const val PASO_TECLADO = 0.05f
    const val OPACIDAD_DESHABILITADO = 0.4f
    const val OPACIDAD_SOMBRA = 0.2f
}

@Composable
fun Deslizador(
    valor: Float,
    alCambiar: (Float) -> Unit,
    modifier: Modifier = Modifier,
    rango: ClosedFloatingPointRange<Float> = 0f..1f,
    pasos: Int = 0,
    habilitado: Boolean = true,
    descripcion: String? = null
) {
    val colores = Redact.colores
    val cristal = Redact.cristal
    val altoContraste = LocalAltoContrasteRedact.current
    val usarCristal = rememberCristalDisponible()
    val vibracionActiva = rememberUpdatedState(LocalVibracionRedact.current)
    val respuesta = LocalHapticFeedback.current
    val valorActual = rememberUpdatedState(valor)
    val alCambiarActual = rememberUpdatedState(alCambiar)
    val habilitadoActual = rememberUpdatedState(habilitado)
    val longitud = rango.endInclusive - rango.start
    val fraccion = if (longitud == 0f) 0f else ((valor - rango.start) / longitud).coerceIn(0f, 1f)

    fun ajustar(f: Float): Float {
        val limitada = f.coerceIn(0f, 1f)
        val discreta = if (pasos > 0) Math.round(limitada * (pasos + 1)) / (pasos + 1).toFloat() else limitada
        return rango.start + discreta * longitud
    }

    fun mover(direccion: Int): Boolean {
        val paso = if (pasos > 0) 1f / (pasos + 1) else DeslizadorRedact.PASO_TECLADO
        val nuevo = ajustar(fraccion + direccion * paso)
        if (nuevo != valor) {
            if (pasos > 0 && vibracionActiva.value) respuesta.performHapticFeedback(HapticFeedbackType.SegmentTick)
            alCambiar(nuevo)
        }
        return true
    }

    Box(
        modifier
            .fillMaxWidth()
            .heightIn(min = DeslizadorRedact.altoMinimo)
            .graphicsLayer { alpha = if (habilitado) 1f else DeslizadorRedact.OPACIDAD_DESHABILITADO }
            .anilloFoco(Redact.formas.capsula)
            .semantics {
                if (descripcion != null) contentDescription = descripcion
                progressBarRangeInfo = ProgressBarRangeInfo(valor.coerceIn(rango.start, rango.endInclusive), rango, if (pasos > 0) pasos else 0)
                if (habilitado) {
                    setProgress { objetivo ->
                        val nuevo = ajustar(if (longitud == 0f) 0f else (objetivo - rango.start) / longitud)
                        alCambiar(nuevo)
                        true
                    }
                }
            }
            .onKeyEvent { evento ->
                if (!habilitado || evento.type != KeyEventType.KeyDown) {
                    false
                } else {
                    when (evento.key) {
                        Key.DirectionRight, Key.DirectionUp -> mover(1)
                        Key.DirectionLeft, Key.DirectionDown -> mover(-1)
                        else -> false
                    }
                }
            }
            .focusable(habilitado)
            .pointerInput(pasos, rango) {
                awaitEachGesture {
                    val toque = awaitFirstDown()
                    if (!habilitadoActual.value) return@awaitEachGesture
                    val radio = DeslizadorRedact.perilla.toPx() / 2f
                    val util = (size.width - 2f * radio).coerceAtLeast(1f)
                    var ultimo = valorActual.value
                    fun aplicar(x: Float) {
                        val nuevo = ajustar((x - radio) / util)
                        if (nuevo != ultimo) {
                            ultimo = nuevo
                            if (pasos > 0 && vibracionActiva.value) respuesta.performHapticFeedback(HapticFeedbackType.SegmentTick)
                            alCambiarActual.value(nuevo)
                        }
                    }
                    aplicar(toque.position.x)
                    drag(toque.id) { cambio ->
                        aplicar(cambio.position.x)
                        cambio.consume()
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(DeslizadorRedact.perilla)
        ) {
            val radio = DeslizadorRedact.perilla.toPx() / 2f
            val grosor = DeslizadorRedact.pista.toPx()
            val util = size.width - 2f * radio
            val centroY = size.height / 2f
            val esquina = CornerRadius(grosor / 2f)
            val colorPista = if (usarCristal) cristal.control else colores.celdaAlta
            drawRoundRect(
                color = colorPista,
                topLeft = Offset(radio, centroY - grosor / 2f),
                size = Size(util, grosor),
                cornerRadius = esquina
            )
            if (usarCristal) {
                drawRoundRect(
                    color = cristal.borde,
                    topLeft = Offset(radio, centroY - grosor / 2f),
                    size = Size(util, grosor),
                    cornerRadius = esquina,
                    style = Stroke(width = 1.dp.toPx())
                )
            }
            drawRoundRect(
                color = colores.acento,
                topLeft = Offset(radio, centroY - grosor / 2f),
                size = Size(util * fraccion, grosor),
                cornerRadius = esquina
            )
            val centro = Offset(radio + util * fraccion, centroY)
            if (!altoContraste) {
                drawCircle(
                    Color.Black.copy(alpha = DeslizadorRedact.OPACIDAD_SOMBRA),
                    radio + DeslizadorRedact.sombra.toPx(),
                    centro + Offset(0f, DeslizadorRedact.sombra.toPx())
                )
            }
            drawCircle(Color.White, radio, centro)
        }
    }
}
