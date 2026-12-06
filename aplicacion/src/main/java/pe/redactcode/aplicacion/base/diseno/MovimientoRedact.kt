package pe.redactcode.aplicacion.base.diseno

import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode

private val CurvaSuave = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

@Immutable
data class MovimientoRedact(
    val animaciones: Boolean,
    val reducirMovimiento: Boolean = false
) {
    fun <T> estandar(): FiniteAnimationSpec<T> = especificacion(1f, 380f)

    fun <T> suave(): FiniteAnimationSpec<T> = especificacion(0.86f, 260f)

    fun <T> rebote(): FiniteAnimationSpec<T> = especificacion(0.7f, 400f)

    fun <T> rapido(): FiniteAnimationSpec<T> = especificacion(1f, 1400f)

    fun <T> relleno(): FiniteAnimationSpec<T> = duracion(DURACION_RELLENO_MS, CurvaSuave)

    fun <T> conteo(): FiniteAnimationSpec<T> = duracion(DURACION_CONTEO_MS, CurvaSuave)

    fun <T> duracion(
        duracionMs: Int = DURACION_REDUCIDA_MS,
        aceleracion: Easing = FastOutSlowInEasing
    ): FiniteAnimationSpec<T> = when {
        !animaciones -> snap()
        reducirMovimiento -> tween(durationMillis = DURACION_REDUCIDA_MS)
        else -> tween(durationMillis = duracionMs, easing = aceleracion)
    }

    private fun <T> especificacion(amortiguacion: Float, rigidez: Float): FiniteAnimationSpec<T> = when {
        !animaciones -> snap()
        reducirMovimiento -> tween(durationMillis = DURACION_REDUCIDA_MS)
        else -> spring(dampingRatio = amortiguacion, stiffness = rigidez)
    }

    companion object {
        const val DURACION_REDUCIDA_MS = 150
        const val DURACION_RELLENO_MS = 600
        const val DURACION_CONTEO_MS = 500
    }
}

val LocalMovimientoRedact = staticCompositionLocalOf { MovimientoRedact(animaciones = true) }

@Composable
fun rememberMovimientoRedact(
    animaciones: Boolean,
    reducirMovimiento: Boolean = false
): MovimientoRedact {
    val escalaSistema = escalaAnimacionSistema()
    return remember(animaciones, escalaSistema, reducirMovimiento) {
        MovimientoRedact(
            animaciones = animaciones && escalaSistema > 0f,
            reducirMovimiento = reducirMovimiento
        )
    }
}

@Composable
private fun escalaAnimacionSistema(): Float {
    val contexto = LocalContext.current
    val enVistaPrevia = LocalInspectionMode.current
    val escala = remember(contexto) {
        mutableFloatStateOf(if (enVistaPrevia) 1f else leerEscalaAnimacion(contexto))
    }
    if (!enVistaPrevia) {
        DisposableEffect(contexto) {
            val resolutor = contexto.contentResolver
            val observador = object : ContentObserver(Handler(Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean) {
                    escala.floatValue = leerEscalaAnimacion(contexto)
                }
            }
            resolutor.registerContentObserver(
                Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE),
                false,
                observador
            )
            escala.floatValue = leerEscalaAnimacion(contexto)
            onDispose { resolutor.unregisterContentObserver(observador) }
        }
    }
    return escala.floatValue
}

private fun leerEscalaAnimacion(contexto: Context): Float =
    Settings.Global.getFloat(contexto.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
