package pe.redactcode.aplicacion

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test
import pe.redactcode.aplicacion.base.diseno.ColoresEditor
import pe.redactcode.aplicacion.base.diseno.coloresEditorPara

class TemaContrasteTest {
    private fun contraste(a: Color, b: Color): Double {
        val la = a.luminance() + 0.05
        val lb = b.luminance() + 0.05
        return maxOf(la, lb) / minOf(la, lb)
    }

    private val variantes = listOf(true to false, false to false, true to true, false to true)

    private fun verificar(fallos: MutableList<String>, nombre: String, frente: Color, fondo: Color, minimo: Double) {
        val c = contraste(frente, fondo)
        if (c < minimo) fallos += "$nombre: ${"%.2f".format(c)} < $minimo"
    }

    private fun sintaxis(c: ColoresEditor) = mapOf(
        "texto" to c.texto, "palabraClave" to c.palabraClave, "cadena" to c.cadena, "numero" to c.numero, "comentario" to c.comentario,
        "funcion" to c.funcion, "tipo" to c.tipo, "operador" to c.operador, "etiqueta" to c.etiqueta, "atributo" to c.atributo,
        "numeroLinea" to c.numeroLinea, "error" to c.error, "advertencia" to c.advertencia
    )

    @Test
    fun sintaxisCumpleAASobreFondoLineaYSeleccion() {
        val fallos = mutableListOf<String>()
        variantes.forEach { (oscuro, alto) ->
            val c = coloresEditorPara(oscuro, alto)
            val prefijo = "${if (oscuro) "oscuro" else "claro"}${if (alto) "+alto" else ""}"
            sintaxis(c).forEach { (nombre, color) ->
                verificar(fallos, "$prefijo $nombre/fondo", color, c.fondo, 4.5)
                verificar(fallos, "$prefijo $nombre/lineaActual", color, c.lineaActual, 4.5)
                verificar(fallos, "$prefijo $nombre/seleccion", color, c.seleccion, 3.0)
            }
            verificar(fallos, "$prefijo cursor", c.cursor, c.fondo, 3.0)
        }
        assertTrue(fallos.joinToString("\n"), fallos.isEmpty())
    }

    @Test
    fun coloresDeSintaxisSeDistinguenEntreSi() {
        variantes.forEach { (oscuro, alto) ->
            val c = coloresEditorPara(oscuro, alto)
            val principales = listOf(c.palabraClave, c.cadena, c.numero, c.funcion, c.tipo, c.atributo)
            assertTrue(principales.toSet().size == principales.size)
        }
    }
}
