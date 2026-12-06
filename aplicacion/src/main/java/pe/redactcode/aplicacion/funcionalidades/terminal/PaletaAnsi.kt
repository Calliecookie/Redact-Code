package pe.redactcode.aplicacion.funcionalidades.terminal

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import pe.redactcode.aplicacion.base.diseno.ColoresRedact
import java.util.Properties

data class PaletaTerminal(val fondo: Color, val frente: Color, val cursor: Color, val ansi: List<Color>)

object PaletaAnsi {
    fun crear(colores: ColoresRedact): PaletaTerminal {
        val ansi = if (colores.esOscuro) listOf(
            Color(0xFF6E7A90),
            colores.error,
            colores.editor.cadena,
            colores.editor.numero,
            colores.editor.funcion,
            colores.editor.palabraClave,
            colores.editor.tipo,
            Color(0xFFD8DEE9),
            Color(0xFFA0A9BA),
            Color(0xFFFFADA6),
            Color(0xFFB4EBB8),
            Color(0xFFF2D79B),
            Color(0xFFA9C4FF),
            Color(0xFFE6C4F7),
            Color(0xFFA6EBDF),
            colores.texto
        ) else listOf(
            colores.texto,
            Color(0xFFB3241F),
            Color(0xFF5A6800),
            Color(0xFF7F5F00),
            Color(0xFF1F6AA8),
            Color(0xFFB12D6D),
            Color(0xFF1B7470),
            Color(0xFF586E75),
            Color(0xFF002B36),
            Color(0xFFBD4614),
            Color(0xFF657400),
            Color(0xFF896700),
            Color(0xFF1F71AB),
            Color(0xFFC33278),
            Color(0xFF1F7972),
            colores.texto
        )
        return PaletaTerminal(colores.fondo, colores.texto, colores.acento, ansi)
    }

    fun aPropiedades(p: PaletaTerminal): Properties = Properties().apply {
        fun hex(c: Color) = "#%06x".format(c.toArgb() and 0xFFFFFF)
        setProperty("background", hex(p.fondo))
        setProperty("foreground", hex(p.frente))
        setProperty("cursor", hex(p.cursor))
        p.ansi.forEachIndexed { i, c -> setProperty("color$i", hex(c)) }
    }
}
