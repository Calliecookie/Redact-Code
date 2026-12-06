package pe.redactcode.aplicacion.datos.asistente.local

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.transformWhile
import pe.redactcode.aplicacion.datos.asistente.ProveedorAsistente
import pe.redactcode.aplicacion.datos.asistente.RespuestaAsistente
import pe.redactcode.aplicacion.datos.asistente.SolicitudAsistente
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.min

@Singleton
class ProveedorLocal @Inject constructor(
    private val gestor: GestorModeloLocal,
    private val almacen: AlmacenModeloLocal
) : ProveedorAsistente {
    override val id: String = ID_LOCAL
    override val nombre: String = NOMBRE_VISIBLE
    override val requiereRed: Boolean = false

    override suspend fun disponible(): Boolean = almacen.activo() && almacen.modelo() != null

    override suspend fun enviar(solicitud: SolicitudAsistente): RespuestaAsistente {
        val acumulado = StringBuilder()
        enviarFlujo(solicitud).collect { fragmento ->
            acumulado.append(fragmento)
        }
        val texto = acumulado.toString().trim()
        if (texto.isEmpty()) {
            throw ErrorProveedorLocal.FalloMotor("El modelo local no devolvió respuesta")
        }
        val nombreModelo = almacen.modelo()?.nombre
            ?.replace(Regex("\\.gguf$", RegexOption.IGNORE_CASE), "")
            ?: NOMBRE_VISIBLE
        return RespuestaAsistente(texto = texto, modelo = nombreModelo)
    }

    override fun enviarFlujo(solicitud: SolicitudAsistente): Flow<String> = flow {
        if (!almacen.activo() || almacen.modelo() == null) {
            throw ErrorProveedorLocal.SinModelo()
        }
        val prompt = PlantillaChatQwen.formatear(solicitud.sistema, solicitud.mensajes)
        val limiteTokens = min(solicitud.maxTokens, MAXIMO_TOKENS_RESPUESTA.toLong()).toInt().coerceAtLeast(1)
        val parametros = ParametrosGeneracion(
            maximoTokens = limiteTokens,
            temperatura = TEMPERATURA,
            topP = TOP_P,
            topK = TOP_K,
            penalizacionRepeticion = PENALIZACION_REPETICION,
            paradas = PlantillaChatQwen.PARADAS
        )
        var caracteresEmitidos = 0
        gestor.generar(prompt, parametros)
            .transformWhile { fragmento ->
                if (fragmento.isEmpty()) return@transformWhile true
                val restante = MAXIMO_CARACTERES_RESPUESTA - caracteresEmitidos
                if (restante <= 0) {
                    false
                } else if (fragmento.length < restante) {
                    emit(fragmento)
                    caracteresEmitidos += fragmento.length
                    true
                } else {
                    emit(fragmento.substring(0, restante))
                    caracteresEmitidos += restante
                    false
                }
            }
            .collect { emit(it) }
    }

    companion object {
        const val ID_LOCAL = "local"
        const val NOMBRE_VISIBLE = "Redact AI"
        const val MAXIMO_TOKENS_RESPUESTA = 320
        const val MAXIMO_CARACTERES_RESPUESTA = 2000
        const val TEMPERATURA = 0.2
        const val TOP_P = 0.9
        const val TOP_K = 40
        const val PENALIZACION_REPETICION = 1.1
    }
}
