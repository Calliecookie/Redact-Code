package pe.redactcode.aplicacion.base.diseno.componentes

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import pe.redactcode.aplicacion.base.diseno.LocalAltoContrasteRedact
import pe.redactcode.aplicacion.base.diseno.LocalVibracionRedact
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.TipoHaptica
import pe.redactcode.aplicacion.base.diseno.bordeLuzCristal
import pe.redactcode.aplicacion.base.diseno.formaParaCristal
import pe.redactcode.aplicacion.base.diseno.pulsable
import pe.redactcode.aplicacion.base.diseno.rellenoCristal
import pe.redactcode.aplicacion.base.diseno.rememberCristalDisponible

object InterruptorRedact {
    val ancho: Dp = 62.dp
    val alto: Dp = 28.dp
    val anchoPerilla: Dp = 38.dp
    val altoPerilla: Dp = 24.dp
    val margen: Dp = 2.dp
    val sombra: Dp = 2.dp
}

@Composable
fun Interruptor(
    marcado: Boolean,
    alCambiar: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    habilitado: Boolean = true,
    descripcion: String? = null
) {
    val colores = Redact.colores
    val cristal = Redact.cristal
    val altoContraste = LocalAltoContrasteRedact.current
    val usarCristal = rememberCristalDisponible()
    val movimiento = Redact.movimiento
    val vibracionActiva = LocalVibracionRedact.current
    val respuesta = LocalHapticFeedback.current
    val forma = Redact.formas.capsula
    val recorrido = InterruptorRedact.ancho - InterruptorRedact.anchoPerilla - InterruptorRedact.margen * 2
    val desplazamiento by animateDpAsState(
        targetValue = if (marcado) recorrido else 0.dp,
        animationSpec = if (movimiento.reducirMovimiento) snap() else movimiento.rebote(),
        label = "perillaInterruptor"
    )
    val destinoPista = if (usarCristal) {
        if (marcado) cristal.interruptorActivo else cristal.control
    } else {
        if (marcado) colores.acento else colores.iconoTenue
    }
    val pista by animateColorAsState(
        targetValue = destinoPista,
        animationSpec = movimiento.estandar(),
        label = "pistaInterruptor"
    )
    val formaPerilla = RoundedCornerShape(50)
    val sombraPerilla = if (altoContraste) 0.dp else InterruptorRedact.sombra
    Box(
        modifier
            .pulsable(
                alPulsar = {
                    if (vibracionActiva) {
                        respuesta.performHapticFeedback(if (marcado) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn)
                    }
                    alCambiar(!marcado)
                },
                habilitado = habilitado,
                rol = Role.Switch,
                etiqueta = descripcion,
                haptica = TipoHaptica.Ninguna,
                formaFoco = formaParaCristal(forma)
            )
            .semantics { toggleableState = ToggleableState(marcado) }
    ) {
        Box(
            Modifier
                .size(InterruptorRedact.ancho, InterruptorRedact.alto)
                .bordeLuzCristal(forma)
                .rellenoCristal(pista, forma)
        ) {
            Box(
                Modifier
                    .offset {
                        IntOffset(
                            (InterruptorRedact.margen + desplazamiento).roundToPx(),
                            ((InterruptorRedact.alto - InterruptorRedact.altoPerilla) / 2).roundToPx()
                        )
                    }
                    .size(InterruptorRedact.anchoPerilla, InterruptorRedact.altoPerilla)
                    .then(
                        if (sombraPerilla > 0.dp) {
                            Modifier.shadow(sombraPerilla, formaPerilla, ambientColor = cristal.sombra, spotColor = cristal.sombra)
                        } else {
                            Modifier
                        }
                    )
                    .background(Color.White, formaPerilla)
            )
        }
    }
}
