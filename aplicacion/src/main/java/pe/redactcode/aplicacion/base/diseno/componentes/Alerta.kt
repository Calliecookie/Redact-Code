package pe.redactcode.aplicacion.base.diseno.componentes

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.dialog
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import pe.redactcode.aplicacion.base.diseno.MaterialCristalConstantes
import pe.redactcode.aplicacion.base.diseno.NivelCristal
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.TipoHaptica
import pe.redactcode.aplicacion.base.diseno.bordeLuzCristal
import pe.redactcode.aplicacion.base.diseno.cristal
import pe.redactcode.aplicacion.base.diseno.formaParaCristal
import pe.redactcode.aplicacion.base.diseno.pulsable
import pe.redactcode.aplicacion.base.diseno.rellenoCristal
import kotlin.math.roundToInt

enum class EstiloBotonAlerta { Normal, Principal, Destructivo }

@Immutable
data class BotonAlerta(
    val texto: String,
    val alPulsar: () -> Unit,
    val estilo: EstiloBotonAlerta = EstiloBotonAlerta.Normal
)

object AlertaRedact {
    val ancho: Dp = 280.dp
    val altoMinimoBoton: Dp = 44.dp
    const val ESCALA_INICIAL = 0.94f
    const val MINIMO_BOTONES = 1
    const val MAXIMO_BOTONES = 3
    const val ALFA_RESPALDO = MaterialCristalConstantes.ALFA_RESPALDO_FLOTANTE
}

@Composable
fun Alerta(
    visible: Boolean,
    titulo: String,
    alCerrar: () -> Unit,
    botones: List<BotonAlerta>,
    modifier: Modifier = Modifier,
    mensaje: String? = null,
    cerrarAlTocarVelo: Boolean = false
) {
    require(botones.size in AlertaRedact.MINIMO_BOTONES..AlertaRedact.MAXIMO_BOTONES)
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val movimiento = Redact.movimiento
    val forma = Redact.formas.alerta
    val foco = remember { FocusRequester() }

    BackHandler(enabled = visible, onBack = alCerrar)

    var visibleEnArbol by remember { mutableStateOf(visible) }
    if (visible) {
        visibleEnArbol = true
    }

    val escalaInicial = if (!movimiento.animaciones || movimiento.reducirMovimiento) 1f else AlertaRedact.ESCALA_INICIAL
    val alfaVelo = remember { Animatable(if (!movimiento.animaciones && visible) 1f else 0f) }
    val alfaContenido = remember { Animatable(if (!movimiento.animaciones && visible) 1f else 0f) }
    val escala = remember { Animatable(if (!movimiento.animaciones && visible) 1f else escalaInicial) }

    LaunchedEffect(visible, movimiento.animaciones, movimiento.reducirMovimiento) {
        if (visible) {
            foco.requestFocus()
            when {
                !movimiento.animaciones -> {
                    alfaVelo.snapTo(1f)
                    alfaContenido.snapTo(1f)
                    escala.snapTo(1f)
                }
                movimiento.reducirMovimiento -> {
                    escala.snapTo(1f)
                    coroutineScope {
                        launch { alfaVelo.animateTo(1f, movimiento.duracion()) }
                        launch { alfaContenido.animateTo(1f, movimiento.duracion()) }
                    }
                }
                else -> {
                    if (alfaContenido.value <= 0.05f) {
                        escala.snapTo(AlertaRedact.ESCALA_INICIAL)
                    }
                    coroutineScope {
                        launch { alfaVelo.animateTo(1f, movimiento.estandar()) }
                        launch { alfaContenido.animateTo(1f, movimiento.estandar()) }
                        launch { escala.animateTo(1f, movimiento.rebote()) }
                    }
                }
            }
        } else {
            when {
                !movimiento.animaciones -> {
                    alfaVelo.snapTo(0f)
                    alfaContenido.snapTo(0f)
                    escala.snapTo(1f)
                }
                movimiento.reducirMovimiento -> {
                    coroutineScope {
                        launch { alfaVelo.animateTo(0f, movimiento.duracion()) }
                        launch { alfaContenido.animateTo(0f, movimiento.duracion()) }
                    }
                }
                else -> {
                    coroutineScope {
                        launch { alfaVelo.animateTo(0f, movimiento.estandar()) }
                        launch { alfaContenido.animateTo(0f, movimiento.estandar()) }
                        launch { escala.animateTo(AlertaRedact.ESCALA_INICIAL, movimiento.estandar()) }
                    }
                }
            }
            visibleEnArbol = false
        }
    }

    if (visibleEnArbol) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Box(
                Modifier
                    .fillMaxSize()
                    .drawBehind {
                        val a = alfaVelo.value.coerceIn(0f, 1f)
                        if (a > 0f) {
                            drawRect(colores.velo.copy(alpha = colores.velo.alpha * a))
                        }
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        enabled = visible && cerrarAlTocarVelo,
                        onClick = alCerrar
                    )
            )

            Column(
                Modifier
                    .width(AlertaRedact.ancho)
                    .graphicsLayer {
                        val s = escala.value
                        scaleX = s
                        scaleY = s
                        alpha = alfaContenido.value.coerceIn(0f, 1f)
                    }
                    .cristal(
                        forma = forma,
                        nivel = NivelCristal.Panel,
                        conSombra = true,
                        alfaMinimaSinDesenfoque = AlertaRedact.ALFA_RESPALDO
                    )
                    .focusRequester(foco)
                    .focusable()
                    .testTag("superficieAlerta")
                    .semantics { dialog() }
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(
                            start = espacio.dieciseis,
                            end = espacio.dieciseis,
                            top = espacio.veinte,
                            bottom = espacio.dieciseis
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    BasicText(
                        titulo,
                        modifier = Modifier.semantics { heading() },
                        style = tipos.destacado.copy(color = colores.texto, textAlign = TextAlign.Center)
                    )
                    if (mensaje != null) {
                        Spacer(Modifier.height(espacio.ocho))
                        BasicText(
                            mensaje,
                            style = tipos.nota.copy(color = colores.textoSecundario, textAlign = TextAlign.Center)
                        )
                    }
                }

                val medidor = rememberTextMeasurer()
                val densidad = LocalDensity.current
                val enFila = if (botones.size == 2) {
                    val anchoMitadPx = with(densidad) {
                        ((AlertaRedact.ancho - espacio.dieciseis * 2 - espacio.ocho) / 2 - espacio.doce * 2).toPx().roundToInt()
                    }.coerceAtLeast(1)
                    botones.all { boton ->
                        val estiloTexto = tipos.llamada.copy(fontWeight = FontWeight.SemiBold)
                        val medido = medidor.measure(
                            text = boton.texto,
                            style = estiloTexto,
                            constraints = Constraints(maxWidth = anchoMitadPx)
                        )
                        medido.lineCount <= 1 && !medido.hasVisualOverflow
                    }
                } else {
                    false
                }

                if (enFila) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(start = espacio.dieciseis, end = espacio.dieciseis, bottom = espacio.dieciseis),
                        horizontalArrangement = Arrangement.spacedBy(espacio.ocho)
                    ) {
                        CeldaBotonAlerta(botones[0], Modifier.weight(1f))
                        CeldaBotonAlerta(botones[1], Modifier.weight(1f))
                    }
                } else {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(start = espacio.dieciseis, end = espacio.dieciseis, bottom = espacio.dieciseis),
                        verticalArrangement = Arrangement.spacedBy(espacio.ocho)
                    ) {
                        botones.forEach { boton ->
                            CeldaBotonAlerta(boton, Modifier.fillMaxWidth())
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CeldaBotonAlerta(boton: BotonAlerta, modifier: Modifier = Modifier) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val formaCapsula = Redact.formas.capsula
    val colorTexto = when (boton.estilo) {
        EstiloBotonAlerta.Destructivo, EstiloBotonAlerta.Principal -> colores.sobreAcento
        EstiloBotonAlerta.Normal -> colores.texto
    }
    val fondoModificador = when (boton.estilo) {
        EstiloBotonAlerta.Destructivo -> Modifier
            .bordeLuzCristal(formaCapsula)
            .rellenoCristal(colores.error, formaCapsula)
        EstiloBotonAlerta.Principal -> Modifier
            .bordeLuzCristal(formaCapsula)
            .rellenoCristal(colores.acento, formaCapsula)
        EstiloBotonAlerta.Normal -> Modifier.cristal(formaCapsula, NivelCristal.Control, conSombra = false)
    }
    val haptica = if (boton.estilo == EstiloBotonAlerta.Destructivo) TipoHaptica.Rechazar else TipoHaptica.Suave
    Box(
        modifier
            .pulsable(alPulsar = boton.alPulsar, haptica = haptica, formaFoco = formaParaCristal(formaCapsula)),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = AlertaRedact.altoMinimoBoton)
                .then(fondoModificador)
                .padding(horizontal = espacio.doce, vertical = espacio.ocho),
            contentAlignment = Alignment.Center
        ) {
            BasicText(
                boton.texto,
                style = tipos.llamada.copy(
                    color = colorTexto,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )
            )
        }
    }
}
