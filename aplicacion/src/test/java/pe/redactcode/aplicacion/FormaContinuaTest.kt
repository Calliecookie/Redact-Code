package pe.redactcode.aplicacion

import androidx.compose.ui.geometry.Offset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import pe.redactcode.aplicacion.base.diseno.GeometriaContinua
import pe.redactcode.aplicacion.base.diseno.SegmentoContorno

class FormaContinuaTest {
    private fun puntos(ancho: Float, alto: Float, radio: Float): List<Offset> {
        val lista = ArrayList<Offset>()
        for (s in GeometriaContinua.segmentos(ancho, alto, radio)) {
            if (s is SegmentoContorno.Curva) {
                lista.add(s.control1)
                lista.add(s.control2)
            }
            lista.add(s.fin)
        }
        return lista
    }

    private fun redondeado(o: Offset) = Pair(Math.round(o.x * 1000f), Math.round(o.y * 1000f))

    @Test
    fun elContornoQuedaDentroDelRectangulo() {
        val casos = listOf(Triple(200f, 100f, 22f), Triple(300f, 48f, 1000f), Triple(60f, 60f, 28f), Triple(120f, 40f, 16f))
        for ((ancho, alto, radio) in casos) {
            for (p in puntos(ancho, alto, radio)) {
                assertTrue("x fuera: ${p.x} en $ancho", p.x >= -0.001f && p.x <= ancho + 0.001f)
                assertTrue("y fuera: ${p.y} en $alto", p.y >= -0.001f && p.y <= alto + 0.001f)
            }
        }
    }

    @Test
    fun elContornoEsSimetricoHorizontalYVerticalmente() {
        val casos = listOf(Triple(200f, 100f, 22f), Triple(300f, 48f, 1000f), Triple(80f, 80f, 16f))
        for ((ancho, alto, radio) in casos) {
            val original = puntos(ancho, alto, radio).map { redondeado(it) }.sortedWith(compareBy({ it.first }, { it.second }))
            val espejoH = puntos(ancho, alto, radio).map { redondeado(Offset(ancho - it.x, it.y)) }.sortedWith(compareBy({ it.first }, { it.second }))
            val espejoV = puntos(ancho, alto, radio).map { redondeado(Offset(it.x, alto - it.y)) }.sortedWith(compareBy({ it.first }, { it.second }))
            assertEquals(original, espejoH)
            assertEquals(original, espejoV)
        }
    }

    @Test
    fun elRadioNuncaSuperaLaMitadDelLadoMenor() {
        val casos = listOf(Triple(200f, 100f, 1000f), Triple(100f, 300f, 80f), Triple(48f, 48f, 28f), Triple(300f, 48f, 1000f))
        for ((ancho, alto, radio) in casos) {
            val mitad = minOf(ancho, alto) / 2f
            val efectivo = GeometriaContinua.radioEfectivo(ancho, alto, radio)
            assertTrue("radio efectivo $efectivo > $mitad", efectivo <= mitad)
            assertTrue(GeometriaContinua.inicio(ancho, alto, radio).x <= mitad + 0.001f)
            for (p in puntos(ancho, alto, radio)) {
                val aBordeX = minOf(p.x, ancho - p.x)
                val aBordeY = minOf(p.y, alto - p.y)
                assertTrue("punto invade el centro: $p", aBordeX <= mitad + 0.001f && aBordeY <= mitad + 0.001f)
            }
        }
    }

    @Test
    fun conRadioCeroEsUnRectangulo() {
        val segmentos = GeometriaContinua.segmentos(200f, 100f, 0f)
        assertTrue(segmentos.all { it is SegmentoContorno.Recta })
        assertEquals(Offset(0f, 0f), GeometriaContinua.inicio(200f, 100f, 0f))
        assertEquals(
            listOf(Offset(200f, 0f), Offset(200f, 100f), Offset(0f, 100f), Offset(0f, 0f)),
            segmentos.map { it.fin }
        )
    }

    @Test
    fun laEsquinaEsUnaCurvaSuaveYNoUnArcoSimple() {
        val segmentos = GeometriaContinua.segmentos(200f, 200f, 22f)
        val curvas = segmentos.count { it is SegmentoContorno.Curva }
        assertEquals(12, curvas)
        val inicio = GeometriaContinua.inicio(200f, 200f, 22f)
        assertEquals(22f * GeometriaContinua.FACTOR_EXTENSION, inicio.x, 0.001f)
    }
}
