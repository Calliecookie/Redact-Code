package pe.redactcode.aplicacion.base.diseno

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import pe.redactcode.aplicacion.R

private fun inter(peso: Int) = Font(
    resId = R.font.inter_variable,
    weight = FontWeight(peso),
    variationSettings = FontVariation.Settings(FontVariation.weight(peso))
)

val FuenteInter = FontFamily(inter(400), inter(500), inter(600), inter(700), inter(800))

@Immutable
data class TiposRedact(
    val tituloGrande: TextStyle,
    val titulo1: TextStyle,
    val titulo2: TextStyle,
    val titulo3: TextStyle,
    val destacado: TextStyle,
    val cuerpo: TextStyle,
    val llamada: TextStyle,
    val subtitulo: TextStyle,
    val nota: TextStyle,
    val encabezadoSeccion: TextStyle,
    val leyenda: TextStyle,
    val codigo: TextStyle,
    val encabezadoSeccionEnMayusculas: Boolean = true
)

fun tiposRedact(escalaTexto: Float): TiposRedact {
    fun estilo(tamano: Float, alto: Float, peso: Int, espaciado: Float = 0f, familia: FontFamily = FuenteInter) = TextStyle(
        fontFamily = familia,
        fontWeight = FontWeight(peso),
        fontSize = (tamano * escalaTexto).sp,
        lineHeight = (alto * escalaTexto).sp,
        letterSpacing = if (espaciado == 0f) TextUnit.Unspecified else espaciado.em
    )
    return TiposRedact(
        tituloGrande = estilo(34f, 41f, 800, -0.025f),
        titulo1 = estilo(28f, 34f, 700, -0.02f),
        titulo2 = estilo(22f, 28f, 700, -0.01f),
        titulo3 = estilo(20f, 25f, 600),
        destacado = estilo(17f, 22f, 600),
        cuerpo = estilo(17f, 22f, 400),
        llamada = estilo(16f, 21f, 400),
        subtitulo = estilo(15f, 20f, 400),
        nota = estilo(13f, 18f, 400),
        encabezadoSeccion = estilo(13f, 18f, 600, 0.02f),
        leyenda = estilo(11f, 13f, 600),
        codigo = estilo(13.5f, 22f, 400, familia = FuenteMonoJetBrains)
    )
}
