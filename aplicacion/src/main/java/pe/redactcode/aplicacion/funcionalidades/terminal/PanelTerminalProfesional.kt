package pe.redactcode.aplicacion.funcionalidades.terminal

import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.ViewColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.componentes.BotonIcono
import pe.redactcode.aplicacion.base.diseno.componentes.BotonesRedact
import pe.redactcode.aplicacion.base.diseno.componentes.EstadoVacio
import pe.redactcode.aplicacion.base.diseno.componentes.Etiqueta
import pe.redactcode.aplicacion.base.diseno.componentes.MenuContextual
import pe.redactcode.aplicacion.base.diseno.componentes.OpcionMenuContextual
import pe.redactcode.aplicacion.base.diseno.componentes.rememberEstadoMenuContextual
import pe.redactcode.aplicacion.funcionalidades.espacio.inferior.PanelTerminal

object TeclasEspeciales {
    const val ESCAPE = "\u001b"
    const val TABULADOR = "\t"
    const val ARRIBA = "\u001b[A"
    const val ABAJO = "\u001b[B"
    const val DERECHA = "\u001b[C"
    const val IZQUIERDA = "\u001b[D"
    const val INICIO = "\u001b[H"
    const val FIN = "\u001b[F"
}

private object TerminalConstantes {
    val anchoDegradado = 20.dp
    val puntoCorteAncho = 560.dp
    val puntoCorteDivision = 600.dp
}

private fun Modifier.degradadoHorizontal(scroll: ScrollState, fondo: Color): Modifier = drawWithContent {
    drawContent()
    val ancho = minOf(TerminalConstantes.anchoDegradado.toPx(), size.width / 3f)
    if (scroll.canScrollBackward && ancho > 0f) {
        drawRect(
            brush = Brush.horizontalGradient(listOf(fondo, Color.Transparent), 0f, ancho),
            topLeft = Offset.Zero,
            size = Size(ancho, size.height)
        )
    }
    if (scroll.canScrollForward && ancho > 0f) {
        drawRect(
            brush = Brush.horizontalGradient(listOf(Color.Transparent, fondo), size.width - ancho, size.width),
            topLeft = Offset(size.width - ancho, 0f),
            size = Size(ancho, size.height)
        )
    }
}

@Composable
fun PanelTerminalProfesional(vm: TerminalViewModel, modifier: Modifier = Modifier) {
    val sesiones by vm.sesionesPty.collectAsStateWithLifecycle()
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    var seleccionada by remember { mutableIntStateOf(-1) }
    var segunda by remember { mutableIntStateOf(-1) }
    var dividido by remember { mutableStateOf(false) }
    var foco by remember { mutableIntStateOf(0) }
    var verTexto by remember { mutableStateOf(false) }
    var tamano by remember { mutableIntStateOf(13) }
    val modificadores = remember { ModificadoresTeclas() }

    LaunchedEffect(Unit) { vm.iniciar(); vm.asegurarSesion() }
    LaunchedEffect(sesiones.size) {
        if (sesiones.none { it.id == seleccionada }) seleccionada = sesiones.lastOrNull()?.id ?: -1
    }
    val panelA = sesiones.firstOrNull { it.id == seleccionada }
    val panelB = if (dividido) sesiones.firstOrNull { it.id == segunda && it.id != seleccionada } ?: sesiones.firstOrNull { it.id != seleccionada } else null
    LaunchedEffect(sesiones.size, seleccionada) {
        if (dividido && panelB == null) dividido = false
        if (panelB != null) segunda = panelB.id
        if (foco == 1 && panelB == null) foco = 0
    }
    val actual = if (foco == 1 && panelB != null) panelB else panelA
    val estado = actual?.estado?.collectAsStateWithLifecycle()?.value
    val scrollSesiones = rememberScrollState()
    val estadoMenu = rememberEstadoMenuContextual()

    val alternarDivision = {
        if (dividido) {
            dividido = false
            foco = 0
        } else {
            if (sesiones.size < 2) vm.nuevaSesion()
            dividido = true
        }
    }

    val opcionesMenu = remember(dividido, sesiones.size, actual?.id, actual?.sesion) {
        buildList {
            if (sesiones.isNotEmpty()) {
                add(
                    OpcionMenuContextual(
                        if (dividido) "Quitar la división" else "Dividir el panel",
                        Icons.Rounded.ViewColumn
                    ) { alternarDivision() }
                )
            }
            if (actual?.sesion != null) {
                add(OpcionMenuContextual("Pegar", Icons.Rounded.ContentPaste) { actual.alPegar?.invoke() })
            }
            if (actual != null) {
                add(
                    OpcionMenuContextual(
                        "Cerrar sesión",
                        Icons.Rounded.Close,
                        destructiva = true,
                        separadorAntes = true
                    ) { vm.cerrarSesion(actual.id) }
                )
            }
        }
    }

    Column(modifier.fillMaxSize().background(colores.celda)) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val barraAncha = maxWidth >= TerminalConstantes.puntoCorteAncho
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = espacio.ocho, vertical = espacio.cuatro),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    Modifier
                        .weight(1f)
                        .degradadoHorizontal(scrollSesiones, colores.celda)
                        .horizontalScroll(scrollSesiones),
                    horizontalArrangement = Arrangement.spacedBy(espacio.cuatro),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    sesiones.forEach { s ->
                        val esActual = s.id == actual?.id
                        Etiqueta(
                            texto = s.titulo,
                            activa = esActual,
                            alPulsar = {
                                verTexto = false
                                if (foco == 1 && dividido && s.id != seleccionada) segunda = s.id
                                else if (dividido && s.id == segunda) {
                                    segunda = seleccionada
                                    seleccionada = s.id
                                } else {
                                    seleccionada = s.id
                                    if (foco == 1) foco = 0
                                }
                            }
                        )
                    }
                }
                BotonIcono(
                    Icons.Rounded.Add,
                    "Nueva sesión de terminal",
                    vm::nuevaSesion,
                    habilitado = sesiones.size < GestorSesionesTerminal.LIMITE_SESIONES
                )
                if (barraAncha) {
                    BotonIcono(
                        Icons.Rounded.ViewColumn,
                        if (dividido) "Quitar la división" else "Dividir el panel",
                        alternarDivision,
                        habilitado = sesiones.isNotEmpty()
                    )
                }
                BotonIcono(
                    Icons.Rounded.TextFields,
                    "Ver como texto",
                    { verTexto = !verTexto },
                    habilitado = actual?.sesion != null
                )
                if (barraAncha) {
                    BotonIcono(
                        Icons.Rounded.ContentPaste,
                        "Pegar",
                        { actual?.alPegar?.invoke() },
                        habilitado = actual?.sesion != null
                    )
                }
                BotonIcono(
                    Icons.Rounded.Stop,
                    "Interrumpir con Ctrl+C",
                    { actual?.interrumpir() },
                    habilitado = estado is EstadoSesion.Activa
                )
                if (barraAncha) {
                    BotonIcono(
                        Icons.Rounded.Close,
                        "Cerrar sesión",
                        { actual?.let { vm.cerrarSesion(it.id) } },
                        habilitado = actual != null
                    )
                } else {
                    MenuContextual(
                        opciones = opcionesMenu,
                        estado = estadoMenu,
                        habilitado = opcionesMenu.isNotEmpty(),
                        alPulsar = { estadoMenu.abrir() }
                    ) {
                        Box(
                            Modifier
                                .size(BotonesRedact.diametroBotonIcono)
                                .background(colores.celdaAlta, CircleShape)
                                .semantics { contentDescription = "Opciones de terminal" },
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = rememberVectorPainter(Icons.Rounded.MoreHoriz),
                                contentDescription = null,
                                modifier = Modifier.size(BotonesRedact.tamanoIconoBotonIcono),
                                colorFilter = ColorFilter.tint(colores.texto)
                            )
                        }
                    }
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(colores.separador))
        when {
            actual == null -> Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(colores.fondo)
                    .verticalScroll(rememberScrollState()),
                contentAlignment = Alignment.Center
            ) {
                EstadoVacio(
                    icono = Icons.Rounded.Terminal,
                    titulo = "Sin sesiones",
                    descripcion = "Abre una sesión para usar la terminal.",
                    textoAccion = "Nueva sesión",
                    alPulsarAccion = vm::nuevaSesion
                )
            }
            actual.sesion == null -> Column(Modifier.weight(1f).fillMaxWidth().background(colores.fondo)) {
                BasicText(
                    "La terminal interactiva no está disponible en este dispositivo (${(estado as? EstadoSesion.Fallida)?.motivo.orEmpty()}). Se usa la terminal no interactiva.",
                    style = tipos.nota.copy(color = colores.aviso),
                    modifier = Modifier.padding(espacio.ocho)
                )
                PanelTerminal(vm, Modifier.weight(1f))
            }
            verTexto -> {
                val texto = actual.transcripcion()
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(colores.fondo)
                        .verticalScroll(rememberScrollState(Int.MAX_VALUE))
                ) {
                    SelectionContainer {
                        BasicText(
                            texto.ifBlank { "(vacío)" },
                            style = tipos.codigo.copy(color = colores.texto),
                            modifier = Modifier
                                .padding(espacio.doce)
                                .semantics { contentDescription = "Contenido de la terminal" }
                        )
                    }
                }
            }
            else -> {
                if (panelB != null && panelA != null) {
                    BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().background(colores.fondo)) {
                        val anchoSuficiente = maxWidth >= TerminalConstantes.puntoCorteDivision
                        val paneles = @Composable { i: Int, s: SesionPty, m: Modifier ->
                            Box(
                                m
                                    .border(2.dp, if (foco == i) colores.acento else Color.Transparent)
                                    .pointerInput(i) {
                                        awaitPointerEventScope {
                                            while (true) {
                                                val e = awaitPointerEvent(PointerEventPass.Initial)
                                                if (e.type == PointerEventType.Press) foco = i
                                            }
                                        }
                                    }
                            ) {
                                VistaTerminal(
                                    s,
                                    modificadores,
                                    tamano,
                                    { tamano = LimitesFuente.acotar(it) },
                                    Modifier.fillMaxSize()
                                )
                            }
                        }
                        if (anchoSuficiente) {
                            Row(Modifier.fillMaxSize()) {
                                paneles(0, panelA, Modifier.weight(1f).fillMaxSize())
                                paneles(1, panelB, Modifier.weight(1f).fillMaxSize())
                            }
                        } else {
                            Column(Modifier.fillMaxSize()) {
                                paneles(0, panelA, Modifier.weight(1f).fillMaxWidth())
                                paneles(1, panelB, Modifier.weight(1f).fillMaxWidth())
                            }
                        }
                    }
                } else {
                    VistaTerminal(
                        actual,
                        modificadores,
                        tamano,
                        { tamano = LimitesFuente.acotar(it) },
                        Modifier.weight(1f).fillMaxWidth().background(colores.fondo)
                    )
                }
                if (estado is EstadoSesion.Terminada) {
                    BasicText(
                        "Sesión terminada con código ${estado.codigo}. Cierra la pestaña o abre otra.",
                        style = tipos.nota.copy(color = colores.textoSecundario),
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(colores.celda)
                            .padding(horizontal = espacio.doce, vertical = espacio.cuatro)
                    )
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(colores.separador))
                TeclasExtra(modificadores, estado is EstadoSesion.Activa) { actual.escribir(it) }
            }
        }
    }
}

@Composable
fun TeclasExtra(modificadores: ModificadoresTeclas, habilitado: Boolean, alEnviar: (String) -> Unit) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val scroll = rememberScrollState()
    val flechas = remember {
        listOf(
            Triple("←", TeclasEspeciales.IZQUIERDA, "Flecha izquierda"),
            Triple("↑", TeclasEspeciales.ARRIBA, "Flecha arriba"),
            Triple("↓", TeclasEspeciales.ABAJO, "Flecha abajo"),
            Triple("→", TeclasEspeciales.DERECHA, "Flecha derecha"),
            Triple("Inicio", TeclasEspeciales.INICIO, "Inicio"),
            Triple("Fin", TeclasEspeciales.FIN, "Fin")
        )
    }
    Row(
        Modifier
            .fillMaxWidth()
            .background(colores.celda)
            .degradadoHorizontal(scroll, colores.celda)
            .horizontalScroll(scroll)
            .padding(horizontal = espacio.ocho, vertical = espacio.cuatro),
        horizontalArrangement = Arrangement.spacedBy(espacio.cuatro),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Etiqueta("Esc", habilitado = habilitado, alPulsar = { alEnviar(TeclasEspeciales.ESCAPE) })
        Etiqueta("Tab", habilitado = habilitado, alPulsar = { alEnviar(TeclasEspeciales.TABULADOR) })
        Etiqueta(
            "Ctrl",
            activa = modificadores.control,
            habilitado = habilitado,
            alPulsar = { modificadores.control = !modificadores.control }
        )
        Etiqueta(
            "Alt",
            activa = modificadores.alternativa,
            habilitado = habilitado,
            alPulsar = { modificadores.alternativa = !modificadores.alternativa }
        )
        flechas.forEach { (nombre, secuencia, descripcion) ->
            Etiqueta(
                nombre,
                modifier = Modifier.semantics { contentDescription = descripcion },
                habilitado = habilitado,
                alPulsar = { alEnviar(secuencia) }
            )
        }
        listOf("-", "/", "|", "~", "_", "$", "\\", "*").forEach { simbolo ->
            Etiqueta(simbolo, habilitado = habilitado, alPulsar = { alEnviar(simbolo) })
        }
    }
}
