package pe.redactcode.aplicacion.base.diseno

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

@Immutable
data class ColoresEditorRedact(
    val palabraClave: Color,
    val funcion: Color,
    val cadena: Color,
    val numero: Color,
    val comentario: Color,
    val tipo: Color
)

@Immutable
data class ColoresRedact(
    val esOscuro: Boolean,
    val fondo: Color,
    val celda: Color,
    val celdaAlta: Color,
    val separador: Color,
    val texto: Color,
    val textoSecundario: Color,
    val iconoTenue: Color,
    val acento: Color,
    val sobreAcento: Color,
    val acentoSuave: Color,
    val textoTintado: Color,
    val marcaInicio: Color,
    val marcaFin: Color,
    val exito: Color,
    val aviso: Color,
    val error: Color,
    val velo: Color,
    val editor: ColoresEditorRedact
)

object PaletaRedact {
    val Oscuro = ColoresRedact(
        esOscuro = true,
        fondo = Color(0xFF05070B),
        celda = Color(0xFF14171D),
        celdaAlta = Color(0xFF1D2129),
        separador = Color(0xFF262B33),
        texto = Color(0xFFF2F5F9),
        textoSecundario = Color(0xFF9AA3AF),
        iconoTenue = Color(0xFF5E6672),
        acento = Color(0xFF4DA3FF),
        sobreAcento = Color(0xFF04111F),
        acentoSuave = Color(0xFF10304F),
        textoTintado = Color(0xFF4DA3FF),
        marcaInicio = Color(0xFF1E7BFF),
        marcaFin = Color(0xFF4FEABF),
        exito = Color(0xFF5BD98A),
        aviso = Color(0xFFFFB443),
        error = Color(0xFFFF6B62),
        velo = Color(0x8C000000),
        editor = ColoresEditorRedact(
            palabraClave = Color(0xFFF28BD0),
            funcion = Color(0xFF6CC6FF),
            cadena = Color(0xFF9FE29A),
            numero = Color(0xFFFFB86B),
            comentario = Color(0xFF7D8693),
            tipo = Color(0xFF7FE0D0)
        )
    )

    val Claro = ColoresRedact(
        esOscuro = false,
        fondo = Color(0xFFFDF6E3),
        celda = Color(0xFFFFFCF2),
        celdaAlta = Color(0xFFEEE8D5),
        separador = Color(0xFFE4DCC5),
        texto = Color(0xFF073642),
        textoSecundario = Color(0xFF4E646B),
        iconoTenue = Color(0xFF93A1A1),
        acento = Color(0xFF1F6AA8),
        sobreAcento = Color(0xFFFFFFFF),
        acentoSuave = Color(0xFFDCE9EE),
        textoTintado = Color(0xFF1A5F96),
        marcaInicio = Color(0xFF268BD2),
        marcaFin = Color(0xFF2AA198),
        exito = Color(0xFF5A6800),
        aviso = Color(0xFF7F5F00),
        error = Color(0xFFB3241F),
        velo = Color(0x4D073642),
        editor = ColoresEditorRedact(
            palabraClave = Color(0xFF5A6800),
            funcion = Color(0xFF1F6AA8),
            cadena = Color(0xFF1B7470),
            numero = Color(0xFFA33C11),
            comentario = Color(0xFF52666B),
            tipo = Color(0xFF7F5F00)
        )
    )

    fun altoContraste(base: ColoresRedact): ColoresRedact {
        val secundario = if (base.esOscuro) Color(0xFFC9D1DB) else Color(0xFF2F4148)
        return base.copy(
            textoSecundario = secundario,
            separador = if (base.esOscuro) Color(0xFF4A525E) else Color(0xFF93A1A1),
            acento = if (base.esOscuro) Color(0xFF7CC2FF) else Color(0xFF17588C),
            editor = base.editor.copy(comentario = secundario)
        )
    }

    fun para(oscuro: Boolean, altoContraste: Boolean): ColoresRedact {
        val base = if (oscuro) Oscuro else Claro
        return if (altoContraste) altoContraste(base) else base
    }
}

object ColoresIcono {
    val azul = Color(0xFF2178B6)
    val cian = Color(0xFF218079)
    val verde = Color(0xFF6B7B00)
    val amarillo = Color(0xFF926E00)
    val naranja = Color(0xFFC84A16)
    val rojo = Color(0xFFD9312E)
    val magenta = Color(0xFFCE357F)
    val violeta = Color(0xFF686CBC)
    val gris = Color(0xFF586E75)
    val todos = listOf(azul, cian, verde, amarillo, naranja, rojo, magenta, violeta, gris)
}
