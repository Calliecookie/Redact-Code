package pe.redactcode.aplicacion.base.diseno.componentes

import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import pe.redactcode.aplicacion.base.PerfilDispositivo
import pe.redactcode.aplicacion.base.diseno.FondoLuces
import pe.redactcode.aplicacion.base.diseno.LocalAltoContrasteRedact
import pe.redactcode.aplicacion.base.diseno.LocalCristalRedact
import pe.redactcode.aplicacion.base.diseno.MaterialCristalConstantes
import pe.redactcode.aplicacion.base.diseno.Redact
import kotlin.math.roundToInt

internal object AndamioRedactConstantes {
    val radioDesenfoque: Dp = 28.dp
    const val ALFA_RESPALDO_CRISTAL = MaterialCristalConstantes.ALFA_RESPALDO_FLOTANTE
    const val ALFA_CASI_OPACO = 0.94f
}

internal class EstadoDesenfoqueRedact(
    val capa: GraphicsLayer,
    val coordenadas: () -> LayoutCoordinates?
)

internal val LocalEstadoDesenfoqueRedact = staticCompositionLocalOf<EstadoDesenfoqueRedact?> { null }

internal enum class BordeSeparador { Ninguno, Inferior, Superior, Final }

@Composable
internal fun Modifier.fondoBarraTranslucida(
    visible: Boolean,
    desenfoque: Boolean,
    borde: BordeSeparador
): Modifier {
    val colores = Redact.colores
    val cristal = Redact.cristal
    val cristalActivo = LocalCristalRedact.current
    val altoContraste = LocalAltoContrasteRedact.current
    val movimiento = Redact.movimiento
    val estadoFondo = LocalEstadoDesenfoqueRedact.current
    val usarDesenfoque = cristalActivo && !altoContraste && desenfoque && estadoFondo != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    var coordenadasPropias by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val capaRecortada = if (usarDesenfoque) rememberGraphicsLayer() else null
    val alfaBarra by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = movimiento.estandar(),
        label = "alfaBarraTranslucida"
    )

    return this
        .onGloballyPositioned { coordenadasPropias = it }
        .drawBehind {
            if (alfaBarra <= 0.01f) return@drawBehind
            val rellenoBarra = if (cristalActivo) {
                cristal.panel.copy(alpha = cristal.panel.alpha * alfaBarra)
            } else {
                colores.celda.copy(alpha = AndamioRedactConstantes.ALFA_CASI_OPACO * alfaBarra)
            }
            val rellenoRespaldo = if (cristalActivo) {
                cristal.panel.copy(alpha = maxOf(cristal.panel.alpha, AndamioRedactConstantes.ALFA_RESPALDO_CRISTAL) * alfaBarra)
            } else {
                colores.celda.copy(alpha = AndamioRedactConstantes.ALFA_CASI_OPACO * alfaBarra)
            }
            val origen = estadoFondo?.coordenadas()
            val propias = coordenadasPropias
            if (usarDesenfoque && capaRecortada != null && origen != null && propias != null && origen.isAttached && propias.isAttached) {
                val desplazamiento = origen.localPositionOf(propias, Offset.Zero)
                val ancho = size.width.roundToInt()
                val alto = size.height.roundToInt()
                val radioPx = AndamioRedactConstantes.radioDesenfoque.toPx()
                if (ancho > 0 && alto > 0) {
                    clipRect {
                        capaRecortada.renderEffect = BlurEffect(radioPx, radioPx, TileMode.Clamp)
                        capaRecortada.alpha = alfaBarra
                        capaRecortada.record(size = IntSize(ancho, alto)) {
                            translate(-desplazamiento.x, -desplazamiento.y) {
                                drawLayer(estadoFondo.capa)
                            }
                        }
                        drawLayer(capaRecortada)
                    }
                    drawRect(rellenoBarra)
                } else {
                    drawRect(rellenoRespaldo)
                }
            } else {
                drawRect(rellenoRespaldo)
            }

            val grosor = maxOf(1f, 0.5.dp.toPx())
            val colorBaseBorde = if (cristalActivo) cristal.borde else colores.separador
            val colorBorde = colorBaseBorde.copy(alpha = colorBaseBorde.alpha * alfaBarra)
            when (borde) {
                BordeSeparador.Ninguno -> Unit
                BordeSeparador.Inferior -> drawRect(
                    color = colorBorde,
                    topLeft = Offset(0f, size.height - grosor),
                    size = Size(size.width, grosor)
                )
                BordeSeparador.Superior -> drawRect(
                    color = colorBorde,
                    topLeft = Offset.Zero,
                    size = Size(size.width, grosor)
                )
                BordeSeparador.Final -> {
                    val x = if (layoutDirection == LayoutDirection.Ltr) size.width - grosor else 0f
                    drawRect(
                        color = colorBorde,
                        topLeft = Offset(x, 0f),
                        size = Size(grosor, size.height)
                    )
                }
            }
        }
}

private enum class RanuraAndamio { Contenido, BarraSuperior, BarraInferior }

@Composable
fun AndamioRedact(
    modifier: Modifier = Modifier,
    barraSuperior: @Composable () -> Unit = {},
    barraInferior: @Composable () -> Unit = {},
    desenfoque: Boolean = PerfilDispositivo.obtener(LocalContext.current).desenfoquePorDefecto,
    contenido: @Composable (PaddingValues) -> Unit
) {
    val colores = Redact.colores
    val cristalActivo = LocalCristalRedact.current
    val altoContraste = LocalAltoContrasteRedact.current
    val margenesSistema = WindowInsets.safeDrawing
    val desenfoqueActivo = desenfoque && cristalActivo && !altoContraste && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val capaContenido = if (desenfoqueActivo) rememberGraphicsLayer() else null
    var coordenadasFondo by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val estadoDesenfoque = remember(capaContenido) {
        capaContenido?.let { EstadoDesenfoqueRedact(it) { coordenadasFondo } }
    }

    CompositionLocalProvider(LocalEstadoDesenfoqueRedact provides estadoDesenfoque) {
        SubcomposeLayout(
            modifier
                .fillMaxSize()
                .onGloballyPositioned { coordenadasFondo = it }
        ) { restricciones ->
            val anchoTotal = restricciones.maxWidth
            val altoTotal = restricciones.maxHeight
            val sueltas = restricciones.copy(minWidth = 0, minHeight = 0)

            val mediblesInferiores = subcompose(RanuraAndamio.BarraInferior, barraInferior)
            val colocablesInferiores = mediblesInferiores.map { it.measure(sueltas) }
            val anchoInferior = colocablesInferiores.maxOfOrNull { it.width } ?: 0
            val altoInferior = colocablesInferiores.maxOfOrNull { it.height } ?: 0
            val esBarraLateral = colocablesInferiores.isNotEmpty() &&
                altoInferior >= altoTotal &&
                anchoInferior > 0 &&
                anchoInferior < anchoTotal

            val anchoDisponibleSuperior = if (esBarraLateral) (anchoTotal - anchoInferior).coerceAtLeast(0) else anchoTotal
            val mediblesSuperiores = subcompose(RanuraAndamio.BarraSuperior) {
                val baseSuperior = if (esBarraLateral) {
                    Modifier.consumeWindowInsets(margenesSistema.only(WindowInsetsSides.Start))
                } else {
                    Modifier
                }
                Box(baseSuperior) { barraSuperior() }
            }
            val colocablesSuperiores = mediblesSuperiores.map {
                it.measure(sueltas.copy(maxWidth = anchoDisponibleSuperior))
            }
            val altoSuperior = colocablesSuperiores.maxOfOrNull { it.height } ?: 0

            val topSistema = margenesSistema.getTop(this)
            val bottomSistema = margenesSistema.getBottom(this)
            val leftSistema = margenesSistema.getLeft(this, layoutDirection)
            val rightSistema = margenesSistema.getRight(this, layoutDirection)

            val startSistema = if (layoutDirection == LayoutDirection.Ltr) leftSistema else rightSistema
            val endSistema = if (layoutDirection == LayoutDirection.Ltr) rightSistema else leftSistema

            val rellenoSuperior = if (altoSuperior > 0) altoSuperior else topSistema
            val rellenoInferior = if (!esBarraLateral && altoInferior > 0) maxOf(altoInferior, bottomSistema) else bottomSistema
            val rellenoInicio = if (esBarraLateral) anchoInferior else startSistema
            val rellenoFin = endSistema

            val rellenos = PaddingValues(
                start = rellenoInicio.toDp(),
                top = rellenoSuperior.toDp(),
                end = rellenoFin.toDp(),
                bottom = rellenoInferior.toDp()
            )

            val colocablesContenido = subcompose(RanuraAndamio.Contenido) {
                val grabacion = if (estadoDesenfoque != null) {
                    Modifier.drawWithContent {
                        estadoDesenfoque.capa.record {
                            drawRect(colores.fondo)
                            this@drawWithContent.drawContent()
                        }
                        drawLayer(estadoDesenfoque.capa)
                    }
                } else {
                    Modifier
                }
                Box(
                    Modifier
                        .fillMaxSize()
                        .consumeWindowInsets(margenesSistema)
                        .then(grabacion)
                ) {
                    FondoLuces(Modifier.fillMaxSize())
                    contenido(rellenos)
                }
            }.map { it.measure(restricciones) }

            layout(anchoTotal, altoTotal) {
                colocablesContenido.forEach { it.place(0, 0) }
                colocablesInferiores.forEach {
                    if (esBarraLateral) {
                        val x = if (layoutDirection == LayoutDirection.Ltr) 0 else anchoTotal - it.width
                        it.place(x, 0)
                    } else {
                        it.place(0, altoTotal - it.height)
                    }
                }
                colocablesSuperiores.forEach {
                    val x = if (esBarraLateral && layoutDirection == LayoutDirection.Ltr) anchoInferior else 0
                    it.place(x, 0)
                }
            }
        }
    }
}
