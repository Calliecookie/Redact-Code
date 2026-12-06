package pe.redactcode.aplicacion.base.diseno.componentes

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import pe.redactcode.aplicacion.base.diseno.FormaContinua
import pe.redactcode.aplicacion.base.diseno.LocalVibracionRedact
import pe.redactcode.aplicacion.base.diseno.MaterialCristalConstantes
import pe.redactcode.aplicacion.base.diseno.NivelCristal
import pe.redactcode.aplicacion.base.diseno.RadiosRedact
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.TipoHaptica
import pe.redactcode.aplicacion.base.diseno.cristal
import pe.redactcode.aplicacion.base.diseno.formaParaCristal
import pe.redactcode.aplicacion.base.diseno.pulsable
import pe.redactcode.aplicacion.base.diseno.rememberCristalDisponible

object MenuContextualRedact {
    val anchoMinimo: Dp = 200.dp
    val anchoMaximo: Dp = 260.dp
    val altoMinimoOpcion: Dp = 48.dp
    val tamanoIcono: Dp = 20.dp
    val sombraElemento: Dp = 12.dp
    val separacionVertical: Dp = 8.dp
    const val ESCALA_ELEVADO = 1.03f
    const val ALFA_RESPALDO = MaterialCristalConstantes.ALFA_RESPALDO_FLOTANTE
}

@Immutable
data class OpcionMenuContextual(
    val texto: String,
    val icono: ImageVector? = null,
    val destructiva: Boolean = false,
    val separadorAntes: Boolean = false,
    val alPulsar: () -> Unit
)

@Stable
class EstadoMenuContextual {
    var abierto by mutableStateOf(false)
        internal set

    fun abrir() {
        abierto = true
    }

    fun cerrar() {
        abierto = false
    }
}

@Composable
fun rememberEstadoMenuContextual(): EstadoMenuContextual = remember { EstadoMenuContextual() }

@Composable
fun MenuContextual(
    opciones: List<OpcionMenuContextual>,
    modifier: Modifier = Modifier,
    estado: EstadoMenuContextual = rememberEstadoMenuContextual(),
    habilitado: Boolean = true,
    alPulsar: (() -> Unit)? = null,
    contenido: @Composable () -> Unit
) {
    val movimiento = Redact.movimiento
    val vibracionActiva = LocalVibracionRedact.current
    val respuesta = LocalHapticFeedback.current
    val forma = Redact.formas.celda

    val escalaElemento by animateFloatAsState(
        targetValue = if (estado.abierto && !movimiento.reducirMovimiento) MenuContextualRedact.ESCALA_ELEVADO else 1f,
        animationSpec = movimiento.rebote(),
        label = "escalaMenuContextual"
    )
    val elevacionElemento by animateDpAsState(
        targetValue = if (estado.abierto) MenuContextualRedact.sombraElemento else 0.dp,
        animationSpec = movimiento.estandar(),
        label = "sombraMenuContextual"
    )

    val densidad = LocalDensity.current
    val separacionPx = with(densidad) { MenuContextualRedact.separacionVertical.roundToPx() }
    val proveedorPosicion = remember(separacionPx) {
        object : PopupPositionProvider {
            override fun calculatePosition(
                anchorBounds: IntRect,
                windowSize: IntSize,
                layoutDirection: LayoutDirection,
                popupContentSize: IntSize
            ): IntOffset {
                val x = if (layoutDirection == LayoutDirection.Ltr) {
                    anchorBounds.left.coerceIn(0, (windowSize.width - popupContentSize.width).coerceAtLeast(0))
                } else {
                    (anchorBounds.right - popupContentSize.width).coerceIn(0, (windowSize.width - popupContentSize.width).coerceAtLeast(0))
                }
                val espacioAbajo = windowSize.height - anchorBounds.bottom
                val y = if (espacioAbajo >= popupContentSize.height + separacionPx * 2) {
                    anchorBounds.bottom + separacionPx
                } else {
                    (anchorBounds.top - popupContentSize.height - separacionPx).coerceAtLeast(0)
                }
                return IntOffset(x, y)
            }
        }
    }

    Box(modifier) {
        Box(
            Modifier
                .graphicsLayer {
                    scaleX = escalaElemento
                    scaleY = escalaElemento
                }
                .shadow(elevacionElemento, forma)
                .pulsable(
                    alPulsar = { alPulsar?.invoke() },
                    habilitado = habilitado,
                    haptica = if (alPulsar != null) TipoHaptica.Suave else TipoHaptica.Ninguna,
                    alMantener = {
                        if (vibracionActiva) respuesta.performHapticFeedback(HapticFeedbackType.ContextClick)
                        estado.abrir()
                    },
                    formaFoco = forma
                )
        ) {
            contenido()
        }

        if (estado.abierto) {
            Popup(
                popupPositionProvider = proveedorPosicion,
                onDismissRequest = { estado.cerrar() },
                properties = PopupProperties(focusable = true)
            ) {
                ContenidoMenuContextual(
                    opciones = opciones,
                    alCerrar = { estado.cerrar() }
                )
            }
        }
    }
}

@Composable
internal fun ContenidoMenuContextual(
    opciones: List<OpcionMenuContextual>,
    alCerrar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colores = Redact.colores
    val usarCristal = rememberCristalDisponible()
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val formaMenu = remember { FormaContinua(RadiosRedact.tarjeta) }
    val colorSeparador = if (usarCristal) {
        if (colores.esOscuro) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f)
    } else {
        colores.separador
    }

    Column(
        modifier
            .testTag("menuContextualPopup")
            .widthIn(min = MenuContextualRedact.anchoMinimo, max = MenuContextualRedact.anchoMaximo)
            .cristal(
                forma = formaMenu,
                nivel = NivelCristal.Panel,
                alfaMinimaSinDesenfoque = MenuContextualRedact.ALFA_RESPALDO
            )
            .then(
                if (!usarCristal) Modifier.border(1.dp, colores.separador, formaParaCristal(formaMenu)) else Modifier
            )
            .verticalScroll(rememberScrollState())
    ) {
        opciones.forEach { opcion ->
            if (opcion.separadorAntes) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(colorSeparador)
                )
            }
            val colorContenido = if (opcion.destructiva) colores.error else colores.texto
            val haptica = if (opcion.destructiva) TipoHaptica.Rechazar else TipoHaptica.Suave
            Row(
                Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = MenuContextualRedact.altoMinimoOpcion)
                    .pulsable(
                        alPulsar = {
                            alCerrar()
                            opcion.alPulsar()
                        },
                        haptica = haptica,
                        formaFoco = Redact.formas.etiqueta
                    )
                    .padding(horizontal = espacio.dieciseis, vertical = espacio.doce),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicText(
                    opcion.texto,
                    modifier = Modifier.weight(1f),
                    style = tipos.cuerpo.copy(color = colorContenido)
                )
                if (opcion.icono != null) {
                    Spacer(Modifier.width(espacio.doce))
                    IconoRedact(opcion.icono, colorContenido, MenuContextualRedact.tamanoIcono)
                }
            }
        }
    }
}
