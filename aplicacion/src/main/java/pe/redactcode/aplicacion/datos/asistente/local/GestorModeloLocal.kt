package pe.redactcode.aplicacion.datos.asistente.local

import android.content.ComponentCallbacks2
import android.content.Context
import android.content.res.Configuration
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.max
import kotlin.math.min

sealed interface EstadoModeloLocal {
    data object SinCargar : EstadoModeloLocal
    data object Cargando : EstadoModeloLocal
    data object Listo : EstadoModeloLocal
    data object Generando : EstadoModeloLocal
    data class Error(val mensaje: String) : EstadoModeloLocal
}

@OptIn(ExperimentalCoroutinesApi::class)
@Singleton
class GestorModeloLocal private constructor(
    private val motor: MotorLocal,
    private val almacen: AlmacenModeloLocal,
    private val medidorMemoria: MedidorMemoria,
    private val alcance: CoroutineScope,
    private val despachadorMotor: CoroutineDispatcher,
    aplicacion: Context?
) {
    @Inject
    constructor(
        motor: MotorLocal,
        almacen: AlmacenModeloLocal,
        medidorMemoria: MedidorMemoria,
        @ApplicationContext contexto: Context
    ) : this(
        motor = motor,
        almacen = almacen,
        medidorMemoria = medidorMemoria,
        alcance = CoroutineScope(SupervisorJob() + Dispatchers.Default),
        despachadorMotor = Dispatchers.IO.limitedParallelism(1),
        aplicacion = contexto.applicationContext
    )

    private val mutex = Mutex()
    private val _estado = MutableStateFlow<EstadoModeloLocal>(EstadoModeloLocal.SinCargar)
    val estado: StateFlow<EstadoModeloLocal> = _estado.asStateFlow()

    @Volatile
    private var trabajoInactividad: Job? = null

    private val observadorMemoria = object : ComponentCallbacks2 {
        override fun onTrimMemory(level: Int) {
            if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL) {
                liberar()
            }
        }

        override fun onConfigurationChanged(newConfig: Configuration) = Unit

        @Deprecated("Deprecated in Java")
        override fun onLowMemory() {
            liberar()
        }
    }

    init {
        almacen.registrarLiberador { liberar() }
        aplicacion?.registerComponentCallbacks(observadorMemoria)
    }

    fun generar(prompt: String, parametros: ParametrosGeneracion): Flow<String> = flow {
        mutex.withLock {
            trabajoInactividad?.cancel()
            trabajoInactividad = null
            var enGeneracion = false
            try {
                if (!motor.cargado) {
                    val info = almacen.modelo() ?: run {
                        val err = ErrorProveedorLocal.SinModelo()
                        _estado.value = EstadoModeloLocal.Error(err.message)
                        throw err
                    }
                    val memoria = medidorMemoria.estado()
                    val libreBytes = (memoria.disponibleBytes - memoria.umbralBytes).coerceAtLeast(0L)
                    val requeridaBytes = info.tamanoBytes + MARGEN_MEMORIA_BYTES
                    if (memoria.memoriaBaja || libreBytes < requeridaBytes) {
                        val libreMb = libreBytes / BYTES_POR_MB
                        val requeridaMb = (requeridaBytes + BYTES_POR_MB - 1L) / BYTES_POR_MB
                        val err = ErrorProveedorLocal.MemoriaInsuficiente(libreMb, requeridaMb)
                        _estado.value = EstadoModeloLocal.Error(err.message)
                        throw err
                    }
                    _estado.value = EstadoModeloLocal.Cargando
                    withContext(despachadorMotor) {
                        motor.cargar(info.archivo, CONTEXTO_TOKENS, calcularHilos())
                    }
                }
                _estado.value = EstadoModeloLocal.Generando
                enGeneracion = true
                motor.generar(prompt, parametros)
                    .flowOn(despachadorMotor)
                    .collect { emit(it) }
                enGeneracion = false
                _estado.value = if (motor.cargado) EstadoModeloLocal.Listo else EstadoModeloLocal.SinCargar
            } catch (e: CancellationException) {
                if (enGeneracion) {
                    withContext(NonCancellable) {
                        runCatching { motor.detener() }
                    }
                }
                _estado.value = if (motor.cargado) EstadoModeloLocal.Listo else EstadoModeloLocal.SinCargar
                throw e
            } catch (e: ErrorProveedorLocal) {
                _estado.value = EstadoModeloLocal.Error(e.message)
                throw e
            } catch (_: Throwable) {
                val err = ErrorProveedorLocal.FalloMotor()
                _estado.value = EstadoModeloLocal.Error(err.message)
                throw err
            } finally {
                if (motor.cargado) {
                    reiniciarTemporizadorInactividad()
                }
            }
        }
    }

    suspend fun detener() {
        motor.detener()
    }

    fun liberar() {
        trabajoInactividad?.cancel()
        trabajoInactividad = null
        if (mutex.tryLock()) {
            try {
                if (motor.cargado) {
                    motor.liberar()
                }
                _estado.value = EstadoModeloLocal.SinCargar
            } finally {
                mutex.unlock()
            }
        } else {
            alcance.launch {
                runCatching { motor.detener() }
                mutex.withLock {
                    if (motor.cargado) {
                        motor.liberar()
                    }
                    _estado.value = EstadoModeloLocal.SinCargar
                }
            }
        }
    }

    private fun reiniciarTemporizadorInactividad() {
        trabajoInactividad?.cancel()
        trabajoInactividad = alcance.launch {
            delay(TIEMPO_INACTIVIDAD_MS)
            mutex.withLock {
                if (motor.cargado) {
                    motor.liberar()
                }
                _estado.value = EstadoModeloLocal.SinCargar
            }
        }
    }

    private fun calcularHilos(): Int {
        val nucleos = Runtime.getRuntime().availableProcessors()
        return min(4, max(2, nucleos / 2))
    }

    companion object {
        const val CONTEXTO_TOKENS = 2048
        const val TIEMPO_INACTIVIDAD_MS = 120_000L
        private const val BYTES_POR_MB = 1024L * 1024L
        private const val MARGEN_MEMORIA_BYTES = 512L * BYTES_POR_MB

        fun paraPruebas(
            motor: MotorLocal,
            almacen: AlmacenModeloLocal,
            medidorMemoria: MedidorMemoria,
            alcance: CoroutineScope,
            despachadorMotor: CoroutineDispatcher
        ): GestorModeloLocal = GestorModeloLocal(
            motor = motor,
            almacen = almacen,
            medidorMemoria = medidorMemoria,
            alcance = alcance,
            despachadorMotor = despachadorMotor,
            aplicacion = null
        )
    }
}
