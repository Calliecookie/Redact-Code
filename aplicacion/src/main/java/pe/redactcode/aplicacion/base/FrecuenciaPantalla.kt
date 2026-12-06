package pe.redactcode.aplicacion.base

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Display
import android.view.View
import android.view.Window
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import pe.redactcode.aplicacion.base.preferencias.FrecuenciaPantalla
import pe.redactcode.aplicacion.base.preferencias.RepositorioPreferencias
import java.util.WeakHashMap
import kotlin.math.abs
import kotlin.math.roundToInt

private const val FRECUENCIA_SESENTA_HZ = 60f
private const val TOLERANCIA_SESENTA_HZ = 1.5f
internal const val RETRASO_REPOSO_FRECUENCIA_MS = 2_000L

data class ModoPantalla(
    val id: Int,
    val anchoPx: Int,
    val altoPx: Int,
    val frecuenciaHz: Float
)

fun Display.Mode.aModoPantalla(): ModoPantalla = ModoPantalla(
    id = modeId,
    anchoPx = physicalWidth,
    altoPx = physicalHeight,
    frecuenciaHz = refreshRate
)

fun elegirModoPantalla(
    frecuencia: FrecuenciaPantalla,
    modoActual: ModoPantalla?,
    modosDisponibles: List<ModoPantalla>
): ModoPantalla? {
    if (frecuencia == FrecuenciaPantalla.AHORRO || modoActual == null) return null
    val mismosPixeles = modosDisponibles.filter {
        it.anchoPx == modoActual.anchoPx && it.altoPx == modoActual.altoPx
    }
    if (mismosPixeles.isEmpty()) return null
    return when (frecuencia) {
        FrecuenciaPantalla.MAXIMA -> mismosPixeles.maxWithOrNull(
            compareBy<ModoPantalla> { it.frecuenciaHz }.thenBy { it.id == modoActual.id }
        )
        FrecuenciaPantalla.SESENTA -> mismosPixeles
            .filter { abs(it.frecuenciaHz - FRECUENCIA_SESENTA_HZ) <= TOLERANCIA_SESENTA_HZ }
            .minWithOrNull(
                compareBy<ModoPantalla> { abs(it.frecuenciaHz - FRECUENCIA_SESENTA_HZ) }
                    .thenByDescending { it.id == modoActual.id }
            )
        FrecuenciaPantalla.AHORRO -> null
    }
}

fun frecuenciaMaximaHz(modoActual: ModoPantalla?, modosDisponibles: List<ModoPantalla>): Int {
    val candidatos = if (modoActual != null) {
        modosDisponibles.filter { it.anchoPx == modoActual.anchoPx && it.altoPx == modoActual.altoPx }
    } else {
        modosDisponibles
    }
    val maxima = candidatos.maxOfOrNull { it.frecuenciaHz } ?: modoActual?.frecuenciaHz ?: FRECUENCIA_SESENTA_HZ
    return maxima.roundToInt().coerceAtLeast(FRECUENCIA_SESENTA_HZ.toInt())
}

fun descripcionFrecuenciaPantalla(maximaHz: Int): String =
    if (maximaHz <= FRECUENCIA_SESENTA_HZ.toInt()) {
        "Esta pantalla solo ofrece 60 Hz"
    } else {
        "Esta pantalla llega a $maximaHz Hz"
    }

private tailrec fun Context.buscarActividad(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.buscarActividad()
    else -> null
}

fun obtenerDisplayActual(contexto: Context): Display? {
    val actividad = contexto.buscarActividad()
    if (actividad != null) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching { actividad.display }.getOrNull()?.let { return it }
        }
        @Suppress("DEPRECATION")
        actividad.windowManager?.defaultDisplay?.let { return it }
    }
    val gestor = contexto.getSystemService(DisplayManager::class.java)
    return gestor?.getDisplay(Display.DEFAULT_DISPLAY)
}

fun frecuenciaMaximaContexto(contexto: Context): Int {
    val pantalla = obtenerDisplayActual(contexto) ?: return FRECUENCIA_SESENTA_HZ.toInt()
    val modoActual = pantalla.mode?.aModoPantalla()
    val modos = pantalla.supportedModes?.map { it.aModoPantalla() }.orEmpty()
    return frecuenciaMaximaHz(modoActual, modos)
}

fun descripcionFrecuenciaContexto(contexto: Context): String =
    descripcionFrecuenciaPantalla(frecuenciaMaximaContexto(contexto))

fun aplicarFrecuenciaEnVentana(ventana: Window, pantalla: Display, frecuencia: FrecuenciaPantalla) {
    val modoActual = pantalla.mode?.aModoPantalla()
    val modos = pantalla.supportedModes?.map { it.aModoPantalla() }.orEmpty()
    val elegido = elegirModoPantalla(frecuencia, modoActual, modos)
    val atributos = ventana.attributes
    val cambiado = if (Build.VERSION.SDK_INT > Build.VERSION_CODES.Q) {
        val objetivoId = elegido?.id ?: 0
        if (atributos.preferredDisplayModeId != objetivoId) {
            atributos.preferredDisplayModeId = objetivoId
            true
        } else {
            false
        }
    } else {
        val objetivoHz = elegido?.frecuenciaHz ?: 0f
        @Suppress("DEPRECATION")
        if (atributos.preferredRefreshRate != objetivoHz) {
            @Suppress("DEPRECATION")
            atributos.preferredRefreshRate = objetivoHz
            true
        } else {
            false
        }
    }
    if (cambiado) {
        ventana.attributes = atributos
    }
}

private fun aplicarFrecuenciaEnVista(vista: View, contexto: Context, frecuencia: FrecuenciaPantalla) {
    val actividad = vista.context.buscarActividad() ?: contexto.buscarActividad() ?: return
    val ventana = actividad.window ?: return
    val pantalla = (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        runCatching { actividad.display }.getOrNull()
    } else {
        null
    }) ?: vista.display ?: obtenerDisplayActual(contexto) ?: return
    aplicarFrecuenciaEnVentana(ventana, pantalla, frecuencia)
}

internal interface ProgramadorFrecuencia {
    fun programar(retrasoMs: Long, accion: () -> Unit)
    fun cancelar()
}

internal class ProgramadorHandlerFrecuencia(
    private val handler: Handler = Handler(Looper.getMainLooper())
) : ProgramadorFrecuencia {
    private var pendiente: Runnable? = null

    override fun programar(retrasoMs: Long, accion: () -> Unit) {
        cancelar()
        val tarea = Runnable {
            pendiente = null
            accion()
        }
        pendiente = tarea
        handler.postDelayed(tarea, retrasoMs)
    }

    override fun cancelar() {
        pendiente?.let { handler.removeCallbacks(it) }
        pendiente = null
    }
}

internal class ControladorFrecuenciaPantalla(
    private val programador: ProgramadorFrecuencia = ProgramadorHandlerFrecuencia(),
    private val retrasoReposoMs: Long = RETRASO_REPOSO_FRECUENCIA_MS,
    private val aplicarModo: (FrecuenciaPantalla) -> Unit
) {
    var frecuencia: FrecuenciaPantalla = FrecuenciaPantalla.AHORRO
        private set
    var modoAltoActivo: Boolean = false
        private set

    fun actualizarFrecuencia(nueva: FrecuenciaPantalla) {
        frecuencia = nueva
        if (nueva == FrecuenciaPantalla.MAXIMA) {
            activarTemporalmente()
        } else {
            programador.cancelar()
            modoAltoActivo = false
            aplicarModo(nueva)
        }
    }

    fun alTocar() {
        if (frecuencia != FrecuenciaPantalla.MAXIMA) return
        activarTemporalmente()
    }

    fun alPausar() {
        programador.cancelar()
        if (frecuencia == FrecuenciaPantalla.MAXIMA && modoAltoActivo) {
            modoAltoActivo = false
            aplicarModo(FrecuenciaPantalla.AHORRO)
        } else {
            modoAltoActivo = false
        }
    }

    fun liberar() {
        programador.cancelar()
        modoAltoActivo = false
    }

    private fun activarTemporalmente() {
        if (!modoAltoActivo) {
            modoAltoActivo = true
            aplicarModo(FrecuenciaPantalla.MAXIMA)
        }
        programador.programar(retrasoReposoMs) {
            modoAltoActivo = false
            if (frecuencia == FrecuenciaPantalla.MAXIMA) {
                aplicarModo(FrecuenciaPantalla.AHORRO)
            }
        }
    }
}

private val controladoresPorActividad = WeakHashMap<Activity, ControladorFrecuenciaPantalla>()

fun notificarToqueFrecuencia(actividad: Activity) {
    controladoresPorActividad[actividad]?.alTocar()
}

@EntryPoint
@InstallIn(SingletonComponent::class)
internal interface PuntoEntradaFrecuencia {
    fun repositorioPreferencias(): RepositorioPreferencias
}

@Composable
fun AplicarFrecuenciaPantalla() {
    val contexto = LocalContext.current
    val vista = LocalView.current
    val cicloVida = LocalLifecycleOwner.current
    val repositorio = remember(contexto) {
        runCatching {
            EntryPointAccessors.fromApplication(
                contexto.applicationContext,
                PuntoEntradaFrecuencia::class.java
            ).repositorioPreferencias()
        }.getOrNull()
    } ?: return
    val flujoFrecuencia = remember(repositorio) {
        repositorio.preferencias.map { it.frecuenciaPantalla }.distinctUntilChanged()
    }
    val frecuencia by flujoFrecuencia.collectAsStateWithLifecycle(initialValue = null)
    val actividad = remember(vista, contexto) {
        vista.context.buscarActividad() ?: contexto.buscarActividad()
    }
    val controlador = remember(actividad, vista, contexto) {
        ControladorFrecuenciaPantalla { objetivo ->
            aplicarFrecuenciaEnVista(vista, contexto, objetivo)
        }
    }
    val controladorActual = rememberUpdatedState(controlador)
    val frecuenciaActual = rememberUpdatedState(frecuencia)

    LaunchedEffect(frecuencia, controlador) {
        val valor = frecuencia ?: return@LaunchedEffect
        controlador.actualizarFrecuencia(valor)
    }

    DisposableEffect(cicloVida, actividad, controlador) {
        if (actividad != null) {
            controladoresPorActividad[actividad] = controlador
        }
        val observador = LifecycleEventObserver { _, evento ->
            when (evento) {
                Lifecycle.Event.ON_RESUME -> {
                    val valor = frecuenciaActual.value ?: return@LifecycleEventObserver
                    controladorActual.value.actualizarFrecuencia(valor)
                }
                Lifecycle.Event.ON_PAUSE -> controladorActual.value.alPausar()
                else -> Unit
            }
        }
        cicloVida.lifecycle.addObserver(observador)
        onDispose {
            cicloVida.lifecycle.removeObserver(observador)
            if (actividad != null && controladoresPorActividad[actividad] === controlador) {
                controladoresPorActividad.remove(actividad)
            }
            controlador.liberar()
        }
    }
}
