package pe.redactcode.aplicacion.datos.asistente.local

data class EstadoMemoria(
    val disponibleBytes: Long,
    val umbralBytes: Long,
    val memoriaBaja: Boolean
)

interface MedidorMemoria {
    fun estado(): EstadoMemoria
}
