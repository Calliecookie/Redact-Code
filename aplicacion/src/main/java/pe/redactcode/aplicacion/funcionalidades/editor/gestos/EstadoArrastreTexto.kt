package pe.redactcode.aplicacion.funcionalidades.editor.gestos

import android.graphics.Canvas
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.rosemoe.sora.widget.CodeEditor
import io.github.rosemoe.sora.widget.component.EditorTextActionWindow
import io.github.rosemoe.sora.widget.style.SelectionHandleStyle
import pe.redactcode.aplicacion.base.diseno.TipoHaptica
import pe.redactcode.aplicacion.base.preferencias.AccionSoltarTexto
import pe.redactcode.aplicacion.funcionalidades.editor.ControladorEditores
import pe.redactcode.nucleo.edicion.ModoArrastreTexto
import pe.redactcode.nucleo.edicion.PlanEdicionArrastre
import pe.redactcode.nucleo.edicion.RangoTexto
import pe.redactcode.nucleo.edicion.formatearVistaPreviaArrastre
import pe.redactcode.nucleo.edicion.planificarArrastreTexto
import pe.redactcode.nucleo.modelo.Lenguaje

@Immutable
data class RectanguloPantalla(
    val izquierda: Float,
    val arriba: Float,
    val derecha: Float,
    val abajo: Float
)

@Immutable
data class MenuPreguntarArrastre(
    val x: Float,
    val y: Float,
    val destinoIndice: Int,
    val destinoLinea: Int,
    val destinoColumna: Int
)

@Immutable
data class EstadoArrastreTexto(
    val activo: Boolean = false,
    val cancelandoAnimacion: Boolean = false,
    val textoTomado: String = "",
    val vistaPrevia: String = "",
    val origen: RangoTexto = RangoTexto(0, 0),
    val modo: ModoArrastreTexto = ModoArrastreTexto.MOVER,
    val dedoX: Float = 0f,
    val dedoY: Float = 0f,
    val origenCentroX: Float = 0f,
    val origenCentroY: Float = 0f,
    val rectangulosOrigen: List<RectanguloPantalla> = emptyList(),
    val destinoLinea: Int = 0,
    val destinoColumna: Int = 0,
    val destinoIndice: Int = 0,
    val destinoX: Float = 0f,
    val destinoArriba: Float = 0f,
    val destinoAltoFila: Float = 0f,
    val destinoValido: Boolean = false,
    val fueraDelEditor: Boolean = false,
    val menuPreguntar: MenuPreguntarArrastre? = null
)

private object EstiloAsasOcultas : SelectionHandleStyle {
    override fun draw(
        canvas: Canvas,
        handleType: Int,
        x: Float,
        y: Float,
        rowHeight: Int,
        color: Int,
        descriptor: SelectionHandleStyle.HandleDescriptor
    ) {
        descriptor.setEmpty()
    }

    override fun setAlpha(alpha: Int) = Unit

    override fun setScale(factor: Float) = Unit
}

fun calcularVelocidadAutoDesplazamiento(
    posicionPx: Float,
    tamanoPx: Float,
    margenPx: Float,
    velocidadMaximaPx: Float
): Float {
    if (tamanoPx <= 0f || margenPx <= 0f || velocidadMaximaPx <= 0f) return 0f
    if (posicionPx < 0f || posicionPx > tamanoPx) return 0f
    val margenEfectivo = margenPx.coerceAtMost(tamanoPx / 2f)
    return when {
        posicionPx < margenEfectivo -> {
            val factor = ((margenEfectivo - posicionPx) / margenEfectivo).coerceIn(0f, 1f)
            -velocidadMaximaPx * (0.25f + 0.75f * factor * factor)
        }
        posicionPx > tamanoPx - margenEfectivo -> {
            val factor = ((posicionPx - (tamanoPx - margenEfectivo)) / margenEfectivo).coerceIn(0f, 1f)
            velocidadMaximaPx * (0.25f + 0.75f * factor * factor)
        }
        else -> 0f
    }
}

fun calcularRectangulosOrigen(editor: CodeEditor, origen: RangoTexto): List<RectanguloPantalla> {
    if (origen.vacio) return emptyList()
    val contenido = editor.text
    val inicioSeguro = origen.inicio.coerceIn(0, contenido.length)
    val finSeguro = origen.fin.coerceIn(inicioSeguro, contenido.length)
    if (inicioSeguro >= finSeguro) return emptyList()
    val posInicio = contenido.indexer.getCharPosition(inicioSeguro)
    val posFin = contenido.indexer.getCharPosition(finSeguro)
    val altoFila = editor.rowHeight.toFloat().coerceAtLeast(1f)
    val altoVista = editor.height.toFloat()
    val resultado = ArrayList<RectanguloPantalla>(posFin.line - posInicio.line + 1)
    for (linea in posInicio.line..posFin.line) {
        val colIni = if (linea == posInicio.line) posInicio.column else 0
        val colFin = if (linea == posFin.line) posFin.column else contenido.getColumnCount(linea)
        if (colFin <= colIni && linea != posInicio.line && linea != posFin.line) continue
        val izq = editor.getCharOffsetX(linea, colIni)
        val der = editor.getCharOffsetX(linea, colFin).coerceAtLeast(izq + 6f)
        val abajo = editor.getCharOffsetY(linea, colIni)
        val arriba = abajo - altoFila
        if (altoVista <= 0f || (abajo >= 0f && arriba <= altoVista)) {
            resultado.add(RectanguloPantalla(izq, arriba, der, abajo))
        }
    }
    return resultado
}

fun aplicarPlanEnEditor(
    editor: CodeEditor,
    plan: PlanEdicionArrastre,
    sinContar: (() -> Unit) -> Unit = { it() }
): Boolean {
    if (plan.cancelado || !editor.editable || editor.isFormatting) return false
    val contenido = editor.text
    sinContar {
        contenido.beginBatchEdit()
        try {
            val borrar = plan.rangoBorrar
            if (borrar == null) {
                val posIns = contenido.indexer.getCharPosition(plan.indiceInsertar.coerceIn(0, contenido.length))
                contenido.insert(posIns.line, posIns.column, plan.textoInsertar)
            } else if (plan.indiceInsertar > borrar.fin) {
                val posIns = contenido.indexer.getCharPosition(plan.indiceInsertar.coerceIn(0, contenido.length))
                contenido.insert(posIns.line, posIns.column, plan.textoInsertar)
                val iniB = contenido.indexer.getCharPosition(borrar.inicio.coerceIn(0, contenido.length))
                val finB = contenido.indexer.getCharPosition(borrar.fin.coerceIn(borrar.inicio, contenido.length))
                contenido.delete(iniB.line, iniB.column, finB.line, finB.column)
            } else {
                val iniB = contenido.indexer.getCharPosition(borrar.inicio.coerceIn(0, contenido.length))
                val finB = contenido.indexer.getCharPosition(borrar.fin.coerceIn(borrar.inicio, contenido.length))
                contenido.delete(iniB.line, iniB.column, finB.line, finB.column)
                val posIns = contenido.indexer.getCharPosition(plan.indiceInsertar.coerceIn(0, contenido.length))
                contenido.insert(posIns.line, posIns.column, plan.textoInsertar)
            }
        } finally {
            contenido.endBatchEdit()
        }
        val selInicio = contenido.indexer.getCharPosition(plan.seleccion.inicio.coerceIn(0, contenido.length))
        val selFin = contenido.indexer.getCharPosition(plan.seleccion.fin.coerceIn(plan.seleccion.inicio, contenido.length))
        editor.setSelectionRegion(selInicio.line, selInicio.column, selFin.line, selFin.column)
    }
    return true
}

class GestorArrastreTexto(
    private val controladorEditores: ControladorEditores,
    val controladorGestos: ControladorGestosEditor
) {
    var estado by mutableStateOf(EstadoArrastreTexto())
        private set

    var accionSoltar: AccionSoltarTexto = AccionSoltarTexto.MOVER
    var ajustarSangria: Boolean = true
    var lenguaje: Lenguaje = Lenguaje.TEXTO
    var anchoTab: Int = 4
    var tecladoVisibleAntes: Boolean = false
    var alVibrar: (TipoHaptica) -> Unit = {}

    private var editorConAsasOcultas: CodeEditor? = null
    private var estiloAsasGuardado: SelectionHandleStyle? = null
    private var ventanaAccionesPreviaActiva: Boolean = true

    init {
        controladorGestos.alTomarTexto = { linea, columna -> alTomar(linea, columna) }
        controladorGestos.alMoverDedo = { x, y -> alMover(x, y) }
        controladorGestos.alAlternarModo = { alAlternarModo() }
        controladorGestos.alSoltar = { linea, columna, x, y -> alSoltar(linea, columna, x, y) }
        controladorGestos.alCancelar = { cancelarConAnimacion() }
    }

    private fun alTomar(linea: Int, columna: Int) {
        val editor = controladorEditores.editorActivo ?: return
        if (!editor.editable || editor.isFormatting) return
        val contenido = editor.text
        if (contenido.length == 0) return

        val lineaSegura = linea.coerceIn(0, contenido.lineCount - 1)
        val colSegura = columna.coerceIn(0, contenido.getColumnCount(lineaSegura))
        val indiceDedo = contenido.getCharIndex(lineaSegura, colSegura)

        val origen = resolverRangoATomar(editor, lineaSegura, colSegura, indiceDedo)
        if (origen == null || origen.vacio) {
            controladorGestos.cancelarActivo()
            return
        }

        val textoTomado = contenido.subSequence(origen.inicio, origen.fin).toString()
        if (textoTomado.isEmpty()) {
            controladorGestos.cancelarActivo()
            return
        }

        val posIni = contenido.indexer.getCharPosition(origen.inicio)
        val posFin = contenido.indexer.getCharPosition(origen.fin)
        controladorEditores.teclado.sinContar {
            editor.setSelectionRegion(posIni.line, posIni.column, posFin.line, posFin.column)
        }

        ocultarControlesSora(editor)
        controladorEditores.teclado.arrastrandoTexto = true
        if (!tecladoVisibleAntes) {
            runCatching { editor.hideSoftInput() }
        }

        val rects = calcularRectangulosOrigen(editor, origen)
        val dedoX = controladorGestos.dedoInicialX
        val dedoY = controladorGestos.dedoInicialY
        val centroX = rects.firstOrNull()?.let { (it.izquierda + it.derecha) / 2f } ?: dedoX
        val centroY = rects.firstOrNull()?.let { (it.arriba + it.abajo) / 2f } ?: dedoY
        val modoInicial = if (accionSoltar == AccionSoltarTexto.COPIAR) {
            ModoArrastreTexto.COPIAR
        } else {
            ModoArrastreTexto.MOVER
        }

        alVibrar(TipoHaptica.Seleccion)
        estado = EstadoArrastreTexto(
            activo = true,
            cancelandoAnimacion = false,
            textoTomado = textoTomado,
            vistaPrevia = formatearVistaPreviaArrastre(textoTomado),
            origen = origen,
            modo = modoInicial,
            dedoX = dedoX,
            dedoY = dedoY,
            origenCentroX = centroX,
            origenCentroY = centroY,
            rectangulosOrigen = rects,
            destinoLinea = lineaSegura,
            destinoColumna = colSegura,
            destinoIndice = indiceDedo,
            destinoX = editor.getCharOffsetX(lineaSegura, colSegura),
            destinoArriba = editor.getCharOffsetY(lineaSegura, colSegura) - editor.rowHeight,
            destinoAltoFila = editor.rowHeight.toFloat().coerceAtLeast(1f),
            destinoValido = false,
            fueraDelEditor = false,
            menuPreguntar = null
        )
    }

    private fun alMover(x: Float, y: Float) {
        if (!estado.activo) return
        val editor = controladorEditores.editorActivo ?: return
        actualizarPosicionDedo(editor, x, y)
    }

    private fun actualizarPosicionDedo(editor: CodeEditor, x: Float, y: Float) {
        val contenido = editor.text
        val fuera = editor.width > 0 && editor.height > 0 &&
            (x < 0f || x > editor.width.toFloat() || y < 0f || y > editor.height.toFloat())
        val pos = controladorGestos.posicionBajoDedo(editor, x, y)
        val lineaSegura = pos.linea.coerceIn(0, (contenido.lineCount - 1).coerceAtLeast(0))
        val colSegura = pos.columna.coerceIn(0, contenido.getColumnCount(lineaSegura))
        val indice = contenido.getCharIndex(lineaSegura, colSegura)
        val valido = !fuera && !estado.origen.contieneInclusivo(indice)
        val rects = calcularRectangulosOrigen(editor, estado.origen)
        val centroX = rects.firstOrNull()?.let { (it.izquierda + it.derecha) / 2f } ?: estado.origenCentroX
        val centroY = rects.firstOrNull()?.let { (it.arriba + it.abajo) / 2f } ?: estado.origenCentroY
        estado = estado.copy(
            dedoX = x,
            dedoY = y,
            origenCentroX = centroX,
            origenCentroY = centroY,
            rectangulosOrigen = rects,
            destinoLinea = lineaSegura,
            destinoColumna = colSegura,
            destinoIndice = indice,
            destinoX = editor.getCharOffsetX(lineaSegura, colSegura),
            destinoArriba = editor.getCharOffsetY(lineaSegura, colSegura) - editor.rowHeight,
            destinoAltoFila = editor.rowHeight.toFloat().coerceAtLeast(1f),
            destinoValido = valido,
            fueraDelEditor = fuera
        )
    }

    private fun alAlternarModo() {
        if (!estado.activo) return
        val siguiente = if (estado.modo == ModoArrastreTexto.MOVER) {
            ModoArrastreTexto.COPIAR
        } else {
            ModoArrastreTexto.MOVER
        }
        estado = estado.copy(modo = siguiente)
        alVibrar(TipoHaptica.Suave)
    }

    private fun alSoltar(linea: Int, columna: Int, x: Float, y: Float) {
        if (!estado.activo) return
        val editor = controladorEditores.editorActivo
        if (editor == null) {
            cancelarInmediato()
            return
        }
        actualizarPosicionDedo(editor, x, y)
        if (estado.fueraDelEditor || !estado.destinoValido) {
            cancelarConAnimacion()
            return
        }
        val contenido = editor.text
        val lineaSegura = linea.coerceIn(0, (contenido.lineCount - 1).coerceAtLeast(0))
        val colSegura = columna.coerceIn(0, contenido.getColumnCount(lineaSegura))
        val indice = contenido.getCharIndex(lineaSegura, colSegura)
        if (estado.origen.contieneInclusivo(indice)) {
            cancelarConAnimacion()
            return
        }
        if (accionSoltar == AccionSoltarTexto.PREGUNTAR) {
            estado = estado.copy(
                activo = false,
                cancelandoAnimacion = false,
                menuPreguntar = MenuPreguntarArrastre(
                    x = x,
                    y = y,
                    destinoIndice = indice,
                    destinoLinea = lineaSegura,
                    destinoColumna = colSegura
                )
            )
            return
        }
        aplicarYFinalizar(editor, estado.origen, indice, estado.modo)
    }

    fun elegirEnMenu(modo: ModoArrastreTexto) {
        val menu = estado.menuPreguntar ?: return
        val editor = controladorEditores.editorActivo
        if (editor == null) {
            cancelarInmediato()
            return
        }
        aplicarYFinalizar(editor, estado.origen, menu.destinoIndice, modo)
    }

    fun cancelarMenu() {
        if (estado.menuPreguntar == null) return
        restaurarControlesSora()
        controladorEditores.teclado.arrastrandoTexto = false
        estado = EstadoArrastreTexto()
    }

    fun cancelarDesdeAtras() {
        if (estado.menuPreguntar != null) {
            cancelarMenu()
        } else if (estado.activo) {
            controladorGestos.cancelarActivo()
            if (estado.activo) cancelarConAnimacion()
        }
    }

    fun cancelarConAnimacion() {
        restaurarControlesSora()
        controladorEditores.teclado.arrastrandoTexto = false
        if (!estado.activo && estado.menuPreguntar == null) {
            estado = EstadoArrastreTexto()
            return
        }
        estado = estado.copy(
            activo = false,
            cancelandoAnimacion = estado.textoTomado.isNotEmpty(),
            destinoValido = false,
            menuPreguntar = null
        )
    }

    fun alTerminarAnimacionCancelacion() {
        if (estado.cancelandoAnimacion) {
            estado = EstadoArrastreTexto()
        }
    }

    fun cancelarInmediato() {
        controladorGestos.cancelarActivo()
        restaurarControlesSora()
        controladorEditores.teclado.arrastrandoTexto = false
        estado = EstadoArrastreTexto()
    }

    fun autoDesplazar(margenPx: Float, velocidadMaximaPx: Float) {
        if (!estado.activo || estado.fueraDelEditor) return
        val editor = controladorEditores.editorActivo ?: return
        val ancho = editor.width.toFloat()
        val alto = editor.height.toFloat()
        if (ancho <= 0f || alto <= 0f) return
        val dy = calcularVelocidadAutoDesplazamiento(estado.dedoY, alto, margenPx, velocidadMaximaPx)
        val dx = if (editor.isWordwrap) {
            0f
        } else {
            calcularVelocidadAutoDesplazamiento(estado.dedoX, ancho, margenPx, velocidadMaximaPx)
        }
        if (dx == 0f && dy == 0f) return
        editor.eventHandler.scrollBy(dx, dy, false)
        actualizarPosicionDedo(editor, estado.dedoX, estado.dedoY)
    }

    private fun aplicarYFinalizar(
        editor: CodeEditor,
        origen: RangoTexto,
        destinoIndice: Int,
        modo: ModoArrastreTexto
    ) {
        val plan = planificarArrastreTexto(
            texto = editor.text.toString(),
            origen = origen,
            destino = destinoIndice,
            modo = modo,
            lenguaje = lenguaje,
            ajustarSangria = ajustarSangria,
            anchoTab = anchoTab
        )
        restaurarControlesSora()
        controladorEditores.teclado.arrastrandoTexto = false
        if (plan.cancelado) {
            estado = EstadoArrastreTexto()
            return
        }
        val aplicado = aplicarPlanEnEditor(editor, plan) { bloque ->
            controladorEditores.teclado.sinContar(bloque)
        }
        if (aplicado) {
            alVibrar(TipoHaptica.Confirmar)
        }
        estado = EstadoArrastreTexto()
    }

    private fun resolverRangoATomar(
        editor: CodeEditor,
        linea: Int,
        columna: Int,
        indiceDedo: Int
    ): RangoTexto? {
        val contenido = editor.text
        val previa = controladorGestos.seleccionPreviaAlTomar
        if (previa != null && !previa.vacio && previa.fin <= contenido.length && indiceDedo in previa.inicio..previa.fin) {
            return previa
        }
        val cursor = editor.cursor
        if (cursor.isSelected && cursor.left < cursor.right && cursor.right <= contenido.length && indiceDedo in cursor.left..cursor.right) {
            return RangoTexto(cursor.left, cursor.right)
        }
        val palabra = runCatching { editor.getWordRange(linea, columna) }.getOrNull()
        if (palabra != null) {
            val ini = palabra.start.index.coerceIn(0, contenido.length)
            val fin = palabra.end.index.coerceIn(ini, contenido.length)
            if (fin > ini) return RangoTexto(ini, fin)
        }
        return null
    }

    private fun ocultarControlesSora(editor: CodeEditor) {
        if (editorConAsasOcultas === editor) return
        restaurarControlesSora()
        editorConAsasOcultas = editor
        estiloAsasGuardado = editor.handleStyle
        editor.setSelectionHandleStyle(EstiloAsasOcultas)
        runCatching {
            val ventana = editor.getComponent(EditorTextActionWindow::class.java)
            ventanaAccionesPreviaActiva = ventana.isEnabled
            ventana.isEnabled = false
            ventana.dismiss()
        }
    }

    private fun restaurarControlesSora() {
        val editor = editorConAsasOcultas ?: return
        estiloAsasGuardado?.let { editor.setSelectionHandleStyle(it) }
        runCatching {
            editor.getComponent(EditorTextActionWindow::class.java).isEnabled = ventanaAccionesPreviaActiva
        }
        editorConAsasOcultas = null
        estiloAsasGuardado = null
    }
}
