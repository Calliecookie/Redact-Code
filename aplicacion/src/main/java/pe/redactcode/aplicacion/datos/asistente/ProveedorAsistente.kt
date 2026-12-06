package pe.redactcode.aplicacion.datos.asistente

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import pe.redactcode.nucleo.agentes.MensajeAgente
import pe.redactcode.nucleo.agentes.PermisosAgente

data class SolicitudAsistente(
    val sistema: String,
    val mensajes: List<MensajeAgente>,
    val maxTokens: Long = 8000L,
    val tiempoEsperaSegundos: Long = 120L,
    val rechazarEnMaximoTokens: Boolean = false
)

data class RespuestaAsistente(
    val texto: String,
    val modelo: String
)

interface ProveedorAsistente {
    val id: String
    val nombre: String
    val requiereRed: Boolean
    suspend fun disponible(): Boolean
    suspend fun enviar(solicitud: SolicitudAsistente): RespuestaAsistente
    fun enviarFlujo(solicitud: SolicitudAsistente): Flow<String> = flow {
        emit(enviar(solicitud).texto)
    }
}

data class EstadoProveedorAsistente(
    val proveedor: ProveedorAsistente?,
    val motivo: String?,
    val nombreVisible: String = proveedor?.nombre.orEmpty()
)

interface FabricaAsistente {
    suspend fun obtener(): EstadoProveedorAsistente
    suspend fun permisos(): PermisosAgente
}
