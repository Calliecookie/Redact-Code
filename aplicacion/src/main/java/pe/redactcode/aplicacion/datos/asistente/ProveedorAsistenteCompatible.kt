package pe.redactcode.aplicacion.datos.asistente

import pe.redactcode.nucleo.agentes.ProveedorCompatibleOpenAI

class ProveedorAsistenteCompatible(
    private val delegado: ProveedorCompatibleOpenAI,
    private val modelo: String
) : ProveedorAsistente {
    override val id = "compatible_openai"
    override val nombre get() = delegado.nombre
    override val requiereRed = true

    override suspend fun disponible(): Boolean = true

    override suspend fun enviar(solicitud: SolicitudAsistente): RespuestaAsistente =
        RespuestaAsistente(
            texto = delegado.completar(solicitud.sistema, solicitud.mensajes),
            modelo = modelo
        )
}
