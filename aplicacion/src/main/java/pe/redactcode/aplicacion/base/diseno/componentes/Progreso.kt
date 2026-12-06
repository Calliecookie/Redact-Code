package pe.redactcode.aplicacion.base.diseno.componentes

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import pe.redactcode.aplicacion.base.diseno.Redact
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

object ProgresoRedact {
    const val TRAZOS = 8
    const val DURACION_GIRO_MS = 800
    const val DURACION_BRILLO_MS = 1400
    const val OPACIDAD_MINIMA_TRAZO = 0.2f
    const val OPACIDAD_BRILLO = 0.08f
    val tamanoIndicador: Dp = 20.dp
    val altoBarra: Dp = 6.dp
    val tamanoAnillo: Dp = 56.dp
    val grosorAnillo: Dp = 6.dp
}

@Composable
fun rememberProgresoAnimado(
    objetivo: Float,
    animarAlMostrar: Boolean = true,
    especificacion: FiniteAnimationSpec<Float> = Redact.movimiento.relleno()
): State<Float> {
    val movimiento = Redact.movimiento
    val limitado = objetivo.coerceIn(0f, 1f)
    var yaMostrado by rememberSaveable { mutableStateOf(false) }
    val permitirAnimarInicio = remember { animarAlMostrar && !yaMostrado }
    val animacion = remember {
        Animatable(if (permitirAnimarInicio && movimiento.animaciones) 0f else limitado)
    }
    LaunchedEffect(limitado, movimiento.animaciones, movimiento.reducirMovimiento) {
        if (!movimiento.animaciones) {
            yaMostrado = true
            animacion.snapTo(limitado)
            return@LaunchedEffect
        }
        if (limitado > 0f || !permitirAnimarInicio) {
            yaMostrado = true
        }
        animacion.animateTo(limitado, especificacion)
        if (limitado > 0f) {
            yaMostrado = true
        }
    }
    return animacion.asState()
}

@Composable
fun rememberConteoAnimado(
    objetivo: Int,
    animarAlMostrar: Boolean = true,
    especificacion: FiniteAnimationSpec<Float> = Redact.movimiento.conteo()
): State<Int> {
    val movimiento = Redact.movimiento
    var yaMostrado by rememberSaveable { mutableStateOf(false) }
    val permitirAnimarInicio = remember { animarAlMostrar && !yaMostrado }
    val animacion = remember {
        Animatable(if (permitirAnimarInicio && movimiento.animaciones) 0f else objetivo.toFloat())
    }
    LaunchedEffect(objetivo, movimiento.animaciones, movimiento.reducirMovimiento) {
        if (!movimiento.animaciones) {
            yaMostrado = true
            animacion.snapTo(objetivo.toFloat())
            return@LaunchedEffect
        }
        if (objetivo > 0 || !permitirAnimarInicio) {
            yaMostrado = true
        }
        animacion.animateTo(objetivo.toFloat(), especificacion)
        if (objetivo > 0) {
            yaMostrado = true
        }
    }
    return remember { derivedStateOf { animacion.value.roundToInt() } }
}

@Composable
fun TextoConteo(
    valor: Int,
    modifier: Modifier = Modifier,
    animarAlMostrar: Boolean = true,
    style: TextStyle = TextStyle.Default,
    maxLines: Int = Int.MAX_VALUE,
    formatear: (Int) -> String = { "$it" }
) {
    val actual by rememberConteoAnimado(valor, animarAlMostrar)
    BasicText(
        text = formatear(actual),
        modifier = modifier,
        style = style,
        maxLines = maxLines
    )
}

@Composable
fun IndicadorCarga(
    modifier: Modifier = Modifier,
    color: Color = Redact.colores.textoSecundario,
    tamano: Dp = ProgresoRedact.tamanoIndicador,
    descripcion: String? = "Cargando"
) {
    val fase: () -> Float = if (Redact.movimiento.animaciones) {
        val estado = rememberInfiniteTransition(label = "indicadorCarga").animateFloat(
            initialValue = 0f,
            targetValue = ProgresoRedact.TRAZOS.toFloat(),
            animationSpec = infiniteRepeatable(tween(ProgresoRedact.DURACION_GIRO_MS, easing = LinearEasing)),
            label = "faseIndicador"
        )
        val leer: () -> Float = { estado.value }
        leer
    } else {
        val cero: () -> Float = { 0f }
        cero
    }
    val semantica = if (descripcion != null) {
        Modifier.semantics {
            contentDescription = descripcion
            progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
        }
    } else {
        Modifier
    }
    Canvas(modifier.size(tamano).then(semantica)) {
        val lider = fase().toInt() % ProgresoRedact.TRAZOS
        val radioExterior = size.minDimension / 2f
        val radioInterior = radioExterior * 0.45f
        val grosor = size.minDimension * 0.1f
        for (i in 0 until ProgresoRedact.TRAZOS) {
            val angulo = (i * 360f / ProgresoRedact.TRAZOS - 90f) * (PI.toFloat() / 180f)
            val distancia = (lider - i + ProgresoRedact.TRAZOS) % ProgresoRedact.TRAZOS
            val opacidad = (1f - distancia.toFloat() / ProgresoRedact.TRAZOS).coerceAtLeast(ProgresoRedact.OPACIDAD_MINIMA_TRAZO)
            val direccion = Offset(cos(angulo), sin(angulo))
            drawLine(
                color = color.copy(alpha = color.alpha * opacidad),
                start = center + direccion * radioInterior,
                end = center + direccion * (radioExterior - grosor / 2f),
                strokeWidth = grosor,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
fun BarraProgreso(
    progreso: Float,
    modifier: Modifier = Modifier,
    degradado: Boolean = false,
    descripcion: String? = null,
    animarAlMostrar: Boolean = false
) {
    val colores = Redact.colores
    val limitado = progreso.coerceIn(0f, 1f)
    val avance = rememberProgresoAnimado(limitado, animarAlMostrar)
    Box(
        modifier
            .fillMaxWidth()
            .height(ProgresoRedact.altoBarra)
            .clip(Redact.formas.capsula)
            .background(colores.celdaAlta)
            .drawBehind {
                val ancho = size.width * avance.value
                if (ancho > 0f) {
                    val pincel = if (degradado) {
                        Brush.horizontalGradient(listOf(colores.marcaInicio, colores.marcaFin), 0f, size.width)
                    } else {
                        Brush.linearGradient(listOf(colores.acento, colores.acento))
                    }
                    drawRoundRect(
                        brush = pincel,
                        size = Size(ancho, size.height),
                        cornerRadius = CornerRadius(size.height / 2f)
                    )
                }
            }
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(limitado, 0f..1f)
                if (descripcion != null) contentDescription = descripcion
            }
    )
}

@Composable
fun AnilloProgreso(
    progreso: Float,
    modifier: Modifier = Modifier,
    tamano: Dp = ProgresoRedact.tamanoAnillo,
    grosor: Dp = ProgresoRedact.grosorAnillo,
    degradado: Boolean = true,
    descripcion: String? = null,
    animarAlMostrar: Boolean = false,
    contenido: @Composable BoxScope.() -> Unit = {}
) {
    val colores = Redact.colores
    val limitado = progreso.coerceIn(0f, 1f)
    val avance = rememberProgresoAnimado(limitado, animarAlMostrar)
    Box(
        modifier
            .size(tamano)
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(limitado, 0f..1f)
                if (descripcion != null) contentDescription = descripcion
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val trazo = Stroke(width = grosor.toPx(), cap = StrokeCap.Round)
            val lado = size.minDimension - grosor.toPx()
            val origen = Offset((size.width - lado) / 2f, (size.height - lado) / 2f)
            drawArc(
                color = colores.celdaAlta,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = origen,
                size = Size(lado, lado),
                style = trazo
            )
            if (avance.value > 0f) {
                val pincel = if (degradado) {
                    Brush.sweepGradient(listOf(colores.marcaInicio, colores.marcaFin), center)
                } else {
                    Brush.linearGradient(listOf(colores.acento, colores.acento))
                }
                rotate(-90f) {
                    drawArc(
                        brush = pincel,
                        startAngle = 0f,
                        sweepAngle = 360f * avance.value,
                        useCenter = false,
                        topLeft = origen,
                        size = Size(lado, lado),
                        style = trazo
                    )
                }
            }
        }
        contenido()
    }
}

@Composable
fun Esqueleto(
    modifier: Modifier = Modifier,
    forma: Shape = Redact.formas.etiqueta,
    descripcion: String? = null
) {
    val colores = Redact.colores
    val brillo = colores.texto.copy(alpha = ProgresoRedact.OPACIDAD_BRILLO)
    val animado = Redact.movimiento.animaciones
    val fase: () -> Float = if (animado) {
        val estado = rememberInfiniteTransition(label = "esqueleto").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(ProgresoRedact.DURACION_BRILLO_MS, easing = LinearEasing), RepeatMode.Restart),
            label = "faseEsqueleto"
        )
        val leer: () -> Float = { estado.value }
        leer
    } else {
        val cero: () -> Float = { 0f }
        cero
    }
    val semantica = if (descripcion != null) Modifier.semantics { contentDescription = descripcion } else Modifier
    Box(
        modifier
            .then(semantica)
            .clip(forma)
            .background(colores.celdaAlta)
            .drawWithContent {
                drawContent()
                if (animado) {
                    val ancho = size.width
                    val inicio = -ancho + fase() * 2f * ancho
                    drawRect(
                        Brush.horizontalGradient(
                            listOf(Color.Transparent, brillo, Color.Transparent),
                            startX = inicio,
                            endX = inicio + ancho
                        )
                    )
                }
            }
    )
}
