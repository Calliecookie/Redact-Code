package pe.redactcode.aplicacion.funcionalidades.espacio.inferior

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.sp
import pe.redactcode.aplicacion.base.diseno.PulsableRedact
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.componentes.BotonIcono
import pe.redactcode.aplicacion.base.diseno.componentes.Etiqueta

@Composable
internal fun EntradaComando(
    prefijo: String,
    habilitado: Boolean,
    tamano: Int,
    alEnviar: (String) -> Unit,
    descripcion: String,
    modifier: Modifier = Modifier,
    alHistorial: ((Boolean) -> String?)? = null,
    alCompletar: ((String) -> String?)? = null,
    solicitarFocoAlHabilitar: Boolean = false
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    var texto by remember { mutableStateOf("") }
    val teclado = LocalSoftwareKeyboardController.current
    val foco = remember { FocusRequester() }
    LaunchedEffect(habilitado, solicitarFocoAlHabilitar) {
        if (solicitarFocoAlHabilitar && habilitado) {
            foco.requestFocus()
            teclado?.show()
        }
    }
    val enviar = {
        if (habilitado) {
            val c = texto
            texto = ""
            alEnviar(c)
        }
    }
    val estilo = Redact.tipos.codigo.copy(fontSize = tamano.sp, color = colores.texto)
    Row(
        modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = espacio.cuarentaYOcho)
            .background(colores.celda)
            .graphicsLayer { alpha = if (habilitado) 1f else PulsableRedact.OPACIDAD_DESHABILITADO }
            .padding(horizontal = espacio.doce, vertical = espacio.cuatro),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BasicText(prefijo, style = estilo.copy(color = colores.acento), maxLines = 1)
        Box(
            Modifier
                .weight(1f)
                .defaultMinSize(minHeight = espacio.cuarentaYOcho)
                .padding(start = espacio.ocho),
            contentAlignment = Alignment.CenterStart
        ) {
            BasicTextField(
                value = texto,
                onValueChange = { texto = it },
                enabled = habilitado,
                singleLine = true,
                textStyle = estilo,
                cursorBrush = SolidColor(colores.acento),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    autoCorrectEnabled = false,
                    imeAction = ImeAction.Send
                ),
                keyboardActions = KeyboardActions(onSend = { enviar() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(foco)
                    .semantics { contentDescription = descripcion }
            )
        }
        if (alHistorial != null) {
            BotonIcono(
                Icons.Rounded.KeyboardArrowUp,
                "Comando anterior",
                { alHistorial(true)?.let { texto = it } },
                habilitado = habilitado
            )
            BotonIcono(
                Icons.Rounded.KeyboardArrowDown,
                "Comando siguiente",
                { alHistorial(false)?.let { texto = it } },
                habilitado = habilitado
            )
        }
        if (alCompletar != null) {
            Spacer(Modifier.width(espacio.cuatro))
            Etiqueta("Tab", habilitado = habilitado, alPulsar = { alCompletar(texto)?.let { texto = it } })
        }
        if (alHistorial == null && alCompletar == null) {
            BotonIcono(
                Icons.AutoMirrored.Rounded.Send,
                "Enviar",
                enviar,
                habilitado = habilitado
            )
        }
    }
}
