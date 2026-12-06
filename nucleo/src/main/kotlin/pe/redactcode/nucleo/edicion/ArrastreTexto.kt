package pe.redactcode.nucleo.edicion

import pe.redactcode.nucleo.modelo.Lenguaje

data class RangoTexto(val inicio: Int, val fin: Int) {
    val vacio: Boolean get() = inicio >= fin
    val longitud: Int get() = (fin - inicio).coerceAtLeast(0)
    fun contieneInclusivo(indice: Int): Boolean = !vacio && indice in inicio..fin
}

enum class ModoArrastreTexto { MOVER, COPIAR }

data class ResultadoMovimientoTexto(
    val texto: String,
    val seleccion: RangoTexto,
    val cancelado: Boolean
)

data class PlanEdicionArrastre(
    val texto: String,
    val seleccion: RangoTexto,
    val cancelado: Boolean,
    val rangoBorrar: RangoTexto?,
    val indiceInsertar: Int,
    val textoInsertar: String
)

fun calcularMovimiento(
    texto: String,
    origen: RangoTexto,
    destino: Int,
    modo: ModoArrastreTexto
): ResultadoMovimientoTexto {
    val inicio = origen.inicio.coerceIn(0, texto.length)
    val fin = origen.fin.coerceIn(inicio, texto.length)
    val dest = destino.coerceIn(0, texto.length)
    if (inicio == fin || dest in inicio..fin) {
        return ResultadoMovimientoTexto(texto, RangoTexto(inicio, fin), cancelado = true)
    }
    val fragmento = texto.substring(inicio, fin)
    return when (modo) {
        ModoArrastreTexto.COPIAR -> {
            val nuevo = buildString(texto.length + fragmento.length) {
                append(texto, 0, dest)
                append(fragmento)
                append(texto, dest, texto.length)
            }
            ResultadoMovimientoTexto(nuevo, RangoTexto(dest, dest + fragmento.length), cancelado = false)
        }
        ModoArrastreTexto.MOVER -> {
            if (dest < inicio) {
                val nuevo = buildString(texto.length) {
                    append(texto, 0, dest)
                    append(fragmento)
                    append(texto, dest, inicio)
                    append(texto, fin, texto.length)
                }
                ResultadoMovimientoTexto(nuevo, RangoTexto(dest, dest + fragmento.length), cancelado = false)
            } else {
                val nuevoInicio = dest - (fin - inicio)
                val nuevo = buildString(texto.length) {
                    append(texto, 0, inicio)
                    append(texto, fin, dest)
                    append(fragmento)
                    append(texto, dest, texto.length)
                }
                ResultadoMovimientoTexto(nuevo, RangoTexto(nuevoInicio, nuevoInicio + fragmento.length), cancelado = false)
            }
        }
    }
}

fun reajustarSangria(
    lineas: List<String>,
    nivelDestino: String,
    lenguaje: Lenguaje,
    anchoTab: Int = 4,
    usarTabuladores: Boolean? = null,
    lineaAnterior: String? = null
): List<String> {
    if (lineas.isEmpty()) return emptyList()
    val noVacias = lineas.filter { it.isNotBlank() }
    if (noVacias.isEmpty()) return lineas.map { "" }
    val tabSeguro = anchoTab.coerceAtLeast(1)
    val prefijoDestino = nivelDestino.takeWhile { it == ' ' || it == '\t' }
    val conTabuladores = usarTabuladores ?: when {
        prefijoDestino.contains('\t') -> true
        prefijoDestino.contains(' ') -> false
        lineaAnterior?.takeWhile { it == ' ' || it == '\t' }?.contains('\t') == true -> true
        else -> noVacias.any { it.startsWith('\t') }
    }
    val anchoDestino = anchoSangria(prefijoDestino, tabSeguro)
    val anchoBase = if (lineaAnterior != null && lineaAbreBloque(lineaAnterior, lenguaje)) {
        val anchoAnterior = anchoSangria(lineaAnterior.takeWhile { it == ' ' || it == '\t' }, tabSeguro)
        if (anchoDestino <= anchoAnterior) anchoAnterior + tabSeguro else anchoDestino
    } else {
        anchoDestino
    }
    val sangriaBase = formatearSangria(anchoBase, tabSeguro, conTabuladores)
    val minimoOrigen = noVacias.minOf { linea ->
        anchoSangria(linea.takeWhile { it == ' ' || it == '\t' }, tabSeguro)
    }
    return lineas.map { linea ->
        if (linea.isBlank()) {
            ""
        } else {
            val sangriaOriginal = linea.takeWhile { it == ' ' || it == '\t' }
            val contenido = linea.drop(sangriaOriginal.length)
            val anchoRelativo = (anchoSangria(sangriaOriginal, tabSeguro) - minimoOrigen).coerceAtLeast(0)
            val sangriaRelativa = formatearSangria(anchoRelativo, tabSeguro, conTabuladores)
            sangriaBase + sangriaRelativa + contenido
        }
    }
}

fun archivoUsaTabuladores(texto: String): Boolean? {
    var lineasConTabs = 0
    var lineasConEspacios = 0
    texto.lineSequence().forEach { linea ->
        if (linea.isNotBlank()) {
            when (linea.first()) {
                '\t' -> lineasConTabs++
                ' ' -> lineasConEspacios++
            }
        }
    }
    return when {
        lineasConTabs == 0 && lineasConEspacios == 0 -> null
        lineasConTabs >= lineasConEspacios -> true
        else -> false
    }
}

fun esSeleccionDeLineasCompletas(texto: String, origen: RangoTexto): Boolean {
    val inicio = origen.inicio.coerceIn(0, texto.length)
    val fin = origen.fin.coerceIn(inicio, texto.length)
    if (inicio == fin) return false
    val inicioLinea = inicioDeLinea(texto, inicio)
    val prefijoInicio = texto.substring(inicioLinea, inicio)
    if (prefijoInicio.any { it != ' ' && it != '\t' }) return false
    val terminaAlFinal = fin == texto.length || texto[fin] == '\n' || texto[fin - 1] == '\n'
    if (!terminaAlFinal) return false
    val fragmento = texto.substring(inicio, fin)
    return fragmento.contains('\n') || prefijoInicio.isEmpty()
}

fun planificarArrastreTexto(
    texto: String,
    origen: RangoTexto,
    destino: Int,
    modo: ModoArrastreTexto,
    lenguaje: Lenguaje,
    ajustarSangria: Boolean,
    anchoTab: Int = 4
): PlanEdicionArrastre {
    val inicio = origen.inicio.coerceIn(0, texto.length)
    val fin = origen.fin.coerceIn(inicio, texto.length)
    val dest = destino.coerceIn(0, texto.length)
    val rangoNormalizado = RangoTexto(inicio, fin)
    if (inicio == fin || dest in inicio..fin) {
        return PlanEdicionArrastre(texto, rangoNormalizado, true, null, dest, "")
    }
    if (!ajustarSangria || !esSeleccionDeLineasCompletas(texto, rangoNormalizado)) {
        val resultado = calcularMovimiento(texto, rangoNormalizado, dest, modo)
        val fragmento = texto.substring(inicio, fin)
        return PlanEdicionArrastre(
            texto = resultado.texto,
            seleccion = resultado.seleccion,
            cancelado = resultado.cancelado,
            rangoBorrar = if (modo == ModoArrastreTexto.MOVER) rangoNormalizado else null,
            indiceInsertar = dest,
            textoInsertar = fragmento
        )
    }

    val inicioLineaOrigen = inicioDeLinea(texto, inicio)
    val terminaConSalto = texto[fin - 1] == '\n'
    val finSinSalto = if (terminaConSalto) fin - 1 else fin
    val lineasOriginales = texto.substring(inicioLineaOrigen, finSinSalto).split('\n')

    val rangoBorrar = if (modo == ModoArrastreTexto.MOVER) {
        val finConSalto = if (!terminaConSalto && fin < texto.length && texto[fin] == '\n') fin + 1 else fin
        val inicioBorrar = if (finConSalto == texto.length && inicioLineaOrigen > 0 && texto[inicioLineaOrigen - 1] == '\n' && dest < inicioLineaOrigen - 1) {
            inicioLineaOrigen - 1
        } else {
            inicioLineaOrigen
        }
        RangoTexto(inicioBorrar, finConSalto)
    } else {
        null
    }

    val destInicioLinea = inicioDeLinea(texto, dest)
    val destFinLinea = finDeLinea(texto, dest)
    val lineaDestino = texto.substring(destInicioLinea, destFinLinea)
    val prefijoHastaDest = texto.substring(destInicioLinea, dest)
    val soloEspaciosAntes = prefijoHastaDest.all { it == ' ' || it == '\t' }
    val enFinalDeLineaNoVacia = lineaDestino.isNotBlank() && dest == destFinLinea

    val lineaAnteriorParaBloque = if (enFinalDeLineaNoVacia) {
        lineaDestino
    } else {
        lineaAnteriorNoVacia(texto, destInicioLinea)
    }
    val nivelDestino = when {
        enFinalDeLineaNoVacia -> lineaDestino.takeWhile { it == ' ' || it == '\t' }
        lineaDestino.isNotBlank() -> lineaDestino.takeWhile { it == ' ' || it == '\t' }
        prefijoHastaDest.isNotEmpty() -> prefijoHastaDest
        else -> lineaAnteriorParaBloque?.takeWhile { it == ' ' || it == '\t' }.orEmpty()
    }
    val usarTabs = archivoUsaTabuladores(texto)
    val lineasReajustadas = reajustarSangria(
        lineas = lineasOriginales,
        nivelDestino = nivelDestino,
        lenguaje = lenguaje,
        anchoTab = anchoTab,
        usarTabuladores = usarTabs,
        lineaAnterior = lineaAnteriorParaBloque
    )
    val bloque = lineasReajustadas.joinToString("\n")

    val indiceInsertar: Int
    val textoInsertar: String
    val desfaseSeleccionInicio: Int
    val longitudSeleccion: Int

    when {
        lineaDestino.isBlank() && soloEspaciosAntes && dest == destFinLinea -> {
            if (prefijoHastaDest.isNotEmpty() && bloque.startsWith(prefijoHastaDest)) {
                indiceInsertar = dest
                textoInsertar = bloque.removePrefix(prefijoHastaDest)
                desfaseSeleccionInicio = -prefijoHastaDest.length
                longitudSeleccion = bloque.length
            } else if (prefijoHastaDest.isEmpty()) {
                indiceInsertar = dest
                textoInsertar = bloque
                desfaseSeleccionInicio = 0
                longitudSeleccion = bloque.length
            } else {
                indiceInsertar = dest
                textoInsertar = "\n$bloque"
                desfaseSeleccionInicio = 1
                longitudSeleccion = bloque.length
            }
        }
        soloEspaciosAntes && (rangoBorrar == null || destInicioLinea !in rangoBorrar.inicio..rangoBorrar.fin) -> {
            indiceInsertar = destInicioLinea
            val necesitaSaltoFinal = lineaDestino.isNotEmpty() || terminaConSalto
            textoInsertar = if (necesitaSaltoFinal) "$bloque\n" else bloque
            desfaseSeleccionInicio = 0
            longitudSeleccion = bloque.length
        }
        enFinalDeLineaNoVacia -> {
            indiceInsertar = dest
            textoInsertar = "\n$bloque"
            desfaseSeleccionInicio = 1
            longitudSeleccion = bloque.length
        }
        else -> {
            indiceInsertar = dest
            textoInsertar = "\n$bloque\n"
            desfaseSeleccionInicio = 1
            longitudSeleccion = bloque.length
        }
    }

    if (rangoBorrar != null && indiceInsertar in rangoBorrar.inicio..rangoBorrar.fin) {
        return PlanEdicionArrastre(texto, rangoNormalizado, true, null, dest, "")
    }

    val nuevoTexto: String
    val inicioSeleccion: Int
    if (rangoBorrar == null) {
        nuevoTexto = buildString(texto.length + textoInsertar.length) {
            append(texto, 0, indiceInsertar)
            append(textoInsertar)
            append(texto, indiceInsertar, texto.length)
        }
        inicioSeleccion = (indiceInsertar + desfaseSeleccionInicio).coerceIn(0, nuevoTexto.length)
    } else if (indiceInsertar > rangoBorrar.fin) {
        val conInsercion = buildString(texto.length + textoInsertar.length) {
            append(texto, 0, indiceInsertar)
            append(textoInsertar)
            append(texto, indiceInsertar, texto.length)
        }
        nuevoTexto = buildString(conInsercion.length - rangoBorrar.longitud) {
            append(conInsercion, 0, rangoBorrar.inicio)
            append(conInsercion, rangoBorrar.fin, conInsercion.length)
        }
        inicioSeleccion = (indiceInsertar - rangoBorrar.longitud + desfaseSeleccionInicio).coerceIn(0, nuevoTexto.length)
    } else {
        val sinOrigen = buildString(texto.length - rangoBorrar.longitud) {
            append(texto, 0, rangoBorrar.inicio)
            append(texto, rangoBorrar.fin, texto.length)
        }
        nuevoTexto = buildString(sinOrigen.length + textoInsertar.length) {
            append(sinOrigen, 0, indiceInsertar)
            append(textoInsertar)
            append(sinOrigen, indiceInsertar, sinOrigen.length)
        }
        inicioSeleccion = (indiceInsertar + desfaseSeleccionInicio).coerceIn(0, nuevoTexto.length)
    }

    val finSeleccion = (inicioSeleccion + longitudSeleccion).coerceIn(inicioSeleccion, nuevoTexto.length)
    return PlanEdicionArrastre(
        texto = nuevoTexto,
        seleccion = RangoTexto(inicioSeleccion, finSeleccion),
        cancelado = false,
        rangoBorrar = rangoBorrar,
        indiceInsertar = indiceInsertar,
        textoInsertar = textoInsertar
    )
}

fun formatearVistaPreviaArrastre(texto: String, maxLineas: Int = 3): String {
    if (texto.isEmpty()) return ""
    val limite = maxLineas.coerceAtLeast(1)
    val sinSaltoFinal = texto.trimEnd('\n')
    val lineas = sinSaltoFinal.split('\n')
    val noVacias = lineas.filter { it.isNotBlank() }
    val sangriaMinima = if (noVacias.isEmpty()) 0 else noVacias.minOf { l ->
        l.takeWhile { it == ' ' || it == '\t' }.length
    }
    val normalizadas = lineas.map { l ->
        if (l.isBlank()) "" else l.drop(sangriaMinima.coerceAtMost(l.length))
    }
    return if (normalizadas.size <= limite) {
        normalizadas.joinToString("\n")
    } else {
        val recortadas = normalizadas.take(limite).toMutableList()
        recortadas[limite - 1] = recortadas[limite - 1].trimEnd() + "…"
        recortadas.joinToString("\n")
    }
}

private fun anchoSangria(prefijo: String, anchoTab: Int): Int {
    var ancho = 0
    for (c in prefijo) {
        ancho += if (c == '\t') anchoTab else 1
    }
    return ancho
}

private fun formatearSangria(ancho: Int, anchoTab: Int, conTabuladores: Boolean): String {
    if (ancho <= 0) return ""
    return if (conTabuladores) {
        "\t".repeat(ancho / anchoTab) + " ".repeat(ancho % anchoTab)
    } else {
        " ".repeat(ancho)
    }
}

private fun lineaAbreBloque(linea: String, lenguaje: Lenguaje): Boolean {
    val sinComentario = when (lenguaje) {
        Lenguaje.PYTHON -> linea.substringBefore('#')
        Lenguaje.JAVASCRIPT, Lenguaje.CSS -> linea.substringBefore("//")
        else -> linea
    }.trimEnd()
    return when (lenguaje) {
        Lenguaje.PYTHON -> sinComentario.endsWith(':')
        Lenguaje.JAVASCRIPT, Lenguaje.CSS, Lenguaje.JSON -> sinComentario.endsWith('{') || sinComentario.endsWith('[')
        else -> false
    }
}

private fun inicioDeLinea(texto: String, indice: Int): Int {
    if (indice <= 0) return 0
    val salto = texto.lastIndexOf('\n', indice - 1)
    return if (salto < 0) 0 else salto + 1
}

private fun finDeLinea(texto: String, indice: Int): Int {
    val salto = texto.indexOf('\n', indice)
    return if (salto < 0) texto.length else salto
}

private fun lineaAnteriorNoVacia(texto: String, inicioLineaActual: Int): String? {
    var fin = inicioLineaActual - 1
    while (fin >= 0) {
        val inicio = inicioDeLinea(texto, fin)
        val linea = texto.substring(inicio, fin)
        if (linea.isNotBlank()) return linea
        fin = inicio - 1
    }
    return null
}
