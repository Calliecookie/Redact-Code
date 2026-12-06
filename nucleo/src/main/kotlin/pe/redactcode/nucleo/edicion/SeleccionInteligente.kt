package pe.redactcode.nucleo.edicion

import pe.redactcode.nucleo.modelo.Lenguaje

enum class TipoNivelSeleccion(val etiqueta: String) {
    PALABRA("Palabra"),
    PARENTESIS("Paréntesis"),
    LINEA("Línea"),
    BLOQUE("Bloque"),
    FUNCION("Función"),
    ARCHIVO("Archivo")
}

data class NivelSeleccion(
    val rango: RangoTexto,
    val tipo: TipoNivelSeleccion
)

internal data class ParDelimitador(
    val inicio: Int,
    val fin: Int,
    val largoApertura: Int,
    val largoCierre: Int,
    val esLlave: Boolean
)

fun nivelesSeleccion(
    texto: String,
    seleccion: RangoTexto,
    lenguaje: Lenguaje
): List<NivelSeleccion> {
    if (texto.isEmpty()) return emptyList()
    val inicio = seleccion.inicio.coerceIn(0, texto.length)
    val fin = seleccion.fin.coerceIn(inicio, texto.length)
    val sel = RangoTexto(inicio, fin)
    val todoArchivo = RangoTexto(0, texto.length)
    if (sel == todoArchivo) {
        return listOf(NivelSeleccion(todoArchivo, TipoNivelSeleccion.ARCHIVO))
    }

    val candidatos = ArrayList<NivelSeleccion>()

    buscarPalabra(texto, sel)?.let {
        candidatos.add(NivelSeleccion(it, TipoNivelSeleccion.PALABRA))
    }

    val pares = escanearDelimitadores(texto, lenguaje)
    val rangoLinea = calcularRangoLinea(texto, sel)

    for (par in pares) {
        if (par.inicio > sel.inicio || par.fin < sel.fin) continue
        val rangoConSignos = RangoTexto(par.inicio, par.fin)
        val interiorInicio = par.inicio + par.largoApertura
        val interiorFin = par.fin - par.largoCierre
        val rangoInterior = if (interiorInicio < interiorFin) RangoTexto(interiorInicio, interiorFin) else null
        val esMultilinea = texto.substring(par.inicio, par.fin).contains('\n')
        val esBloqueLlaves = par.esLlave && lenguaje != Lenguaje.PYTHON && lenguaje != Lenguaje.HTML && esMultilinea
        val tipoPar = if (esBloqueLlaves) TipoNivelSeleccion.BLOQUE else TipoNivelSeleccion.PARENTESIS

        if (rangoInterior != null && rangoInterior.inicio <= sel.inicio && rangoInterior.fin >= sel.fin) {
            candidatos.add(NivelSeleccion(rangoInterior, tipoPar))
        }
        candidatos.add(NivelSeleccion(rangoConSignos, tipoPar))
    }

    if (!rangoLinea.vacio) {
        candidatos.add(NivelSeleccion(rangoLinea, TipoNivelSeleccion.LINEA))
    }

    when (lenguaje) {
        Lenguaje.PYTHON -> agregarBloquesPython(texto, sel, candidatos)
        Lenguaje.HTML -> agregarBloquesHtml(texto, sel, candidatos)
        Lenguaje.JAVASCRIPT, Lenguaje.CSS, Lenguaje.JSON, Lenguaje.TEXTO ->
            agregarBloquesLlaves(texto, sel, pares, lenguaje, candidatos)
    }

    candidatos.add(NivelSeleccion(todoArchivo, TipoNivelSeleccion.ARCHIVO))

    return construirCadenaOrdenada(candidatos, sel, todoArchivo)
}

private fun buscarPalabra(texto: String, sel: RangoTexto): RangoTexto? {
    fun esPalabra(c: Char): Boolean = c.isLetterOrDigit() || c == '_'
    if (sel.vacio) {
        val pos = when {
            sel.inicio < texto.length && esPalabra(texto[sel.inicio]) -> sel.inicio
            sel.inicio > 0 && esPalabra(texto[sel.inicio - 1]) -> sel.inicio - 1
            else -> return null
        }
        var izq = pos
        while (izq > 0 && esPalabra(texto[izq - 1])) izq--
        var der = pos + 1
        while (der < texto.length && esPalabra(texto[der])) der++
        return RangoTexto(izq, der)
    }
    for (i in sel.inicio until sel.fin) {
        if (!esPalabra(texto[i])) return null
    }
    var izq = sel.inicio
    while (izq > 0 && esPalabra(texto[izq - 1])) izq--
    var der = sel.fin
    while (der < texto.length && esPalabra(texto[der])) der++
    return RangoTexto(izq, der)
}

private fun calcularRangoLinea(texto: String, sel: RangoTexto): RangoTexto {
    val iniLinea = inicioDeLineaEn(texto, sel.inicio)
    val indiceFin = if (!sel.vacio && sel.fin > sel.inicio && texto[sel.fin - 1] == '\n') {
        sel.fin - 1
    } else {
        sel.fin
    }
    val finLinea = finDeLineaEn(texto, indiceFin)
    return RangoTexto(iniLinea, finLinea)
}

private fun escanearDelimitadores(texto: String, lenguaje: Lenguaje): List<ParDelimitador> {
    val pares = ArrayList<ParDelimitador>()
    val pila = ArrayDeque<Pair<Char, Int>>()
    val n = texto.length
    var i = 0
    while (i < n) {
        val c = texto[i]

        if (lenguaje == Lenguaje.PYTHON && c == '#') {
            i = saltarHastaFinDeLinea(texto, i)
            continue
        }
        if (lenguaje != Lenguaje.PYTHON && lenguaje != Lenguaje.HTML && c == '/' && i + 1 < n) {
            if (texto[i + 1] == '/') {
                i = saltarHastaFinDeLinea(texto, i)
                continue
            }
            if (texto[i + 1] == '*') {
                val cierre = texto.indexOf("*/", i + 2)
                i = if (cierre < 0) n else cierre + 2
                continue
            }
        }
        if (lenguaje == Lenguaje.HTML && c == '<' && texto.startsWith("<!--", i)) {
            val cierre = texto.indexOf("-->", i + 4)
            i = if (cierre < 0) n else cierre + 3
            continue
        }

        if (lenguaje == Lenguaje.PYTHON && (c == '"' || c == '\'') && i + 2 < n && texto[i + 1] == c && texto[i + 2] == c) {
            val finCadena = buscarFinCadenaTriple(texto, i + 3, c)
            if (finCadena > i) {
                pares.add(ParDelimitador(i, finCadena, 3, 3, esLlave = false))
                i = finCadena
                continue
            }
        }

        val esComilla = when (lenguaje) {
            Lenguaje.JAVASCRIPT -> c == '"' || c == '\'' || c == '`'
            Lenguaje.HTML -> c == '"' || c == '\''
            else -> c == '"' || c == '\''
        }
        if (esComilla) {
            val permiteMultilinea = c == '`'
            val finCadena = buscarFinCadenaSimple(texto, i + 1, c, permiteMultilinea)
            if (finCadena > i) {
                pares.add(ParDelimitador(i, finCadena, 1, 1, esLlave = false))
                i = finCadena
                continue
            }
        }

        when (c) {
            '(', '[', '{' -> pila.addLast(c to i)
            ')', ']', '}' -> {
                val esperada = when (c) {
                    ')' -> '('
                    ']' -> '['
                    else -> '{'
                }
                val indicePila = pila.indexOfLast { it.first == esperada }
                if (indicePila >= 0) {
                    while (pila.size - 1 > indicePila) {
                        pila.removeLast()
                    }
                    val (_, inicioAp) = pila.removeLast()
                    pares.add(ParDelimitador(inicioAp, i + 1, 1, 1, esLlave = c == '}'))
                }
            }
        }
        i++
    }
    return pares
}

private fun buscarFinCadenaSimple(texto: String, desde: Int, comilla: Char, permiteMultilinea: Boolean): Int {
    var i = desde
    val n = texto.length
    while (i < n) {
        val c = texto[i]
        if (c == '\\') {
            i += 2
            continue
        }
        if (c == '\n' && !permiteMultilinea) return -1
        if (c == comilla) return i + 1
        i++
    }
    return -1
}

private fun buscarFinCadenaTriple(texto: String, desde: Int, comilla: Char): Int {
    var i = desde
    val n = texto.length
    while (i < n) {
        val c = texto[i]
        if (c == '\\') {
            i += 2
            continue
        }
        if (c == comilla && i + 2 < n && texto[i + 1] == comilla && texto[i + 2] == comilla) {
            return i + 3
        }
        i++
    }
    return -1
}

private fun construirCadenaOrdenada(
    candidatos: List<NivelSeleccion>,
    sel: RangoTexto,
    todoArchivo: RangoTexto
): List<NivelSeleccion> {
    val validos = candidatos.filter {
        !it.rango.vacio &&
            it.rango.inicio <= sel.inicio &&
            it.rango.fin >= sel.fin
    }
    val ordenados = validos.sortedWith(
        compareBy<NivelSeleccion> { it.rango.longitud }
            .thenBy { it.tipo.ordinal }
            .thenBy { it.rango.inicio }
    )

    val deduplicados = ArrayList<NivelSeleccion>(ordenados.size)
    val porRango = LinkedHashMap<RangoTexto, NivelSeleccion>()
    for (nivel in ordenados) {
        val existente = porRango[nivel.rango]
        if (existente == null) {
            porRango[nivel.rango] = nivel
        } else if (nivel.rango == todoArchivo && existente.tipo != TipoNivelSeleccion.ARCHIVO) {
            porRango[nivel.rango] = if (existente.tipo == TipoNivelSeleccion.FUNCION) existente else nivel
        } else if (nivel.tipo.ordinal > existente.tipo.ordinal && nivel.tipo != TipoNivelSeleccion.ARCHIVO) {
            porRango[nivel.rango] = nivel
        }
    }
    deduplicados.addAll(porRango.values)

    val cadena = ArrayList<NivelSeleccion>(deduplicados.size)
    for (nivel in deduplicados) {
        val ultimo = cadena.lastOrNull()
        if (ultimo == null) {
            cadena.add(nivel)
        } else if (nivel.rango.inicio <= ultimo.rango.inicio && nivel.rango.fin >= ultimo.rango.fin && nivel.rango != ultimo.rango) {
            cadena.add(nivel)
        }
    }
    if (cadena.lastOrNull()?.rango != todoArchivo) {
        cadena.add(NivelSeleccion(todoArchivo, TipoNivelSeleccion.ARCHIVO))
    }
    return cadena
}

private fun saltarHastaFinDeLinea(texto: String, desde: Int): Int {
    val salto = texto.indexOf('\n', desde)
    return if (salto < 0) texto.length else salto + 1
}

internal fun inicioDeLineaEn(texto: String, indice: Int): Int {
    if (indice <= 0) return 0
    val salto = texto.lastIndexOf('\n', indice - 1)
    return if (salto < 0) 0 else salto + 1
}

private fun finDeLineaEn(texto: String, indice: Int): Int {
    val salto = texto.indexOf('\n', indice)
    return if (salto < 0) texto.length else salto
}
