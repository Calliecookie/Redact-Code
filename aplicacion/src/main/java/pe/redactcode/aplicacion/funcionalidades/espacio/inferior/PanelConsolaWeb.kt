package pe.redactcode.aplicacion.funcionalidades.espacio.inferior

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.funcionalidades.editor.LineaConsola

@Composable
fun PanelConsolaWeb(lineas: List<LineaConsola>, modifier: Modifier = Modifier) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    if (lineas.isEmpty()) {
        BasicText(
            "La consola está vacía. Los mensajes de console.log y los errores de la página aparecerán aquí.",
            style = tipos.nota.copy(color = colores.textoSecundario),
            modifier = modifier.padding(espacio.doce)
        )
        return
    }
    SelectionContainer {
        LazyColumn(modifier.fillMaxSize()) {
            items(lineas) { l ->
                val color = when (l.nivel) {
                    "error" -> colores.error
                    "aviso" -> colores.aviso
                    else -> colores.texto
                }
                BasicText(
                    (if (l.linea > 0) "[${l.linea}] " else "") + l.mensaje,
                    style = tipos.codigo.copy(color = color),
                    modifier = Modifier.padding(horizontal = espacio.doce, vertical = espacio.cuatro)
                )
            }
        }
    }
}
