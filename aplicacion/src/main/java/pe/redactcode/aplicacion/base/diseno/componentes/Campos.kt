package pe.redactcode.aplicacion.base.diseno.componentes

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Search
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import pe.redactcode.aplicacion.base.diseno.FormaContinua
import pe.redactcode.aplicacion.base.diseno.NivelCristal
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.TipoHaptica
import pe.redactcode.aplicacion.base.diseno.anilloFoco
import pe.redactcode.aplicacion.base.diseno.cristal
import pe.redactcode.aplicacion.base.diseno.formaParaCristal
import pe.redactcode.aplicacion.base.diseno.pulsable

object CamposRedact {
    val altoMinimo: Dp = 44.dp
    val radioMultilinea: Dp = 20.dp
    val tamanoIconoMensaje: Dp = 14.dp
    val tamanoIconoBusqueda: Dp = 18.dp
    val tamanoIconoBorrar: Dp = 14.dp
    val grosorError: Dp = 1.dp
    const val LINEAS_MINIMAS = 3
    const val OPACIDAD_DESHABILITADO = 0.4f
}

@Composable
fun CampoTexto(
    valor: String,
    alCambiar: (String) -> Unit,
    modifier: Modifier = Modifier,
    etiqueta: String? = null,
    marcador: String? = null,
    ayuda: String? = null,
    error: String? = null,
    maximoCaracteres: Int? = null,
    multilinea: Boolean = false,
    habilitado: Boolean = true,
    opcionesTeclado: KeyboardOptions = KeyboardOptions.Default,
    transformacionVisual: VisualTransformation = VisualTransformation.None
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val forma = if (multilinea) remember { FormaContinua(CamposRedact.radioMultilinea) } else Redact.formas.capsula
    val formaBorde = formaParaCristal(forma)
    val estiloTexto = tipos.cuerpo.copy(color = colores.texto)
    val contorno = if (error != null) Modifier.border(CamposRedact.grosorError, colores.error, formaBorde) else Modifier
    val mensaje = error ?: ayuda
    Column(modifier) {
        if (etiqueta != null) {
            BasicText(
                etiqueta,
                modifier = Modifier.padding(start = espacio.cuatro, bottom = espacio.cuatro),
                style = tipos.nota.copy(color = colores.textoSecundario, fontWeight = FontWeight.SemiBold)
            )
        }
        BasicTextField(
            value = valor,
            onValueChange = { nuevo ->
                if (maximoCaracteres == null || nuevo.length <= maximoCaracteres) alCambiar(nuevo)
            },
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer { alpha = if (habilitado) 1f else CamposRedact.OPACIDAD_DESHABILITADO }
                .anilloFoco(forma)
                .cristal(forma, NivelCristal.Control, conSombra = false)
                .then(contorno)
                .semantics {
                    if (etiqueta != null) contentDescription = etiqueta
                    if (error != null) this.error(error)
                },
            enabled = habilitado,
            textStyle = estiloTexto,
            cursorBrush = SolidColor(colores.acento),
            singleLine = !multilinea,
            minLines = if (multilinea) CamposRedact.LINEAS_MINIMAS else 1,
            keyboardOptions = opcionesTeclado,
            visualTransformation = transformacionVisual,
            decorationBox = { campoInterno ->
                Box(
                    Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = CamposRedact.altoMinimo)
                        .padding(horizontal = if (multilinea) espacio.doce else espacio.dieciseis, vertical = espacio.ocho),
                    contentAlignment = if (multilinea) Alignment.TopStart else Alignment.CenterStart
                ) {
                    if (valor.isEmpty() && marcador != null) {
                        BasicText(marcador, style = estiloTexto.copy(color = colores.textoSecundario))
                    }
                    campoInterno()
                }
            }
        )
        if (mensaje != null || maximoCaracteres != null) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(start = espacio.cuatro, end = espacio.cuatro, top = espacio.cuatro),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                if (mensaje != null) {
                    val colorMensaje = if (error != null) colores.error else colores.textoSecundario
                    Row(Modifier.weight(1f), verticalAlignment = Alignment.Top) {
                        IconoRedact(
                            if (error != null) Icons.Rounded.ErrorOutline else Icons.Rounded.Info,
                            colorMensaje,
                            CamposRedact.tamanoIconoMensaje,
                            Modifier.padding(top = espacio.cuatro)
                        )
                        Spacer(Modifier.width(espacio.cuatro))
                        BasicText(mensaje, style = tipos.nota.copy(color = colorMensaje))
                    }
                } else {
                    Spacer(Modifier.weight(1f))
                }
                if (maximoCaracteres != null) {
                    Spacer(Modifier.width(espacio.ocho))
                    BasicText(
                        "${valor.length}/$maximoCaracteres",
                        style = tipos.nota.copy(color = colores.textoSecundario)
                    )
                }
            }
        }
    }
}

@Composable
fun CampoBusqueda(
    valor: String,
    alCambiar: (String) -> Unit,
    modifier: Modifier = Modifier,
    marcador: String = "Buscar",
    alBuscar: () -> Unit = {},
    alCancelar: () -> Unit = {},
    habilitado: Boolean = true
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val movimiento = Redact.movimiento
    val foco = LocalFocusManager.current
    var enfocado by remember { mutableStateOf(false) }
    val forma = Redact.formas.capsula
    val estiloTexto = tipos.cuerpo.copy(color = colores.texto)
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Row(
            Modifier
                .weight(1f)
                .graphicsLayer { alpha = if (habilitado) 1f else CamposRedact.OPACIDAD_DESHABILITADO }
                .anilloFoco(forma)
                .cristal(forma, NivelCristal.Control, conSombra = false)
                .defaultMinSize(minHeight = CamposRedact.altoMinimo)
                .padding(start = espacio.dieciseis, end = espacio.cuatro),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconoRedact(Icons.Rounded.Search, colores.textoSecundario, CamposRedact.tamanoIconoBusqueda)
            BasicTextField(
                value = valor,
                onValueChange = alCambiar,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = espacio.ocho, vertical = espacio.ocho)
                    .onFocusChanged { enfocado = it.isFocused },
                enabled = habilitado,
                textStyle = estiloTexto,
                cursorBrush = SolidColor(colores.acento),
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { alBuscar() }),
                decorationBox = { campoInterno ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (valor.isEmpty()) {
                            BasicText(marcador, style = estiloTexto.copy(color = colores.textoSecundario))
                        }
                        campoInterno()
                    }
                }
            )
            if (valor.isNotEmpty() && habilitado) {
                Box(
                    Modifier.pulsable(
                        alPulsar = { alCambiar("") },
                        etiqueta = "Borrar búsqueda",
                        haptica = TipoHaptica.Ninguna,
                        formaFoco = CircleShape
                    )
                ) {
                    Box(
                        Modifier
                            .background(colores.iconoTenue, CircleShape)
                            .padding(espacio.cuatro)
                    ) {
                        IconoRedact(Icons.Rounded.Close, colores.celda, CamposRedact.tamanoIconoBorrar)
                    }
                }
            }
        }
        AnimatedVisibility(
            visible = enfocado,
            enter = if (movimiento.reducirMovimiento) {
                fadeIn(movimiento.duracion())
            } else {
                fadeIn(movimiento.suave()) + expandHorizontally(movimiento.suave())
            },
            exit = if (movimiento.reducirMovimiento) {
                fadeOut(movimiento.duracion())
            } else {
                fadeOut(movimiento.suave()) + shrinkHorizontally(movimiento.suave())
            }
        ) {
            BasicText(
                "Cancelar",
                modifier = Modifier
                    .padding(start = espacio.doce)
                    .pulsable(
                        alPulsar = {
                            foco.clearFocus(force = true)
                            alCambiar("")
                            alCancelar()
                        },
                        haptica = TipoHaptica.Ninguna,
                        formaFoco = Redact.formas.etiqueta
                    ),
                style = tipos.cuerpo.copy(color = colores.acento)
            )
        }
    }
}
