package pe.redactcode.aplicacion.base.diseno.componentes

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import pe.redactcode.aplicacion.base.PerfilDispositivo
import pe.redactcode.aplicacion.base.diseno.NivelCristal
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.TipoHaptica
import pe.redactcode.aplicacion.base.diseno.cristal
import pe.redactcode.aplicacion.base.diseno.formaParaCristal
import pe.redactcode.aplicacion.base.diseno.pulsable
import pe.redactcode.aplicacion.base.diseno.rememberCristalDisponible
import kotlin.math.roundToInt

object BarraPestanasRedact {
    const val MINIMO_PESTANAS = 3
    const val MAXIMO_PESTANAS = 5
    val altoBarra: Dp = 66.dp
    val altoBurbuja: Dp = 56.dp
    val margenLateral: Dp = 14.dp
    val margenInferior: Dp = 24.dp
    val rellenoInterno: Dp = 5.dp
    val anchoLateral: Dp = 72.dp
    val puntoCorteLateral: Dp = 600.dp
    val tamanoIcono: Dp = 22.dp
    val tamanoIconoLateral: Dp = 24.dp
    val desplazamientoInsignia: Dp = 6.dp
    const val ETIQUETA_SP = 10.5f
    const val ALFA_RESPALDO = 0.92f
    const val ESCALA_ICONO_ACTIVO = 1.08f
    const val DURACION_ICONO_MS = 160
}

@Immutable
data class PestanaRedact(
    val etiqueta: String,
    val icono: ImageVector,
    val iconoActivo: ImageVector = icono,
    val insignia: Int? = null,
    val puntoInsignia: Boolean = false
)

@Composable
fun BarraPestanas(
    pestanas: List<PestanaRedact>,
    seleccionada: Int,
    alSeleccionar: (Int) -> Unit,
    modifier: Modifier = Modifier,
    desenfoque: Boolean = PerfilDispositivo.obtener(LocalContext.current).desenfoquePorDefecto
) {
    require(pestanas.size in BarraPestanasRedact.MINIMO_PESTANAS..BarraPestanasRedact.MAXIMO_PESTANAS)
    BoxWithConstraints(modifier) {
        if (maxWidth >= BarraPestanasRedact.puntoCorteLateral) {
            BarraPestanasLateral(
                pestanas = pestanas,
                seleccionada = seleccionada,
                alSeleccionar = alSeleccionar,
                desenfoque = desenfoque
            )
        } else {
            BarraPestanasInferior(
                pestanas = pestanas,
                seleccionada = seleccionada,
                alSeleccionar = alSeleccionar
            )
        }
    }
}

@Composable
private fun BarraPestanasInferior(
    pestanas: List<PestanaRedact>,
    seleccionada: Int,
    alSeleccionar: (Int) -> Unit
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val movimiento = Redact.movimiento
    val usarCristal = rememberCristalDisponible()
    val formaCapsula = Redact.formas.capsula

    val posicionAnimada = remember { Animatable(seleccionada.toFloat()) }
    LaunchedEffect(seleccionada, movimiento) {
        val objetivo = seleccionada.toFloat()
        if (!movimiento.animaciones || movimiento.reducirMovimiento) {
            posicionAnimada.snapTo(objetivo)
        } else {
            posicionAnimada.animateTo(objetivo, movimiento.rebote())
        }
    }
    val anchoPestanaPx = remember { floatArrayOf(0f) }

    val esRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val estiloEtiquetaBase = tipos.leyenda.copy(
        fontSize = tipos.leyenda.fontSize * (BarraPestanasRedact.ETIQUETA_SP / 11f),
        lineHeight = tipos.leyenda.lineHeight * (BarraPestanasRedact.ETIQUETA_SP / 11f),
        textAlign = TextAlign.Center
    )

    Box(
        Modifier
            .testTag("contenedorBarraPestanas")
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
            .padding(
                start = BarraPestanasRedact.margenLateral,
                end = BarraPestanasRedact.margenLateral,
                bottom = BarraPestanasRedact.margenInferior
            )
    ) {
        Box(
            Modifier
                .testTag("capsulaBarraPestanas")
                .fillMaxWidth()
                .defaultMinSize(minHeight = BarraPestanasRedact.altoBarra)
                .cristal(
                    forma = formaCapsula,
                    nivel = NivelCristal.Panel,
                    conSombra = true,
                    alfaMinimaSinDesenfoque = BarraPestanasRedact.ALFA_RESPALDO,
                    desenfoque = false
                )
                .then(
                    if (!usarCristal) Modifier.border(1.dp, colores.separador, formaParaCristal(formaCapsula)) else Modifier
                )
                .padding(BarraPestanasRedact.rellenoInterno)
        ) {
            Layout(
                modifier = Modifier.fillMaxWidth(),
                content = {
                    Box(
                        Modifier
                            .graphicsLayer {
                                val xSlot = if (!esRtl) {
                                    posicionAnimada.value
                                } else {
                                    (pestanas.size - 1) - posicionAnimada.value
                                }
                                translationX = xSlot * anchoPestanaPx[0]
                            }
                            .cristal(formaCapsula, NivelCristal.Control, conSombra = false)
                            .testTag("burbujaPestanaActiva")
                    )
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = BarraPestanasRedact.altoBurbuja)
                            .height(IntrinsicSize.Min),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        pestanas.forEachIndexed { indice, pestana ->
                            val activa = indice == seleccionada
                            val colorTexto = animateColorAsState(
                                targetValue = if (activa) colores.acento else colores.textoSecundario,
                                animationSpec = movimiento.duracion(BarraPestanasRedact.DURACION_ICONO_MS),
                                label = "colorEtiquetaPestana"
                            )
                            Box(
                                Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .defaultMinSize(minHeight = BarraPestanasRedact.altoBurbuja)
                                    .pulsable(
                                        alPulsar = { alSeleccionar(indice) },
                                        rol = Role.Tab,
                                        haptica = TipoHaptica.Seleccion,
                                        formaFoco = formaCapsula
                                    )
                                    .semantics { selected = activa },
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    Modifier.padding(vertical = espacio.cuatro, horizontal = espacio.cuatro),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    IconoConInsignia(
                                        pestana = pestana,
                                        activa = activa,
                                        colorInactivo = colores.textoSecundario,
                                        colorActivo = colores.acento,
                                        tamano = BarraPestanasRedact.tamanoIcono
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    BasicText(
                                        pestana.etiqueta,
                                        style = estiloEtiquetaBase,
                                        color = { colorTexto.value },
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            ) { medibles, restricciones ->
                val fila = medibles[1].measure(restricciones)
                val anchoTab = fila.width.toFloat() / pestanas.size
                anchoPestanaPx[0] = anchoTab
                val burbuja = medibles[0].measure(
                    Constraints.fixed(anchoTab.roundToInt().coerceAtLeast(0), fila.height.coerceAtLeast(0))
                )
                layout(fila.width, fila.height) {
                    burbuja.place(0, 0)
                    fila.place(0, 0)
                }
            }
        }
    }
}

@Composable
private fun BarraPestanasLateral(
    pestanas: List<PestanaRedact>,
    seleccionada: Int,
    alSeleccionar: (Int) -> Unit,
    desenfoque: Boolean
) {
    val colores = Redact.colores
    val espacio = Redact.espacio

    Column(
        Modifier
            .fillMaxHeight()
            .fondoBarraTranslucida(visible = true, desenfoque = desenfoque, borde = BordeSeparador.Final)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Start + WindowInsetsSides.Vertical))
            .width(BarraPestanasRedact.anchoLateral),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(espacio.ocho, Alignment.CenterVertically)
    ) {
        pestanas.forEachIndexed { indice, pestana ->
            val activa = indice == seleccionada
            Box(
                Modifier
                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    .pulsable(
                        alPulsar = { alSeleccionar(indice) },
                        rol = Role.Tab,
                        etiqueta = pestana.etiqueta,
                        haptica = TipoHaptica.Seleccion,
                        formaFoco = Redact.formas.etiqueta
                    )
                    .semantics { selected = activa },
                contentAlignment = Alignment.Center
            ) {
                IconoConInsignia(
                    pestana = pestana,
                    activa = activa,
                    colorInactivo = colores.textoSecundario,
                    colorActivo = colores.acento,
                    tamano = BarraPestanasRedact.tamanoIconoLateral
                )
            }
        }
    }
}

@Composable
private fun IconoConInsignia(
    pestana: PestanaRedact,
    activa: Boolean,
    colorInactivo: Color,
    colorActivo: Color,
    tamano: Dp
) {
    val movimiento = Redact.movimiento
    val progresoActivo = animateFloatAsState(
        targetValue = if (activa) 1f else 0f,
        animationSpec = movimiento.duracion(BarraPestanasRedact.DURACION_ICONO_MS),
        label = "progresoIconoPestana"
    )
    val pintorInactivo = rememberVectorPainter(pestana.icono)
    val pintorActivo = rememberVectorPainter(pestana.iconoActivo)
    val filtroInactivo = remember(colorInactivo) { ColorFilter.tint(colorInactivo) }
    val filtroActivo = remember(colorActivo) { ColorFilter.tint(colorActivo) }
    val mismoIcono = pestana.icono == pestana.iconoActivo

    Box(contentAlignment = Alignment.TopEnd) {
        Box(
            Modifier
                .size(tamano)
                .graphicsLayer {
                    val escala = if (movimiento.reducirMovimiento) {
                        1f
                    } else {
                        1f + (BarraPestanasRedact.ESCALA_ICONO_ACTIVO - 1f) * progresoActivo.value
                    }
                    scaleX = escala
                    scaleY = escala
                }
        ) {
            Image(
                painter = pintorInactivo,
                contentDescription = null,
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        alpha = if (mismoIcono) {
                            if (progresoActivo.value >= 1f) 0f else 1f
                        } else {
                            (1f - progresoActivo.value).coerceIn(0f, 1f)
                        }
                    },
                colorFilter = filtroInactivo
            )
            Image(
                painter = pintorActivo,
                contentDescription = null,
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        alpha = progresoActivo.value.coerceIn(0f, 1f)
                    },
                colorFilter = filtroActivo
            )
        }
        if (pestana.insignia != null) {
            Insignia(
                modifier = Modifier.offset(
                    x = BarraPestanasRedact.desplazamientoInsignia,
                    y = -BarraPestanasRedact.desplazamientoInsignia / 2
                ),
                valor = pestana.insignia
            )
        } else if (pestana.puntoInsignia) {
            Insignia(
                modifier = Modifier.offset(
                    x = BarraPestanasRedact.desplazamientoInsignia / 2,
                    y = -BarraPestanasRedact.desplazamientoInsignia / 4
                )
            )
        }
    }
}
