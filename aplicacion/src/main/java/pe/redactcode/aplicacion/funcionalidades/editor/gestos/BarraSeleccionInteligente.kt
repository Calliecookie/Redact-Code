package pe.redactcode.aplicacion.funcionalidades.editor.gestos

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import pe.redactcode.aplicacion.base.diseno.LocalVibracionRedact
import pe.redactcode.aplicacion.base.diseno.NivelCristal
import pe.redactcode.aplicacion.base.diseno.PulsableRedact
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.TipoHaptica
import pe.redactcode.aplicacion.base.diseno.aTipoCompose
import pe.redactcode.aplicacion.base.diseno.cristal
import pe.redactcode.aplicacion.base.diseno.pulsable
import pe.redactcode.aplicacion.funcionalidades.editor.ControladorEditores
import pe.redactcode.aplicacion.funcionalidades.editor.EstadoSeleccionEditor
import pe.redactcode.nucleo.edicion.NivelSeleccion
import pe.redactcode.nucleo.edicion.RangoTexto
import pe.redactcode.nucleo.edicion.TipoNivelSeleccion
import pe.redactcode.nucleo.edicion.nivelesSeleccion
import pe.redactcode.nucleo.modelo.Lenguaje
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds

object BarraSeleccionConstantes {
    val tamanoMinimoBoton = 48.dp
    val margenVertical = 10.dp
    val margenAsas = 40.dp
    val altoSeparador = 20.dp
    val margenHorizontal = 12.dp
    const val ESPERA_CALCULO_MS = 150L
}

@Immutable
data class EstadoBarraSeleccion(
    val visible: Boolean = false,
    val etiquetaNivel: String = "",
    val puedeReducir: Boolean = false,
    val puedeAmpliar: Boolean = false
)

fun calcularDesfaseVerticalBarraSeleccion(
    seleccionArribaPx: Float,
    seleccionAbajoPx: Float,
    altoContenedorPx: Float,
    altoBarraPx: Float,
    margenPx: Float,
    margenAsasPx: Float,
    menuSoraArribaPx: Float,
    menuSoraAbajoPx: Float,
    menuSoraVisible: Boolean
): Int {
    if (altoContenedorPx <= 0f || altoBarraPx <= 0f) return margenPx.roundToInt()
    val minY = margenPx
    val maxY = (altoContenedorPx - altoBarraPx - margenPx).coerceAtLeast(minY)

    fun solapaConSora(y: Float): Boolean {
        if (!menuSoraVisible || menuSoraAbajoPx <= menuSoraArribaPx) return false
        val abajoBarra = y + altoBarraPx
        return y < menuSoraAbajoPx + margenPx * 0.5f && abajoBarra > menuSoraArribaPx - margenPx * 0.5f
    }

    val soraEstaArriba = menuSoraVisible && menuSoraAbajoPx <= seleccionArribaPx + margenPx
    val candidatos = if (soraEstaArriba) {
        listOf(
            seleccionAbajoPx + margenAsasPx,
            menuSoraArribaPx - altoBarraPx - margenPx,
            maxY,
            minY
        )
    } else {
        listOf(
            seleccionArribaPx - altoBarraPx - margenPx,
            if (menuSoraVisible) menuSoraAbajoPx + margenPx else seleccionAbajoPx + margenAsasPx,
            minY,
            maxY
        )
    }

    for (y in candidatos) {
        if (y in minY..maxY && !solapaConSora(y)) {
            return y.roundToInt()
        }
    }

    val centroSora = (menuSoraArribaPx + menuSoraAbajoPx) / 2f
    val respaldo = if (menuSoraVisible && centroSora < altoContenedorPx / 2f) maxY else minY
    return respaldo.coerceIn(minY, maxY).roundToInt()
}

class GestorSeleccionInteligente(
    private val controladorEditores: ControladorEditores,
    private val calculadorNiveles: (String, RangoTexto, Lenguaje) -> List<NivelSeleccion> = ::nivelesSeleccion,
    private val despachador: CoroutineDispatcher = Dispatchers.Default
) {
    var lenguaje: Lenguaje = Lenguaje.TEXTO
    var estado by mutableStateOf(EstadoBarraSeleccion())
        private set

    private var niveles: List<NivelSeleccion> = emptyList()
    private val historialRangos = ArrayList<RangoTexto>()
    private var rangoActual: RangoTexto? = null
    private var ultimoRangoAplicado: RangoTexto? = null
    private var versionCalculo: Long = 0L

    suspend fun sincronizarAsincrono(seleccion: EstadoSeleccionEditor) {
        if (!seleccion.activa || seleccion.fin <= seleccion.inicio) {
            limpiar()
            return
        }
        val editor = controladorEditores.editorActivo
        if (editor == null) {
            limpiar()
            return
        }
        val texto = editor.text.toString()
        if (texto.isEmpty()) {
            limpiar()
            return
        }
        val rango = RangoTexto(
            seleccion.inicio.coerceIn(0, texto.length),
            seleccion.fin.coerceIn(0, texto.length)
        )
        if (rango.vacio) {
            limpiar()
            return
        }
        val lenguajeCapturado = lenguaje
        val version = ++versionCalculo
        val calculados = withContext(despachador) {
            calculadorNiveles(texto, rango, lenguajeCapturado)
        }
        val seleccionActual = controladorEditores.estadoSeleccion
        if (
            version != versionCalculo ||
            !seleccionActual.activa ||
            seleccionActual.inicio != seleccion.inicio ||
            seleccionActual.fin != seleccion.fin
        ) {
            return
        }
        aplicarResultado(rango, calculados)
    }

    private fun aplicarResultado(rango: RangoTexto, calculados: List<NivelSeleccion>) {
        if (rango != rangoActual && ultimoRangoAplicado != rango) {
            historialRangos.clear()
        }
        ultimoRangoAplicado = null
        rangoActual = rango
        niveles = calculados
        actualizarEstadoParaRango(rango)
    }

    private fun actualizarEstadoParaRango(rango: RangoTexto) {
        val nivelExacto = niveles.firstOrNull { it.rango == rango }
        val etiqueta = nivelExacto?.tipo?.etiqueta
            ?: niveles.firstOrNull()?.tipo?.etiqueta
            ?: TipoNivelSeleccion.PALABRA.etiqueta
        val hayMayor = niveles.any { it.rango.longitud > rango.longitud }
        estado = EstadoBarraSeleccion(
            visible = true,
            etiquetaNivel = etiqueta,
            puedeReducir = historialRangos.isNotEmpty(),
            puedeAmpliar = hayMayor
        )
    }

    fun ampliar(): Boolean {
        val actual = rangoActual ?: return false
        val siguiente = niveles.firstOrNull { it.rango.longitud > actual.longitud } ?: return false
        historialRangos.add(actual)
        ultimoRangoAplicado = siguiente.rango
        if (!controladorEditores.seleccionarRango(siguiente.rango.inicio, siguiente.rango.fin)) {
            historialRangos.removeAt(historialRangos.lastIndex)
            ultimoRangoAplicado = null
            return false
        }
        rangoActual = siguiente.rango
        actualizarEstadoParaRango(siguiente.rango)
        return true
    }

    fun reducir(): Boolean {
        if (historialRangos.isEmpty()) return false
        val anterior = historialRangos.removeAt(historialRangos.lastIndex)
        ultimoRangoAplicado = anterior
        if (!controladorEditores.seleccionarRango(anterior.inicio, anterior.fin)) {
            historialRangos.add(anterior)
            ultimoRangoAplicado = null
            return false
        }
        rangoActual = anterior
        actualizarEstadoParaRango(anterior)
        return true
    }

    fun ampliarDesdeMenu(lenguajeActual: Lenguaje): Boolean {
        lenguaje = lenguajeActual
        val seleccion = controladorEditores.estadoSeleccion
        if (!seleccion.activa || seleccion.fin <= seleccion.inicio) return false
        val editor = controladorEditores.editorActivo ?: return false
        val texto = editor.text.toString()
        if (texto.isEmpty()) return false
        val rango = RangoTexto(
            seleccion.inicio.coerceIn(0, texto.length),
            seleccion.fin.coerceIn(0, texto.length)
        )
        if (rango.vacio) return false
        if (rangoActual != rango || niveles.isEmpty()) {
            aplicarResultado(rango, calculadorNiveles(texto, rango, lenguajeActual))
        }
        return ampliar()
    }

    fun reducirDesdeMenu(): Boolean = reducir()

    fun copiar(contexto: Context): Boolean {
        val texto = controladorEditores.seleccionActiva()
        if (texto.isEmpty()) return false
        val portapapeles = contexto.getSystemService(ClipboardManager::class.java) ?: return false
        portapapeles.setPrimaryClip(ClipData.newPlainText("Código", texto))
        return true
    }

    fun limpiar() {
        versionCalculo++
        niveles = emptyList()
        historialRangos.clear()
        rangoActual = null
        ultimoRangoAplicado = null
        estado = EstadoBarraSeleccion()
    }
}

@Composable
fun BarraSeleccionInteligente(
    activa: Boolean,
    controlador: ControladorEditores,
    lenguaje: Lenguaje,
    vibracionGestos: Boolean,
    modifier: Modifier = Modifier,
    gestor: GestorSeleccionInteligente = remember(controlador) { GestorSeleccionInteligente(controlador) }
) {
    val contexto = LocalContext.current
    val haptica = LocalHapticFeedback.current
    val vibracionInterfaz = LocalVibracionRedact.current
    val seleccion = controlador.estadoSeleccion

    gestor.lenguaje = lenguaje
    LaunchedEffect(activa, lenguaje, seleccion.activa, seleccion.inicio, seleccion.fin) {
        if (!activa || !seleccion.activa || seleccion.fin <= seleccion.inicio) {
            gestor.limpiar()
        } else {
            delay(BarraSeleccionConstantes.ESPERA_CALCULO_MS.milliseconds)
            gestor.sincronizarAsincrono(seleccion)
        }
    }

    if (!activa) return

    val estadoBarra = gestor.estado
    val densidad = LocalDensity.current
    var altoContenedorPx by remember { mutableIntStateOf(0) }
    var altoBarraPx by remember { mutableIntStateOf(0) }

    val margenPx = with(densidad) { BarraSeleccionConstantes.margenVertical.toPx() }
    val margenAsasPx = with(densidad) { BarraSeleccionConstantes.margenAsas.toPx() }
    val altoBarraSeguro = if (altoBarraPx > 0) {
        altoBarraPx.toFloat()
    } else {
        with(densidad) { BarraSeleccionConstantes.tamanoMinimoBoton.toPx() }
    }
    val altoContenedorSeguro = if (altoContenedorPx > 0) {
        altoContenedorPx.toFloat()
    } else {
        seleccion.altoEditorPx
    }

    val yPx = calcularDesfaseVerticalBarraSeleccion(
        seleccionArribaPx = seleccion.arribaPx,
        seleccionAbajoPx = seleccion.abajoPx,
        altoContenedorPx = altoContenedorSeguro,
        altoBarraPx = altoBarraSeguro,
        margenPx = margenPx,
        margenAsasPx = margenAsasPx,
        menuSoraArribaPx = seleccion.menuSoraArribaPx,
        menuSoraAbajoPx = seleccion.menuSoraAbajoPx,
        menuSoraVisible = seleccion.menuSoraVisible
    )

    fun vibrar(tipo: TipoHaptica) {
        if (vibracionInterfaz && vibracionGestos) {
            tipo.aTipoCompose()?.let { haptica.performHapticFeedback(it) }
        }
    }

    Box(
        modifier
            .fillMaxSize()
            .onSizeChanged { altoContenedorPx = it.height }
    ) {
        BarraSeleccionInteligenteVisual(
            visible = estadoBarra.visible,
            etiquetaNivel = estadoBarra.etiquetaNivel,
            puedeReducir = estadoBarra.puedeReducir,
            puedeAmpliar = estadoBarra.puedeAmpliar,
            vibracionGestos = vibracionGestos,
            alReducir = {
                if (gestor.reducir()) vibrar(TipoHaptica.Seleccion)
            },
            alAmpliar = {
                if (gestor.ampliar()) vibrar(TipoHaptica.Seleccion)
            },
            alCopiar = {
                if (gestor.copiar(contexto)) vibrar(TipoHaptica.Confirmar)
            },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset { IntOffset(0, yPx) }
                .padding(horizontal = BarraSeleccionConstantes.margenHorizontal)
                .onSizeChanged { altoBarraPx = it.height }
        )
    }
}

@Composable
fun BarraSeleccionInteligenteVisual(
    visible: Boolean,
    etiquetaNivel: String,
    puedeReducir: Boolean,
    puedeAmpliar: Boolean,
    vibracionGestos: Boolean,
    alReducir: () -> Unit,
    alAmpliar: () -> Unit,
    alCopiar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val movimiento = Redact.movimiento
    val forma = Redact.formas.capsula
    val hapticaBoton = if (vibracionGestos) TipoHaptica.Seleccion else TipoHaptica.Ninguna

    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = when {
            !movimiento.animaciones -> fadeIn(snap())
            movimiento.reducirMovimiento -> fadeIn(tween(150))
            else -> fadeIn(tween(180)) + scaleIn(tween(180), initialScale = 0.94f)
        },
        exit = when {
            !movimiento.animaciones -> fadeOut(snap())
            movimiento.reducirMovimiento -> fadeOut(tween(150))
            else -> fadeOut(tween(140)) + scaleOut(tween(140), targetScale = 0.94f)
        }
    ) {
        Row(
            Modifier
                .cristal(forma, NivelCristal.Control, conSombra = true)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = espacio.cuatro),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            BotonBarraSeleccion(
                texto = "Reducir",
                descripcion = "Reducir selección",
                habilitado = puedeReducir,
                haptica = hapticaBoton,
                alPulsar = alReducir
            )
            SeparadorBarraSeleccion()
            Box(
                Modifier
                    .defaultMinSize(minHeight = BarraSeleccionConstantes.tamanoMinimoBoton)
                    .padding(horizontal = espacio.ocho)
                    .semantics {
                        liveRegion = LiveRegionMode.Polite
                        contentDescription = "Nivel de selección: $etiquetaNivel"
                    },
                contentAlignment = Alignment.Center
            ) {
                BasicText(
                    etiquetaNivel,
                    style = tipos.nota.copy(
                        color = colores.acento,
                        fontWeight = FontWeight.SemiBold
                    )
                )
            }
            SeparadorBarraSeleccion()
            BotonBarraSeleccion(
                texto = "Ampliar",
                descripcion = "Ampliar selección",
                habilitado = puedeAmpliar,
                haptica = hapticaBoton,
                alPulsar = alAmpliar
            )
            SeparadorBarraSeleccion()
            BotonBarraSeleccion(
                texto = "Copiar",
                descripcion = "Copiar selección",
                habilitado = true,
                haptica = if (vibracionGestos) TipoHaptica.Confirmar else TipoHaptica.Ninguna,
                alPulsar = alCopiar
            )
        }
    }
}

@Composable
private fun BotonBarraSeleccion(
    texto: String,
    descripcion: String,
    habilitado: Boolean,
    haptica: TipoHaptica,
    alPulsar: () -> Unit
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val forma = Redact.formas.capsula
    Box(
        Modifier
            .defaultMinSize(
                minWidth = BarraSeleccionConstantes.tamanoMinimoBoton,
                minHeight = BarraSeleccionConstantes.tamanoMinimoBoton
            )
            .graphicsLayer { alpha = if (habilitado) 1f else PulsableRedact.OPACIDAD_DESHABILITADO }
            .pulsable(
                alPulsar = alPulsar,
                habilitado = habilitado,
                etiqueta = descripcion,
                haptica = haptica,
                formaFoco = forma
            )
            .padding(horizontal = espacio.doce),
        contentAlignment = Alignment.Center
    ) {
        BasicText(
            texto,
            style = tipos.llamada.copy(
                color = colores.texto,
                fontWeight = FontWeight.Medium
            )
        )
    }
}

@Composable
private fun SeparadorBarraSeleccion() {
    Box(
        Modifier
            .width(1.dp)
            .height(BarraSeleccionConstantes.altoSeparador)
            .background(Redact.colores.separador)
    )
}
