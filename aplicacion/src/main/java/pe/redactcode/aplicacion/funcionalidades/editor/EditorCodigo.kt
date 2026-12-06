package pe.redactcode.aplicacion.funcionalidades.editor

import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.graphics.toColorInt
import io.github.rosemoe.sora.widget.schemes.EditorColorScheme
import pe.redactcode.aplicacion.base.diseno.ColoresRedact
import pe.redactcode.aplicacion.base.diseno.PaletaRedact
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.preferencias.PreferenciasUsuario
import pe.redactcode.aplicacion.funcionalidades.editor.gestos.ContenedorGestosEditor
import pe.redactcode.aplicacion.funcionalidades.editor.gestos.ControladorGestosEditor
import pe.redactcode.nucleo.extensiones.TemaExtension
import pe.redactcode.nucleo.modelo.Lenguaje

data class PosicionCursor(val linea: Int, val columna: Int, val seleccion: String = "")

@Immutable
data class EstadoSeleccionEditor(
    val activa: Boolean = false,
    val inicio: Int = 0,
    val fin: Int = 0,
    val lineaInicio: Int = 1,
    val columnaInicio: Int = 1,
    val lineaFin: Int = 1,
    val columnaFin: Int = 1,
    val arribaPx: Float = 0f,
    val abajoPx: Float = 0f,
    val altoEditorPx: Float = 0f,
    val menuSoraVisible: Boolean = false,
    val menuSoraArribaPx: Float = 0f,
    val menuSoraAbajoPx: Float = 0f
)

@Immutable
data class ColoresEsquemaEditor(
    val fondo: Color,
    val fondoNumeros: Color,
    val numeroLinea: Color,
    val numeroLineaActual: Color,
    val lineaActual: Color,
    val texto: Color,
    val palabraClave: Color,
    val cadena: Color,
    val numero: Color,
    val comentario: Color,
    val funcion: Color,
    val tipo: Color,
    val operador: Color,
    val etiqueta: Color,
    val atributo: Color,
    val seleccion: Color,
    val cursor: Color,
    val error: Color,
    val advertencia: Color,
    val celda: Color,
    val textoSecundario: Color
)

fun coloresEsquemaEditor(colores: ColoresRedact, tema: TemaExtension? = null): ColoresEsquemaEditor {
    val base = ColoresEsquemaEditor(
        fondo = colores.fondo,
        fondoNumeros = colores.fondo,
        numeroLinea = colores.iconoTenue,
        numeroLineaActual = PaletaRedact.altoContraste(colores).textoSecundario,
        lineaActual = colores.celda,
        texto = colores.texto,
        palabraClave = colores.editor.palabraClave,
        cadena = colores.editor.cadena,
        numero = colores.editor.numero,
        comentario = colores.editor.comentario,
        funcion = colores.editor.funcion,
        tipo = colores.editor.tipo,
        operador = colores.textoSecundario,
        etiqueta = colores.editor.palabraClave,
        atributo = colores.editor.funcion,
        seleccion = colores.acentoSuave,
        cursor = colores.acento,
        error = colores.error,
        advertencia = colores.aviso,
        celda = colores.celda,
        textoSecundario = colores.textoSecundario
    )
    if (tema == null) return base
    fun c(clave: String, actual: Color) =
        tema.colores[clave]?.let { runCatching { Color(it.toColorInt()) }.getOrNull() } ?: actual
    return base.copy(
        fondo = c("fondo", base.fondo),
        fondoNumeros = c("fondo", base.fondoNumeros),
        texto = c("texto", base.texto),
        lineaActual = c("lineaActual", base.lineaActual),
        numeroLinea = c("numeroLinea", base.numeroLinea),
        seleccion = c("seleccion", base.seleccion),
        cursor = c("cursor", base.cursor),
        palabraClave = c("palabraClave", base.palabraClave),
        cadena = c("cadena", base.cadena),
        numero = c("numero", base.numero),
        comentario = c("comentario", base.comentario),
        funcion = c("funcion", base.funcion),
        tipo = c("tipo", base.tipo),
        operador = c("operador", base.operador),
        etiqueta = c("etiqueta", base.etiqueta),
        atributo = c("atributo", base.atributo)
    )
}

internal fun esquemaEditorSora(c: ColoresEsquemaEditor) = EditorColorScheme().apply {
    setColor(EditorColorScheme.WHOLE_BACKGROUND, c.fondo.toArgb())
    setColor(EditorColorScheme.LINE_NUMBER_BACKGROUND, c.fondoNumeros.toArgb())
    setColor(EditorColorScheme.LINE_NUMBER, c.numeroLinea.toArgb())
    setColor(EditorColorScheme.LINE_NUMBER_CURRENT, c.numeroLineaActual.toArgb())
    setColor(EditorColorScheme.LINE_DIVIDER, c.fondo.toArgb())
    setColor(EditorColorScheme.CURRENT_LINE, c.lineaActual.toArgb())
    setColor(EditorColorScheme.TEXT_NORMAL, c.texto.toArgb())
    setColor(EditorColorScheme.KEYWORD, c.palabraClave.toArgb())
    setColor(EditorColorScheme.LITERAL, c.cadena.toArgb())
    setColor(EditorColorScheme.COMMENT, c.comentario.toArgb())
    setColor(EditorColorScheme.FUNCTION_NAME, c.funcion.toArgb())
    setColor(EditorColorScheme.OPERATOR, c.operador.toArgb())
    setColor(EditorColorScheme.HTML_TAG, c.etiqueta.toArgb())
    setColor(EditorColorScheme.ATTRIBUTE_NAME, c.atributo.toArgb())
    setColor(EditorColorScheme.ATTRIBUTE_VALUE, c.cadena.toArgb())
    setColor(EditorColorScheme.ANNOTATION, c.tipo.toArgb())
    setColor(IdColores.NUMERO, c.numero.toArgb())
    setColor(IdColores.TIPO, c.tipo.toArgb())
    setColor(EditorColorScheme.SELECTED_TEXT_BACKGROUND, c.seleccion.toArgb())
    setColor(EditorColorScheme.SELECTION_INSERT, c.cursor.toArgb())
    setColor(EditorColorScheme.SELECTION_HANDLE, c.cursor.toArgb())
    setColor(EditorColorScheme.PROBLEM_ERROR, c.error.toArgb())
    setColor(EditorColorScheme.PROBLEM_WARNING, c.advertencia.toArgb())
    setColor(EditorColorScheme.PROBLEM_TYPO, c.comentario.toArgb())
    setColor(EditorColorScheme.BLOCK_LINE, c.lineaActual.toArgb())
    setColor(EditorColorScheme.BLOCK_LINE_CURRENT, c.numeroLinea.toArgb())
    setColor(EditorColorScheme.SIDE_BLOCK_LINE, c.numeroLinea.toArgb())
    setColor(EditorColorScheme.MATCHED_TEXT_BACKGROUND, c.seleccion.toArgb())
    setColor(EditorColorScheme.HIGHLIGHTED_DELIMITERS_FOREGROUND, c.cursor.toArgb())
    setColor(EditorColorScheme.SCROLL_BAR_THUMB, c.numeroLinea.toArgb())
    setColor(EditorColorScheme.SCROLL_BAR_THUMB_PRESSED, c.texto.toArgb())
    setColor(EditorColorScheme.COMPLETION_WND_BACKGROUND, c.celda.toArgb())
    setColor(EditorColorScheme.COMPLETION_WND_CORNER, c.numeroLinea.toArgb())
    setColor(EditorColorScheme.COMPLETION_WND_TEXT_PRIMARY, c.texto.toArgb())
    setColor(EditorColorScheme.COMPLETION_WND_TEXT_SECONDARY, c.textoSecundario.toArgb())
    setColor(EditorColorScheme.COMPLETION_WND_ITEM_CURRENT, c.seleccion.toArgb())
    setColor(EditorColorScheme.TEXT_ACTION_WINDOW_BACKGROUND, c.celda.toArgb())
    setColor(EditorColorScheme.TEXT_ACTION_WINDOW_ICON_COLOR, c.texto.toArgb())
    setColor(EditorColorScheme.NON_PRINTABLE_CHAR, c.numeroLinea.toArgb())
}

@Composable
fun rememberControladorEditores(): ControladorEditores {
    val contexto = LocalContext.current
    val controlador = remember { ControladorEditores(contexto) }
    DisposableEffect(controlador) { onDispose { controlador.liberarTodo() } }
    return controlador
}

@Composable
fun VistaEditor(
    controlador: ControladorEditores,
    clave: String,
    textoInicial: String,
    lenguaje: Lenguaje,
    preferencias: PreferenciasUsuario,
    modifier: Modifier = Modifier,
    tema: TemaExtension? = null,
    gestosActivos: Boolean = false,
    controladorGestos: ControladorGestosEditor = remember { ControladorGestosEditor() }
) {
    val coloresRedact = Redact.colores
    val colores = remember(coloresRedact, tema) { coloresEsquemaEditor(coloresRedact, tema) }
    AndroidView(
        modifier = modifier,
        factory = { ctx -> ContenedorGestosEditor(ctx) },
        update = { contenedor ->
            contenedor.controlador = controladorGestos
            contenedor.alTocar = { tocando -> controlador.teclado.dedoTocando = tocando }
            controladorGestos.detector.umbralMantenerMs = preferencias.tiempoTomarMs.toLong()
            controladorGestos.activado = gestosActivos
            val editor = controlador.obtener(clave, textoInicial, lenguaje, preferencias, colores)
            if (contenedor.childCount != 1 || contenedor.getChildAt(0) !== editor) {
                contenedor.removeAllViews()
                (editor.parent as? ViewGroup)?.removeView(editor)
                contenedor.addView(editor, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
            }
        }
    )
}
