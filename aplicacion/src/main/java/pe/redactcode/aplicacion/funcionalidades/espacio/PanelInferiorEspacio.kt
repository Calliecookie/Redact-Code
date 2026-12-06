package pe.redactcode.aplicacion.funcionalidades.espacio

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.animation.core.Animatable
import kotlinx.coroutines.launch
import pe.redactcode.aplicacion.base.diseno.GeometriaContinua
import pe.redactcode.aplicacion.base.diseno.NivelCristal
import pe.redactcode.aplicacion.base.diseno.RadiosRedact
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.SegmentoContorno
import pe.redactcode.aplicacion.base.diseno.TipoHaptica
import pe.redactcode.aplicacion.base.diseno.cristal
import pe.redactcode.aplicacion.base.diseno.componentes.BotonIcono
import pe.redactcode.aplicacion.base.diseno.componentes.BotonesRedact
import pe.redactcode.aplicacion.base.diseno.componentes.ControlSegmentado
import pe.redactcode.aplicacion.base.diseno.componentes.EstadoVacio
import pe.redactcode.aplicacion.base.diseno.componentes.MenuContextual
import pe.redactcode.aplicacion.base.diseno.componentes.OpcionMenuContextual
import pe.redactcode.aplicacion.base.diseno.componentes.rememberEstadoMenuContextual
import pe.redactcode.aplicacion.base.diseno.pulsable
import pe.redactcode.aplicacion.funcionalidades.depuracion.DepuradorViewModel
import pe.redactcode.aplicacion.funcionalidades.depuracion.PanelDepuracion
import pe.redactcode.aplicacion.funcionalidades.editor.ControladorEditores
import pe.redactcode.aplicacion.funcionalidades.editor.EditorViewModel
import pe.redactcode.aplicacion.funcionalidades.editor.EstadoEditor
import pe.redactcode.aplicacion.funcionalidades.editor.LineaConsola
import pe.redactcode.aplicacion.funcionalidades.editor.PanelEditor
import pe.redactcode.aplicacion.funcionalidades.espacio.inferior.PanelConsola
import pe.redactcode.aplicacion.funcionalidades.espacio.inferior.PanelConsolaWeb
import pe.redactcode.aplicacion.funcionalidades.espacio.inferior.PanelEjecucion
import pe.redactcode.aplicacion.funcionalidades.espacio.inferior.PanelProblemas
import pe.redactcode.aplicacion.funcionalidades.espacio.inferior.PanelRevision
import pe.redactcode.aplicacion.funcionalidades.espacio.inferior.VistaPreviaWeb
import pe.redactcode.aplicacion.funcionalidades.terminal.PanelTerminalProfesional
import pe.redactcode.aplicacion.funcionalidades.terminal.TerminalViewModel
import pe.redactcode.nucleo.mentor.TipoSolicitud
import pe.redactcode.nucleo.modelo.Lenguaje
import pe.redactcode.nucleo.modelo.Severidad
import java.io.File

enum class AlturaPanelInferior { CERRADA, MEDIA, ALTA }

private object PanelInferiorConstantes {
    val anchoAsa: Dp = 36.dp
    val altoAsa: Dp = 5.dp
    val sombra: Dp = 12.dp
    val radioSuperior: Dp = RadiosRedact.tarjeta
    const val FRACCION_MEDIA = 0.52f
    const val FRACCION_ALTA = 0.92f
    const val UMBRAL_VELOCIDAD_PX = 600f
}

private class FormaHojaPanelInferior(private val radio: Dp) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val ancho = size.width
        val alto = size.height
        if (ancho <= 0f || alto <= 0f) return Outline.Rectangle(Rect.Zero)
        val r = GeometriaContinua.radioEfectivo(ancho, alto, with(density) { radio.toPx() })
        if (r <= 0f) return Outline.Rectangle(Rect(0f, 0f, ancho, alto))
        val segs = GeometriaContinua.segmentos(ancho, alto, r)
        val camino = Path()
        val ini = GeometriaContinua.inicio(ancho, alto, r)
        camino.moveTo(ini.x, ini.y)
        for (i in 0 until 4) {
            when (val s = segs[i]) {
                is SegmentoContorno.Recta -> camino.lineTo(s.fin.x, s.fin.y)
                is SegmentoContorno.Curva -> camino.cubicTo(s.control1.x, s.control1.y, s.control2.x, s.control2.y, s.fin.x, s.fin.y)
            }
        }
        camino.lineTo(ancho, alto)
        camino.lineTo(0f, alto)
        for (i in segs.size - 4 until segs.size) {
            when (val s = segs[i]) {
                is SegmentoContorno.Recta -> camino.lineTo(s.fin.x, s.fin.y)
                is SegmentoContorno.Curva -> camino.cubicTo(s.control1.x, s.control1.y, s.control2.x, s.control2.y, s.fin.x, s.fin.y)
            }
        }
        camino.close()
        return Outline.Generic(camino)
    }
}

fun calcularAlturaObjetivoPanel(altura: AlturaPanelInferior, altoDisponible: Dp): Dp = when (altura) {
    AlturaPanelInferior.CERRADA -> 0.dp
    AlturaPanelInferior.MEDIA -> maxOf(altoDisponible * PanelInferiorConstantes.FRACCION_MEDIA, minOf(altoDisponible * 0.8f, 220.dp))
    AlturaPanelInferior.ALTA -> altoDisponible * PanelInferiorConstantes.FRACCION_ALTA
}

@Composable
fun PanelInferiorEspacio(
    estado: EstadoEditor,
    vm: EditorViewModel,
    terminal: TerminalViewModel,
    depurador: DepuradorViewModel,
    controlador: ControladorEditores,
    altoDisponible: Dp,
    alAbrirMentor: () -> Unit,
    modifier: Modifier = Modifier,
    alturaInicial: AlturaPanelInferior = AlturaPanelInferior.MEDIA,
    alCambiarAltura: ((AlturaPanelInferior) -> Unit)? = null
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val movimiento = Redact.movimiento
    val densidad = LocalDensity.current
    val alcance = rememberCoroutineScope()

    val altoMediaDp = calcularAlturaObjetivoPanel(AlturaPanelInferior.MEDIA, altoDisponible)
    val altoAltaDp = calcularAlturaObjetivoPanel(AlturaPanelInferior.ALTA, altoDisponible)
    val altoMediaPx = with(densidad) { altoMediaDp.toPx() }
    val altoAltaPx = with(densidad) { altoAltaDp.toPx() }

    var altura by remember(alturaInicial) { mutableStateOf(alturaInicial) }
    var solicitudAjuste by remember { mutableIntStateOf(0) }
    var arrastrando by remember { mutableStateOf(false) }

    val altoObjetivoPx = when (altura) {
        AlturaPanelInferior.CERRADA -> 0f
        AlturaPanelInferior.MEDIA -> altoMediaPx
        AlturaPanelInferior.ALTA -> altoAltaPx
    }
    val altoAnimado = remember {
        Animatable(if (movimiento.animaciones) 0f else altoObjetivoPx)
    }

    LaunchedEffect(altura, altoObjetivoPx, movimiento.animaciones, solicitudAjuste) {
        if (!arrastrando) {
            if (!movimiento.animaciones) {
                altoAnimado.snapTo(altoObjetivoPx)
            } else {
                altoAnimado.animateTo(altoObjetivoPx, movimiento.suave())
            }
            if (altura == AlturaPanelInferior.CERRADA) {
                vm.cerrarPanel()
            }
        }
    }

    fun seleccionarAltura(nueva: AlturaPanelInferior) {
        altura = nueva
        solicitudAjuste++
        alCambiarAltura?.invoke(nueva)
    }

    val irA: (Int) -> Unit = { linea -> controlador.irA(linea, 1) }

    PanelInferiorContenido(
        estado = estado,
        altura = altura,
        altoActualDp = with(densidad) { altoAnimado.value.coerceAtLeast(0f).toDp() },
        alCambiarAltura = ::seleccionarAltura,
        alArrastrar = { delta ->
            arrastrando = true
            alcance.launch {
                val nuevo = (altoAnimado.value - delta).coerceIn(0f, altoAltaPx)
                altoAnimado.snapTo(nuevo)
            }
        },
        alTerminarArrastre = { velocidad ->
            arrastrando = false
            val actual = altoAnimado.value
            val destino = when {
                velocidad < -PanelInferiorConstantes.UMBRAL_VELOCIDAD_PX -> AlturaPanelInferior.ALTA
                velocidad > PanelInferiorConstantes.UMBRAL_VELOCIDAD_PX -> {
                    if (altura == AlturaPanelInferior.ALTA && velocidad < PanelInferiorConstantes.UMBRAL_VELOCIDAD_PX * 2f && actual > altoMediaPx * 0.65f) {
                        AlturaPanelInferior.MEDIA
                    } else {
                        AlturaPanelInferior.CERRADA
                    }
                }
                actual < altoMediaPx * 0.5f -> AlturaPanelInferior.CERRADA
                actual < (altoMediaPx + altoAltaPx) * 0.5f -> AlturaPanelInferior.MEDIA
                else -> AlturaPanelInferior.ALTA
            }
            seleccionarAltura(destino)
        },
        alAbrirPanel = { panel ->
            if (panel == PanelEditor.VISTA_PREVIA && estado.archivoVistaPrevia == null && estado.archivosProyecto.any { it.endsWith(".html", ignoreCase = true) }) {
                vm.abrirVistaPrevia()
            } else {
                vm.abrirPanel(panel)
            }
        },
        alEjecutar = vm::ejecutar,
        alDetener = vm::detenerEjecucion,
        alRecargarVistaPrevia = vm::recargarVistaPrevia,
        alCerrarPanel = { seleccionarAltura(AlturaPanelInferior.CERRADA) },
        modifier = modifier
    ) {
        when (estado.panel) {
            PanelEditor.PROBLEMAS -> PanelProblemas(
                diagnosticos = estado.diagnosticosActivos,
                motor = estado.motorValidacion,
                duracionMs = estado.duracionValidacionMs,
                propuestaPara = vm::propuesta,
                alIrALinea = { controlador.irA(it.linea, it.columna) },
                alCorregir = { propuesta ->
                    val ruta = estado.activa
                    val nuevo = vm.aplicarPropuesta(propuesta)
                    if (ruta != null && nuevo != null) {
                        controlador.reemplazarTexto(ruta, nuevo)
                        vm.alCambiarTexto(ruta)
                    }
                },
                alPreguntarMentor = {
                    vm.prepararMentor(TipoSolicitud.EXPLICAR_ERROR, it)
                    alAbrirMentor()
                },
                modifier = Modifier.fillMaxSize()
            )
            PanelEditor.EJECUCION -> PanelEjecucion(
                resultado = estado.resultado,
                ejecutando = estado.ejecutando,
                entrada = estado.entradaPrograma,
                mostrarEntrada = estado.pestanaActiva?.lenguaje == Lenguaje.PYTHON,
                alCambiarEntrada = vm::cambiarEntrada,
                alIrALinea = irA,
                modifier = Modifier.fillMaxSize()
            )
            PanelEditor.TERMINAL -> PanelTerminalProfesional(terminal)
            PanelEditor.DEPURACION -> PanelDepuracion(
                depurador, estado.activa, estado.pestanaActiva?.lenguaje,
                textoActivo = { estado.activa?.let(vm::textoActual).orEmpty() },
                lineaCursor = { (controlador.editorActivo?.cursor?.leftLine ?: 0) + 1 },
                alIrALinea = irA
            )
            PanelEditor.CONSOLA -> PanelConsola(terminal)
            PanelEditor.REVISION -> PanelRevision(
                informe = estado.revision,
                revisando = estado.revisando,
                alIrALinea = irA,
                modifier = Modifier.fillMaxSize(),
                alRevisar = if (estado.activa != null) vm::revisar else null
            )
            PanelEditor.VISTA_PREVIA -> {
                val proyecto = estado.proyecto
                val html = estado.archivoVistaPrevia
                if (proyecto != null && html != null) {
                    val carpeta = remember(proyecto.carpeta) { File(vm.carpetaRaiz(), proyecto.carpeta) }
                    Column(Modifier.fillMaxSize()) {
                        VistaPreviaWeb(
                            carpetaProyecto = carpeta,
                            archivoHtml = html,
                            version = estado.versionVistaPrevia,
                            alMensajeConsola = { nivel, mensaje, linea -> vm.agregarConsola(LineaConsola(nivel, mensaje, linea)) },
                            alNavegacionBloqueada = { vm.mensaje("Por seguridad, la vista previa no abre enlaces externos") },
                            alProcesoDetenido = {
                                vm.mensaje("La vista previa se detuvo por falta de memoria o un error del navegador. Ábrela de nuevo.")
                                vm.cerrarPanel()
                            },
                            modifier = Modifier.fillMaxWidth().weight(1f)
                        )
                        Box(Modifier.fillMaxWidth().height(1.dp).background(colores.separador))
                        BasicText(
                            "Consola de la página",
                            style = tipos.nota.copy(color = colores.textoSecundario, fontWeight = FontWeight.SemiBold),
                            modifier = Modifier.padding(horizontal = espacio.doce, vertical = espacio.cuatro)
                        )
                        PanelConsolaWeb(estado.consolaWeb, Modifier.fillMaxWidth().height(96.dp))
                    }
                } else {
                    EstadoVacio(
                        Icons.Rounded.Public,
                        "Sin vista previa",
                        "Ejecuta un archivo HTML para ver su vista previa.",
                        Modifier.fillMaxSize()
                    )
                }
            }
            PanelEditor.NINGUNO -> Unit
        }
    }
}

@Composable
internal fun PanelInferiorContenido(
    estado: EstadoEditor,
    altura: AlturaPanelInferior,
    altoActualDp: Dp,
    alCambiarAltura: (AlturaPanelInferior) -> Unit,
    alArrastrar: (Float) -> Unit,
    alTerminarArrastre: (Float) -> Unit,
    alAbrirPanel: (PanelEditor) -> Unit,
    alEjecutar: () -> Unit,
    alDetener: () -> Unit,
    alRecargarVistaPrevia: () -> Unit,
    alCerrarPanel: () -> Unit,
    modifier: Modifier = Modifier,
    contenido: @Composable () -> Unit
) {
    if (altoActualDp < 1.dp) return
    val colores = Redact.colores
    val espacio = Redact.espacio
    val formaHoja = remember { FormaHojaPanelInferior(PanelInferiorConstantes.radioSuperior) }

    val esProyectoWeb = remember(estado.proyecto?.lenguajePrincipal, estado.archivosProyecto) {
        estado.proyecto?.lenguajePrincipal == Lenguaje.HTML.name ||
            estado.archivosProyecto.any { it.endsWith(".html", ignoreCase = true) }
    }
    val errores = remember(estado.diagnosticosActivos) {
        estado.diagnosticosActivos.count { it.severidad == Severidad.ERROR }
    }
    val panelPrincipal = if (esProyectoWeb) PanelEditor.VISTA_PREVIA else PanelEditor.EJECUCION
    val panelesSecundarios = remember(esProyectoWeb) {
        if (esProyectoWeb) {
            listOf(PanelEditor.DEPURACION, PanelEditor.CONSOLA, PanelEditor.REVISION, PanelEditor.EJECUCION)
        } else {
            listOf(PanelEditor.DEPURACION, PanelEditor.CONSOLA, PanelEditor.REVISION, PanelEditor.VISTA_PREVIA)
        }
    }
    val secundariaActiva = estado.panel in panelesSecundarios

    val opcionesSegmentado = listOf(
        panelPrincipal.titulo,
        if (errores > 0) "Problemas ($errores)" else "Problemas",
        PanelEditor.TERMINAL.titulo,
        if (secundariaActiva) estado.panel.titulo else "Más"
    )
    val indiceSeleccionado = when {
        estado.panel == panelPrincipal -> 0
        estado.panel == PanelEditor.PROBLEMAS -> 1
        estado.panel == PanelEditor.TERMINAL -> 2
        secundariaActiva -> 3
        else -> 0
    }

    val estadoMenuMas = rememberEstadoMenuContextual()
    val opcionesMas = remember(panelesSecundarios) {
        panelesSecundarios.map { panel ->
            val icono = when (panel) {
                PanelEditor.DEPURACION -> Icons.Rounded.BugReport
                PanelEditor.CONSOLA -> Icons.Rounded.Terminal
                PanelEditor.REVISION -> Icons.Rounded.Shield
                PanelEditor.VISTA_PREVIA -> Icons.Rounded.Public
                PanelEditor.EJECUCION -> Icons.Rounded.PlayArrow
                else -> Icons.Rounded.Terminal
            }
            OpcionMenuContextual(panel.titulo, icono) { alAbrirPanel(panel) }
        }
    }

    val estadoMenuHoja = rememberEstadoMenuContextual()
    val opcionesHoja = remember(estado.panel, estado.ejecutando, altura) {
        buildList {
            if (estado.panel == PanelEditor.EJECUCION && !estado.ejecutando) {
                add(OpcionMenuContextual("Volver a ejecutar", Icons.Rounded.PlayArrow) { alEjecutar() })
            }
            if (estado.panel == PanelEditor.VISTA_PREVIA) {
                add(OpcionMenuContextual("Recargar vista previa", Icons.Rounded.Refresh) { alRecargarVistaPrevia() })
            }
            if (altura != AlturaPanelInferior.ALTA) {
                add(OpcionMenuContextual("Expandir panel", Icons.Rounded.KeyboardArrowUp) { alCambiarAltura(AlturaPanelInferior.ALTA) })
            }
            if (altura != AlturaPanelInferior.MEDIA) {
                add(OpcionMenuContextual("Altura media", Icons.Rounded.KeyboardArrowDown) { alCambiarAltura(AlturaPanelInferior.MEDIA) })
            }
            add(OpcionMenuContextual("Cerrar panel", Icons.Rounded.Close, separadorAntes = true) { alCerrarPanel() })
        }
    }

    val estadoArrastre = rememberDraggableState { delta -> alArrastrar(delta) }
    val descripcionAsa = when (altura) {
        AlturaPanelInferior.ALTA -> "Asa del panel, altura alta. Toca para altura media o arrastra para ajustar"
        AlturaPanelInferior.MEDIA -> "Asa del panel, altura media. Toca para ampliar o arrastra para ajustar"
        AlturaPanelInferior.CERRADA -> "Asa del panel, cerrado"
    }

    Box(
        modifier
            .fillMaxWidth()
            .height(altoActualDp)
            .shadow(PanelInferiorConstantes.sombra, formaHoja)
            .clip(formaHoja)
            .background(colores.celda, formaHoja)
            .pointerInput(Unit) { detectTapGestures { } }
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .requiredHeight(maxOf(altoActualDp, 120.dp))
                .align(Alignment.TopCenter)
        ) {
        Column(
            Modifier
                .fillMaxWidth()
                .draggable(
                    state = estadoArrastre,
                    orientation = Orientation.Vertical,
                    onDragStopped = { velocidad -> alTerminarArrastre(velocidad) }
                )
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = espacio.cuarentaYOcho)
            ) {
                Box(
                    Modifier
                        .align(Alignment.Center)
                        .widthIn(min = 100.dp)
                        .pulsable(
                            alPulsar = {
                                val siguiente = if (altura == AlturaPanelInferior.ALTA) {
                                    AlturaPanelInferior.MEDIA
                                } else {
                                    AlturaPanelInferior.ALTA
                                }
                                alCambiarAltura(siguiente)
                            },
                            etiqueta = descripcionAsa,
                            haptica = TipoHaptica.Suave,
                            formaFoco = Redact.formas.capsula
                        )
                        .semantics {
                            customActions = listOf(
                                CustomAccessibilityAction("Altura media") { alCambiarAltura(AlturaPanelInferior.MEDIA); true },
                                CustomAccessibilityAction("Expandir panel") { alCambiarAltura(AlturaPanelInferior.ALTA); true },
                                CustomAccessibilityAction("Cerrar panel") { alCerrarPanel(); true }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        Modifier
                            .size(PanelInferiorConstantes.anchoAsa, PanelInferiorConstantes.altoAsa)
                            .background(colores.iconoTenue, CircleShape)
                    )
                }

                Row(
                    Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = espacio.ocho),
                    horizontalArrangement = Arrangement.spacedBy(espacio.cuatro),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (estado.panel == PanelEditor.EJECUCION) {
                        if (estado.ejecutando) {
                            BotonIcono(Icons.Rounded.Stop, "Detener ejecución", alDetener)
                        } else {
                            BotonIcono(Icons.Rounded.PlayArrow, "Volver a ejecutar", alEjecutar)
                        }
                    }
                    if (estado.panel == PanelEditor.VISTA_PREVIA) {
                        BotonIcono(Icons.Rounded.Refresh, "Recargar vista previa", alRecargarVistaPrevia)
                    }
                    MenuContextual(
                        opciones = opcionesHoja,
                        estado = estadoMenuHoja,
                        alPulsar = { estadoMenuHoja.abrir() }
                    ) {
                        Box(
                            Modifier
                                .size(BotonesRedact.diametroBotonIcono)
                                .cristal(CircleShape, NivelCristal.Control, conSombra = false, recortar = false)
                                .semantics { contentDescription = "Opciones del panel" },
                            contentAlignment = Alignment.Center
                        ) {
                            androidx.compose.foundation.Image(
                                painter = rememberVectorPainter(Icons.Rounded.MoreHoriz),
                                contentDescription = null,
                                modifier = Modifier.size(BotonesRedact.tamanoIconoBotonIcono),
                                colorFilter = ColorFilter.tint(colores.texto)
                            )
                        }
                    }
                }
            }

            Box(
                Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .padding(horizontal = espacio.margenPantalla)
                    .padding(bottom = espacio.ocho)
            ) {
                Box(
                    Modifier
                        .align(Alignment.CenterEnd)
                        .fillMaxWidth(0.25f)
                        .fillMaxHeight()
                        .clearAndSetSemantics { }
                ) {
                    MenuContextual(
                        opciones = opcionesMas,
                        estado = estadoMenuMas,
                        habilitado = false
                    ) {
                        Box(Modifier.fillMaxSize())
                    }
                }
                ControlSegmentado(
                    opciones = opcionesSegmentado,
                    seleccionada = indiceSeleccionado,
                    alSeleccionar = { indice ->
                        when (indice) {
                            0 -> alAbrirPanel(panelPrincipal)
                            1 -> alAbrirPanel(PanelEditor.PROBLEMAS)
                            2 -> alAbrirPanel(PanelEditor.TERMINAL)
                            3 -> estadoMenuMas.abrir()
                        }
                    }
                )
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(colores.separador))
        Box(Modifier.weight(1f).fillMaxWidth()) {
            contenido()
        }
        }
    }
}
