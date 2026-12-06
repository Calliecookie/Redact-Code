package pe.redactcode.aplicacion.funcionalidades.editor.gestos

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import pe.redactcode.aplicacion.base.diseno.NivelCristal
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.TipoHaptica
import pe.redactcode.aplicacion.base.diseno.cristal
import pe.redactcode.aplicacion.base.diseno.pulsable
import pe.redactcode.nucleo.edicion.ModoArrastreTexto
import kotlin.math.roundToInt

object ArrastreTextoConstantes {
    val desfaseSobreDedo = 48.dp
    val margenAutoDesplazamiento = 64.dp
    val velocidadMaximaAutoDesplazamiento = 18.dp
    val anchoBarraDestino = 3.dp
    val radioRemateDestino = 3.5.dp
    val anchoMinimoCopia = 112.dp
    val anchoMaximoCopia = 264.dp
    val altoMinimoBotonMenu = 48.dp
    const val INCLINACION_GRADOS = 2f
    const val ESCALA_FLOTANTE = 1.04f
    const val PERIODO_AUTO_DESPLAZAMIENTO_MS = 16L
}

@Composable
fun CapaArrastreTexto(
    gestor: GestorArrastreTexto,
    fondoEditor: Color,
    modifier: Modifier = Modifier
) {
    val estado = gestor.estado
    val densidad = LocalDensity.current
    val margenPx = with(densidad) { ArrastreTextoConstantes.margenAutoDesplazamiento.toPx() }
    val velocidadPx = with(densidad) { ArrastreTextoConstantes.velocidadMaximaAutoDesplazamiento.toPx() }

    DisposableEffect(gestor) {
        onDispose { gestor.cancelarInmediato() }
    }

    BackHandler(enabled = estado.activo || estado.menuPreguntar != null) {
        gestor.cancelarDesdeAtras()
    }

    LaunchedEffect(estado.activo) {
        while (estado.activo) {
            delay(ArrastreTextoConstantes.PERIODO_AUTO_DESPLAZAMIENTO_MS)
            gestor.autoDesplazar(margenPx, velocidadPx)
        }
    }

    CapaArrastreTextoVisual(
        estado = estado,
        fondoEditor = fondoEditor,
        alElegirMover = { gestor.elegirEnMenu(ModoArrastreTexto.MOVER) },
        alElegirCopiar = { gestor.elegirEnMenu(ModoArrastreTexto.COPIAR) },
        alCancelarMenu = gestor::cancelarMenu,
        alTerminarCancelacion = gestor::alTerminarAnimacionCancelacion,
        modifier = modifier
    )
}

@Composable
fun CapaArrastreTextoVisual(
    estado: EstadoArrastreTexto,
    fondoEditor: Color,
    alElegirMover: () -> Unit,
    alElegirCopiar: () -> Unit,
    alCancelarMenu: () -> Unit,
    alTerminarCancelacion: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!estado.activo && !estado.cancelandoAnimacion && estado.menuPreguntar == null) return
    val colores = Redact.colores
    var tamanoContenedor by remember { mutableStateOf(IntSize.Zero) }

    Box(
        modifier
            .fillMaxSize()
            .clipToBounds()
            .onSizeChanged { tamanoContenedor = it }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val mostrandoOrigen = estado.modo == ModoArrastreTexto.MOVER &&
                (estado.activo || estado.menuPreguntar != null)
            if (mostrandoOrigen) {
                val radio = CornerRadius(4.dp.toPx())
                val trazo = Stroke(
                    width = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()))
                )
                estado.rectangulosOrigen.forEach { r ->
                    val ancho = (r.derecha - r.izquierda).coerceAtLeast(6f)
                    val alto = (r.abajo - r.arriba).coerceAtLeast(4f)
                    drawRoundRect(
                        color = fondoEditor.copy(alpha = 0.62f),
                        topLeft = Offset(r.izquierda, r.arriba),
                        size = Size(ancho, alto),
                        cornerRadius = radio
                    )
                    drawRoundRect(
                        color = colores.acento.copy(alpha = 0.72f),
                        topLeft = Offset(r.izquierda, r.arriba),
                        size = Size(ancho, alto),
                        cornerRadius = radio,
                        style = trazo
                    )
                }
            }
            if (estado.destinoValido && (estado.activo || estado.menuPreguntar != null)) {
                drawRect(
                    color = colores.acento.copy(alpha = 0.14f),
                    topLeft = Offset(0f, estado.destinoArriba),
                    size = Size(size.width, estado.destinoAltoFila)
                )
                val anchoBarra = ArrastreTextoConstantes.anchoBarraDestino.toPx()
                val radioRemate = ArrastreTextoConstantes.radioRemateDestino.toPx()
                val xSeguro = estado.destinoX.coerceIn(
                    anchoBarra / 2f,
                    (size.width - anchoBarra / 2f).coerceAtLeast(anchoBarra / 2f)
                )
                val arribaBarra = estado.destinoArriba - 2.dp.toPx()
                val abajoBarra = estado.destinoArriba + estado.destinoAltoFila + 2.dp.toPx()
                drawLine(
                    color = colores.acento,
                    start = Offset(xSeguro, arribaBarra),
                    end = Offset(xSeguro, abajoBarra),
                    strokeWidth = anchoBarra,
                    cap = StrokeCap.Round
                )
                drawCircle(
                    color = colores.acento,
                    radius = radioRemate,
                    center = Offset(xSeguro, arribaBarra)
                )
            }
        }

        if (estado.activo || estado.cancelandoAnimacion) {
            CopiaFlotanteArrastre(
                estado = estado,
                tamanoContenedor = tamanoContenedor,
                alTerminarCancelacion = alTerminarCancelacion
            )
        }

        val menu = estado.menuPreguntar
        if (menu != null) {
            MenuPreguntarSoltarTexto(
                x = menu.x,
                y = menu.y,
                tamanoContenedor = tamanoContenedor,
                alMover = alElegirMover,
                alCopiar = alElegirCopiar,
                alCancelar = alCancelarMenu
            )
        }
    }
}

@Composable
private fun CopiaFlotanteArrastre(
    estado: EstadoArrastreTexto,
    tamanoContenedor: IntSize,
    alTerminarCancelacion: () -> Unit
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val movimiento = Redact.movimiento
    val densidad = LocalDensity.current
    val desfasePx = with(densidad) { ArrastreTextoConstantes.desfaseSobreDedo.toPx() }
    val margenBordePx = with(densidad) { espacio.ocho.toPx() }

    var tamanoTarjeta by remember { mutableStateOf(IntSize.Zero) }
    val posX = remember { Animatable(estado.dedoX) }
    val posY = remember { Animatable(estado.dedoY - desfasePx) }
    val escala = remember { Animatable(1f) }
    val inclinacion = remember { Animatable(0f) }
    val alfa = remember { Animatable(1f) }

    val escalaObjetivo = if (movimiento.reducirMovimiento) 1f else ArrastreTextoConstantes.ESCALA_FLOTANTE
    val inclinacionObjetivo = if (movimiento.reducirMovimiento) 0f else ArrastreTextoConstantes.INCLINACION_GRADOS

    LaunchedEffect(estado.activo, estado.cancelandoAnimacion, movimiento) {
        if (estado.activo) {
            if (!movimiento.animaciones) {
                escala.snapTo(escalaObjetivo)
                inclinacion.snapTo(inclinacionObjetivo)
                alfa.snapTo(1f)
            } else {
                val j1 = launch { escala.animateTo(escalaObjetivo, movimiento.rebote()) }
                val j2 = launch { inclinacion.animateTo(inclinacionObjetivo, movimiento.estandar()) }
                val j3 = launch { alfa.animateTo(1f, movimiento.duracion()) }
                j1.join()
                j2.join()
                j3.join()
            }
        } else if (estado.cancelandoAnimacion) {
            if (!movimiento.animaciones) {
                alTerminarCancelacion()
            } else {
                val specPos = if (movimiento.reducirMovimiento) movimiento.duracion<Float>() else movimiento.estandar()
                val j1 = launch { posX.animateTo(estado.origenCentroX, specPos) }
                val j2 = launch { posY.animateTo(estado.origenCentroY, specPos) }
                val j3 = launch { escala.animateTo(1f, specPos) }
                val j4 = launch { inclinacion.animateTo(0f, specPos) }
                val j5 = launch { alfa.animateTo(0f, movimiento.duracion()) }
                j1.join()
                j2.join()
                j3.join()
                j4.join()
                j5.join()
                alTerminarCancelacion()
            }
        }
    }

    LaunchedEffect(estado.dedoX, estado.dedoY, estado.activo) {
        if (estado.activo) {
            posX.snapTo(estado.dedoX)
            posY.snapTo(estado.dedoY - desfasePx)
        }
    }

    val anchoTarjeta = tamanoTarjeta.width.toFloat()
    val altoTarjeta = tamanoTarjeta.height.toFloat()
    val maxX = (tamanoContenedor.width - anchoTarjeta - margenBordePx).coerceAtLeast(margenBordePx)
    val maxY = (tamanoContenedor.height - altoTarjeta - margenBordePx).coerceAtLeast(margenBordePx)
    val xFinal = (posX.value - anchoTarjeta / 2f).coerceIn(margenBordePx, maxX)
    val yFinal = (posY.value - altoTarjeta).coerceIn(margenBordePx, maxY)

    val textoInsignia = if (estado.modo == ModoArrastreTexto.MOVER) "Mover" else "Copiar"
    val colorInsignia = if (estado.modo == ModoArrastreTexto.MOVER) colores.acento else colores.exito
    val formaTarjeta = Redact.formas.tarjeta
    val formaCapsula = Redact.formas.capsula

    Box(
        Modifier
            .offset { IntOffset(xFinal.roundToInt(), yFinal.roundToInt()) }
            .onSizeChanged { tamanoTarjeta = it }
            .graphicsLayer {
                scaleX = escala.value
                scaleY = escala.value
                rotationZ = inclinacion.value
                alpha = alfa.value
            }
            .widthIn(
                min = ArrastreTextoConstantes.anchoMinimoCopia,
                max = ArrastreTextoConstantes.anchoMaximoCopia
            )
            .cristal(formaTarjeta, NivelCristal.Control, conSombra = true)
            .semantics {
                liveRegion = LiveRegionMode.Polite
                contentDescription = "Arrastrando texto en modo $textoInsignia"
            }
            .padding(horizontal = espacio.doce, vertical = espacio.ocho)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(espacio.cuatro)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(espacio.ocho)
            ) {
                Box(
                    Modifier
                        .background(colorInsignia, formaCapsula)
                        .padding(horizontal = espacio.ocho, vertical = 2.dp)
                ) {
                    BasicText(
                        textoInsignia,
                        style = tipos.nota.copy(
                            color = colores.sobreAcento,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }
            }
            BasicText(
                estado.vistaPrevia,
                style = tipos.codigo.copy(color = colores.texto),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun MenuPreguntarSoltarTexto(
    x: Float,
    y: Float,
    tamanoContenedor: IntSize,
    alMover: () -> Unit,
    alCopiar: () -> Unit,
    alCancelar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val densidad = LocalDensity.current
    val margenPx = with(densidad) { espacio.ocho.toPx() }
    val desfasePx = with(densidad) { espacio.dieciseis.toPx() }
    var tamanoMenu by remember { mutableStateOf(IntSize.Zero) }

    val anchoContenedor = tamanoContenedor.width.toFloat()
    val altoContenedor = tamanoContenedor.height.toFloat()
    val xFinal = if (anchoContenedor > 0f) {
        val maxX = (anchoContenedor - tamanoMenu.width - margenPx).coerceAtLeast(margenPx)
        (x - tamanoMenu.width / 2f).coerceIn(margenPx, maxX)
    } else {
        0f
    }
    val yFinal = if (altoContenedor > 0f) {
        val maxY = (altoContenedor - tamanoMenu.height - margenPx).coerceAtLeast(margenPx)
        val arriba = y - tamanoMenu.height - desfasePx
        if (arriba >= margenPx) arriba else (y + desfasePx).coerceIn(margenPx, maxY)
    } else {
        0f
    }

    val forma = Redact.formas.capsula

    Box(
        modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = alCancelar
            )
    ) {
        Row(
            Modifier
                .offset { IntOffset(xFinal.roundToInt(), yFinal.roundToInt()) }
                .onSizeChanged { tamanoMenu = it }
                .cristal(forma, NivelCristal.Control, conSombra = true)
                .padding(horizontal = espacio.ocho, vertical = espacio.cuatro),
            horizontalArrangement = Arrangement.spacedBy(espacio.cuatro),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BotonMenuPreguntar("Mover", colores.acento, alMover)
            BotonMenuPreguntar("Copiar", colores.texto, alCopiar)
            BotonMenuPreguntar("Cancelar", colores.textoSecundario, alCancelar)
        }
    }
}

@Composable
private fun BotonMenuPreguntar(
    texto: String,
    colorTexto: Color,
    alPulsar: () -> Unit
) {
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val forma = Redact.formas.capsula
    Box(
        Modifier
            .defaultMinSize(
                minWidth = ArrastreTextoConstantes.altoMinimoBotonMenu,
                minHeight = ArrastreTextoConstantes.altoMinimoBotonMenu
            )
            .pulsable(
                alPulsar = alPulsar,
                etiqueta = texto,
                haptica = TipoHaptica.Seleccion,
                formaFoco = forma
            )
            .padding(horizontal = espacio.doce, vertical = espacio.ocho),
        contentAlignment = Alignment.Center
    ) {
        BasicText(
            texto,
            style = tipos.llamada.copy(
                color = colorTexto,
                fontWeight = FontWeight.SemiBold
            )
        )
    }
}
