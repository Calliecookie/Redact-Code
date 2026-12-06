package pe.redactcode.aplicacion.datos.asistente.local

import kotlinx.coroutines.flow.Flow
import java.io.File

data class ParametrosGeneracion(
    val maximoTokens: Int = 320,
    val temperatura: Double = 0.2,
    val topP: Double = 0.9,
    val topK: Int = 40,
    val penalizacionRepeticion: Double = 1.1,
    val paradas: List<String> = listOf("<|im_end|>", "<|endoftext|>")
)

interface MotorLocal {
    val cargado: Boolean
    suspend fun cargar(archivo: File, contextoTokens: Int, hilos: Int)
    fun generar(prompt: String, parametros: ParametrosGeneracion): Flow<String>
    suspend fun detener()
    fun liberar()
}
