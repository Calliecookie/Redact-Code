package pe.redactcode.aplicacion.base.diseno

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

sealed interface SegmentoContorno {
    val fin: Offset

    data class Recta(override val fin: Offset) : SegmentoContorno

    data class Curva(val control1: Offset, val control2: Offset, override val fin: Offset) : SegmentoContorno
}

object GeometriaContinua {
    const val FACTOR_EXTENSION = 1.52866483f

    private val trazo = listOf(
        floatArrayOf(1.08849296f, 0f, 0.86840694f, 0f, 0.63149379f, 0.07491461f),
        floatArrayOf(0.37282383f, 0.16906013f, 0.16906013f, 0.37282383f, 0.07491461f, 0.63149379f),
        floatArrayOf(0f, 0.86840694f, 0f, 1.08849296f, 0f, FACTOR_EXTENSION)
    )

    fun radioEfectivo(ancho: Float, alto: Float, radio: Float): Float {
        val limite = minOf(ancho, alto) / 2f
        return radio.coerceIn(0f, limite / FACTOR_EXTENSION)
    }

    fun inicio(ancho: Float, alto: Float, radio: Float): Offset =
        Offset(radioEfectivo(ancho, alto, radio) * FACTOR_EXTENSION, 0f)

    fun segmentos(ancho: Float, alto: Float, radio: Float): List<SegmentoContorno> {
        val r = radioEfectivo(ancho, alto, radio)
        val resultado = ArrayList<SegmentoContorno>()
        val esquinas = listOf(
            Triple(Offset(ancho, 0f), Offset(1f, 0f), Offset(0f, 1f)),
            Triple(Offset(ancho, alto), Offset(0f, 1f), Offset(-1f, 0f)),
            Triple(Offset(0f, alto), Offset(-1f, 0f), Offset(0f, -1f)),
            Triple(Offset(0f, 0f), Offset(0f, -1f), Offset(1f, 0f))
        )
        for ((vertice, llegada, salida) in esquinas) {
            if (r <= 0f) {
                resultado.add(SegmentoContorno.Recta(vertice))
                continue
            }
            fun punto(a: Float, b: Float) = vertice - llegada * (a * r) + salida * (b * r)
            resultado.add(SegmentoContorno.Recta(punto(FACTOR_EXTENSION, 0f)))
            for (t in trazo) {
                resultado.add(
                    SegmentoContorno.Curva(
                        control1 = punto(t[0], t[1]),
                        control2 = punto(t[2], t[3]),
                        fin = punto(t[4], t[5])
                    )
                )
            }
        }
        return resultado
    }

    fun trayecto(ancho: Float, alto: Float, radio: Float): Path {
        val camino = Path()
        val inicio = inicio(ancho, alto, radio)
        camino.moveTo(inicio.x, inicio.y)
        for (s in segmentos(ancho, alto, radio)) {
            when (s) {
                is SegmentoContorno.Recta -> camino.lineTo(s.fin.x, s.fin.y)
                is SegmentoContorno.Curva -> camino.cubicTo(s.control1.x, s.control1.y, s.control2.x, s.control2.y, s.fin.x, s.fin.y)
            }
        }
        camino.close()
        return camino
    }
}

@Immutable
data class FormaContinua(val radio: Dp) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val radioPx = with(density) { radio.toPx() }
        return Outline.Generic(GeometriaContinua.trayecto(size.width, size.height, radioPx))
    }
}

object RadiosRedact {
    val etiqueta = 8.dp
    val campo = 12.dp
    val celda = 16.dp
    val tarjeta = 22.dp
    val hoja = 28.dp
    val capsula = 1000.dp
}

@Immutable
data class FormasRedact(
    val etiqueta: FormaContinua = FormaContinua(RadiosRedact.etiqueta),
    val campo: FormaContinua = FormaContinua(RadiosRedact.campo),
    val celda: FormaContinua = FormaContinua(26.dp),
    val tarjeta: FormaContinua = FormaContinua(26.dp),
    val hoja: FormaContinua = FormaContinua(38.dp),
    val tarjetaGrande: FormaContinua = FormaContinua(30.dp),
    val alerta: FormaContinua = FormaContinua(32.dp),
    val capsula: FormaContinua = FormaContinua(RadiosRedact.capsula)
)
