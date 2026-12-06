package pe.redactcode.aplicacion.funcionalidades.ajustes

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import pe.redactcode.aplicacion.base.PerfilDispositivo
import pe.redactcode.aplicacion.datos.asistente.local.AlmacenConversaciones
import pe.redactcode.aplicacion.datos.asistente.local.AlmacenModeloLocal
import pe.redactcode.aplicacion.datos.asistente.local.ErrorProveedorLocal
import pe.redactcode.aplicacion.datos.asistente.local.EstadoMemoria
import pe.redactcode.aplicacion.datos.asistente.local.InfoModeloLocal
import pe.redactcode.aplicacion.datos.asistente.local.MedidorMemoria
import java.util.Locale
import javax.inject.Inject

data class EstadoRedactAI(
    val modelo: InfoModeloLocal? = null,
    val activo: Boolean = false,
    val escribirDirecto: Boolean = true,
    val importando: Boolean = false,
    val progresoImportacion: Float = 0f,
    val errorImportacion: String? = null,
    val resumenDispositivo: String = "",
    val memoriaLibreTexto: String = "",
    val conversacionesBorradas: Boolean = false
)

@HiltViewModel
class RedactAIViewModel private constructor(
    private val almacen: AlmacenModeloLocal,
    private val medidorMemoria: MedidorMemoria,
    private val almacenConversaciones: AlmacenConversaciones?,
    private val resumenDispositivo: String,
    private val despachadorIO: CoroutineDispatcher
) : ViewModel() {
    @Inject
    constructor(
        almacen: AlmacenModeloLocal,
        medidorMemoria: MedidorMemoria,
        almacenConversaciones: AlmacenConversaciones,
        @ApplicationContext contexto: Context
    ) : this(
        almacen = almacen,
        medidorMemoria = medidorMemoria,
        almacenConversaciones = almacenConversaciones,
        resumenDispositivo = PerfilDispositivo.obtener(contexto).resumen(),
        despachadorIO = Dispatchers.IO
    )

    constructor(
        almacen: AlmacenModeloLocal,
        medidorMemoria: MedidorMemoria,
        contexto: Context
    ) : this(
        almacen = almacen,
        medidorMemoria = medidorMemoria,
        almacenConversaciones = AlmacenConversaciones(contexto),
        resumenDispositivo = PerfilDispositivo.obtener(contexto).resumen(),
        despachadorIO = Dispatchers.IO
    )

    private val _estado = MutableStateFlow(EstadoRedactAI(resumenDispositivo = resumenDispositivo))
    val estado: StateFlow<EstadoRedactAI> = _estado.asStateFlow()
    private var trabajoImportacion: Job? = null
    @Volatile
    private var cancelacionSolicitada = false

    init {
        refrescarEstado()
    }

    fun refrescarEstado() {
        val modeloActual = almacen.modelo()
        val activoActual = modeloActual != null && almacen.activo()
        val memoriaTexto = formatearMemoriaLibre(medidorMemoria.estado())
        _estado.update {
            it.copy(
                modelo = modeloActual,
                activo = activoActual,
                escribirDirecto = almacen.escribirDirecto(),
                resumenDispositivo = resumenDispositivo,
                memoriaLibreTexto = memoriaTexto
            )
        }
    }

    fun importar(uri: Uri) {
        if (_estado.value.importando) return
        cancelacionSolicitada = false
        _estado.update {
            it.copy(
                importando = true,
                progresoImportacion = 0f,
                errorImportacion = null
            )
        }
        trabajoImportacion = viewModelScope.launch {
            try {
                val info = withContext(despachadorIO) {
                    almacen.importar(uri) { avance ->
                        if (cancelacionSolicitada || !isActive) throw CancellationException()
                        _estado.update { it.copy(progresoImportacion = avance.coerceIn(0f, 1f)) }
                    }
                }
                _estado.update {
                    it.copy(
                        modelo = info,
                        activo = almacen.activo(),
                        importando = false,
                        progresoImportacion = 1f,
                        errorImportacion = null
                    )
                }
            } catch (_: CancellationException) {
                _estado.update {
                    val modeloActual = almacen.modelo()
                    it.copy(
                        modelo = modeloActual,
                        activo = modeloActual != null && almacen.activo(),
                        importando = false,
                        progresoImportacion = 0f,
                        errorImportacion = null
                    )
                }
            } catch (e: ErrorProveedorLocal) {
                _estado.update {
                    val modeloActual = almacen.modelo()
                    it.copy(
                        modelo = modeloActual,
                        activo = modeloActual != null && almacen.activo(),
                        importando = false,
                        progresoImportacion = 0f,
                        errorImportacion = if (cancelacionSolicitada) null else e.message
                    )
                }
            } catch (t: Throwable) {
                _estado.update {
                    val modeloActual = almacen.modelo()
                    it.copy(
                        modelo = modeloActual,
                        activo = modeloActual != null && almacen.activo(),
                        importando = false,
                        progresoImportacion = 0f,
                        errorImportacion = if (cancelacionSolicitada) null else (t.message ?: "No se pudo importar el archivo GGUF")
                    )
                }
            } finally {
                _estado.update { it.copy(memoriaLibreTexto = formatearMemoriaLibre(medidorMemoria.estado())) }
            }
        }
    }

    fun cancelarImportacion() {
        cancelacionSolicitada = true
        trabajoImportacion?.cancel()
        val modeloActual = almacen.modelo()
        _estado.update {
            it.copy(
                modelo = modeloActual,
                activo = modeloActual != null && almacen.activo(),
                importando = false,
                progresoImportacion = 0f,
                errorImportacion = null
            )
        }
    }

    fun cambiarActivo(activo: Boolean) {
        if (_estado.value.importando) return
        if (activo && almacen.modelo() == null) return
        almacen.cambiarActivo(activo)
        _estado.update {
            it.copy(
                activo = almacen.modelo() != null && almacen.activo(),
                errorImportacion = null
            )
        }
    }

    fun cambiarEscribirDirecto(escribir: Boolean) {
        almacen.cambiarEscribirDirecto(escribir)
        _estado.update { it.copy(escribirDirecto = almacen.escribirDirecto()) }
    }

    fun eliminarModelo() {
        if (_estado.value.importando) return
        almacen.cambiarActivo(false)
        almacen.eliminar()
        _estado.update {
            it.copy(
                modelo = null,
                activo = false,
                errorImportacion = null,
                memoriaLibreTexto = formatearMemoriaLibre(medidorMemoria.estado())
            )
        }
    }

    fun borrarTodasLasConversaciones() {
        if (_estado.value.importando) return
        viewModelScope.launch {
            withContext(despachadorIO) {
                almacenConversaciones?.borrarTodas()
            }
            _estado.update { it.copy(conversacionesBorradas = true) }
        }
    }

    fun estadoModeloTexto(modelo: InfoModeloLocal?): String =
        if (modelo == null) "Sin modelo" else "${modelo.nombre} · ${formatearTamano(modelo.tamanoBytes)}"

    private fun formatearTamano(bytes: Long): String {
        val configuracion = Locale.forLanguageTag("es-PE")
        return when {
            bytes >= BYTES_POR_GB -> String.format(configuracion, "%.1f GB", bytes / BYTES_POR_GB.toDouble())
            bytes >= BYTES_POR_MB -> String.format(configuracion, "%.1f MB", bytes / BYTES_POR_MB.toDouble())
            bytes > 0L -> "< 1 MB"
            else -> "0 MB"
        }
    }

    private fun formatearMemoriaLibre(memoria: EstadoMemoria): String {
        val configuracion = Locale.forLanguageTag("es-PE")
        val libreMb = (memoria.disponibleBytes / BYTES_POR_MB).coerceAtLeast(0L)
        val base = if (libreMb >= 1024L) {
            String.format(configuracion, "%.1f GB (%d MB)", libreMb / 1024.0, libreMb)
        } else {
            "$libreMb MB"
        }
        return if (memoria.memoriaBaja) "$base · memoria baja" else base
    }

    companion object {
        private const val BYTES_POR_MB = 1024L * 1024L
        private const val BYTES_POR_GB = 1024L * 1024L * 1024L

        fun paraPruebas(
            almacen: AlmacenModeloLocal,
            medidorMemoria: MedidorMemoria,
            resumenDispositivo: String = "8 GB · arm64-v8a · páginas de 4 KB · Android 15",
            despachadorIO: CoroutineDispatcher = Dispatchers.IO,
            almacenConversaciones: AlmacenConversaciones? = null
        ): RedactAIViewModel = RedactAIViewModel(
            almacen = almacen,
            medidorMemoria = medidorMemoria,
            almacenConversaciones = almacenConversaciones,
            resumenDispositivo = resumenDispositivo,
            despachadorIO = despachadorIO
        )
    }
}
