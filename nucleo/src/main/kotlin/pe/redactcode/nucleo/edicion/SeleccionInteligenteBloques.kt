package pe.redactcode.nucleo.edicion

import pe.redactcode.nucleo.modelo.Lenguaje

private data class LineaCodigo(
    val numero: Int,
    val inicio: Int,
    val fin: Int,
    val texto: String,
    val sangria: Int,
    val vacia: Boolean,
    val comentarioPython: Boolean
)

private data class EtiquetaHtml(
    val inicio: Int,
    val finApertura: Int,
    val inicioCierre: Int,
    val fin: Int
)

private val ETIQUETAS_VACIAS_HTML = setOf(
    "area", "base", "br", "col", "embed", "hr", "img", "input",
    "link", "meta", "param", "source", "track", "wbr"
)

private val PALABRAS_CONTROL_LLAVES = listOf(
    "if", "else", "for", "while", "do", "switch", "try", "catch", "finally"
)

internal fun agregarBloquesPython(texto: String, sel: RangoTexto, salida: MutableList<NivelSeleccion>) {
    val lineas = construirLineas(texto)
    if (lineas.isEmpty()) return

    val lineaIni = lineas.indexOfLast { it.inicio <= sel.inicio }.coerceAtLeast(0)
    val indiceFinSeguro = if (!sel.vacio && sel.fin > sel.inicio && texto[sel.fin - 1] == '\n') {
        sel.fin - 1
    } else {
        sel.fin
    }
    val lineaFin = lineas.indexOfLast { it.inicio <= indiceFinSeguro }.coerceAtLeast(lineaIni)

    var sangriaReferencia = Int.MAX_VALUE
    for (idx in lineaIni..lineaFin) {
        if (!lineas[idx].vacia) {
            sangriaReferencia = minOf(sangriaReferencia, lineas[idx].sangria)
        }
    }
    if (sangriaReferencia == Int.MAX_VALUE) {
        sangriaReferencia = lineas[lineaIni].sangria
    }

    if (esCabeceraBloquePython(lineas[lineaIni].texto)) {
        val rango = rangoBloquePythonDesde(lineas, lineaIni)
        if (rango != null && rango.inicio <= sel.inicio && rango.fin >= sel.fin) {
            val tipo = tipoCabeceraPython(lineas[lineaIni].texto)
            val inicioConDecoradores = incluirDecoradoresPython(lineas, lineaIni, tipo)
            salida.add(NivelSeleccion(RangoTexto(inicioConDecoradores, rango.fin), tipo))
        }
    }

    var limiteSangria = sangriaReferencia
    var idx = lineaIni - 1
    while (idx >= 0) {
        val linea = lineas[idx]
        if (!linea.vacia && !linea.comentarioPython && linea.sangria < limiteSangria) {
            if (esCabeceraBloquePython(linea.texto)) {
                val rango = rangoBloquePythonDesde(lineas, idx)
                if (rango != null && rango.inicio <= sel.inicio && rango.fin >= sel.fin) {
                    val tipo = tipoCabeceraPython(linea.texto)
                    val inicioConDecoradores = incluirDecoradoresPython(lineas, idx, tipo)
                    salida.add(NivelSeleccion(RangoTexto(inicioConDecoradores, rango.fin), tipo))
                }
            }
            limiteSangria = linea.sangria
            if (limiteSangria == 0) {
                var anterior = idx - 1
                while (anterior >= 0 && lineas[anterior].vacia) anterior--
                if (anterior < 0) break
            }
        }
        idx--
    }
}

private fun construirLineas(texto: String): List<LineaCodigo> {
    val resultado = ArrayList<LineaCodigo>()
    var inicio = 0
    var numero = 0
    val n = texto.length
    while (inicio <= n) {
        val salto = texto.indexOf('\n', inicio)
        val fin = if (salto < 0) n else salto
        val contenido = texto.substring(inicio, fin)
        val sangria = calcularSangriaLinea(contenido)
        val recortada = contenido.trimStart()
        resultado.add(
            LineaCodigo(
                numero = numero,
                inicio = inicio,
                fin = fin,
                texto = contenido,
                sangria = sangria,
                vacia = recortada.isEmpty(),
                comentarioPython = recortada.startsWith("#")
            )
        )
        if (salto < 0) break
        inicio = salto + 1
        numero++
    }
    return resultado
}

private fun calcularSangriaLinea(linea: String): Int {
    var ancho = 0
    for (c in linea) {
        when (c) {
            ' ' -> ancho++
            '\t' -> ancho += 4
            else -> break
        }
    }
    return ancho
}

private fun esCabeceraBloquePython(linea: String): Boolean {
    val sinComentario = quitarComentarioPython(linea).trimEnd()
    return sinComentario.endsWith(":")
}

private fun quitarComentarioPython(linea: String): String {
    var enComilla: Char? = null
    var i = 0
    while (i < linea.length) {
        val c = linea[i]
        if (enComilla != null) {
            if (c == '\\') {
                i += 2
                continue
            }
            if (c == enComilla) enComilla = null
        } else {
            if (c == '"' || c == '\'') enComilla = c
            else if (c == '#') return linea.substring(0, i)
        }
        i++
    }
    return linea
}

private fun tipoCabeceraPython(linea: String): TipoNivelSeleccion {
    val limpia = linea.trimStart()
    return if (limpia.startsWith("def ") || limpia.startsWith("async def ") || limpia.startsWith("class ")) {
        TipoNivelSeleccion.FUNCION
    } else {
        TipoNivelSeleccion.BLOQUE
    }
}

private fun incluirDecoradoresPython(lineas: List<LineaCodigo>, indiceCabecera: Int, tipo: TipoNivelSeleccion): Int {
    if (tipo != TipoNivelSeleccion.FUNCION) return lineas[indiceCabecera].inicio
    val sangria = lineas[indiceCabecera].sangria
    var inicio = lineas[indiceCabecera].inicio
    var i = indiceCabecera - 1
    while (i >= 0) {
        val l = lineas[i]
        if (!l.vacia && l.sangria == sangria && l.texto.trimStart().startsWith("@")) {
            inicio = l.inicio
            i--
        } else {
            break
        }
    }
    return inicio
}

private fun rangoBloquePythonDesde(lineas: List<LineaCodigo>, indiceCabecera: Int): RangoTexto? {
    val cabecera = lineas[indiceCabecera]
    var ultimaLineaBloque = indiceCabecera
    var i = indiceCabecera + 1
    while (i < lineas.size) {
        val l = lineas[i]
        if (l.vacia) {
            i++
            continue
        }
        if (l.sangria > cabecera.sangria) {
            ultimaLineaBloque = i
            i++
        } else {
            break
        }
    }
    if (ultimaLineaBloque == indiceCabecera) return null
    return RangoTexto(cabecera.inicio, lineas[ultimaLineaBloque].fin)
}

internal fun agregarBloquesLlaves(
    texto: String,
    sel: RangoTexto,
    pares: List<ParDelimitador>,
    lenguaje: Lenguaje,
    salida: MutableList<NivelSeleccion>
) {
    val llaves = pares.filter { it.esLlave && it.inicio <= sel.inicio && it.fin >= sel.fin }
    for (par in llaves) {
        val encabezado = buscarEncabezadoAntesDeLlave(texto, par.inicio, lenguaje)
        if (encabezado != null) {
            val (inicioEncabezado, esFuncion) = encabezado
            val tipo = if (esFuncion) TipoNivelSeleccion.FUNCION else TipoNivelSeleccion.BLOQUE
            val rango = RangoTexto(inicioEncabezado, par.fin)
            if (rango.inicio <= sel.inicio && rango.fin >= sel.fin) {
                salida.add(NivelSeleccion(rango, tipo))
            }
        }
    }
}

private fun buscarEncabezadoAntesDeLlave(
    texto: String,
    indiceLlave: Int,
    lenguaje: Lenguaje
): Pair<Int, Boolean>? {
    var finEnc = indiceLlave
    while (finEnc > 0 && texto[finEnc - 1].isWhitespace()) finEnc--
    if (finEnc == 0) return null

    var iniLinea = inicioDeLineaEn(texto, finEnc - 1)
    var textoEnc = texto.substring(iniLinea, finEnc).trim()
    if (textoEnc.isEmpty() && iniLinea > 0) {
        val finPrev = iniLinea - 1
        iniLinea = inicioDeLineaEn(texto, finPrev)
        textoEnc = texto.substring(iniLinea, finPrev).trim()
    }
    if (textoEnc.isEmpty()) return null

    if (lenguaje == Lenguaje.CSS) {
        val inicioSelector = inicioConSinSangria(texto, iniLinea)
        return inicioSelector to false
    }

    if (lenguaje == Lenguaje.JSON) return null

    val inicioCodigo = inicioConSinSangria(texto, iniLinea)
    val limpio = textoEnc.removePrefix("}").trimStart()

    if (esDeclaracionFuncionOClase(limpio)) {
        return inicioCodigo to true
    }

    if (esCabeceraControlLlaves(limpio)) {
        val inicioAjustado = if (textoEnc.startsWith("}")) {
            val pos = texto.indexOf(limpio, iniLinea)
            if (pos in iniLinea until indiceLlave) pos else inicioCodigo
        } else {
            inicioCodigo
        }
        return inicioAjustado to false
    }

    return null
}

private fun esDeclaracionFuncionOClase(encabezado: String): Boolean {
    if (encabezado.isEmpty()) return false
    val palabrasClaveFuncion = listOf(
        "function ", "function(", "async function", "export function", "export default function",
        "export async function", "class ", "export class", "export default class",
        "interface ", "struct ", "enum ", "fun ", "public class ", "private class ", "protected class "
    )
    if (palabrasClaveFuncion.any { encabezado.startsWith(it) }) return true
    if (encabezado.contains("=>")) return true
    if (encabezado.endsWith(")") && !esCabeceraControlLlaves(encabezado)) {
        val antesDeParen = encabezado.substringBefore('(').trim()
        val tokens = antesDeParen.split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (tokens.isNotEmpty()) {
            val ultimo = tokens.last()
            val esIdentificador = ultimo.all { it.isLetterOrDigit() || it == '_' || it == '$' } &&
                ultimo !in PALABRAS_CONTROL_LLAVES
            if (esIdentificador) return true
        }
    }
    return false
}

private fun esCabeceraControlLlaves(encabezado: String): Boolean {
    for (palabra in PALABRAS_CONTROL_LLAVES) {
        if (encabezado == palabra) return true
        if (encabezado.startsWith("$palabra ") || encabezado.startsWith("$palabra(")) return true
    }
    return false
}

private fun inicioConSinSangria(texto: String, inicioLinea: Int): Int {
    var i = inicioLinea
    while (i < texto.length && (texto[i] == ' ' || texto[i] == '\t')) i++
    return inicioLinea.coerceAtMost(i)
}

internal fun agregarBloquesHtml(texto: String, sel: RangoTexto, salida: MutableList<NivelSeleccion>) {
    val etiquetas = escanearEtiquetasHtml(texto)
    for (etiqueta in etiquetas) {
        if (etiqueta.inicio > sel.inicio || etiqueta.fin < sel.fin) continue
        if (etiqueta.finApertura < etiqueta.inicioCierre) {
            val interior = RangoTexto(etiqueta.finApertura, etiqueta.inicioCierre)
            if (interior.inicio <= sel.inicio && interior.fin >= sel.fin) {
                salida.add(NivelSeleccion(interior, TipoNivelSeleccion.BLOQUE))
            }
        }
        salida.add(NivelSeleccion(RangoTexto(etiqueta.inicio, etiqueta.fin), TipoNivelSeleccion.BLOQUE))
    }
}

private fun escanearEtiquetasHtml(texto: String): List<EtiquetaHtml> {
    val resultado = ArrayList<EtiquetaHtml>()
    val pila = ArrayDeque<Triple<String, Int, Int>>()
    val n = texto.length
    var i = 0
    while (i < n) {
        if (texto[i] != '<') {
            i++
            continue
        }
        if (texto.startsWith("<!--", i)) {
            val cierre = texto.indexOf("-->", i + 4)
            i = if (cierre < 0) n else cierre + 3
            continue
        }
        if (i + 1 < n && (texto[i + 1] == '!' || texto[i + 1] == '?')) {
            val finDecl = buscarFinTagHtml(texto, i + 2)
            i = if (finDecl < 0) n else finDecl + 1
            continue
        }
        val esCierre = i + 1 < n && texto[i + 1] == '/'
        val inicioNombre = if (esCierre) i + 2 else i + 1
        var finNombre = inicioNombre
        while (finNombre < n && (texto[finNombre].isLetterOrDigit() || texto[finNombre] == '-' || texto[finNombre] == ':')) {
            finNombre++
        }
        if (finNombre == inicioNombre) {
            i++
            continue
        }
        val nombre = texto.substring(inicioNombre, finNombre).lowercase()
        val finTag = buscarFinTagHtml(texto, finNombre)
        if (finTag < 0) break

        if (esCierre) {
            val indiceMatch = pila.indexOfLast { it.first == nombre }
            if (indiceMatch >= 0) {
                while (pila.size - 1 > indiceMatch) {
                    pila.removeLast()
                }
                val (_, inicioAp, finAp) = pila.removeLast()
                resultado.add(EtiquetaHtml(inicioAp, finAp, i, finTag + 1))
            }
        } else {
            val autoCerrada = texto[finTag - 1] == '/' || nombre in ETIQUETAS_VACIAS_HTML
            if (autoCerrada) {
                resultado.add(EtiquetaHtml(i, finTag + 1, finTag + 1, finTag + 1))
            } else {
                pila.addLast(Triple(nombre, i, finTag + 1))
            }
        }
        i = finTag + 1
    }
    return resultado
}

private fun buscarFinTagHtml(texto: String, desde: Int): Int {
    var i = desde
    var enComilla: Char? = null
    val n = texto.length
    while (i < n) {
        val c = texto[i]
        if (enComilla != null) {
            if (c == '\\') {
                i += 2
                continue
            }
            if (c == enComilla) enComilla = null
        } else {
            if (c == '"' || c == '\'') enComilla = c
            else if (c == '>') return i
        }
        i++
    }
    return -1
}
