package pe.redactcode.aplicacion.datos.asistente.local

sealed class ErrorProveedorLocal(override val message: String) : Exception(message) {
    class SinModelo(
        mensaje: String = "No hay un modelo local importado"
    ) : ErrorProveedorLocal(mensaje)

    class MemoriaInsuficiente(
        val libreMb: Long,
        val requeridaMb: Long
    ) : ErrorProveedorLocal(
        "No hay memoria libre suficiente (libre $libreMb MB, hace falta $requeridaMb MB). Cierra otras apps e inténtalo de nuevo"
    )

    class ArchivoNoValido(
        mensaje: String = "El archivo no es un modelo GGUF válido"
    ) : ErrorProveedorLocal(mensaje)

    class FalloMotor(
        mensaje: String = "El motor local no pudo completar la solicitud"
    ) : ErrorProveedorLocal(mensaje)
}
