package pe.redactcode.nucleo.edicion

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import pe.redactcode.nucleo.modelo.Lenguaje

class ArrastreTextoTest {
    private fun aplicarPlanManual(texto: String, plan: PlanEdicionArrastre): String {
        if (plan.cancelado) return texto
        val sb = StringBuilder(texto)
        val borrar = plan.rangoBorrar
        if (borrar == null) {
            sb.insert(plan.indiceInsertar, plan.textoInsertar)
        } else if (plan.indiceInsertar > borrar.fin) {
            sb.insert(plan.indiceInsertar, plan.textoInsertar)
            sb.delete(borrar.inicio, borrar.fin)
        } else {
            sb.delete(borrar.inicio, borrar.fin)
            sb.insert(plan.indiceInsertar, plan.textoInsertar)
        }
        return sb.toString()
    }

    @Test
    fun moverAntesDelOrigenActualizaTextoYSeleccion() {
        val texto = "uno dos tres"
        val resultado = calcularMovimiento(texto, RangoTexto(8, 12), 0, ModoArrastreTexto.MOVER)
        assertFalse(resultado.cancelado)
        assertEquals("tresuno dos ", resultado.texto)
        assertEquals(RangoTexto(0, 4), resultado.seleccion)
        assertEquals("tres", resultado.texto.substring(resultado.seleccion.inicio, resultado.seleccion.fin))
    }

    @Test
    fun moverDespuesDelOrigenAjustaElIndiceDeDestino() {
        val texto = "uno dos tres"
        val resultado = calcularMovimiento(texto, RangoTexto(0, 3), 12, ModoArrastreTexto.MOVER)
        assertFalse(resultado.cancelado)
        assertEquals(" dos tresuno", resultado.texto)
        assertEquals(RangoTexto(9, 12), resultado.seleccion)
        assertEquals("uno", resultado.texto.substring(resultado.seleccion.inicio, resultado.seleccion.fin))
    }

    @Test
    fun copiarAntesYDespuesConservaElOriginal() {
        val texto = "alpha beta gamma"
        val antes = calcularMovimiento(texto, RangoTexto(11, 16), 0, ModoArrastreTexto.COPIAR)
        assertFalse(antes.cancelado)
        assertEquals("gammaalpha beta gamma", antes.texto)
        assertEquals(RangoTexto(0, 5), antes.seleccion)

        val despues = calcularMovimiento(texto, RangoTexto(0, 5), texto.length, ModoArrastreTexto.COPIAR)
        assertFalse(despues.cancelado)
        assertEquals("alpha beta gammaalpha", despues.texto)
        assertEquals(RangoTexto(16, 21), despues.seleccion)
    }

    @Test
    fun soltarDentroDelOrigenOEnSusBordesCancela() {
        val texto = "hola mundo cruel"
        val origen = RangoTexto(5, 10)
        for (dest in 5..10) {
            val mover = calcularMovimiento(texto, origen, dest, ModoArrastreTexto.MOVER)
            assertTrue("Mover en $dest debe cancelar", mover.cancelado)
            assertEquals(texto, mover.texto)
            assertEquals(origen, mover.seleccion)

            val copiar = calcularMovimiento(texto, origen, dest, ModoArrastreTexto.COPIAR)
            assertTrue("Copiar en $dest debe cancelar", copiar.cancelado)
            assertEquals(texto, copiar.texto)
            assertEquals(origen, copiar.seleccion)
        }
    }

    @Test
    fun rangoVacioCancelaSinModificarTexto() {
        val texto = "abc"
        val resultado = calcularMovimiento(texto, RangoTexto(1, 1), 3, ModoArrastreTexto.MOVER)
        assertTrue(resultado.cancelado)
        assertEquals(texto, resultado.texto)
    }

    @Test
    fun reajustarSangriaEnPythonRespetaBloquesAnidados() {
        val lineas = listOf(
            "    if x > 0:",
            "        for i in range(x):",
            "            print(i)",
            "    else:",
            "        print(0)"
        )
        val ajustadas = reajustarSangria(lineas, "        ", Lenguaje.PYTHON)
        assertEquals(
            listOf(
                "        if x > 0:",
                "            for i in range(x):",
                "                print(i)",
                "        else:",
                "            print(0)"
            ),
            ajustadas
        )
    }

    @Test
    fun reajustarSangriaEnPythonReduceNivelACeroYPreservaLineasEnBlanco() {
        val lineas = listOf(
            "        def f():",
            "            a = 1",
            "    ",
            "            return a"
        )
        val ajustadas = reajustarSangria(lineas, "", Lenguaje.PYTHON)
        assertEquals(
            listOf(
                "def f():",
                "    a = 1",
                "",
                "    return a"
            ),
            ajustadas
        )
    }

    @Test
    fun reajustarSangriaEnPythonIndentaBajoLineaAnteriorConDosPuntos() {
        val lineas = listOf(
            "x = 1",
            "y = 2",
            "print(x + y)"
        )
        val ajustadas = reajustarSangria(
            lineas = lineas,
            nivelDestino = "",
            lenguaje = Lenguaje.PYTHON,
            lineaAnterior = "    if activo: # condicion"
        )
        assertEquals(
            listOf(
                "        x = 1",
                "        y = 2",
                "        print(x + y)"
            ),
            ajustadas
        )
    }

    @Test
    fun reajustarSangriaConTabuladoresMantieneYConvierteTabuladores() {
        val desdeEspacios = reajustarSangria(
            lineas = listOf("    if ok:", "        return True"),
            nivelDestino = "\t\t",
            lenguaje = Lenguaje.PYTHON,
            anchoTab = 4
        )
        assertEquals(listOf("\t\tif ok:", "\t\t\treturn True"), desdeEspacios)

        val desdeTabsAEspacios = reajustarSangria(
            lineas = listOf("\tif ok:", "\t\treturn True"),
            nivelDestino = "    ",
            lenguaje = Lenguaje.PYTHON,
            anchoTab = 4
        )
        assertEquals(listOf("    if ok:", "        return True"), desdeTabsAEspacios)

        val tabsEnRaiz = reajustarSangria(
            lineas = listOf("\t\ta = 1", "\t\t\tb = 2"),
            nivelDestino = "",
            lenguaje = Lenguaje.PYTHON,
            anchoTab = 4
        )
        assertEquals(listOf("a = 1", "\tb = 2"), tabsEnRaiz)
    }

    @Test
    fun reajustarSangriaEnJavaScriptIndentaBajoLlaveDeApertura() {
        val lineas = listOf("const a = 1;", "console.log(a);")
        val ajustadas = reajustarSangria(
            lineas = lineas,
            nivelDestino = "",
            lenguaje = Lenguaje.JAVASCRIPT,
            anchoTab = 2,
            lineaAnterior = "  if (ok) {"
        )
        assertEquals(listOf("    const a = 1;", "    console.log(a);"), ajustadas)
    }

    @Test
    fun archivoUsaTabuladoresDetectaEstiloDelArchivo() {
        assertEquals(true, archivoUsaTabuladores("def f():\n\ta = 1\n\tb = 2"))
        assertEquals(false, archivoUsaTabuladores("def f():\n    a = 1\n    b = 2"))
        assertNull(archivoUsaTabuladores("a = 1\nb = 2"))
    }

    @Test
    fun planificarArrastreDeTresLineasEnPythonAjustaSangriaYPlanEsConsistente() {
        val codigo = listOf(
            "def principal():",
            "    if True:",
            "        pass",
            "a = 1",
            "b = 2",
            "print(a + b)"
        ).joinToString("\n")
        val inicioOrigen = codigo.indexOf("a = 1")
        val finOrigen = codigo.length
        val destino = codigo.indexOf("        pass") + "        pass".length

        val planCopiar = planificarArrastreTexto(
            texto = codigo,
            origen = RangoTexto(inicioOrigen, finOrigen),
            destino = destino,
            modo = ModoArrastreTexto.COPIAR,
            lenguaje = Lenguaje.PYTHON,
            ajustarSangria = true,
            anchoTab = 4
        )
        assertFalse(planCopiar.cancelado)
        assertEquals(aplicarPlanManual(codigo, planCopiar), planCopiar.texto)
        assertTrue(planCopiar.texto.contains("        a = 1\n        b = 2\n        print(a + b)"))
        assertEquals(
            "        a = 1\n        b = 2\n        print(a + b)",
            planCopiar.texto.substring(planCopiar.seleccion.inicio, planCopiar.seleccion.fin)
        )

        val planMover = planificarArrastreTexto(
            texto = codigo,
            origen = RangoTexto(inicioOrigen, finOrigen),
            destino = destino,
            modo = ModoArrastreTexto.MOVER,
            lenguaje = Lenguaje.PYTHON,
            ajustarSangria = true,
            anchoTab = 4
        )
        assertFalse(planMover.cancelado)
        assertEquals(aplicarPlanManual(codigo, planMover), planMover.texto)
        assertFalse(planMover.texto.endsWith("\na = 1\nb = 2\nprint(a + b)"))
        assertTrue(planMover.texto.contains("        a = 1\n        b = 2\n        print(a + b)"))
    }

    @Test
    fun planificarArrastreDePalabraSinSangriaEsConsistente() {
        val codigo = "val primero = segundo"
        val inicio = codigo.indexOf("segundo")
        val fin = inicio + "segundo".length
        val destino = codigo.indexOf("primero")
        val plan = planificarArrastreTexto(
            texto = codigo,
            origen = RangoTexto(inicio, fin),
            destino = destino,
            modo = ModoArrastreTexto.MOVER,
            lenguaje = Lenguaje.TEXTO,
            ajustarSangria = true
        )
        assertFalse(plan.cancelado)
        assertEquals(aplicarPlanManual(codigo, plan), plan.texto)
        assertEquals("val segundoprimero = ", plan.texto)
    }

    @Test
    fun vistaPreviaMuestraHastaTresLineasConPuntosSuspensivosSiHayMas() {
        assertEquals("uno\ndos\ntres", formatearVistaPreviaArrastre("    uno\n    dos\n    tres"))
        assertEquals("uno\ndos\ntres…", formatearVistaPreviaArrastre("    uno\n    dos\n    tres\n    cuatro"))
        assertEquals("palabra", formatearVistaPreviaArrastre("palabra"))
    }
}
