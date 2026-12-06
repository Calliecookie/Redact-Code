package pe.redactcode.aplicacion.base.diseno.componentes

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import pe.redactcode.aplicacion.base.PerfilDispositivo
import pe.redactcode.aplicacion.base.diseno.LocalAltoContrasteRedact
import pe.redactcode.aplicacion.base.diseno.LocalVibracionRedact
import pe.redactcode.aplicacion.base.diseno.MaterialCristalConstantes
import pe.redactcode.aplicacion.base.diseno.NivelCristal
import pe.redactcode.aplicacion.base.diseno.PulsableRedact
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.TipoHaptica
import pe.redactcode.aplicacion.base.diseno.aTipoCompose
import pe.redactcode.aplicacion.base.diseno.cristal
import pe.redactcode.aplicacion.base.diseno.dibujarAnilloFoco
import pe.redactcode.aplicacion.base.diseno.perfilSoportaCristal
import pe.redactcode.aplicacion.base.diseno.rememberCristalDisponible
import pe.redactcode.aplicacion.base.diseno.resolverRellenoCristal

object ListasRedact {
    val altoMinimoCelda: Dp = 48.dp
    val tamanoChevron: Dp = 20.dp
    val tamanoMarca: Dp = 20.dp
}

sealed interface FinalCelda {
    data object Nada : FinalCelda
    data object Chevron : FinalCelda
    data class Marca(val marcada: Boolean = true) : FinalCelda
    data class Interruptor(
        val marcado: Boolean,
        val alCambiar: (Boolean) -> Unit,
        val habilitado: Boolean = true
    ) : FinalCelda
}

@Composable
fun EncabezadoGrupoLista(
    encabezado: String,
    modifier: Modifier = Modifier
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val textoEncabezado = if (tipos.encabezadoSeccionEnMayusculas) encabezado.uppercase() else encabezado
    BasicText(
        textoEncabezado,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = espacio.margenPantalla)
            .padding(start = espacio.dieciseis, end = espacio.dieciseis, bottom = espacio.ocho)
            .semantics { heading() },
        style = tipos.encabezadoSeccion.copy(color = colores.textoSecundario)
    )
}

@Composable
fun Modifier.elementoGrupoLista(
    primero: Boolean,
    ultimo: Boolean
): Modifier {
    val espacio = Redact.espacio
    val base = this
        .fillMaxWidth()
        .padding(horizontal = espacio.margenPantalla)
    if (primero && ultimo) {
        return base.cristal(Redact.formas.celda, NivelCristal.Panel, conSombra = false)
    }
    val colores = Redact.colores
    val cristal = Redact.cristal
    val cristalActivo = Redact.cristalActivo
    val altoContraste = LocalAltoContrasteRedact.current
    val contexto = LocalContext.current
    val perfilSoportado = remember(contexto) { perfilSoportaCristal(PerfilDispositivo.obtener(contexto)) }
    val usarCristal = cristalActivo && !altoContraste && perfilSoportado
    val relleno = resolverRellenoCristal(
        NivelCristal.Panel,
        cristalActivo,
        altoContraste,
        perfilSoportado,
        colores,
        cristal
    )
    val radio = Redact.formas.celda.radio
    val forma = remember(primero, ultimo, radio) {
        RoundedCornerShape(
            topStart = if (primero) radio else 0.dp,
            topEnd = if (primero) radio else 0.dp,
            bottomStart = if (ultimo) radio else 0.dp,
            bottomEnd = if (ultimo) radio else 0.dp
        )
    }
    return base
        .then(if (primero || ultimo) Modifier.clip(forma) else Modifier)
        .drawWithCache {
        val contorno = if (primero || ultimo) forma.createOutline(size, layoutDirection, this) else null
        val grosorPx = MaterialCristalConstantes.grosorBorde.toPx()
        val mitad = grosorPx / 2f
        val estiloBorde = Stroke(width = grosorPx)
        val radioPx = radio.toPx().coerceIn(0f, minOf(size.width / 2f, size.height))
        val xInicio = if (size.width > radioPx * 2f + 4f) radioPx else size.width * 0.35f
        val xFin = if (size.width > radioPx * 2f + 4f) size.width - radioPx else size.width * 0.65f
        val brochaLuz = if (usarCristal && primero && xFin > xInicio) {
            Brush.horizontalGradient(
                0f to Color.Transparent,
                0.15f to cristal.luzSuperior,
                0.85f to cristal.luzSuperior,
                1f to Color.Transparent,
                startX = xInicio,
                endX = xFin
            )
        } else {
            null
        }
        val trazoBorde = if (usarCristal && (primero || ultimo)) {
            Path().apply {
                if (primero) {
                    moveTo(mitad, size.height)
                    lineTo(mitad, radioPx)
                    arcTo(
                        Rect(mitad, mitad, 2f * radioPx - mitad, 2f * radioPx - mitad),
                        180f,
                        90f,
                        false
                    )
                    lineTo(size.width - radioPx, mitad)
                    arcTo(
                        Rect(size.width - 2f * radioPx + mitad, mitad, size.width - mitad, 2f * radioPx - mitad),
                        270f,
                        90f,
                        false
                    )
                    lineTo(size.width - mitad, size.height)
                } else {
                    moveTo(mitad, 0f)
                    lineTo(mitad, size.height - radioPx)
                    arcTo(
                        Rect(mitad, size.height - 2f * radioPx + mitad, 2f * radioPx - mitad, size.height - mitad),
                        180f,
                        -90f,
                        false
                    )
                    lineTo(size.width - radioPx, size.height - mitad)
                    arcTo(
                        Rect(size.width - 2f * radioPx + mitad, size.height - 2f * radioPx + mitad, size.width - mitad, size.height - mitad),
                        90f,
                        -90f,
                        false
                    )
                    lineTo(size.width - mitad, 0f)
                }
            }
        } else {
            null
        }
        onDrawBehind {
            if (contorno != null) {
                drawOutline(contorno, relleno)
            } else {
                drawRect(relleno)
            }
            if (usarCristal) {
                if (trazoBorde != null) {
                    drawPath(trazoBorde, cristal.borde, style = estiloBorde)
                    if (brochaLuz != null) {
                        drawLine(
                            brush = brochaLuz,
                            start = Offset(xInicio, mitad),
                            end = Offset(xFin, mitad),
                            strokeWidth = grosorPx
                        )
                    }
                } else {
                    drawLine(
                        color = cristal.borde,
                        start = Offset(mitad, 0f),
                        end = Offset(mitad, size.height),
                        strokeWidth = grosorPx
                    )
                    drawLine(
                        color = cristal.borde,
                        start = Offset(size.width - mitad, 0f),
                        end = Offset(size.width - mitad, size.height),
                        strokeWidth = grosorPx
                    )
                }
            }
        }
    }
}

private val LocalEnGrupoLista = staticCompositionLocalOf { false }

@Composable
fun GrupoLista(
    modifier: Modifier = Modifier,
    encabezado: String? = null,
    pie: String? = null,
    contenido: @Composable ColumnScope.() -> Unit
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos

    Column(modifier.fillMaxWidth().padding(horizontal = espacio.margenPantalla)) {
        if (encabezado != null) {
            val textoEncabezado = if (tipos.encabezadoSeccionEnMayusculas) encabezado.uppercase() else encabezado
            BasicText(
                textoEncabezado,
                modifier = Modifier
                    .padding(start = espacio.dieciseis, end = espacio.dieciseis, bottom = espacio.ocho)
                    .semantics { heading() },
                style = tipos.encabezadoSeccion.copy(color = colores.textoSecundario)
            )
        }
        CompositionLocalProvider(LocalEnGrupoLista provides true) {
            Column(
                Modifier
                    .testTag("cuerpoGrupoLista")
                    .fillMaxWidth()
                    .cristal(Redact.formas.celda, NivelCristal.Panel, conSombra = false, recortar = false),
                content = contenido
            )
        }
        if (pie != null) {
            BasicText(
                pie,
                modifier = Modifier.padding(start = espacio.dieciseis, end = espacio.dieciseis, top = espacio.ocho),
                style = tipos.nota.copy(color = colores.textoSecundario)
            )
        }
    }
}

@Composable
fun Celda(
    titulo: String,
    modifier: Modifier = Modifier,
    subtitulo: String? = null,
    icono: (@Composable () -> Unit)? = null,
    valor: String? = null,
    final: FinalCelda = FinalCelda.Nada,
    destructiva: Boolean = false,
    habilitado: Boolean = true,
    separador: Boolean = true,
    alPulsar: (() -> Unit)? = null
) {
    val colores = Redact.colores
    val cristal = Redact.cristal
    val usarCristal = rememberCristalDisponible()
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val movimiento = Redact.movimiento
    val minimo = if (Redact.objetivosGrandes) PulsableRedact.objetivoMinimoGrande else ListasRedact.altoMinimoCelda

    val fuente = remember { MutableInteractionSource() }
    val presionado by fuente.collectIsPressedAsState()
    val enfocado by fuente.collectIsFocusedAsState()
    val resaltado = presionado && habilitado && alPulsar != null
    val colorResaltado = if (usarCristal) cristal.control else colores.celdaAlta
    val fondoCelda = animateColorAsState(
        targetValue = if (resaltado) colorResaltado else Color.Transparent,
        animationSpec = movimiento.rapido(),
        label = "resaltadoCelda"
    )
    val colorSeparador = if (usarCristal) {
        if (colores.esOscuro) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f)
    } else {
        colores.separador
    }
    val respuesta = LocalHapticFeedback.current
    val tipoHaptico = if (LocalVibracionRedact.current) TipoHaptica.Suave.aTipoCompose() else null

    val interaccion = if (alPulsar != null) {
        Modifier
            .clickable(
                interactionSource = fuente,
                indication = null,
                enabled = habilitado,
                role = Role.Button,
                onClick = {
                    if (tipoHaptico != null) respuesta.performHapticFeedback(tipoHaptico)
                    alPulsar()
                }
            )
            .dibujarAnilloFoco(Redact.formas.celda, enfocado)
    } else {
        Modifier
    }

    val semanticaEstado = when (final) {
        is FinalCelda.Marca -> Modifier.semantics {
            selected = final.marcada
            stateDescription = if (final.marcada) "Seleccionado" else "No seleccionado"
        }
        else -> Modifier
    }

    val inicioSeparador = if (icono != null) {
        espacio.dieciseis + EtiquetasRedact.tamanoCuadro + espacio.doce
    } else {
        espacio.dieciseis
    }

    val enGrupoLista = LocalEnGrupoLista.current
    val limitesFila = remember(enGrupoLista) { booleanArrayOf(false, false) }
    val trazoResaltado = remember { Path() }
    val radioCelda = Redact.formas.celda.radio
    val modPosicion = if (enGrupoLista) {
        Modifier.onPlaced { coords ->
            val padre = coords.parentLayoutCoordinates
            if (padre != null) {
                val y = coords.positionInParent().y
                val alto = coords.size.height
                val altoPadre = padre.size.height
                limitesFila[0] = y <= 1f
                limitesFila[1] = y + alto >= altoPadre - 1f
            }
        }
    } else {
        Modifier
    }

    Row(
        modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = minimo)
            .then(modPosicion)
            .then(interaccion)
            .then(semanticaEstado)
            .drawBehind {
                val colorFondo = fondoCelda.value
                if (colorFondo.alpha > 0f) {
                    val primera = limitesFila[0]
                    val ultima = limitesFila[1]
                    if (!primera && !ultima) {
                        drawRect(colorFondo)
                    } else if (primera && ultima) {
                        val radioPx = radioCelda.toPx().coerceIn(0f, minOf(size.width, size.height) / 2f)
                        drawRoundRect(color = colorFondo, cornerRadius = CornerRadius(radioPx))
                    } else {
                        val radioPx = radioCelda.toPx().coerceIn(0f, minOf(size.width / 2f, size.height))
                        val radioSuperior = if (primera) CornerRadius(radioPx) else CornerRadius.Zero
                        val radioInferior = if (ultima) CornerRadius(radioPx) else CornerRadius.Zero
                        trazoResaltado.rewind()
                        trazoResaltado.addRoundRect(
                            RoundRect(
                                left = 0f,
                                top = 0f,
                                right = size.width,
                                bottom = size.height,
                                topLeftCornerRadius = radioSuperior,
                                topRightCornerRadius = radioSuperior,
                                bottomLeftCornerRadius = radioInferior,
                                bottomRightCornerRadius = radioInferior
                            )
                        )
                        drawPath(trazoResaltado, colorFondo)
                    }
                }
                if (separador) {
                    val grosor = maxOf(1f, 0.5.dp.toPx())
                    val inicioPx = inicioSeparador.toPx()
                    val x = if (layoutDirection == LayoutDirection.Ltr) inicioPx else 0f
                    val ancho = (size.width - inicioPx).coerceAtLeast(0f)
                    drawRect(
                        color = colorSeparador,
                        topLeft = Offset(x, size.height - grosor),
                        size = Size(ancho, grosor)
                    )
                }
            }
            .graphicsLayer { alpha = if (habilitado) 1f else PulsableRedact.OPACIDAD_DESHABILITADO }
            .padding(horizontal = espacio.dieciseis, vertical = espacio.doce),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icono != null) {
            icono()
            Spacer(Modifier.width(espacio.doce))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            BasicText(
                titulo,
                style = tipos.cuerpo.copy(color = if (destructiva) colores.error else colores.texto)
            )
            if (subtitulo != null) {
                BasicText(
                    subtitulo,
                    style = tipos.nota.copy(color = colores.textoSecundario)
                )
            }
        }
        if (valor != null) {
            Spacer(Modifier.width(espacio.ocho))
            BasicText(
                valor,
                modifier = Modifier.weight(0.8f, fill = false),
                style = tipos.cuerpo.copy(color = colores.textoSecundario, textAlign = TextAlign.End)
            )
        }
        when (final) {
            FinalCelda.Nada -> Unit
            FinalCelda.Chevron -> {
                Spacer(Modifier.width(espacio.ocho))
                IconoRedact(
                    Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    colores.iconoTenue,
                    ListasRedact.tamanoChevron
                )
            }
            is FinalCelda.Marca -> {
                if (final.marcada) {
                    Spacer(Modifier.width(espacio.ocho))
                    IconoRedact(
                        Icons.Rounded.Check,
                        colores.acento,
                        ListasRedact.tamanoMarca
                    )
                }
            }
            is FinalCelda.Interruptor -> {
                Spacer(Modifier.width(espacio.doce))
                Interruptor(
                    marcado = final.marcado,
                    alCambiar = final.alCambiar,
                    habilitado = habilitado && final.habilitado,
                    descripcion = titulo
                )
            }
        }
    }
}
