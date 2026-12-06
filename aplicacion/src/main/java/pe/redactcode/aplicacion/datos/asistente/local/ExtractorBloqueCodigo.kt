package pe.redactcode.aplicacion.datos.asistente.local

object ExtractorBloqueCodigo {
    private const val DELIMITADOR = "```"

    fun extraer(respuesta: String): String? {
        val inicio = respuesta.indexOf(DELIMITADOR)
        if (inicio < 0) return null
        val contenidoInicio = inicio + DELIMITADOR.length
        val fin = respuesta.indexOf(DELIMITADOR, contenidoInicio)
        if (fin < 0) return null
        val crudo = respuesta.substring(contenidoInicio, fin)
        val cuerpo = if ('\n' in crudo) crudo.substringAfter('\n') else crudo
        val limpio = cuerpo.replace("\r\n", "\n").trim('\r', '\n')
        return limpio.takeIf { it.isNotBlank() }
    }
}
