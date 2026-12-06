package pe.redactcode.aplicacion.base.diseno.componentes

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import pe.redactcode.aplicacion.base.diseno.MaterialCristalConstantes
import pe.redactcode.aplicacion.base.diseno.NivelCristal
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.TipoHaptica
import pe.redactcode.aplicacion.base.diseno.cristal
import pe.redactcode.aplicacion.base.diseno.pulsable
import pe.redactcode.aplicacion.base.diseno.rememberCristalDisponible

object ControlSegmentadoRedact {
    const val MINIMO_OPCIONES = 2
    const val MAXIMO_OPCIONES = 5
    val margenInterno: Dp = 3.dp
    val segmentoActivoOscuro = Color(0xFF3E4554).copy(alpha = 0.88f)
}

@Composable
fun ControlSegmentado(
    opciones: List<String>,
    seleccionada: Int,
    alSeleccionar: (Int) -> Unit,
    modifier: Modifier = Modifier,
    habilitado: Boolean = true
) {
    require(opciones.size in ControlSegmentadoRedact.MINIMO_OPCIONES..ControlSegmentadoRedact.MAXIMO_OPCIONES)
    val colores = Redact.colores
    val cristal = Redact.cristal
    val usarCristal = rememberCristalDisponible()
    val espacio = Redact.espacio
    val formaContenedor = Redact.formas.capsula
    val formaElegida = Redact.formas.capsula
    val fondoElegido = if (usarCristal) {
        if (colores.esOscuro) ControlSegmentadoRedact.segmentoActivoOscuro else Color.White
    } else {
        if (colores.esOscuro) colores.separador else colores.celda
    }
    val movimiento = Redact.movimiento
    val posicion by animateFloatAsState(
        targetValue = seleccionada.toFloat(),
        animationSpec = if (movimiento.reducirMovimiento) snap() else movimiento.estandar(),
        label = "opcionSegmentada"
    )
    Row(
        modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .cristal(formaContenedor, NivelCristal.Control, conSombra = false)
            .drawBehind {
                val margen = ControlSegmentadoRedact.margenInterno.toPx()
                val ancho = (size.width - 2f * margen) / opciones.size
                val altoElegida = (size.height - 2f * margen).coerceAtLeast(1f)
                val radioPx = altoElegida / 2f
                val x = margen + posicion * ancho
                val y = margen
                drawRoundRect(
                    color = fondoElegido,
                    topLeft = Offset(x, y),
                    size = Size(ancho, altoElegida),
                    cornerRadius = CornerRadius(radioPx)
                )
                if (usarCristal) {
                    val grosorPx = MaterialCristalConstantes.grosorBorde.toPx()
                    val mitad = grosorPx / 2f
                    val anchoBorde = (ancho - grosorPx).coerceAtLeast(0f)
                    val altoBorde = (altoElegida - grosorPx).coerceAtLeast(0f)
                    val radioBorde = (radioPx - mitad).coerceAtLeast(0f)
                    drawRoundRect(
                        color = cristal.borde,
                        topLeft = Offset(x + mitad, y + mitad),
                        size = Size(anchoBorde, altoBorde),
                        cornerRadius = CornerRadius(radioBorde),
                        style = Stroke(width = grosorPx)
                    )
                    val xInicio = x + if (ancho > radioPx * 2f + 4f) radioPx else ancho * 0.35f
                    val xFin = x + if (ancho > radioPx * 2f + 4f) ancho - radioPx else ancho * 0.65f
                    if (xFin > xInicio) {
                        drawLine(
                            brush = Brush.horizontalGradient(
                                0f to Color.Transparent,
                                0.15f to cristal.luzSuperior,
                                0.85f to cristal.luzSuperior,
                                1f to Color.Transparent,
                                startX = xInicio,
                                endX = xFin
                            ),
                            start = Offset(xInicio, y + mitad),
                            end = Offset(xFin, y + mitad),
                            strokeWidth = grosorPx
                        )
                    }
                }
            }
            .padding(ControlSegmentadoRedact.margenInterno)
    ) {
        opciones.forEachIndexed { indice, texto ->
            val elegida = indice == seleccionada
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .pulsable(
                        alPulsar = { alSeleccionar(indice) },
                        habilitado = habilitado,
                        rol = Role.Tab,
                        haptica = TipoHaptica.Seleccion,
                        formaFoco = formaElegida
                    )
                    .semantics { selected = elegida },
                contentAlignment = Alignment.Center
            ) {
                BasicText(
                    texto,
                    modifier = Modifier.padding(horizontal = espacio.ocho, vertical = espacio.cuatro),
                    style = Redact.tipos.subtitulo.copy(
                        color = colores.texto,
                        fontWeight = if (elegida) FontWeight.SemiBold else FontWeight.Medium,
                        textAlign = TextAlign.Center
                    )
                )
            }
        }
    }
}
