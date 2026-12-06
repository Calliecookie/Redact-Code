package pe.redactcode.aplicacion.base.diseno.componentes

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.dialog
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import pe.redactcode.aplicacion.base.PerfilDispositivo
import pe.redactcode.aplicacion.base.diseno.GeometriaContinua
import pe.redactcode.aplicacion.base.diseno.LocalAltoContrasteRedact
import pe.redactcode.aplicacion.base.diseno.MaterialCristalConstantes
import pe.redactcode.aplicacion.base.diseno.NivelCristal
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.SegmentoContorno
import pe.redactcode.aplicacion.base.diseno.cristal
import pe.redactcode.aplicacion.base.diseno.perfilSoportaCristal
import pe.redactcode.aplicacion.base.diseno.resolverRellenoCristal

enum class PosicionHoja { Media, Completa }

object HojaInferiorRedact {
    val anchoAgarradera: Dp = 36.dp
    val altoAgarradera: Dp = 5.dp
    val radio: Dp = 30.dp
    val espacioSuperiorCompleta: Dp = 16.dp
    const val FRACCION_MEDIA = 0.52f
    const val FRACCION_COMPLETA = 0.92f
    const val UMBRAL_CIERRE_FRACCION = 0.25f
    const val UMBRAL_VELOCIDAD_PX = 800f
    const val FACTOR_ELASTICO = 0.2f
    const val ALFA_RESPALDO = MaterialCristalConstantes.ALFA_RESPALDO_FLOTANTE
}

internal class FormaHojaContinua(val radio: Dp) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val ancho = size.width
        val alto = size.height
        val r = GeometriaContinua.radioEfectivo(ancho, alto, with(density) { radio.toPx() })
        if (r <= 0f) {
            return Outline.Rectangle(Rect(0f, 0f, ancho, alto))
        }
        val segs = GeometriaContinua.segmentos(ancho, alto, r)
        val camino = Path()
        val ini = GeometriaContinua.inicio(ancho, alto, r)
        camino.moveTo(ini.x, ini.y)
        for (i in 0 until 4) {
            when (val s = segs[i]) {
                is SegmentoContorno.Recta -> camino.lineTo(s.fin.x, s.fin.y)
                is SegmentoContorno.Curva -> camino.cubicTo(s.control1.x, s.control1.y, s.control2.x, s.control2.y, s.fin.x, s.fin.y)
            }
        }
        camino.lineTo(ancho, alto)
        camino.lineTo(0f, alto)
        for (i in segs.size - 4 until segs.size) {
            when (val s = segs[i]) {
                is SegmentoContorno.Recta -> camino.lineTo(s.fin.x, s.fin.y)
                is SegmentoContorno.Curva -> camino.cubicTo(s.control1.x, s.control1.y, s.control2.x, s.control2.y, s.fin.x, s.fin.y)
            }
        }
        camino.close()
        return Outline.Generic(camino)
    }
}

@Composable
fun HojaInferior(
    visible: Boolean,
    alCerrar: () -> Unit,
    modifier: Modifier = Modifier,
    posicionInicial: PosicionHoja = PosicionHoja.Media,
    permitirCompleta: Boolean = true,
    contenido: @Composable ColumnScope.() -> Unit
) {
    val colores = Redact.colores
    val cristal = Redact.cristal
    val cristalActivo = Redact.cristalActivo
    val altoContraste = LocalAltoContrasteRedact.current
    val contexto = LocalContext.current
    val perfilSoportado = remember(contexto) { perfilSoportaCristal(PerfilDispositivo.obtener(contexto)) }
    val rellenoBase = resolverRellenoCristal(
        NivelCristal.Panel,
        cristalActivo,
        altoContraste,
        perfilSoportado,
        colores,
        cristal
    )
    val rellenoHoja = if (cristalActivo && !altoContraste && perfilSoportado) {
        rellenoBase.copy(alpha = maxOf(rellenoBase.alpha, HojaInferiorRedact.ALFA_RESPALDO))
    } else {
        rellenoBase
    }

    val espacio = Redact.espacio
    val movimiento = Redact.movimiento
    val alcance = rememberCoroutineScope()

    var posicion by remember(posicionInicial) { mutableStateOf(posicionInicial) }
    var visibleEnArbol by remember { mutableStateOf(visible) }
    if (visible) {
        visibleEnArbol = true
    }

    val alfaVelo = remember { Animatable(if (!movimiento.animaciones && visible) 1f else 0f) }
    val alfaHoja = remember { Animatable(if (!movimiento.animaciones && visible) 1f else 0f) }
    val desplazamientoY = remember { Animatable(0f) }

    BackHandler(enabled = visible, onBack = alCerrar)

    if (visibleEnArbol) {
        Box(modifier.fillMaxSize()) {
            BoxWithConstraints(
                Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.statusBars.only(WindowInsetsSides.Top))
                    .padding(top = HojaInferiorRedact.espacioSuperiorCompleta)
            ) {
                val densidad = LocalDensity.current
                val altoTotalPx = with(densidad) { maxHeight.toPx() }
                val formaHoja = remember { FormaHojaContinua(HojaInferiorRedact.radio) }

                val fraccionActual = when {
                    !permitirCompleta -> HojaInferiorRedact.FRACCION_MEDIA
                    posicion == PosicionHoja.Completa -> HojaInferiorRedact.FRACCION_COMPLETA
                    else -> HojaInferiorRedact.FRACCION_MEDIA
                }
                val altoActualPx = (altoTotalPx * fraccionActual).coerceAtLeast(1f)
                val altoMaximoDp = maxHeight * if (permitirCompleta) HojaInferiorRedact.FRACCION_COMPLETA else HojaInferiorRedact.FRACCION_MEDIA
                val altoMinimoDp = maxHeight * fraccionActual

                LaunchedEffect(visible, movimiento.animaciones, movimiento.reducirMovimiento) {
                    if (visible) {
                        posicion = posicionInicial
                        when {
                            !movimiento.animaciones -> {
                                alfaVelo.snapTo(1f)
                                alfaHoja.snapTo(1f)
                                desplazamientoY.snapTo(0f)
                            }
                            movimiento.reducirMovimiento -> {
                                desplazamientoY.snapTo(0f)
                                coroutineScope {
                                    launch { alfaVelo.animateTo(1f, movimiento.duracion()) }
                                    launch { alfaHoja.animateTo(1f, movimiento.duracion()) }
                                }
                            }
                            else -> {
                                alfaHoja.snapTo(1f)
                                if (desplazamientoY.value <= 0.5f && alfaVelo.value <= 0.05f) {
                                    desplazamientoY.snapTo(altoActualPx)
                                }
                                coroutineScope {
                                    launch { alfaVelo.animateTo(1f, movimiento.estandar()) }
                                    launch { desplazamientoY.animateTo(0f, movimiento.suave()) }
                                }
                            }
                        }
                    } else {
                        when {
                            !movimiento.animaciones -> {
                                alfaVelo.snapTo(0f)
                                alfaHoja.snapTo(0f)
                                desplazamientoY.snapTo(altoActualPx)
                            }
                            movimiento.reducirMovimiento -> {
                                coroutineScope {
                                    launch { alfaVelo.animateTo(0f, movimiento.duracion()) }
                                    launch { alfaHoja.animateTo(0f, movimiento.duracion()) }
                                }
                            }
                            else -> {
                                if (desplazamientoY.value < altoActualPx - 1f || alfaVelo.value > 0.05f) {
                                    coroutineScope {
                                        launch { alfaVelo.animateTo(0f, movimiento.estandar()) }
                                        launch { desplazamientoY.animateTo(altoActualPx, movimiento.suave()) }
                                    }
                                } else {
                                    alfaVelo.snapTo(0f)
                                    alfaHoja.snapTo(0f)
                                }
                            }
                        }
                        visibleEnArbol = false
                    }
                }

                Box(
                    Modifier
                        .fillMaxSize()
                        .drawBehind {
                            val factorCierre = (1f - (desplazamientoY.value / altoActualPx).coerceIn(0f, 1f))
                            val a = (alfaVelo.value * factorCierre).coerceIn(0f, 1f)
                            if (a > 0f) {
                                drawRect(colores.velo.copy(alpha = colores.velo.alpha * a))
                            }
                        }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            enabled = visible,
                            onClickLabel = "Cerrar hoja",
                            onClick = alCerrar
                        )
                        .semantics { contentDescription = "Cerrar hoja" }
                )

                val limiteSuperior = if (permitirCompleta && posicion == PosicionHoja.Media) {
                    -(altoTotalPx * (HojaInferiorRedact.FRACCION_COMPLETA - HojaInferiorRedact.FRACCION_MEDIA))
                } else {
                    0f
                }

                fun aplicarArrastre(delta: Float): Float {
                    val actual = desplazamientoY.value
                    val paso = if (actual + delta < limiteSuperior) {
                        delta * HojaInferiorRedact.FACTOR_ELASTICO
                    } else {
                        delta
                    }
                    val nuevo = actual + paso
                    alcance.launch { desplazamientoY.snapTo(nuevo) }
                    return delta
                }

                suspend fun soltarHoja(velocidad: Float) {
                    val actual = desplazamientoY.value
                    val deltaAltura = altoTotalPx * (HojaInferiorRedact.FRACCION_COMPLETA - HojaInferiorRedact.FRACCION_MEDIA)
                    val umbralCierre = altoActualPx * HojaInferiorRedact.UMBRAL_CIERRE_FRACCION
                    val umbralSubida = altoTotalPx * 0.12f
                    when {
                        actual > umbralCierre || velocidad > HojaInferiorRedact.UMBRAL_VELOCIDAD_PX -> {
                            if (posicion == PosicionHoja.Completa && velocidad < HojaInferiorRedact.UMBRAL_VELOCIDAD_PX * 1.5f && actual <= altoTotalPx * 0.5f) {
                                posicion = PosicionHoja.Media
                                desplazamientoY.snapTo(actual - deltaAltura)
                                desplazamientoY.animateTo(0f, movimiento.suave(), initialVelocity = velocidad)
                            } else {
                                coroutineScope {
                                    launch { alfaVelo.animateTo(0f, movimiento.estandar()) }
                                    launch { desplazamientoY.animateTo(altoActualPx, movimiento.suave(), initialVelocity = velocidad) }
                                }
                                alCerrar()
                            }
                        }
                        permitirCompleta && posicion == PosicionHoja.Media && (actual < -umbralSubida || velocidad < -HojaInferiorRedact.UMBRAL_VELOCIDAD_PX) -> {
                            posicion = PosicionHoja.Completa
                            desplazamientoY.snapTo(actual + deltaAltura)
                            desplazamientoY.animateTo(0f, movimiento.suave(), initialVelocity = velocidad)
                        }
                        else -> {
                            desplazamientoY.animateTo(0f, movimiento.suave(), initialVelocity = velocidad)
                        }
                    }
                }

                val conexionAnidada = remember(altoTotalPx, altoActualPx, limiteSuperior, permitirCompleta) {
                    object : NestedScrollConnection {
                        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                            val dy = available.y
                            if (dy < 0f && desplazamientoY.value > 0f) {
                                val consumir = maxOf(dy, -desplazamientoY.value)
                                aplicarArrastre(consumir)
                                return Offset(0f, consumir)
                            }
                            return Offset.Zero
                        }

                        override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                            val dy = available.y
                            if (dy > 0f || (dy < 0f && permitirCompleta && posicion == PosicionHoja.Media)) {
                                aplicarArrastre(dy)
                                return Offset(0f, dy)
                            }
                            return Offset.Zero
                        }

                        override suspend fun onPreFling(available: Velocity): Velocity {
                            if (desplazamientoY.value > 0f || (desplazamientoY.value < 0f && permitirCompleta && posicion == PosicionHoja.Media)) {
                                soltarHoja(available.y)
                                return available
                            }
                            return Velocity.Zero
                        }

                        override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                            if (desplazamientoY.value != 0f || available.y > HojaInferiorRedact.UMBRAL_VELOCIDAD_PX) {
                                soltarHoja(available.y)
                                return available
                            }
                            return Velocity.Zero
                        }
                    }
                }

                val estadoArrastre = rememberDraggableState { delta ->
                    aplicarArrastre(delta)
                }

                Box(
                    Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .drawBehind {
                            val excesoArriba = (-desplazamientoY.value).coerceAtLeast(0f)
                            if (excesoArriba > 0f && alfaHoja.value > 0f) {
                                drawRect(
                                    color = rellenoHoja.copy(alpha = rellenoHoja.alpha * alfaHoja.value),
                                    topLeft = Offset(0f, size.height - excesoArriba),
                                    size = Size(size.width, excesoArriba)
                                )
                            }
                        }
                ) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = altoMinimoDp, max = altoMaximoDp)
                            .graphicsLayer {
                                translationY = desplazamientoY.value
                                alpha = alfaHoja.value
                            }
                            .cristal(
                                forma = formaHoja,
                                nivel = NivelCristal.Panel,
                                conSombra = true,
                                alfaMinimaSinDesenfoque = HojaInferiorRedact.ALFA_RESPALDO
                            )
                            .pointerInput(Unit) {
                                detectTapGestures { }
                            }
                            .nestedScroll(conexionAnidada)
                            .draggable(
                                state = estadoArrastre,
                                orientation = Orientation.Vertical,
                                onDragStopped = { velocidad -> soltarHoja(velocidad) }
                            )
                            .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime).only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
                            .testTag("superficieHojaInferior")
                            .semantics {
                                dialog()
                                isTraversalGroup = true
                            }
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .padding(top = espacio.ocho, bottom = espacio.ocho)
                                .semantics { contentDescription = "Agarradera de hoja" },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                Modifier
                                    .size(HojaInferiorRedact.anchoAgarradera, HojaInferiorRedact.altoAgarradera)
                                    .background(colores.iconoTenue, CircleShape)
                            )
                        }
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = espacio.margenPantalla)
                                .padding(bottom = espacio.dieciseis),
                            content = contenido
                        )
                    }
                }
            }
        }
    }
}
