package pe.redactcode.aplicacion.base.diseno.componentes

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import pe.redactcode.aplicacion.base.PerfilDispositivo
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import pe.redactcode.aplicacion.base.diseno.MovimientoRedact
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.pulsable
import kotlin.math.roundToInt

object BarraNavegacionRedact {
    val altoFilaSuperior: Dp = 48.dp
    val tamanoChevronVolver: Dp = 24.dp
    const val UMBRAL_CAMBIO_TITULO = 0.5f
}

@Stable
class EstadoBarraNavegacion(
    colapsoInicial: Float = 0f,
    desplazamientoContenidoInicial: Float = 0f
) {
    internal var maximoColapsoPx by mutableFloatStateOf(0f)
    internal var desplazamientoColapsoPx by mutableFloatStateOf(colapsoInicial)
    internal var desplazamientoContenidoPx by mutableFloatStateOf(desplazamientoContenidoInicial)
    internal var alcance: CoroutineScope? = null
    internal var movimiento: MovimientoRedact = MovimientoRedact(true)
    private var colapsarPendiente = false

    val progresoColapso: Float
        get() = if (maximoColapsoPx <= 0f) 0f else (desplazamientoColapsoPx / maximoColapsoPx).coerceIn(0f, 1f)

    val contenidoDetras: Boolean
        get() = desplazamientoContenidoPx > 1f || desplazamientoColapsoPx > 1f

    val conexionDesplazamiento: NestedScrollConnection = object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            val deltaY = available.y
            if (deltaY < 0f && maximoColapsoPx > 0f && desplazamientoColapsoPx < maximoColapsoPx) {
                val anterior = desplazamientoColapsoPx
                val nuevo = (anterior - deltaY).coerceIn(0f, maximoColapsoPx)
                desplazamientoColapsoPx = nuevo
                val consumido = anterior - nuevo
                return Offset(0f, consumido)
            }
            return Offset.Zero
        }

        override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
            desplazamientoContenidoPx = (desplazamientoContenidoPx - consumed.y).coerceAtLeast(0f)
            if (available.y > 0f && maximoColapsoPx > 0f && desplazamientoColapsoPx > 0f) {
                val anterior = desplazamientoColapsoPx
                val nuevo = (anterior - available.y).coerceIn(0f, maximoColapsoPx)
                desplazamientoColapsoPx = nuevo
                return Offset(0f, anterior - nuevo)
            }
            return Offset.Zero
        }

        override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
            val max = maximoColapsoPx
            if (max > 0f && desplazamientoColapsoPx > 0f && desplazamientoColapsoPx < max) {
                val objetivo = if (progresoColapso >= BarraNavegacionRedact.UMBRAL_CAMBIO_TITULO) max else 0f
                val actual = Animatable(desplazamientoColapsoPx)
                actual.animateTo(objetivo, movimiento.estandar()) {
                    desplazamientoColapsoPx = value
                }
            }
            return Velocity.Zero
        }
    }

    fun reiniciar() {
        colapsarPendiente = false
        alcance?.launch {
            desplazamientoColapsoPx = 0f
            desplazamientoContenidoPx = 0f
        } ?: run {
            desplazamientoColapsoPx = 0f
            desplazamientoContenidoPx = 0f
        }
    }

    fun colapsar() {
        desplazamientoContenidoPx = maxOf(desplazamientoContenidoPx, 2f)
        if (maximoColapsoPx > 0f) {
            desplazamientoColapsoPx = maximoColapsoPx
            colapsarPendiente = false
        } else {
            colapsarPendiente = true
        }
    }

    internal fun actualizarMaximoColapso(alturaMax: Float) {
        maximoColapsoPx = alturaMax
        if (colapsarPendiente && alturaMax > 0f) {
            desplazamientoColapsoPx = alturaMax
            colapsarPendiente = false
        }
    }

    companion object {
        val Saver: Saver<EstadoBarraNavegacion, *> = listSaver(
            save = { listOf(it.desplazamientoColapsoPx, it.desplazamientoContenidoPx) },
            restore = { EstadoBarraNavegacion(it[0], it[1]) }
        )
    }
}

@Composable
fun rememberEstadoBarraNavegacion(): EstadoBarraNavegacion {
    val estado = rememberSaveable(saver = EstadoBarraNavegacion.Saver) { EstadoBarraNavegacion() }
    estado.alcance = rememberCoroutineScope()
    estado.movimiento = Redact.movimiento
    return estado
}

@Composable
fun BarraNavegacion(
    titulo: String,
    modifier: Modifier = Modifier,
    estado: EstadoBarraNavegacion = rememberEstadoBarraNavegacion(),
    tituloAnterior: String? = null,
    alVolver: (() -> Unit)? = null,
    tituloGrande: Boolean = true,
    acciones: @Composable RowScope.() -> Unit = {},
    desenfoque: Boolean = PerfilDispositivo.obtener(LocalContext.current).desenfoquePorDefecto,
    busqueda: (@Composable () -> Unit)? = null
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val progreso = if (tituloGrande) estado.progresoColapso else 1f
    val mostrarTituloPequeno = !tituloGrande || progreso >= BarraNavegacionRedact.UMBRAL_CAMBIO_TITULO
    val hayFondo = estado.contenidoDetras

    Column(
        modifier
            .fillMaxWidth()
            .fondoBarraTranslucida(
                visible = hayFondo,
                desenfoque = desenfoque && Redact.cristalActivo,
                borde = if (hayFondo) BordeSeparador.Inferior else BordeSeparador.Ninguno
            )
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
    ) {
        FilaSuperiorNavegacion(
            titulo = titulo,
            mostrarTitulo = mostrarTituloPequeno,
            alfaTitulo = if (!tituloGrande) 1f else ((progreso - BarraNavegacionRedact.UMBRAL_CAMBIO_TITULO) * 2f).coerceIn(0f, 1f),
            tituloAnterior = tituloAnterior,
            alVolver = alVolver,
            acciones = acciones
        )

        if (tituloGrande || busqueda != null) {
            ContenedorColapsable(
                progresoColapso = if (tituloGrande) progreso else if (estado.contenidoDetras) 1f else 0f,
                alMedirAlturaMaxima = { alturaMax -> estado.actualizarMaximoColapso(alturaMax) }
            ) {
                Column(Modifier.fillMaxWidth()) {
                    if (tituloGrande) {
                        val alfaGrande = (1f - progreso * 2f).coerceIn(0f, 1f)
                        val semanticaGrande = if (mostrarTituloPequeno) {
                            Modifier.clearAndSetSemantics { }
                        } else {
                            Modifier.semantics { heading() }
                        }
                        BasicText(
                            titulo,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    start = espacio.margenTituloGrande,
                                    end = espacio.margenTituloGrande,
                                    bottom = espacio.ocho
                                )
                                .graphicsLayer { alpha = alfaGrande }
                                .then(semanticaGrande),
                            style = tipos.tituloGrande.copy(color = colores.texto)
                        )
                    }
                    if (busqueda != null) {
                        val alfaBusqueda = (1f - progreso * 1.6f).coerceIn(0f, 1f)
                        val semanticaBusqueda = if (progreso >= 0.85f) Modifier.clearAndSetSemantics { } else Modifier
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .padding(
                                    start = espacio.margenPantalla,
                                    end = espacio.margenPantalla,
                                    bottom = espacio.doce
                                )
                                .graphicsLayer { alpha = alfaBusqueda }
                                .then(semanticaBusqueda)
                        ) {
                            busqueda()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilaSuperiorNavegacion(
    titulo: String,
    mostrarTitulo: Boolean,
    alfaTitulo: Float,
    tituloAnterior: String?,
    alVolver: (() -> Unit)?,
    acciones: @Composable RowScope.() -> Unit
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos

    Layout(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = BarraNavegacionRedact.altoFilaSuperior)
            .padding(horizontal = espacio.ocho),
        content = {
            Box(contentAlignment = Alignment.CenterStart) {
                if (alVolver != null) {
                    val descripcion = if (tituloAnterior != null) "Volver a $tituloAnterior" else "Volver"
                    Row(
                        Modifier
                            .pulsable(alPulsar = alVolver, etiqueta = descripcion, formaFoco = Redact.formas.etiqueta)
                            .padding(horizontal = espacio.cuatro, vertical = espacio.cuatro),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconoRedact(
                            Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            colores.acento,
                            BarraNavegacionRedact.tamanoChevronVolver
                        )
                        if (tituloAnterior != null) {
                            Spacer(Modifier.width(espacio.cuatro))
                            BasicText(
                                tituloAnterior,
                                style = tipos.cuerpo.copy(color = colores.acento),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Box(contentAlignment = Alignment.Center) {
                if (mostrarTitulo) {
                    BasicText(
                        titulo,
                        modifier = Modifier
                            .graphicsLayer { alpha = alfaTitulo }
                            .semantics { heading() },
                        style = tipos.destacado.copy(color = colores.texto),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(espacio.ocho),
                verticalAlignment = Alignment.CenterVertically,
                content = acciones
            )
        }
    ) { medibles, restricciones ->
        val anchoMax = restricciones.maxWidth
        val sueltas = restricciones.copy(minWidth = 0, minHeight = 0)
        val inicio = medibles[0].measure(sueltas.copy(maxWidth = (anchoMax * 0.45f).roundToInt()))
        val fin = medibles[2].measure(sueltas.copy(maxWidth = (anchoMax * 0.45f).roundToInt()))
        val margenCentro = maxOf(inicio.width, fin.width)
        val anchoLibreCentro = (anchoMax - inicio.width - fin.width - 16).coerceAtLeast(0)
        val anchoIdealCentro = (anchoMax - margenCentro * 2).coerceAtLeast(0)
        val centro = medibles[1].measure(
            Constraints(
                minWidth = 0,
                maxWidth = maxOf(anchoIdealCentro, anchoLibreCentro),
                minHeight = 0,
                maxHeight = restricciones.maxHeight
            )
        )
        val altoMinimo = BarraNavegacionRedact.altoFilaSuperior.roundToPx()
        val alto = maxOf(altoMinimo, inicio.height, centro.height, fin.height)

        layout(anchoMax, alto) {
            inicio.placeRelative(0, (alto - inicio.height) / 2)
            fin.placeRelative(anchoMax - fin.width, (alto - fin.height) / 2)
            val xIdeal = (anchoMax - centro.width) / 2
            val xMinima = inicio.width + 8
            val xMaxima = (anchoMax - fin.width - centro.width - 8).coerceAtLeast(xMinima)
            val xCentro = xIdeal.coerceIn(xMinima, xMaxima)
            centro.placeRelative(xCentro, (alto - centro.height) / 2)
        }
    }
}

@Composable
private fun ContenedorColapsable(
    progresoColapso: Float,
    alMedirAlturaMaxima: (Float) -> Unit,
    contenido: @Composable () -> Unit
) {
    Layout(
        modifier = Modifier.clipToBounds(),
        content = contenido
    ) { medibles, restricciones ->
        val colocable = medibles.first().measure(restricciones.copy(minHeight = 0))
        val alturaTotal = colocable.height
        alMedirAlturaMaxima(alturaTotal.toFloat())
        val factorVisible = (1f - progresoColapso).coerceIn(0f, 1f)
        val alturaVisible = (alturaTotal * factorVisible).roundToInt()
        layout(colocable.width, alturaVisible) {
            if (alturaVisible > 0) {
                colocable.place(0, alturaVisible - alturaTotal)
            }
        }
    }
}
