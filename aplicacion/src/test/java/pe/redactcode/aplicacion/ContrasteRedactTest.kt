package pe.redactcode.aplicacion

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test
import pe.redactcode.aplicacion.base.diseno.ColoresRedact
import pe.redactcode.aplicacion.base.diseno.PaletaRedact

class ContrasteRedactTest {
    private class Par(val etiqueta: String, val primero: Color, val segundo: Color, val obligatorio: Boolean)

    private val variantes = listOf(
        "claro" to PaletaRedact.para(oscuro = false, altoContraste = false),
        "oscuro" to PaletaRedact.para(oscuro = true, altoContraste = false),
        "claro alto contraste" to PaletaRedact.para(oscuro = false, altoContraste = true),
        "oscuro alto contraste" to PaletaRedact.para(oscuro = true, altoContraste = true)
    )

    private fun contraste(a: Color, b: Color): Double {
        val la = a.luminance().toDouble()
        val lb = b.luminance().toDouble()
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }

    private fun pares(c: ColoresRedact): List<Par> {
        val lista = ArrayList<Par>()
        val e = c.editor
        val fondos = listOf(Triple("fondo", c.fondo, true), Triple("celda", c.celda, true), Triple("celdaAlta", c.celdaAlta, false))
        for ((nombreFondo, fondo, esFondoDeTodo) in fondos) {
            val principales = listOf("texto" to c.texto, "textoSecundario" to c.textoSecundario)
            for ((nombre, color) in principales) lista.add(Par("$nombre sobre $nombreFondo", color, fondo, true))
            val restantes = listOf(
                "acento" to c.acento,
                "exito" to c.exito,
                "aviso" to c.aviso,
                "error" to c.error,
                "editor.palabraClave" to e.palabraClave,
                "editor.funcion" to e.funcion,
                "editor.cadena" to e.cadena,
                "editor.numero" to e.numero,
                "editor.comentario" to e.comentario,
                "editor.tipo" to e.tipo
            )
            for ((nombre, color) in restantes) lista.add(Par("$nombre sobre $nombreFondo", color, fondo, esFondoDeTodo))
        }
        lista.add(Par("textoTintado sobre acentoSuave", c.textoTintado, c.acentoSuave, true))
        lista.add(Par("sobreAcento sobre acento", c.sobreAcento, c.acento, true))
        return lista
    }

    @Test
    fun todosLosTextosCumplenAaDondeSeUsanEnLasCuatroVariantes() {
        var minimo = Double.MAX_VALUE
        var etiquetaMinimo = ""
        val fallos = ArrayList<String>()
        val informativos = ArrayList<String>()
        for ((variante, colores) in variantes) {
            for (par in pares(colores)) {
                val valor = contraste(par.primero, par.segundo)
                val texto = "$variante · ${par.etiqueta} = ${"%.2f".format(valor)}"
                if (par.obligatorio) {
                    if (valor < minimo) {
                        minimo = valor
                        etiquetaMinimo = "$variante: ${par.etiqueta}"
                    }
                    if (valor < 4.5) fallos.add(texto)
                } else if (valor < 4.5) {
                    informativos.add(texto)
                }
            }
        }
        println("Contraste minimo encontrado: ${"%.2f".format(minimo)}:1 ($etiquetaMinimo)")
        informativos.forEach { println("INFORMATIVO bajo 4,5 sobre celdaAlta (no se usa ahi): $it") }
        fallos.forEach { println("BAJO 4,5: $it") }
        assertTrue(fallos.joinToString("\n"), fallos.isEmpty())
    }
}
