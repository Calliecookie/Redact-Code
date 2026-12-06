package pe.redactcode.aplicacion.datos.asistente.local

import pe.redactcode.nucleo.agentes.MensajeAgente

object PlantillaChatQwen {
    val PARADAS: List<String> = listOf("<|im_end|>", "<|endoftext|>")

    fun formatear(sistema: String, mensajes: List<MensajeAgente>): String = buildString {
        if (sistema.isNotBlank()) {
            append("<|im_start|>system\n")
            append(sistema.trim())
            append("<|im_end|>\n")
        }
        for (mensaje in mensajes) {
            val rol = if (mensaje.rol == MensajeAgente.ASISTENTE) "assistant" else "user"
            append("<|im_start|>")
            append(rol)
            append('\n')
            append(mensaje.texto.trim())
            append("<|im_end|>\n")
        }
        append("<|im_start|>assistant\n")
    }
}
