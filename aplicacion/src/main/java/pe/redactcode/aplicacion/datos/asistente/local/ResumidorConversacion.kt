package pe.redactcode.aplicacion.datos.asistente.local

import pe.redactcode.nucleo.agentes.MensajeAgente

object ResumidorConversacion {
    private const val MAXIMO_LINEAS = 5
    const val MAXIMO_LINEAS_COMPACTADO = 8
    private const val MAXIMO_CARACTERES_POR_LINEA = 160

    fun resumir(historial: List<MensajeAgente>, maximoLineas: Int = MAXIMO_LINEAS): String {
        if (historial.isEmpty() || maximoLineas <= 0) return ""
        return formatearLineas(historial, emptyMap()).takeLast(maximoLineas).joinToString("\n")
    }

    fun resumirConEscrituras(
        historial: List<MensajeAgente>,
        archivosEscritos: Map<Int, String> = emptyMap(),
        resumenPrevio: String = "",
        maximoLineas: Int = MAXIMO_LINEAS_COMPACTADO
    ): String {
        if (maximoLineas <= 0) return ""
        val previas = resumenPrevio.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        val nuevas = formatearLineas(historial, archivosEscritos)
        return (previas + nuevas).takeLast(maximoLineas).joinToString("\n")
    }

    private fun formatearLineas(
        historial: List<MensajeAgente>,
        archivosEscritos: Map<Int, String>
    ): List<String> = historial.mapIndexedNotNull { indice, mensaje ->
        val limpio = mensaje.texto.replace(Regex("\\s+"), " ").trim()
        val archivo = archivosEscritos[indice]?.takeIf { it.isNotBlank() }
        if (limpio.isEmpty() && archivo == null) {
            null
        } else {
            val prefijo = if (mensaje.rol == MensajeAgente.ASISTENTE) "Asistente: " else "Usuario: "
            val marcaEscritura = if (archivo != null) " · Código escrito en $archivo" else ""
            val limiteTexto = (MAXIMO_CARACTERES_POR_LINEA - prefijo.length - marcaEscritura.length).coerceAtLeast(16)
            val cuerpo = if (limpio.length > limiteTexto) {
                limpio.take((limiteTexto - 3).coerceAtLeast(1)) + "..."
            } else {
                limpio
            }
            prefijo + cuerpo + marcaEscritura
        }
    }
}
