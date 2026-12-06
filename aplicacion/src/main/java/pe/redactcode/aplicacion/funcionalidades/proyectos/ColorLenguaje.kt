package pe.redactcode.aplicacion.funcionalidades.proyectos

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import pe.redactcode.aplicacion.base.diseno.ColoresRedact
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.componentes.EtiquetasRedact
import pe.redactcode.nucleo.modelo.Lenguaje

fun siglaLenguaje(lenguaje: Lenguaje): String = when (lenguaje) {
    Lenguaje.PYTHON -> "py"
    Lenguaje.JAVASCRIPT -> "js"
    Lenguaje.HTML -> "web"
    Lenguaje.CSS -> "css"
    Lenguaje.JSON -> "json"
    Lenguaje.TEXTO -> "txt"
}

fun colorLenguaje(lenguaje: Lenguaje, colores: ColoresRedact): Color = when (lenguaje) {
    Lenguaje.PYTHON -> colores.editor.funcion
    Lenguaje.JAVASCRIPT -> colores.editor.numero
    Lenguaje.HTML -> colores.editor.palabraClave
    Lenguaje.CSS -> colores.editor.tipo
    Lenguaje.JSON -> colores.editor.cadena
    Lenguaje.TEXTO -> colores.textoSecundario
}

fun fondoInsigniaLenguaje(lenguaje: Lenguaje, colores: ColoresRedact): Color {
    val tinte = colorLenguaje(lenguaje, colores)
    return tinte.copy(alpha = if (colores.esOscuro) 0.16f else 0.07f)
}

@Composable
fun InsigniaLenguaje(lenguaje: Lenguaje, modifier: Modifier = Modifier) {
    val colores = Redact.colores
    val colorTexto = colorLenguaje(lenguaje, colores)
    val fondo = fondoInsigniaLenguaje(lenguaje, colores)
    val estilo = Redact.tipos.codigo.copy(
        fontSize = Redact.tipos.nota.fontSize,
        lineHeight = Redact.tipos.nota.lineHeight,
        fontWeight = FontWeight.Bold,
        color = colorTexto
    )
    Box(
        modifier
            .defaultMinSize(minWidth = EtiquetasRedact.tamanoCuadro, minHeight = EtiquetasRedact.tamanoCuadro)
            .clip(Redact.formas.etiqueta)
            .background(fondo, Redact.formas.etiqueta)
            .padding(horizontal = Redact.espacio.cuatro)
            .clearAndSetSemantics { contentDescription = lenguaje.nombreVisible },
        contentAlignment = Alignment.Center
    ) {
        BasicText(siglaLenguaje(lenguaje), style = estilo, maxLines = 1)
    }
}
