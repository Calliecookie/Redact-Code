package pe.redactcode.aplicacion

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Test
import pe.redactcode.aplicacion.base.diseno.PaletaRedact
import pe.redactcode.aplicacion.funcionalidades.terminal.PaletaAnsi

class PaletaAnsiSolarizedTest {
    @Test
    fun paletaAnsiClaraUsaLosDieciseisValoresSolarized() {
        val claros = PaletaRedact.Claro
        val paleta = PaletaAnsi.crear(claros)
        val esperados = listOf(
            claros.texto,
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
            claros.texto
        )
        assertEquals(esperados, paleta.ansi)
        assertEquals(claros.fondo, paleta.fondo)
        assertEquals(claros.texto, paleta.frente)
        assertEquals(claros.acento, paleta.cursor)
    }

    @Test
    fun paletaAnsiOscuraConservaSusDieciseisValores() {
        val oscuros = PaletaRedact.Oscuro
        val paleta = PaletaAnsi.crear(oscuros)
        val esperados = listOf(
            Color(0xFF6E7A90),
            oscuros.error,
            oscuros.editor.cadena,
            oscuros.editor.numero,
            oscuros.editor.funcion,
            oscuros.editor.palabraClave,
            oscuros.editor.tipo,
            Color(0xFFD8DEE9),
            Color(0xFFA0A9BA),
            Color(0xFFFFADA6),
            Color(0xFFB4EBB8),
            Color(0xFFF2D79B),
            Color(0xFFA9C4FF),
            Color(0xFFE6C4F7),
            Color(0xFFA6EBDF),
            oscuros.texto
        )
        assertEquals(esperados, paleta.ansi)
        assertEquals(oscuros.fondo, paleta.fondo)
        assertEquals(oscuros.texto, paleta.frente)
        assertEquals(oscuros.acento, paleta.cursor)
    }
}
