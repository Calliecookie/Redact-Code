package pe.redactcode.aplicacion.datos.asistente.local

import android.content.Context
import android.net.Uri
import android.os.ParcelFileDescriptor
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import org.nehuatl.llamacpp.LlamaAndroid
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MotorLlamaCpp private constructor(
    private val contexto: Context,
    private val abrirDescriptor: (File) -> Int,
    private val iniciarMotor: ((Map<String, Any>, (String) -> Unit) -> Map<String, Any>?)?
) : MotorLocal {
    @Inject
    constructor(@ApplicationContext contexto: Context) : this(
        contexto = contexto,
        abrirDescriptor = { archivo ->
            ParcelFileDescriptor.open(archivo, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                pfd.detachFd()
            }
        },
        iniciarMotor = null
    )

    private val llama by lazy { LlamaAndroid(contexto.contentResolver) }
    private val receptorTokens = AtomicReference<((String) -> Unit)?>(null)

    @Volatile
    private var idContexto: Int? = null

    override val cargado: Boolean
        get() = idContexto != null

    override suspend fun cargar(archivo: File, contextoTokens: Int, hilos: Int) {
        if (!archivo.exists() || !archivo.isFile) {
            throw ErrorProveedorLocal.ArchivoNoValido("No se encontró el archivo del modelo")
        }
        liberar()
        val uriModelo = Uri.fromFile(archivo).toString()
        val descriptor = try {
            abrirDescriptor(archivo)
        } catch (_: Throwable) {
            throw ErrorProveedorLocal.ArchivoNoValido("No se pudo abrir el archivo del modelo")
        }
        val parametros = parametrosCarga(uriModelo, descriptor, contextoTokens, hilos)
        val resultado = try {
            if (iniciarMotor != null) {
                iniciarMotor.invoke(parametros) { token ->
                    receptorTokens.get()?.invoke(token)
                }
            } else {
                llama.startEngine(parametros) { token ->
                    receptorTokens.get()?.invoke(token)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: IllegalArgumentException) {
            throw ErrorProveedorLocal.ArchivoNoValido("El archivo no es un modelo GGUF válido")
        } catch (_: Throwable) {
            throw ErrorProveedorLocal.FalloMotor("No se pudo iniciar el motor local")
        }
        idContexto = extraerIdContexto(resultado)
    }

    override fun generar(prompt: String, parametros: ParametrosGeneracion): Flow<String> = callbackFlow {
        val id = idContexto ?: throw ErrorProveedorLocal.SinModelo()
        val completado = AtomicBoolean(false)
        val recibioPartes = AtomicBoolean(false)
        receptorTokens.set { fragmento ->
            if (fragmento.isNotEmpty()) {
                recibioPartes.set(true)
                trySend(fragmento)
            }
        }
        val mapaParametros = mapOf(
            "prompt" to prompt,
            "n_predict" to parametros.maximoTokens,
            "temperature" to parametros.temperatura,
            "top_k" to parametros.topK,
            "top_p" to parametros.topP,
            "penalty_repeat" to parametros.penalizacionRepeticion,
            "stop" to parametros.paradas,
            "emit_partial_completion" to true
        )
        launch {
            try {
                val resultado = llama.launchCompletion(id, mapaParametros)
                if (resultado == null) {
                    close(ErrorProveedorLocal.FalloMotor("El motor local no pudo generar la respuesta"))
                } else {
                    val error = resultado["error"] as? String
                    if (!error.isNullOrBlank()) {
                        close(ErrorProveedorLocal.FalloMotor("El motor local no pudo generar la respuesta"))
                    } else {
                        if (!recibioPartes.get()) {
                            val textoCompleto = resultado["text"] as? String
                            if (!textoCompleto.isNullOrEmpty()) {
                                trySend(textoCompleto)
                            }
                        }
                        completado.set(true)
                        close()
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                close(ErrorProveedorLocal.FalloMotor("Ocurrió un fallo al generar la respuesta"))
            } finally {
                receptorTokens.set(null)
            }
        }
        awaitClose {
            receptorTokens.set(null)
            if (!completado.get()) {
                CoroutineScope(NonCancellable + Dispatchers.IO).launch {
                    runCatching { detener() }
                }
            }
        }
    }

    override suspend fun detener() {
        val id = idContexto ?: return
        runCatching { llama.stopCompletion(id) }
    }

    override fun liberar() {
        receptorTokens.set(null)
        val id = idContexto ?: return
        idContexto = null
        runCatching { llama.releaseContext(id) }
    }

    companion object {
        private const val TAMANO_LOTE = 512
        internal const val MENSAJE_FALLO_CARGA =
            "No se pudo cargar el modelo. Revisa que el archivo esté completo y que haya memoria libre."

        internal fun parametrosCarga(
            uriModelo: String,
            descriptor: Int,
            contextoTokens: Int,
            hilos: Int
        ): Map<String, Any> = mapOf(
            "model" to uriModelo,
            "model_fd" to descriptor,
            "n_ctx" to contextoTokens,
            "n_batch" to TAMANO_LOTE,
            "n_threads" to hilos,
            "n_gpu_layers" to 0,
            "use_mlock" to false,
            "use_mmap" to true
        )

        internal fun extraerIdContexto(resultado: Map<String, Any>?): Int =
            (resultado?.get("contextId") as? Number)?.toInt()
                ?: throw ErrorProveedorLocal.FalloMotor(MENSAJE_FALLO_CARGA)

        internal fun paraPruebas(
            contexto: Context,
            abrirDescriptor: (File) -> Int = { 42 },
            iniciarMotor: (Map<String, Any>, (String) -> Unit) -> Map<String, Any>?
        ): MotorLlamaCpp = MotorLlamaCpp(contexto, abrirDescriptor, iniciarMotor)
    }
}
