package pe.redactcode.aplicacion.base.diseno

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt

val LocalAlcanceCompartido = compositionLocalOf<SharedTransitionScope?> { null }

val LocalAlcanceAnimado = compositionLocalOf<AnimatedVisibilityScope?> { null }

@Immutable
class ParTransicionRedact(val entra: EnterTransition, val sale: ExitTransition)

@Immutable
class TransicionesRedact(movimiento: MovimientoRedact) {
    val empujar: ParTransicionRedact = when {
        !movimiento.animaciones -> ParTransicionRedact(EnterTransition.None, ExitTransition.None)
        movimiento.reducirMovimiento -> ParTransicionRedact(
            entra = fadeIn(movimiento.duracion()),
            sale = fadeOut(movimiento.duracion())
        )
        else -> ParTransicionRedact(
            entra = slideInHorizontally(movimiento.estandar<IntOffset>()) { it },
            sale = slideOutHorizontally(movimiento.estandar<IntOffset>()) { -(it * DESPLAZAMIENTO_FONDO).roundToInt() }
        )
    }

    val volver: ParTransicionRedact = when {
        !movimiento.animaciones -> ParTransicionRedact(EnterTransition.None, ExitTransition.None)
        movimiento.reducirMovimiento -> ParTransicionRedact(
            entra = fadeIn(movimiento.duracion()),
            sale = fadeOut(movimiento.duracion())
        )
        else -> ParTransicionRedact(
            entra = slideInHorizontally(movimiento.estandar<IntOffset>()) { -(it * DESPLAZAMIENTO_FONDO).roundToInt() },
            sale = slideOutHorizontally(movimiento.estandar<IntOffset>()) { it }
        )
    }

    val hojaEntrar: EnterTransition = when {
        !movimiento.animaciones -> EnterTransition.None
        movimiento.reducirMovimiento -> fadeIn(movimiento.duracion())
        else -> slideInVertically(movimiento.suave<IntOffset>()) { it }
    }

    val hojaSalir: ExitTransition = when {
        !movimiento.animaciones -> ExitTransition.None
        movimiento.reducirMovimiento -> fadeOut(movimiento.duracion())
        else -> slideOutVertically(movimiento.suave<IntOffset>()) { it }
    }

    val aparecer: EnterTransition = when {
        !movimiento.animaciones -> EnterTransition.None
        movimiento.reducirMovimiento -> fadeIn(movimiento.duracion())
        else -> fadeIn(movimiento.estandar()) + scaleIn(movimiento.estandar(), initialScale = ESCALA_APARECER)
    }

    val desaparecer: ExitTransition = when {
        !movimiento.animaciones -> ExitTransition.None
        movimiento.reducirMovimiento -> fadeOut(movimiento.duracion())
        else -> fadeOut(movimiento.estandar()) + scaleOut(movimiento.estandar(), targetScale = ESCALA_APARECER)
    }

    companion object {
        const val DESPLAZAMIENTO_FONDO = 0.3f
        const val ESCALA_APARECER = 0.97f
        const val FACTOR_VELO = 0.5f
    }
}

@Composable
fun rememberTransicionesRedact(): TransicionesRedact {
    val movimiento = Redact.movimiento
    return remember(movimiento) { TransicionesRedact(movimiento) }
}

@Composable
fun Modifier.veloDeNavegacion(cubierta: Boolean): Modifier {
    val movimiento = Redact.movimiento
    val velo = Redact.colores.velo
    val progreso = animateFloatAsState(
        targetValue = if (cubierta) 1f else 0f,
        animationSpec = movimiento.estandar(),
        label = "veloNavegacion"
    )
    return drawWithContent {
        drawContent()
        val alfa = (progreso.value * TransicionesRedact.FACTOR_VELO * velo.alpha).coerceIn(0f, 1f)
        if (alfa > 0f) drawRect(velo.copy(alpha = alfa))
    }
}

@Composable
fun Modifier.transicionCompartida(clave: Any): Modifier {
    val alcance = LocalAlcanceCompartido.current
    val animacion = LocalAlcanceAnimado.current
    val movimiento = Redact.movimiento
    if (alcance == null || animacion == null || !movimiento.animaciones || movimiento.reducirMovimiento) {
        return this
    }
    return with(alcance) {
        sharedBounds(
            sharedContentState = rememberSharedContentState(key = clave),
            animatedVisibilityScope = animacion,
            boundsTransform = { _, _ -> movimiento.suave() },
            enter = fadeIn(movimiento.estandar()),
            exit = fadeOut(movimiento.estandar())
        )
    }
}
