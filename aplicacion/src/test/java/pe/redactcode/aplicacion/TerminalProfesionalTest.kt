package pe.redactcode.aplicacion

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import pe.redactcode.aplicacion.funcionalidades.terminal.LimitesFuente
import pe.redactcode.aplicacion.funcionalidades.terminal.PaletaAnsi
import pe.redactcode.aplicacion.funcionalidades.terminal.ScriptTerminal
import pe.redactcode.aplicacion.nucleo.diseno.tokensPara
import java.io.File

class TerminalProfesionalTest {
    private fun contraste(a: Color, b: Color): Double {
        val la = a.luminance() + 0.05
        val lb = b.luminance() + 0.05
        return (maxOf(la, lb) / minOf(la, lb)).toDouble()
    }

    @Test
    fun paletaAnsiCumpleContrasteSobreElFondo() {
        val fallos = mutableListOf<String>()
        for (oscuro in listOf(true, false)) for (alto in listOf(false, true)) {
            val paleta = PaletaAnsi.crear(tokensPara(oscuro, alto))
            assertEquals(16, paleta.ansi.size)
            if (contraste(paleta.frente, paleta.fondo) < 4.5) fallos += "frente oscuro=$oscuro alto=$alto"
            if (contraste(paleta.cursor, paleta.fondo) < 3.0) fallos += "cursor oscuro=$oscuro alto=$alto"
            paleta.ansi.forEachIndexed { i, c ->
                val minimo = if (i == 0) 3.0 else 4.5
                val v = contraste(c, paleta.fondo)
                if (v < minimo) fallos += "ansi$i oscuro=$oscuro alto=$alto ${"%.2f".format(v)}"
            }
        }
        assertTrue(fallos.joinToString("\n"), fallos.isEmpty())
    }

    @Test
    fun propiedadesContienenLosDieciseisColores() {
        val p = PaletaAnsi.aPropiedades(PaletaAnsi.crear(tokensPara(true, false)))
        assertEquals(16, (0..15).count { p.getProperty("color$it") != null })
        assertTrue(p.getProperty("background").startsWith("#"))
    }

    @Test
    fun tamanoDeFuenteSeAcota() {
        assertEquals(10, LimitesFuente.acotar(3))
        assertEquals(22, LimitesFuente.acotar(99))
        assertEquals(14, LimitesFuente.acotar(14))
    }

    @Test
    fun scriptDeTerminalNoTieneComentariosYDefineAlias() {
        val s = ScriptTerminal.generar()
        assertTrue(s.contains("alias ll="))
        assertTrue(s.lines().none { it.trimStart().startsWith("#") })
    }

    @Test
    fun entornoApuntaAlScriptYAlProyecto() {
        val e = ScriptTerminal.entorno(File("/base"), File("/base/p"), File("/base/.mkshrc"))
        assertTrue(e.contains("ENV=/base/.mkshrc"))
        assertTrue(e.contains("PWD=/base/p"))
        assertTrue(e.none { it.startsWith("LD_PRELOAD") })
    }
}
