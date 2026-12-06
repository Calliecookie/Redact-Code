package pe.redactcode.aplicacion.funcionalidades.espacio.inferior

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pe.redactcode.aplicacion.base.diseno.Redact

@Composable
fun Consola(texto: String, color: Color, modifier: Modifier = Modifier) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val forma = Redact.formas.campo
    val estilo = Redact.tipos.codigo.copy(
        fontSize = 12.5.sp,
        lineHeight = 18.sp,
        color = color
    )
    SelectionContainer {
        BasicText(
            texto,
            modifier = modifier
                .fillMaxWidth()
                .clip(forma)
                .background(colores.fondo, forma)
                .border(1.dp, colores.separador, forma)
                .horizontalScroll(rememberScrollState())
                .padding(espacio.doce),
            style = estilo,
            softWrap = false
        )
    }
}
