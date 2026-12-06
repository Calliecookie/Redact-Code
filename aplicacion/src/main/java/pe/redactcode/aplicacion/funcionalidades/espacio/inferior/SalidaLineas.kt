package pe.redactcode.aplicacion.funcionalidades.espacio.inferior

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.sp
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.funcionalidades.terminal.LineaTerminal
import pe.redactcode.aplicacion.funcionalidades.terminal.TipoLineaTerminal

@Composable
internal fun SalidaLineas(lineas: List<LineaTerminal>, tamano: Int, modifier: Modifier = Modifier, pie: @Composable () -> Unit) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val estado = rememberLazyListState()
    LaunchedEffect(lineas.size) { if (lineas.isNotEmpty()) estado.animateScrollToItem(lineas.size) }
    val baseEstilo = Redact.tipos.codigo.copy(
        fontSize = tamano.sp,
        lineHeight = (tamano * 1.45f).sp
    )
    SelectionContainer {
        LazyColumn(modifier.fillMaxSize().padding(horizontal = espacio.doce), state = estado) {
            items(lineas.size) { i ->
                val l = lineas[i]
                val color = when (l.tipo) {
                    TipoLineaTerminal.COMANDO -> colores.acento
                    TipoLineaTerminal.SALIDA -> colores.texto
                    TipoLineaTerminal.ERROR -> colores.error
                    TipoLineaTerminal.INFO -> colores.textoSecundario
                }
                BasicText(l.texto, style = baseEstilo.copy(color = color))
            }
            item { pie() }
        }
    }
}
