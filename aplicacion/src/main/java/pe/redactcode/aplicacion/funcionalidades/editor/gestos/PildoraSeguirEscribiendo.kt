package pe.redactcode.aplicacion.funcionalidades.editor.gestos

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import pe.redactcode.aplicacion.base.diseno.NivelCristal
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.TipoHaptica
import pe.redactcode.aplicacion.base.diseno.cristal
import pe.redactcode.aplicacion.base.diseno.pulsable

object PildoraSeguirEscribiendoRedact {
    val altoMinimo = 48.dp
}

@Composable
fun PildoraSeguirEscribiendo(
    visible: Boolean,
    linea: Int,
    alPulsar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val animaciones = Redact.movimiento.animaciones
    val forma = Redact.formas.capsula
    val texto = "Seguir escribiendo · L$linea"
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = if (animaciones) fadeIn(tween(180)) + scaleIn(tween(180), initialScale = 0.92f) else fadeIn(snap()),
        exit = if (animaciones) fadeOut(tween(150)) + scaleOut(tween(150), targetScale = 0.92f) else fadeOut(snap())
    ) {
        Box(
            Modifier
                .defaultMinSize(
                    minWidth = PildoraSeguirEscribiendoRedact.altoMinimo,
                    minHeight = PildoraSeguirEscribiendoRedact.altoMinimo
                )
                .cristal(forma, NivelCristal.Control, conSombra = true)
                .semantics { liveRegion = LiveRegionMode.Polite }
                .pulsable(
                    alPulsar = alPulsar,
                    etiqueta = "Seguir escribiendo en la línea $linea",
                    haptica = TipoHaptica.Seleccion,
                    formaFoco = forma
                )
                .padding(horizontal = espacio.dieciseis, vertical = espacio.ocho),
            contentAlignment = Alignment.Center
        ) {
            BasicText(
                texto,
                style = tipos.llamada.copy(color = colores.texto, fontWeight = FontWeight.SemiBold)
            )
        }
    }
}
