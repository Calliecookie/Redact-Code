package pe.redactcode.nucleo.edicion

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import pe.redactcode.nucleo.modelo.Lenguaje

class SeleccionInteligenteTest {

    private fun subcadena(texto: String, nivel: NivelSeleccion): String =
        texto.substring(nivel.rango.inicio, nivel.rango.fin)

    @Test
    fun pythonRecorrePalabraComillasParentesisLineaBloqueFuncionYArchivo() {
        val codigo = """
            def saludar(nombre):
                if nombre:
                    print("hola mundo")
                return True

            saludar("Ana")
        """.trimIndent()
        val inicioHola = codigo.indexOf("hola")
        val sel = RangoTexto(inicioHola, inicioHola + 4)

        val niveles = nivelesSeleccion(codigo, sel, Lenguaje.PYTHON)
        val textos = niveles.map { subcadena(codigo, it) }
        val tipos = niveles.map { it.tipo }

        assertEquals("hola", textos[0])
        assertEquals(TipoNivelSeleccion.PALABRA, tipos[0])
        assertTrue(textos.contains("hola mundo"))
        assertTrue(textos.contains("\"hola mundo\""))
        assertTrue(textos.contains("(\"hola mundo\")"))
        assertTrue(textos.contains("        print(\"hola mundo\")"))
        assertTrue(textos.contains("    if nombre:\n        print(\"hola mundo\")"))
        assertTrue(textos.contains("def saludar(nombre):\n    if nombre:\n        print(\"hola mundo\")\n    return True"))
        assertEquals(codigo, textos.last())
        assertEquals(TipoNivelSeleccion.ARCHIVO, tipos.last())

        val idxPalabra = textos.indexOf("hola")
        val idxContenidoComillas = textos.indexOf("hola mundo")
        val idxConComillas = textos.indexOf("\"hola mundo\"")
        val idxConParentesis = textos.indexOf("(\"hola mundo\")")
        val idxLinea = textos.indexOf("        print(\"hola mundo\")")
        val idxBloque = textos.indexOf("    if nombre:\n        print(\"hola mundo\")")
        val idxFuncion = textos.indexOf("def saludar(nombre):\n    if nombre:\n        print(\"hola mundo\")\n    return True")
        assertTrue(idxPalabra < idxContenidoComillas)
        assertTrue(idxContenidoComillas < idxConComillas)
        assertTrue(idxConComillas < idxConParentesis)
        assertTrue(idxConParentesis < idxLinea)
        assertTrue(idxLinea < idxBloque)
        assertTrue(idxBloque < idxFuncion)
        assertTrue(idxFuncion < textos.lastIndex)
        assertEquals(TipoNivelSeleccion.BLOQUE, tipos[idxBloque])
        assertEquals(TipoNivelSeleccion.FUNCION, tipos[idxFuncion])
    }

    @Test
    fun javascriptRecorrePalabraComillasParentesisLineaBloqueFuncionYArchivo() {
        val codigo = """
            function procesar(lista) {
                if (lista.length > 0) {
                    console.log("valor activo");
                }
            }

            procesar([1, 2]);
        """.trimIndent()
        val inicioValor = codigo.indexOf("valor")
        val sel = RangoTexto(inicioValor, inicioValor + 5)

        val niveles = nivelesSeleccion(codigo, sel, Lenguaje.JAVASCRIPT)
        val textos = niveles.map { subcadena(codigo, it) }

        assertEquals("valor", textos[0])
        assertEquals(TipoNivelSeleccion.PALABRA, niveles[0].tipo)
        assertTrue(textos.contains("valor activo"))
        assertTrue(textos.contains("\"valor activo\""))
        assertTrue(textos.contains("(\"valor activo\")"))
        assertTrue(textos.contains("        console.log(\"valor activo\");"))
        assertTrue(niveles.any { it.tipo == TipoNivelSeleccion.BLOQUE && subcadena(codigo, it).contains("if (lista.length > 0)") })
        assertTrue(niveles.any { it.tipo == TipoNivelSeleccion.FUNCION && subcadena(codigo, it).startsWith("function procesar(lista)") })
        assertEquals(codigo, textos.last())
        assertEquals(TipoNivelSeleccion.ARCHIVO, niveles.last().tipo)
    }

    @Test
    fun htmlUsaLasEtiquetasComoBloquesAnidados() {
        val codigo = """
            <section>
                <div class="tarjeta">
                    <p>Hola Peru</p>
                </div>
            </section>
        """.trimIndent()
        val inicioHola = codigo.indexOf("Hola")
        val sel = RangoTexto(inicioHola, inicioHola + 4)

        val niveles = nivelesSeleccion(codigo, sel, Lenguaje.HTML)
        val textos = niveles.map { subcadena(codigo, it) }

        assertEquals("Hola", textos[0])
        assertEquals(TipoNivelSeleccion.PALABRA, niveles[0].tipo)
        assertTrue(textos.contains("Hola Peru"))
        assertTrue(textos.contains("<p>Hola Peru</p>"))
        assertTrue(textos.any { it.startsWith("<div class=\"tarjeta\">") && it.endsWith("</div>") })
        assertTrue(textos.any { it.startsWith("<section>") && it.endsWith("</section>") })
        assertEquals(codigo, textos.last())

        val idxP = textos.indexOf("<p>Hola Peru</p>")
        val idxDiv = textos.indexOfFirst { it.startsWith("<div class=\"tarjeta\">") && it.endsWith("</div>") }
        assertTrue(idxP in 1 until idxDiv)
        assertEquals(TipoNivelSeleccion.BLOQUE, niveles[idxP].tipo)
        assertEquals(TipoNivelSeleccion.BLOQUE, niveles[idxDiv].tipo)
    }

    @Test
    fun cadenasConComillasEscapadasNoRompenLosNiveles() {
        val codigo = """
            def mensaje():
                texto = "hola \"mundo\" (prueba)"
                return texto
        """.trimIndent()
        val inicioMundo = codigo.indexOf("mundo")
        val sel = RangoTexto(inicioMundo, inicioMundo + 5)

        val niveles = nivelesSeleccion(codigo, sel, Lenguaje.PYTHON)
        val textos = niveles.map { subcadena(codigo, it) }

        assertEquals("mundo", textos[0])
        assertTrue(textos.contains("""hola \"mundo\" (prueba)"""))
        assertTrue(textos.contains(""""hola \"mundo\" (prueba)""""))
        assertTrue(niveles.any { it.tipo == TipoNivelSeleccion.LINEA && subcadena(codigo, it).contains("texto =") })
        assertTrue(niveles.any { it.tipo == TipoNivelSeleccion.FUNCION && subcadena(codigo, it).startsWith("def mensaje():") })
    }

    @Test
    fun seleccionYaEnUltimoNivelDevuelveSoloArchivo() {
        val codigo = "x = 1\ny = 2"
        val sel = RangoTexto(0, codigo.length)

        val niveles = nivelesSeleccion(codigo, sel, Lenguaje.PYTHON)

        assertEquals(1, niveles.size)
        assertEquals(RangoTexto(0, codigo.length), niveles[0].rango)
        assertEquals(TipoNivelSeleccion.ARCHIVO, niveles[0].tipo)
    }

    @Test
    fun todosLosNivelesSonEstrictamenteCrecientesYAnidados() {
        val codigo = """
            class Caja {
                calcular(x) {
                    const datos = [x, (x + 1)];
                    return datos;
                }
            }
        """.trimIndent()
        val pos = codigo.indexOf("x + 1")
        val niveles = nivelesSeleccion(codigo, RangoTexto(pos, pos + 1), Lenguaje.JAVASCRIPT)

        assertTrue(niveles.size >= 5)
        for (i in 0 until niveles.lastIndex) {
            val actual = niveles[i].rango
            val siguiente = niveles[i + 1].rango
            assertTrue(siguiente.inicio <= actual.inicio)
            assertTrue(siguiente.fin >= actual.fin)
            assertTrue(siguiente.longitud > actual.longitud)
        }
    }

    @Test
    fun cssYJavaDetectanBloquesPorLlaves() {
        val css = """
            .boton {
                color: red;
            }
            .titulo {
                color: blue;
            }
        """.trimIndent()
        val posRed = css.indexOf("red")
        val nivelesCss = nivelesSeleccion(css, RangoTexto(posRed, posRed + 3), Lenguaje.CSS)
        assertTrue(nivelesCss.any { it.tipo == TipoNivelSeleccion.BLOQUE && subcadena(css, it).contains(".boton") && !subcadena(css, it).contains(".titulo") })

        val java = """
            public class Demo {
                public int sumar(int a) {
                    if (a > 0) {
                        return a;
                    }
                    return 0;
                }
            }
        """.trimIndent()
        val posReturn = java.indexOf("return a;")
        val nivelesJava = nivelesSeleccion(java, RangoTexto(posReturn, posReturn + 6), Lenguaje.TEXTO)
        assertTrue(nivelesJava.any { it.tipo == TipoNivelSeleccion.BLOQUE && subcadena(java, it).contains("if (a > 0)") })
        assertTrue(nivelesJava.any { it.tipo == TipoNivelSeleccion.FUNCION && subcadena(java, it).contains("public int sumar") })
    }
}
