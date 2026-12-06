package pe.redactcode.aplicacion.funcionalidades.editor

import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import pe.redactcode.aplicacion.base.diseno.FormaContinua
import pe.redactcode.aplicacion.base.diseno.LocalVibracionRedact
import pe.redactcode.aplicacion.base.diseno.NivelCristal
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.TipoHaptica
import pe.redactcode.aplicacion.base.diseno.aTipoCompose
import pe.redactcode.aplicacion.base.diseno.cristal
import pe.redactcode.aplicacion.base.diseno.pulsable
import pe.redactcode.aplicacion.funcionalidades.editor.gestos.GestorJoystickCursor
import pe.redactcode.aplicacion.funcionalidades.editor.gestos.panelTactilPorPulsacionLarga
import pe.redactcode.nucleo.modelo.Lenguaje

private object BarraTeclasConstantes {
    val radioTecla = 9.dp
    val altoVisible = 36.dp
    val anchoMinimo = 38.dp
    const val FACTOR_TAMANO_TECLA = 15f / 13.5f
}

@Composable
fun BarraSimbolos(
    controlador: ControladorEditores,
    lenguaje: Lenguaje,
    modifier: Modifier = Modifier,
    mostrarSeparadorSuperior: Boolean = true,
    panelTactilActivo: Boolean = controlador.barraJoystickActivo,
    alAbrirPanelTactil: () -> Unit = {},
    alDeslizarPanelTactil: (dx: Float, dy: Float) -> Unit = { _, _ -> },
    alCerrarPanelTactil: () -> Unit = {}
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val movimiento = Redact.movimiento
    val densidad = LocalDensity.current.density
    val haptica = LocalHapticFeedback.current
    val vibracionInterfaz = LocalVibracionRedact.current
    val gestorJoystick = remember(controlador) { GestorJoystickCursor(controlador) }
    val estadoJoystick = gestorJoystick.estado
    val formaTecla = remember { FormaContinua(BarraTeclasConstantes.radioTecla) }
    val formaPanel = Redact.formas.capsula
    val estiloTecla = tipos.codigo.copy(
        fontSize = tipos.codigo.fontSize * BarraTeclasConstantes.FACTOR_TAMANO_TECLA,
        lineHeight = tipos.codigo.lineHeight * BarraTeclasConstantes.FACTOR_TAMANO_TECLA,
        color = colores.texto
    )
    val simbolos = remember(lenguaje) {
        buildList {
            add("Tab" to "Tab")
            addAll(listOf("{", "}", "(", ")", "[", "]", "<", ">", ";", ":", "=", "\"", "'", ".", ",", "_").map { it to it })
            when (lenguaje) {
                Lenguaje.PYTHON -> addAll(listOf("#", "+", "-", "*", "/", "%").map { it to it })
                Lenguaje.JAVASCRIPT -> addAll(listOf("=>", "`", "$", "!", "&", "|", "+", "-").map { it to it })
                Lenguaje.HTML -> addAll(listOf("/", "!", "-", "#").map { it to it })
                Lenguaje.CSS -> addAll(listOf("#", "-", "%", "!").map { it to it })
                else -> Unit
            }
        }
    }
    Column(modifier.fillMaxWidth().background(colores.celda)) {
        if (mostrarSeparadorSuperior) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(colores.separador))
        }
        Box(
            Modifier
                .fillMaxWidth()
                .panelTactilPorPulsacionLarga(
                    activo = panelTactilActivo,
                    alAbrir = { extendiendo ->
                        gestorJoystick.alAbrir(extendiendo)
                        if (vibracionInterfaz && controlador.vibracionGestosActivo) {
                            TipoHaptica.Seleccion.aTipoCompose()?.let { haptica.performHapticFeedback(it) }
                        }
                        alAbrirPanelTactil()
                    },
                    alDeslizar = { dx, dy, dtMs, extendiendo ->
                        gestorJoystick.alDeslizar(dx, dy, dtMs, densidad, extendiendo)
                        alDeslizarPanelTactil(dx, dy)
                    },
                    alCambiarExtension = { extendiendo ->
                        gestorJoystick.alCambiarExtension(extendiendo)
                        if (vibracionInterfaz && controlador.vibracionGestosActivo) {
                            TipoHaptica.Suave.aTipoCompose()?.let { haptica.performHapticFeedback(it) }
                        }
                    },
                    alCerrar = {
                        gestorJoystick.alCerrar()
                        alCerrarPanelTactil()
                    }
                )
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .graphicsLayer { alpha = if (estadoJoystick.activo) 0f else 1f }
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = espacio.ocho, vertical = espacio.cuatro),
                horizontalArrangement = Arrangement.spacedBy(espacio.cuatro),
                verticalAlignment = Alignment.CenterVertically
            ) {
                simbolos.forEach { (etiqueta, valor) ->
                    val descripcion = if (valor == "Tab") "Insertar sangría" else "Insertar $valor"
                    Box(
                        Modifier.pulsable(
                            alPulsar = { if (valor == "Tab") controlador.tabulacion() else controlador.insertar(valor) },
                            habilitado = !estadoJoystick.activo,
                            etiqueta = descripcion,
                            haptica = TipoHaptica.Seleccion,
                            formaFoco = formaTecla
                        ),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            Modifier
                                .defaultMinSize(minWidth = BarraTeclasConstantes.anchoMinimo, minHeight = BarraTeclasConstantes.altoVisible)
                                .background(colores.celdaAlta, formaTecla)
                                .padding(horizontal = espacio.doce, vertical = espacio.cuatro),
                            contentAlignment = Alignment.Center
                        ) {
                            BasicText(
                                etiqueta,
                                style = if (valor == "Tab") estiloTecla.copy(fontWeight = FontWeight.Medium) else estiloTecla
                            )
                        }
                    }
                }
            }
            androidx.compose.animation.AnimatedVisibility(
                visible = estadoJoystick.activo,
                modifier = Modifier
                    .matchParentSize()
                    .padding(horizontal = espacio.ocho, vertical = espacio.cuatro),
                enter = if (movimiento.animaciones) fadeIn(tween(120)) else fadeIn(snap()),
                exit = if (movimiento.animaciones) fadeOut(tween(120)) else fadeOut(snap())
            ) {
                val textoPosicion = "Línea ${estadoJoystick.linea} · Col ${estadoJoystick.columna}"
                val descripcionPanel = if (estadoJoystick.extendiendoSeleccion) {
                    "Panel de cursor. Desliza para mover y seleccionar. Línea ${estadoJoystick.linea}, Columna ${estadoJoystick.columna}"
                } else {
                    "Panel de cursor. Desliza para mover. Línea ${estadoJoystick.linea}, Columna ${estadoJoystick.columna}"
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .cristal(formaPanel, NivelCristal.Control)
                        .background(colores.acentoSuave.copy(alpha = 0.35f), formaPanel)
                        .padding(horizontal = espacio.dieciseis)
                        .semantics {
                            liveRegion = LiveRegionMode.Polite
                            contentDescription = descripcionPanel
                        },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (estadoJoystick.extendiendoSeleccion) {
                        Box(
                            Modifier
                                .padding(end = espacio.ocho)
                                .background(colores.acento, formaPanel)
                                .padding(horizontal = espacio.ocho, vertical = 2.dp)
                        ) {
                            BasicText(
                                "Selección",
                                style = tipos.nota.copy(
                                    color = colores.sobreAcento,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                        }
                    }
                    BasicText(
                        textoPosicion,
                        style = tipos.llamada.copy(
                            color = colores.texto,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }
            }
        }
    }
}
