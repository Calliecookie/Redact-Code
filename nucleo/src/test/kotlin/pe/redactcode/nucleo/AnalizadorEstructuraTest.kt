package pe.redactcode.nucleo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import pe.redactcode.nucleo.ide.AnalizadorEstructura
import pe.redactcode.nucleo.ide.CoincidenciaTexto
import pe.redactcode.nucleo.ide.ExtractorSimbolos
import pe.redactcode.nucleo.ide.SimboloCodigo
import pe.redactcode.nucleo.ide.TipoSimbolo
import pe.redactcode.nucleo.modelo.Lenguaje

class AnalizadorEstructuraTest {
    @Test
    fun extractorSimbolosImplementaAnalizadorEstructuraEnTodosLosLenguajes() {
        val analizador: AnalizadorEstructura = ExtractorSimbolos
        val py = """
            MAXIMO = 10
            class Persona:
                def saludar(self):
                    return MAXIMO
        """.trimIndent()
        val simbolos = analizador.extraer(Lenguaje.PYTHON, py)
        assertEquals(listOf("MAXIMO", "Persona", "saludar"), simbolos.map { it.nombre })
        assertEquals(TipoSimbolo.METODO, simbolos[2].tipo)
        assertEquals("saludar", analizador.palabraEn(py, 3, 11))
        val def = analizador.definicion(Lenguaje.PYTHON, py, "Persona")
        assertNotNull(def)
        assertEquals(2, def!!.linea)
        assertEquals(2, analizador.referencias(py, "MAXIMO").size)
    }

    @Test
    fun analizadorEstructuraPermiteSustituirImplementacionSinCambiarConsumidores() {
        val falso = object : AnalizadorEstructura {
            override fun extraer(lenguaje: Lenguaje, texto: String): List<SimboloCodigo> =
                listOf(SimboloCodigo("principal", TipoSimbolo.FUNCION, 1, 1, 0))

            override fun palabraEn(texto: String, linea: Int, columna: Int): String? =
                if (linea == 1) "principal" else null

            override fun definicion(lenguaje: Lenguaje, texto: String, nombre: String): SimboloCodigo? =
                extraer(lenguaje, texto).firstOrNull { it.nombre == nombre }

            override fun referencias(texto: String, nombre: String): List<CoincidenciaTexto> = emptyList()
        }
        assertEquals("principal", falso.palabraEn("fn()", 1, 1))
        assertNull(falso.palabraEn("fn()", 2, 1))
        assertEquals(1, falso.definicion(Lenguaje.JAVASCRIPT, "fn()", "principal")?.linea)
        assertEquals(0, falso.referencias("fn()", "principal").size)
    }
}
