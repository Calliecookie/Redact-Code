package pe.redactcode.aplicacion.funcionalidades.editor

import android.content.Context
import android.graphics.Typeface
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.res.ResourcesCompat
import io.github.rosemoe.sora.event.ContentChangeEvent
import io.github.rosemoe.sora.event.ScrollEvent
import io.github.rosemoe.sora.event.SelectionChangeEvent
import io.github.rosemoe.sora.lang.diagnostic.DiagnosticRegion
import io.github.rosemoe.sora.widget.CodeEditor
import io.github.rosemoe.sora.widget.EditorSearcher
import io.github.rosemoe.sora.widget.component.EditorAutoCompletion
import io.github.rosemoe.sora.widget.component.EditorTextActionWindow
import pe.redactcode.aplicacion.R
import pe.redactcode.aplicacion.base.preferencias.FuenteEditor
import pe.redactcode.aplicacion.base.preferencias.PreferenciasUsuario
import pe.redactcode.aplicacion.funcionalidades.editor.gestos.GestorSeleccionInteligente
import pe.redactcode.aplicacion.funcionalidades.editor.gestos.TecladoInteligente
import pe.redactcode.nucleo.edicion.ModoArrastreTexto
import pe.redactcode.nucleo.edicion.RangoTexto
import pe.redactcode.nucleo.edicion.calcularMovimiento
import pe.redactcode.nucleo.extensiones.FragmentoExtension
import pe.redactcode.nucleo.modelo.Diagnostico
import pe.redactcode.nucleo.modelo.Lenguaje
import pe.redactcode.nucleo.modelo.Severidad

@Stable
class ControladorEditores(private val contexto: Context) {
    private val editores = LinkedHashMap<String, CodeEditor>()
    private var activo: String? = null
    var alCambiarTexto: (String, String) -> Unit = { _, _ -> }
    var alEditarSinCopia: ((String) -> Unit)? = null
    var alMoverCursor: (String, PosicionCursor) -> Unit = { _, _ -> }
    var fragmentos: List<FragmentoExtension> = emptyList()
    val teclado = TecladoInteligente()
    val seleccionInteligente = GestorSeleccionInteligente(this)
    var barraJoystickActivo by mutableStateOf(true)
    var vibracionGestosActivo by mutableStateOf(true)
    var estadoSeleccion by mutableStateOf(EstadoSeleccionEditor())
        private set

    val editorActivo: CodeEditor? get() = activo?.let { editores[it] }

    fun obtener(
        clave: String,
        texto: String,
        lenguaje: Lenguaje,
        preferencias: PreferenciasUsuario,
        colores: ColoresEsquemaEditor
    ): CodeEditor {
        barraJoystickActivo = preferencias.barraJoystick
        vibracionGestosActivo = preferencias.vibracionGestos
        val existente = editores[clave]
        if (existente != null) {
            activo = clave
            sincronizarEstadoCursor()
            return existente
        }
        val editor = CodeEditor(contexto)
        configurar(editor, lenguaje, preferencias, colores, clave.substringAfterLast('/'))
        teclado.sinContar { editor.setText(texto) }
        editor.subscribeAlways(ContentChangeEvent::class.java) { evento ->
            if (evento.action != ContentChangeEvent.ACTION_SET_NEW_TEXT) {
                teclado.alCambiarTexto()
                val sinCopia = alEditarSinCopia
                if (sinCopia != null) sinCopia(clave) else alCambiarTexto(clave, editor.text.toString())
            }
            if (activo == clave) sincronizarEstadoCursor()
        }
        editor.subscribeAlways(SelectionChangeEvent::class.java) {
            teclado.alMoverCursor()
            val cursor = editor.cursor
            alMoverCursor(clave, PosicionCursor(cursor.leftLine + 1, cursor.leftColumn + 1))
            if (activo == clave) sincronizarEstadoCursor()
        }
        editor.subscribeAlways(ScrollEvent::class.java) {
            if (activo == clave && editor.cursor.isSelected) {
                sincronizarEstadoCursor()
            }
        }
        editores[clave] = editor
        activo = clave
        sincronizarEstadoCursor()
        return editor
    }

    fun sincronizarEstadoCursor() {
        val editor = editorActivo
        if (editor == null) {
            estadoSeleccion = EstadoSeleccionEditor()
            return
        }
        val cursor = editor.cursor
        if (!cursor.isSelected || cursor.left >= cursor.right) {
            if (estadoSeleccion.activa) {
                estadoSeleccion = EstadoSeleccionEditor()
            }
            return
        }
        val altoFila = editor.rowHeight.toFloat().coerceAtLeast(1f)
        val arribaPx = editor.getCharOffsetY(cursor.leftLine, cursor.leftColumn) - altoFila
        val abajoPx = editor.getCharOffsetY(cursor.rightLine, cursor.rightColumn)
        val altoEditor = editor.height.toFloat()
        val ventana = runCatching { editor.getComponent(EditorTextActionWindow::class.java) }.getOrNull()
        val menuSoraVisible = ventana?.isEnabled == true
        val altoMenuSora = (ventana?.height?.toFloat()?.takeIf { it > 0f }
            ?: (52f * editor.resources.displayMetrics.density))
        val menuSoraArriba = if (arribaPx - altoFila * 1.5f > altoMenuSora) {
            (arribaPx - altoFila * 1.5f - altoMenuSora).coerceAtLeast(0f)
        } else {
            val maxArriba = (altoEditor - altoMenuSora - 5f).coerceAtLeast(0f)
            (abajoPx + altoFila * 0.5f).coerceIn(0f, maxArriba)
        }
        estadoSeleccion = EstadoSeleccionEditor(
            activa = true,
            inicio = cursor.left,
            fin = cursor.right,
            lineaInicio = cursor.leftLine + 1,
            columnaInicio = cursor.leftColumn + 1,
            lineaFin = cursor.rightLine + 1,
            columnaFin = cursor.rightColumn + 1,
            arribaPx = arribaPx,
            abajoPx = abajoPx,
            altoEditorPx = altoEditor,
            menuSoraVisible = menuSoraVisible,
            menuSoraArribaPx = menuSoraArriba,
            menuSoraAbajoPx = menuSoraArriba + altoMenuSora
        )
    }

    fun seleccionarRango(inicio: Int, fin: Int): Boolean {
        val editor = editorActivo ?: return false
        val contenido = editor.text
        val ini = inicio.coerceIn(0, contenido.length)
        val finSeguro = fin.coerceIn(ini, contenido.length)
        teclado.sinContar {
            if (ini == finSeguro) {
                val p = contenido.indexer.getCharPosition(ini)
                editor.setSelection(p.line, p.column, true, SelectionChangeEvent.CAUSE_UNKNOWN)
            } else {
                val pIni = contenido.indexer.getCharPosition(ini)
                val pFin = contenido.indexer.getCharPosition(finSeguro)
                editor.setSelectionRegion(
                    pIni.line,
                    pIni.column,
                    pFin.line,
                    pFin.column,
                    true,
                    SelectionChangeEvent.CAUSE_UNKNOWN
                )
            }
        }
        sincronizarEstadoCursor()
        return true
    }

    fun configurar(
        editor: CodeEditor,
        lenguaje: Lenguaje,
        preferencias: PreferenciasUsuario,
        colores: ColoresEsquemaEditor,
        nombreArchivo: String = ""
    ) {
        barraJoystickActivo = preferencias.barraJoystick
        vibracionGestosActivo = preferencias.vibracionGestos
        val fuente = if (preferencias.fuenteEditor == FuenteEditor.JETBRAINS_MONO) {
            ResourcesCompat.getFont(contexto, R.font.jetbrains_mono_regular) ?: Typeface.MONOSPACE
        } else Typeface.MONOSPACE
        editor.typefaceText = fuente
        editor.typefaceLineNumber = fuente
        editor.setTextSize(preferencias.tamanoFuenteEditor.toFloat())
        editor.tabWidth = preferencias.sangriaEspacios
        editor.setWordwrap(preferencias.ajusteLinea)
        editor.setPinLineNumber(true)
        editor.setLineNumberEnabled(preferencias.numerosLinea)
        editor.setHighlightCurrentLine(preferencias.resaltarLineaActual)
        editor.setLineSpacing(0f, preferencias.interlineadoEditor)
        editor.setLigatureEnabled(preferencias.ligaduras)
        editor.setCursorWidth(2f * editor.resources.displayMetrics.density)
        editor.nonPrintablePaintingFlags = if (preferencias.mostrarInvisibles) {
            CodeEditor.FLAG_DRAW_WHITESPACE_LEADING or CodeEditor.FLAG_DRAW_WHITESPACE_INNER or CodeEditor.FLAG_DRAW_WHITESPACE_TRAILING
        } else 0
        runCatching { editor.getComponent(EditorAutoCompletion::class.java).isEnabled = preferencias.autocompletado }
        editor.setCursorAnimationEnabled(preferencias.animaciones)
        editor.setScalable(true)
        editor.setBlockLineEnabled(true)
        editor.props.symbolPairAutoCompletion = preferencias.autocierre
        editor.props.autoIndent = true
        editor.props.deleteEmptyLineFast = false
        editor.props.highlightMatchingDelimiters = true
        editor.props.stickyScroll = preferencias.stickyScroll && (lenguaje == Lenguaje.PYTHON || lenguaje == Lenguaje.JAVASCRIPT)
        editor.isDisableSoftKbdIfHardKbdAvailable = Settings.Secure.getInt(contexto.contentResolver, "show_ime_with_hard_keyboard", 0) != 1
        editor.setEditorLanguage(LenguajeEditor(lenguaje, preferencias.sangriaEspacios, preferencias.autocierre, preferencias.autocompletado, fragmentos, nombreArchivo))
        editor.colorScheme = esquemaEditorSora(colores)
        editor.contentDescription = "Editor de código ${lenguaje.nombreVisible}"
    }

    fun reconfigurarTodos(
        lenguajes: Map<String, Lenguaje>,
        preferencias: PreferenciasUsuario,
        colores: ColoresEsquemaEditor
    ) {
        editores.forEach { (clave, editor) ->
            configurar(editor, lenguajes[clave] ?: Lenguaje.TEXTO, preferencias, colores, clave.substringAfterLast('/'))
        }
    }

    fun texto(clave: String): String? = editores[clave]?.text?.toString()

    fun seleccionActiva(): String {
        val editor = editorActivo ?: return ""
        val c = editor.cursor
        return if (c.isSelected) editor.text.subSequence(c.left, c.right).toString() else ""
    }

    fun haySeleccion(): Boolean = editorActivo?.cursor?.isSelected == true

    fun estaModificado(clave: String, textoGuardado: String): Boolean {
        val contenido = editores[clave]?.text ?: return false
        if (contenido.length != textoGuardado.length) return true
        val totalLineas = contenido.lineCount
        var indice = 0
        for (l in 0 until totalLineas) {
            val linea = contenido.getLine(l)
            val longitudLinea = linea.length
            for (c in 0 until longitudLinea) {
                if (indice >= textoGuardado.length || linea[c] != textoGuardado[indice]) return true
                indice++
            }
            if (l < totalLineas - 1) {
                if (indice >= textoGuardado.length || textoGuardado[indice] != '\n') return true
                indice++
            }
        }
        return indice != textoGuardado.length
    }

    fun reemplazarTexto(clave: String, texto: String) {
        teclado.sinContar { editores[clave]?.setText(texto) }
    }

    fun reemplazarDocumento(clave: String, texto: String) {
        val editor = editores[clave] ?: return
        if (!estaModificado(clave, texto)) return
        val contenido = editor.text
        val ultima = contenido.lineCount - 1
        teclado.sinContar { contenido.replace(0, 0, ultima, contenido.getColumnCount(ultima), texto) }
    }

    fun claves(): Set<String> = editores.keys.toSet()

    fun renombrarClave(anterior: String, nueva: String) {
        val editor = editores.remove(anterior) ?: return
        editores[nueva] = editor
        if (activo == anterior) activo = nueva
    }

    fun duplicarLinea() {
        val editor = editorActivo ?: return
        val c = editor.cursor
        val texto = editor.text
        if (c.isSelected) {
            val seleccion = texto.subSequence(c.left, c.right).toString()
            texto.insert(c.rightLine, c.rightColumn, seleccion)
        } else {
            val linea = c.leftLine
            texto.insert(linea, texto.getColumnCount(linea), "\n" + texto.getLineString(linea))
        }
    }

    fun moverLinea(arriba: Boolean) {
        val editor = editorActivo ?: return
        val texto = editor.text
        val linea = editor.cursor.leftLine
        val columna = editor.cursor.leftColumn
        val otra = if (arriba) linea - 1 else linea + 1
        if (otra < 0 || otra >= texto.lineCount) return
        val actual = texto.getLineString(linea)
        val vecina = texto.getLineString(otra)
        val primera = minOf(linea, otra)
        val segunda = maxOf(linea, otra)
        val nuevo = if (arriba) actual + "\n" + vecina else vecina + "\n" + actual
        texto.replace(primera, 0, segunda, texto.getColumnCount(segunda), nuevo)
        editor.setSelection(otra, columna.coerceAtMost(actual.length))
    }

    fun alternarComentario(lenguaje: Lenguaje) {
        val editor = editorActivo ?: return
        val texto = editor.text
        val c = editor.cursor
        val (inicio, fin) = when (lenguaje) {
            Lenguaje.PYTHON -> "# " to ""
            Lenguaje.JAVASCRIPT -> "// " to ""
            Lenguaje.CSS -> "/* " to " */"
            Lenguaje.HTML -> "<!-- " to " -->"
            else -> return
        }
        val desde = c.leftLine
        val hasta = c.rightLine
        val lineas = (desde..hasta).map { texto.getLineString(it) }
        val comentadas = lineas.filter { it.isNotBlank() }.all { it.trimStart().startsWith(inicio.trim()) }
        val resultado = lineas.map { l ->
            if (l.isBlank()) l
            else if (comentadas) {
                val sangria = l.takeWhile { it == ' ' || it == '\t' }
                var cuerpo = l.drop(sangria.length).removePrefix(inicio).removePrefix(inicio.trim())
                if (fin.isNotEmpty()) cuerpo = cuerpo.removeSuffix(fin).removeSuffix(fin.trim())
                sangria + cuerpo
            } else {
                val sangria = l.takeWhile { it == ' ' || it == '\t' }
                sangria + inicio + l.drop(sangria.length) + fin
            }
        }
        texto.replace(desde, 0, hasta, texto.getColumnCount(hasta), resultado.joinToString("\n"))
    }

    fun seleccionarTodo() = editorActivo?.selectAll()

    fun cursorActivo(): Pair<Int, Int>? = editorActivo?.cursor?.let { it.leftLine + 1 to it.leftColumn + 1 }

    fun cerrar(clave: String) {
        editores.remove(clave)?.release()
        if (activo == clave) {
            activo = null
            estadoSeleccion = EstadoSeleccionEditor()
        }
    }

    fun ocultarTeclado() {
        editorActivo?.let {
            it.hideSoftInput()
            val gestor = contexto.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            it.windowToken?.let { token -> gestor?.hideSoftInputFromWindow(token, 0) }
            it.clearFocus()
        }
    }

    fun ampliarSeleccion(lenguaje: Lenguaje): Boolean = seleccionInteligente.ampliarDesdeMenu(lenguaje)

    fun reducirSeleccion(): Boolean = seleccionInteligente.reducirDesdeMenu()

    fun totalLineasActivas(): Int = editorActivo?.text?.lineCount ?: 0

    fun moverSeleccionALinea(lineaDestino: Int): Boolean {
        val editor = editorActivo ?: return false
        if (!editor.editable || editor.isFormatting) return false
        val cursor = editor.cursor
        if (!cursor.isSelected || cursor.left >= cursor.right) return false
        val contenido = editor.text
        val texto = contenido.toString()
        val origen = RangoTexto(
            cursor.left.coerceIn(0, texto.length),
            cursor.right.coerceIn(0, texto.length)
        )
        val lineaCero = (lineaDestino - 1).coerceIn(0, (contenido.lineCount - 1).coerceAtLeast(0))
        val destino = contenido.getCharIndex(lineaCero, 0).coerceIn(0, texto.length)
        val resultado = calcularMovimiento(texto, origen, destino, ModoArrastreTexto.MOVER)
        if (resultado.cancelado) return false
        val inicioSpan = minOf(origen.inicio, destino)
        val finSpan = maxOf(origen.fin, destino)
        teclado.sinContar {
            contenido.beginBatchEdit()
            try {
                val pIni = contenido.indexer.getCharPosition(inicioSpan)
                val pFin = contenido.indexer.getCharPosition(finSpan)
                contenido.replace(
                    pIni.line,
                    pIni.column,
                    pFin.line,
                    pFin.column,
                    resultado.texto.substring(inicioSpan, finSpan)
                )
            } finally {
                contenido.endBatchEdit()
            }
            val sIni = contenido.indexer.getCharPosition(resultado.seleccion.inicio.coerceIn(0, contenido.length))
            val sFin = contenido.indexer.getCharPosition(resultado.seleccion.fin.coerceIn(0, contenido.length))
            editor.setSelectionRegion(
                sIni.line,
                sIni.column,
                sFin.line,
                sFin.column,
                true,
                SelectionChangeEvent.CAUSE_UNKNOWN
            )
        }
        editor.ensureSelectionVisible()
        sincronizarEstadoCursor()
        return true
    }

    fun liberarTodo() {
        ocultarTeclado()
        seleccionInteligente.limpiar()
        editores.values.forEach { it.release() }
        editores.clear()
        activo = null
        estadoSeleccion = EstadoSeleccionEditor()
    }

    fun insertar(texto: String) {
        val editor = editorActivo ?: return
        editor.commitText(texto)
    }

    fun insertarBloque(texto: String): Boolean {
        val editor = editorActivo ?: return false
        if (!editor.editable || editor.isFormatting) return false
        val contenido = editor.text
        teclado.sinContar {
            contenido.beginBatchEdit()
            try {
                editor.commitText(texto, false, false)
            } finally {
                contenido.endBatchEdit()
            }
        }
        return true
    }

    fun tabulacion() {
        val editor = editorActivo ?: return
        editor.insertText(" ".repeat(editor.tabWidth), editor.tabWidth)
    }

    fun deshacer() = teclado.sinContar { editorActivo?.takeIf { it.canUndo() }?.undo() }
    fun rehacer() = teclado.sinContar { editorActivo?.takeIf { it.canRedo() }?.redo() }

    fun actualizarTeclado(
        activo: Boolean,
        esperaSegundos: Int,
        tecladoVisible: Boolean,
        tecladoFisico: Boolean,
        busquedaAbierta: Boolean
    ) {
        val editor = editorActivo ?: return
        teclado.activo = activo
        teclado.esperaSegundos = esperaSegundos
        teclado.tecladoVisible = tecladoVisible
        teclado.tecladoFisico = tecladoFisico
        teclado.busquedaConFoco = busquedaAbierta
        teclado.autocompletadoAbierto = runCatching { editor.getComponent(EditorAutoCompletion::class.java).isShowing }.getOrDefault(false)
        teclado.textoEnComposicion = editor.hasComposingText()
        if (!teclado.evaluar()) return
        val gestor = contexto.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        gestor.hideSoftInputFromWindow(editor.windowToken, 0)
        teclado.alOcultarPorInactividad(editor.cursor.leftLine + 1)
    }

    fun seguirEscribiendo() {
        val editor = editorActivo ?: return
        teclado.alSeguirEscribiendo()
        editor.ensureSelectionVisible()
        editor.requestFocus()
        editor.showSoftInput()
    }

    fun irA(linea: Int, columna: Int) {
        val editor = editorActivo ?: return
        val l = (linea - 1).coerceIn(0, editor.text.lineCount - 1)
        val c = (columna - 1).coerceIn(0, editor.text.getColumnCount(l))
        editor.setSelection(l, c)
        editor.ensureSelectionVisible()
    }

    fun buscar(consulta: String, distinguirMayusculas: Boolean, palabraCompleta: Boolean): Int {
        val editor = editorActivo ?: return 0
        if (consulta.isEmpty()) {
            editor.searcher.stopSearch()
            return 0
        }
        val tipo = if (palabraCompleta) EditorSearcher.SearchOptions.TYPE_WHOLE_WORD else EditorSearcher.SearchOptions.TYPE_NORMAL
        editor.searcher.search(consulta, EditorSearcher.SearchOptions(tipo, !distinguirMayusculas))
        return 0
    }

    fun coincidencias(): Int = runCatching { editorActivo?.searcher?.matchedPositionCount ?: 0 }.getOrDefault(0)
    fun siguiente() = runCatching { editorActivo?.searcher?.gotoNext() }
    fun anterior() = runCatching { editorActivo?.searcher?.gotoPrevious() }
    fun reemplazarActual(texto: String) = runCatching { editorActivo?.searcher?.let { if (it.isMatchedPositionSelected) it.replaceCurrentMatch(texto) else it.gotoNext() } }
    fun reemplazarTodo(texto: String) = runCatching { editorActivo?.searcher?.replaceAll(texto) }
    fun detenerBusqueda() = runCatching { editorActivo?.searcher?.stopSearch() }

    fun aplicarDiagnosticos(clave: String, diagnosticos: List<Diagnostico>) {
        val editor = editores[clave] ?: return
        val contenido = editor.text
        val regiones = diagnosticos.mapIndexedNotNull { indice, d ->
            runCatching {
                val linea = (d.linea - 1).coerceIn(0, contenido.lineCount - 1)
                val columnas = contenido.getColumnCount(linea)
                val columna = (d.columna - 1).coerceIn(0, columnas)
                var inicio = contenido.getCharIndex(linea, columna)
                var fin = (inicio + d.longitud).coerceAtMost(contenido.getCharIndex(linea, columnas))
                if (fin <= inicio) {
                    inicio = contenido.getCharIndex(linea, 0)
                    fin = contenido.getCharIndex(linea, columnas).coerceAtLeast(inicio + 1).coerceAtMost(contenido.length)
                }
                val severidad = when (d.severidad) {
                    Severidad.ERROR -> DiagnosticRegion.SEVERITY_ERROR
                    Severidad.ADVERTENCIA -> DiagnosticRegion.SEVERITY_WARNING
                    Severidad.INFORMACION -> DiagnosticRegion.SEVERITY_TYPO
                }
                DiagnosticRegion(inicio, fin.coerceAtLeast(inicio), severidad, indice.toLong())
            }.getOrNull()
        }
        editor.diagnostics?.let {
            it.reset()
            it.addDiagnostics(regiones)
        }
        editor.invalidate()
    }
}
