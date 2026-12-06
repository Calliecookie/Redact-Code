package pe.redactcode.aplicacion.datos.asistente.local

import pe.redactcode.aplicacion.datos.asistente.PreparadorContexto
import pe.redactcode.nucleo.agentes.MensajeAgente
import kotlin.math.roundToInt

enum class NivelContexto {
    Normal,
    Cerca,
    Lleno
}

data class EstadoContexto(
    val usados: Int,
    val total: Int,
    val queda: Int,
    val porcentaje: Int,
    val nivel: NivelContexto
)

object ContadorContexto {
    const val UMBRAL_CERCA_PORCENTAJE = 70
    const val UMBRAL_LLENO_PORCENTAJE = 85

    fun calcular(
        instrucciones: String,
        resumen: String,
        turnos: List<MensajeAgente>,
        total: Int = GestorModeloLocal.CONTEXTO_TOKENS,
        reservaRespuesta: Int = ProveedorLocal.MAXIMO_TOKENS_RESPUESTA
    ): EstadoContexto {
        val totalSeguro = total.coerceAtLeast(1)
        val tokensInstrucciones = if (instrucciones.isBlank()) 0 else PreparadorContexto.estimarTokens(instrucciones)
        val tokensResumen = if (resumen.isBlank()) 0 else PreparadorContexto.estimarTokens(resumen)
        val tokensTurnos = turnos.sumOf {
            if (it.texto.isBlank()) 0 else PreparadorContexto.estimarTokens(it.texto)
        }
        val usadosBrutos = tokensInstrucciones + tokensResumen + tokensTurnos + reservaRespuesta.coerceAtLeast(0)
        val usados = usadosBrutos.coerceAtMost(totalSeguro)
        val queda = (totalSeguro - usadosBrutos).coerceAtLeast(0)
        val porcentaje = ((usadosBrutos.toDouble() * 100.0) / totalSeguro.toDouble())
            .roundToInt()
            .coerceIn(0, 100)
        val nivel = when {
            porcentaje >= UMBRAL_LLENO_PORCENTAJE -> NivelContexto.Lleno
            porcentaje >= UMBRAL_CERCA_PORCENTAJE -> NivelContexto.Cerca
            else -> NivelContexto.Normal
        }
        return EstadoContexto(
            usados = usados,
            total = totalSeguro,
            queda = queda,
            porcentaje = porcentaje,
            nivel = nivel
        )
    }

    fun formatearTexto(estado: EstadoContexto): String =
        "≈ ${formatearMiles(estado.usados)} / ${formatearMiles(estado.total)} · ${estado.porcentaje} %"

    fun descripcionAccesible(estado: EstadoContexto): String =
        "Contexto usado: ${estado.porcentaje} por ciento"

    private fun formatearMiles(valor: Int): String {
        val digitos = valor.toString()
        if (digitos.length <= 3) return digitos
        val resultado = StringBuilder(digitos.length + digitos.length / 3)
        for (i in digitos.indices) {
            if (i > 0 && (digitos.length - i) % 3 == 0) {
                resultado.append(' ')
            }
            resultado.append(digitos[i])
        }
        return resultado.toString()
    }
}
