package pe.redactcode.aplicacion.base.diseno

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageBitmapConfig
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import pe.redactcode.aplicacion.base.PerfilDispositivo
import pe.redactcode.aplicacion.base.diseno.componentes.AndamioRedactConstantes
import pe.redactcode.aplicacion.base.diseno.componentes.FormaHojaContinua
import pe.redactcode.aplicacion.base.diseno.componentes.LocalEstadoDesenfoqueRedact
import kotlin.math.roundToInt
import kotlin.math.sqrt

enum class NivelCristal { Panel, Control }

@Immutable
data class ColoresCristal(
    val panel: Color,
    val control: Color,
    val borde: Color,
    val luzSuperior: Color,
    val sombra: Color,
    val luzAzul: Color,
    val luzVerde: Color,
    val luzVioleta: Color,
    val interruptorActivo: Color
)

object PaletaCristal {
    val Oscuro = ColoresCristal(
        panel = Color(0xFF20242C).copy(alpha = 0.59f),
        control = Color(0xFF282D37).copy(alpha = 0.71f),
        borde = Color.White.copy(alpha = 0.10f),
        luzSuperior = Color.White.copy(alpha = 0.16f),
        sombra = Color.Black.copy(alpha = 0.32f),
        luzAzul = Color(0xFF286EFF).copy(alpha = 0.38f),
        luzVerde = Color(0xFF00BEA0).copy(alpha = 0.26f),
        luzVioleta = Color(0xFF9650FF).copy(alpha = 0.26f),
        interruptorActivo = Color(0xFF2FCB5A)
    )

    val Claro = ColoresCristal(
        panel = Color(0xFFFFFCF2).copy(alpha = 0.62f),
        control = Color(0xFFFFFCF2).copy(alpha = 0.55f),
        borde = Color.White.copy(alpha = 0.75f),
        luzSuperior = Color.White.copy(alpha = 0.90f),
        sombra = Color(0xFF5C4A1E).copy(alpha = 0.10f),
        luzAzul = Color(0xFF268BD2).copy(alpha = 0.20f),
        luzVerde = Color(0xFF2AA198).copy(alpha = 0.16f),
        luzVioleta = Color(0xFFB58900).copy(alpha = 0.14f),
        interruptorActivo = Color(0xFF859900)
    )

    fun altoContraste(oscuro: Boolean): ColoresCristal {
        val base = if (oscuro) Oscuro else Claro
        val colores = PaletaRedact.para(oscuro = oscuro, altoContraste = true)
        return base.copy(
            panel = colores.celda,
            control = colores.celdaAlta,
            borde = colores.separador,
            luzSuperior = Color.Transparent,
            sombra = Color.Transparent,
            luzAzul = Color.Transparent,
            luzVerde = Color.Transparent,
            luzVioleta = Color.Transparent,
            interruptorActivo = colores.acento
        )
    }

    fun para(oscuro: Boolean, altoContraste: Boolean): ColoresCristal {
        if (altoContraste) return altoContraste(oscuro)
        return if (oscuro) Oscuro else Claro
    }
}

internal object MaterialCristalConstantes {
    val grosorBorde = 1.dp
    val elevacionSombra = 8.dp
    const val MEMORIA_MINIMA_GB = 2
    const val ALFA_RESPALDO_FLOTANTE = 0.92f
}

internal fun perfilSoportaCristal(perfil: PerfilDispositivo): Boolean =
    perfil.memoriaTotalBytes <= 0L || perfil.memoriaGb >= MaterialCristalConstantes.MEMORIA_MINIMA_GB

internal fun resolverRellenoCristal(
    nivel: NivelCristal,
    cristalActivo: Boolean,
    altoContraste: Boolean,
    perfilSoportado: Boolean,
    colores: ColoresRedact,
    cristal: ColoresCristal
): Color {
    if (!cristalActivo || altoContraste || !perfilSoportado) {
        return when (nivel) {
            NivelCristal.Panel -> colores.celda
            NivelCristal.Control -> colores.celdaAlta
        }
    }
    return when (nivel) {
        NivelCristal.Panel -> cristal.panel
        NivelCristal.Control -> cristal.control
    }
}

internal fun formaParaCristal(forma: Shape): Shape = when (forma) {
    is FormaContinua -> RoundedCornerShape(forma.radio)
    is FormaHojaContinua -> RoundedCornerShape(topStart = forma.radio, topEnd = forma.radio)
    else -> forma
}

internal fun Modifier.rellenoCristal(color: Color, forma: Shape): Modifier =
    background(color, formaParaCristal(forma))

internal fun Modifier.rellenoCristal(brocha: Brush, forma: Shape): Modifier =
    background(brocha, formaParaCristal(forma))

private fun Density.radioEsquinaSimetricoPx(forma: Shape, tamano: Size): Float? {
    val limite = minOf(tamano.width, tamano.height) / 2f
    if (limite <= 0f) return 0f
    return when (forma) {
        is FormaContinua -> forma.radio.toPx().coerceIn(0f, limite)
        CircleShape -> limite
        is RoundedCornerShape -> {
            val ts = forma.topStart.toPx(tamano, this)
            val te = forma.topEnd.toPx(tamano, this)
            val bs = forma.bottomStart.toPx(tamano, this)
            val be = forma.bottomEnd.toPx(tamano, this)
            if (ts == te && ts == bs && ts == be) ts.coerceIn(0f, limite) else null
        }
        else -> null
    }
}

private fun brochaLuzSuperiorHorizontal(xInicio: Float, xFin: Float, color: Color): Brush =
    Brush.horizontalGradient(
        0f to Color.Transparent,
        0.15f to color,
        0.85f to color,
        1f to Color.Transparent,
        startX = xInicio,
        endX = xFin
    )

@Composable
internal fun rememberCristalDisponible(): Boolean {
    val cristalActivo = Redact.cristalActivo
    val altoContraste = LocalAltoContrasteRedact.current
    val contexto = LocalContext.current
    val perfilSoportado = remember(contexto) { perfilSoportaCristal(PerfilDispositivo.obtener(contexto)) }
    return cristalActivo && !altoContraste && perfilSoportado
}

@Composable
internal fun Modifier.bordeLuzCristal(forma: Shape, conSombra: Boolean = false): Modifier {
    val cristal = Redact.cristal
    val usarCristal = rememberCristalDisponible()
    if (!usarCristal) return this
    val formaEfectiva = formaParaCristal(forma)
    val base = if (conSombra) {
        this.shadow(
            elevation = MaterialCristalConstantes.elevacionSombra,
            shape = formaEfectiva,
            clip = false,
            ambientColor = cristal.sombra,
            spotColor = cristal.sombra
        )
    } else {
        this
    }
    return base.drawWithCache {
        val radioPx = radioEsquinaSimetricoPx(formaEfectiva, size)
        val contorno = if (radioPx == null) formaEfectiva.createOutline(size, layoutDirection, this) else null
        val grosorPx = MaterialCristalConstantes.grosorBorde.toPx()
        val estiloBorde = Stroke(width = grosorPx)
        val xInicio = if (radioPx != null) {
            if (size.width > radioPx * 2f + 4f) radioPx else size.width * 0.35f
        } else {
            0f
        }
        val xFin = if (radioPx != null) {
            if (size.width > radioPx * 2f + 4f) size.width - radioPx else size.width * 0.65f
        } else {
            0f
        }
        val brochaLuz = if (xFin > xInicio) {
            brochaLuzSuperiorHorizontal(xInicio, xFin, cristal.luzSuperior)
        } else {
            null
        }
        val fraccionLuz = (grosorPx * 2.5f / size.height.coerceAtLeast(1f)).coerceIn(0.01f, 0.5f)
        val brochaContorno = if (contorno != null) {
            Brush.verticalGradient(0f to cristal.luzSuperior, fraccionLuz to Color.Transparent)
        } else {
            null
        }
        onDrawWithContent {
            drawContent()
            if (radioPx != null) {
                val mitad = grosorPx / 2f
                val anchoBorde = (size.width - grosorPx).coerceAtLeast(0f)
                val altoBorde = (size.height - grosorPx).coerceAtLeast(0f)
                val esquinaBorde = CornerRadius((radioPx - mitad).coerceAtLeast(0f))
                drawRoundRect(
                    color = cristal.borde,
                    topLeft = Offset(mitad, mitad),
                    size = Size(anchoBorde, altoBorde),
                    cornerRadius = esquinaBorde,
                    style = estiloBorde
                )
                if (brochaLuz != null) {
                    drawLine(
                        brush = brochaLuz,
                        start = Offset(xInicio, mitad),
                        end = Offset(xFin, mitad),
                        strokeWidth = grosorPx
                    )
                }
            } else if (contorno != null && brochaContorno != null) {
                drawOutline(contorno, cristal.borde, style = Stroke(width = grosorPx * 2f))
                drawOutline(contorno, brochaContorno, style = Stroke(width = grosorPx * 2f))
            }
        }
    }
}

@Composable
fun Modifier.cristal(
    forma: Shape,
    nivel: NivelCristal = NivelCristal.Panel,
    conSombra: Boolean = false,
    alfaMinimaSinDesenfoque: Float? = null,
    desenfoque: Boolean = false,
    recortar: Boolean = true
): Modifier {
    val colores = Redact.colores
    val cristal = Redact.cristal
    val cristalActivo = Redact.cristalActivo
    val altoContraste = LocalAltoContrasteRedact.current
    val contexto = LocalContext.current
    val perfilSoportado = remember(contexto) { perfilSoportaCristal(PerfilDispositivo.obtener(contexto)) }
    val usarCristal = cristalActivo && !altoContraste && perfilSoportado
    val estadoFondo = LocalEstadoDesenfoqueRedact.current
    val usarDesenfoque = usarCristal && desenfoque && estadoFondo != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    var coordenadasPropias by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val capaRecortada = if (usarDesenfoque) rememberGraphicsLayer() else null
    val rellenoBase = resolverRellenoCristal(nivel, cristalActivo, altoContraste, perfilSoportado, colores, cristal)
    val rellenoRespaldo = if (usarCristal && alfaMinimaSinDesenfoque != null) {
        rellenoBase.copy(alpha = maxOf(rellenoBase.alpha, alfaMinimaSinDesenfoque))
    } else {
        rellenoBase
    }

    val conPosicion = if (usarDesenfoque) {
        this.onGloballyPositioned { coordenadasPropias = it }
    } else {
        this
    }

    val formaEfectiva = formaParaCristal(forma)
    val recorteSimple = formaEfectiva is RoundedCornerShape || formaEfectiva == CircleShape
    val conSombraMod = if (usarCristal && conSombra) {
        conPosicion.shadow(
            elevation = MaterialCristalConstantes.elevacionSombra,
            shape = formaEfectiva,
            clip = false,
            ambientColor = cristal.sombra,
            spotColor = cristal.sombra
        )
    } else {
        conPosicion
    }
    val base = if ((recortar && recorteSimple) || usarDesenfoque) {
        conSombraMod.clip(formaEfectiva)
    } else {
        conSombraMod
    }

    return base.drawWithCache {
        val radioPx = radioEsquinaSimetricoPx(formaEfectiva, size)
        val contorno = if (radioPx == null) formaEfectiva.createOutline(size, layoutDirection, this) else null
        val grosorPx = MaterialCristalConstantes.grosorBorde.toPx()
        val estiloBorde = Stroke(width = grosorPx)
        val xInicio = if (radioPx != null) {
            if (size.width > radioPx * 2f + 4f) radioPx else size.width * 0.35f
        } else {
            0f
        }
        val xFin = if (radioPx != null) {
            if (size.width > radioPx * 2f + 4f) size.width - radioPx else size.width * 0.65f
        } else {
            0f
        }
        val brochaLuz = if (xFin > xInicio) {
            brochaLuzSuperiorHorizontal(xInicio, xFin, cristal.luzSuperior)
        } else {
            null
        }
        val fraccionLuz = (grosorPx * 2.5f / size.height.coerceAtLeast(1f)).coerceIn(0.01f, 0.5f)
        val brochaContorno = if (contorno != null) {
            Brush.verticalGradient(0f to cristal.luzSuperior, fraccionLuz to Color.Transparent)
        } else {
            null
        }
        val radioDesenfoquePx = AndamioRedactConstantes.radioDesenfoque.toPx()
        onDrawBehind {
            val dibujoDesenfoque = if (usarDesenfoque && capaRecortada != null) {
                val origen = estadoFondo.coordenadas()
                val propias = coordenadasPropias
                val ancho = size.width.roundToInt()
                val alto = size.height.roundToInt()
                if (origen != null && propias != null && origen.isAttached && propias.isAttached && ancho > 0 && alto > 0) {
                    val desplazamiento = origen.localPositionOf(propias, Offset.Zero)
                    capaRecortada.renderEffect = BlurEffect(radioDesenfoquePx, radioDesenfoquePx, TileMode.Clamp)
                    capaRecortada.record(size = IntSize(ancho, alto)) {
                        translate(-desplazamiento.x, -desplazamiento.y) {
                            drawLayer(estadoFondo.capa)
                        }
                    }
                    drawLayer(capaRecortada)
                    true
                } else {
                    false
                }
            } else {
                false
            }
            val colorRelleno = if (dibujoDesenfoque) rellenoBase else rellenoRespaldo
            if (radioPx != null) {
                val esquina = CornerRadius(radioPx)
                drawRoundRect(colorRelleno, cornerRadius = esquina)
                if (usarCristal) {
                    val mitad = grosorPx / 2f
                    val anchoBorde = (size.width - grosorPx).coerceAtLeast(0f)
                    val altoBorde = (size.height - grosorPx).coerceAtLeast(0f)
                    val esquinaBorde = CornerRadius((radioPx - mitad).coerceAtLeast(0f))
                    drawRoundRect(
                        color = cristal.borde,
                        topLeft = Offset(mitad, mitad),
                        size = Size(anchoBorde, altoBorde),
                        cornerRadius = esquinaBorde,
                        style = estiloBorde
                    )
                    if (brochaLuz != null) {
                        drawLine(
                            brush = brochaLuz,
                            start = Offset(xInicio, mitad),
                            end = Offset(xFin, mitad),
                            strokeWidth = grosorPx
                        )
                    }
                }
            } else if (contorno != null) {
                drawOutline(contorno, colorRelleno)
                if (usarCristal && brochaContorno != null) {
                    drawOutline(contorno, cristal.borde, style = Stroke(width = grosorPx * 2f))
                    drawOutline(contorno, brochaContorno, style = Stroke(width = grosorPx * 2f))
                }
            }
        }
    }
}

private data class ClaveFondoLuces(
    val ancho: Int,
    val alto: Int,
    val fondo: ULong,
    val azul: ULong,
    val verde: ULong,
    val violeta: ULong
)

private object CacheFondoLuces {
    private const val MAX_ENTRADAS = 4
    private const val LADO_MAXIMO = 256f
    private val matrizBayer4x4 = intArrayOf(
        0, 8, 2, 10,
        12, 4, 14, 6,
        3, 11, 1, 9,
        15, 7, 13, 5
    )
    private val entradas = ArrayList<Pair<ClaveFondoLuces, ImageBitmap>>(MAX_ENTRADAS)

    @Synchronized
    fun obtenerOGenerar(
        anchoPx: Int,
        altoPx: Int,
        colores: ColoresRedact,
        cristal: ColoresCristal
    ): ImageBitmap {
        val escala = minOf(1f, LADO_MAXIMO / maxOf(anchoPx, altoPx).toFloat())
        val w = (anchoPx * escala).roundToInt().coerceAtLeast(1)
        val h = (altoPx * escala).roundToInt().coerceAtLeast(1)
        val clave = ClaveFondoLuces(
            ancho = w,
            alto = h,
            fondo = colores.fondo.value,
            azul = cristal.luzAzul.value,
            verde = cristal.luzVerde.value,
            violeta = cristal.luzVioleta.value
        )
        val existente = entradas.firstOrNull { it.first == clave }?.second
        if (existente != null) return existente

        val bitmap = ImageBitmap(w, h, ImageBitmapConfig.Argb8888, hasAlpha = false)
        val pixeles = IntArray(w * h)
        val radioMax = maxOf(w, h).toFloat().coerceAtLeast(1f)
        val fondoR = colores.fondo.red * 255f
        val fondoG = colores.fondo.green * 255f
        val fondoB = colores.fondo.blue * 255f

        val cx1 = w * 0.14f
        val cy1 = h * 0.12f
        val r1 = radioMax * 0.65f
        val a1 = cristal.luzAzul.alpha
        val c1r = cristal.luzAzul.red * 255f
        val c1g = cristal.luzAzul.green * 255f
        val c1b = cristal.luzAzul.blue * 255f

        val cx2 = w * 0.92f
        val cy2 = h * 0.42f
        val r2 = radioMax * 0.60f
        val a2 = cristal.luzVerde.alpha
        val c2r = cristal.luzVerde.red * 255f
        val c2g = cristal.luzVerde.green * 255f
        val c2b = cristal.luzVerde.blue * 255f

        val cx3 = w * 0.35f
        val cy3 = h * 0.88f
        val r3 = radioMax * 0.65f
        val a3 = cristal.luzVioleta.alpha
        val c3r = cristal.luzVioleta.red * 255f
        val c3g = cristal.luzVioleta.green * 255f
        val c3b = cristal.luzVioleta.blue * 255f

        val r1Sq = r1 * r1
        val r2Sq = r2 * r2
        val r3Sq = r3 * r3

        for (y in 0 until h) {
            val dy1 = y + 0.5f - cy1
            val dy2 = y + 0.5f - cy2
            val dy3 = y + 0.5f - cy3
            val dy1Sq = dy1 * dy1
            val dy2Sq = dy2 * dy2
            val dy3Sq = dy3 * dy3
            val fila = y * w
            val filaBayer = (y and 3) shl 2
            for (x in 0 until w) {
                var r = fondoR
                var g = fondoG
                var b = fondoB

                val px = x + 0.5f
                val dx1 = px - cx1
                val d1Sq = dx1 * dx1 + dy1Sq
                if (d1Sq < r1Sq) {
                    val w1 = a1 * (1f - sqrt(d1Sq) / r1)
                    r += (c1r - r) * w1
                    g += (c1g - g) * w1
                    b += (c1b - b) * w1
                }

                val dx2 = px - cx2
                val d2Sq = dx2 * dx2 + dy2Sq
                if (d2Sq < r2Sq) {
                    val w2 = a2 * (1f - sqrt(d2Sq) / r2)
                    r += (c2r - r) * w2
                    g += (c2g - g) * w2
                    b += (c2b - b) * w2
                }

                val dx3 = px - cx3
                val d3Sq = dx3 * dx3 + dy3Sq
                if (d3Sq < r3Sq) {
                    val w3 = a3 * (1f - sqrt(d3Sq) / r3)
                    r += (c3r - r) * w3
                    g += (c3g - g) * w3
                    b += (c3b - b) * w3
                }

                val dither = (matrizBayer4x4[filaBayer or (x and 3)] + 0.5f) / 16f - 0.5f
                val ri = (r + dither).roundToInt().coerceIn(0, 255)
                val gi = (g + dither).roundToInt().coerceIn(0, 255)
                val bi = (b + dither).roundToInt().coerceIn(0, 255)
                pixeles[fila + x] = (0xFF shl 24) or (ri shl 16) or (gi shl 8) or bi
            }
        }
        bitmap.asAndroidBitmap().setPixels(pixeles, 0, w, 0, 0, w, h)
        bitmap.prepareToDraw()
        if (entradas.size >= MAX_ENTRADAS) {
            entradas.removeAt(0)
        }
        entradas.add(clave to bitmap)
        return bitmap
    }
}

@Composable
fun FondoLuces(modifier: Modifier = Modifier) {
    val colores = Redact.colores
    val cristal = Redact.cristal
    val lucesActivas = Redact.lucesActivas
    val altoContraste = LocalAltoContrasteRedact.current
    val mostrarLuces = lucesActivas && !altoContraste

    Spacer(
        modifier.drawWithCache {
            val anchoPx = size.width.roundToInt()
            val altoPx = size.height.roundToInt()
            val mapaLuces = if (mostrarLuces && anchoPx > 0 && altoPx > 0) {
                CacheFondoLuces.obtenerOGenerar(
                    anchoPx = anchoPx,
                    altoPx = altoPx,
                    colores = colores,
                    cristal = cristal
                )
            } else {
                null
            }
            onDrawBehind {
                if (mapaLuces != null) {
                    drawImage(
                        image = mapaLuces,
                        dstSize = IntSize(anchoPx.coerceAtLeast(1), altoPx.coerceAtLeast(1)),
                        blendMode = BlendMode.Src,
                        filterQuality = FilterQuality.Low
                    )
                } else {
                    drawRect(colores.fondo)
                }
            }
        }
    )
}
