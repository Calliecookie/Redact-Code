package pe.redactcode.aplicacion

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.TextUnitType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import pe.redactcode.aplicacion.base.diseno.TiposRedact
import pe.redactcode.aplicacion.base.diseno.tiposRedact

class TiposRedactTest {
    private class Esperado(val tamano: Float, val alto: Float, val peso: Int)

    private fun tabla(t: TiposRedact): List<Pair<TextStyle, Esperado>> = listOf(
        t.tituloGrande to Esperado(34f, 41f, 800),
        t.titulo1 to Esperado(28f, 34f, 700),
        t.titulo2 to Esperado(22f, 28f, 700),
        t.titulo3 to Esperado(20f, 25f, 600),
        t.destacado to Esperado(17f, 22f, 600),
        t.cuerpo to Esperado(17f, 22f, 400),
        t.llamada to Esperado(16f, 21f, 400),
        t.subtitulo to Esperado(15f, 20f, 400),
        t.nota to Esperado(13f, 18f, 400),
        t.encabezadoSeccion to Esperado(13f, 18f, 600),
        t.leyenda to Esperado(11f, 13f, 600),
        t.codigo to Esperado(13.5f, 22f, 400)
    )

    @Test
    fun conEscala1_5LosTamanosSeMultiplicanPor1_5() {
        for ((estilo, esperado) in tabla(tiposRedact(1.5f))) {
            assertEquals(TextUnitType.Sp, estilo.fontSize.type)
            assertEquals(esperado.tamano * 1.5f, estilo.fontSize.value, 0.001f)
            assertEquals(esperado.alto * 1.5f, estilo.lineHeight.value, 0.001f)
        }
    }

    @Test
    fun conEscala1LosTamanosSonLosDeLaTabla() {
        for ((estilo, esperado) in tabla(tiposRedact(1f))) {
            assertEquals(esperado.tamano, estilo.fontSize.value, 0.001f)
            assertEquals(esperado.alto, estilo.lineHeight.value, 0.001f)
        }
    }

    @Test
    fun losPesosSonLosDeLaTablaConIndependenciaDeLaEscala() {
        for (escala in listOf(1f, 1.5f)) {
            for ((estilo, esperado) in tabla(tiposRedact(escala))) {
                assertEquals(esperado.peso, estilo.fontWeight?.weight)
            }
        }
    }

    @Test
    fun elEspaciadoEntreLetrasEsElDeLaTabla() {
        val t = tiposRedact(1.5f)
        assertEquals(-0.025f, t.tituloGrande.letterSpacing.value, 0.0001f)
        assertEquals(-0.02f, t.titulo1.letterSpacing.value, 0.0001f)
        assertEquals(-0.01f, t.titulo2.letterSpacing.value, 0.0001f)
        assertEquals(0.02f, t.encabezadoSeccion.letterSpacing.value, 0.0001f)
        assertEquals(TextUnitType.Em, t.encabezadoSeccion.letterSpacing.type)
        assertTrue(t.encabezadoSeccionEnMayusculas)
    }

    @Test
    fun soloElCodigoUsaOtraFamilia() {
        val t = tiposRedact(1f)
        val familias = tabla(t).map { it.first.fontFamily }
        assertTrue(familias.dropLast(1).all { it === t.cuerpo.fontFamily })
        assertTrue(t.codigo.fontFamily !== t.cuerpo.fontFamily)
    }
}
