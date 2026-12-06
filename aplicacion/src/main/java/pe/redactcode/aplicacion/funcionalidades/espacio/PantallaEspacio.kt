package pe.redactcode.aplicacion.funcionalidades.espacio

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imeAnimationSource
import androidx.compose.foundation.layout.imeAnimationTarget
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.componentes.BotonIcono
import pe.redactcode.aplicacion.base.diseno.componentes.ContenedorAvisos
import pe.redactcode.aplicacion.base.diseno.componentes.TipoAviso
import pe.redactcode.aplicacion.base.diseno.componentes.rememberEstadoAvisos
import pe.redactcode.aplicacion.funcionalidades.depuracion.DepuradorViewModel
import pe.redactcode.aplicacion.funcionalidades.editor.BarraSimbolos
import pe.redactcode.aplicacion.funcionalidades.editor.EditorViewModel
import pe.redactcode.aplicacion.funcionalidades.editor.PanelEditor
import pe.redactcode.aplicacion.funcionalidades.editor.coloresEsquemaEditor
import pe.redactcode.aplicacion.funcionalidades.editor.rememberControladorEditores
import pe.redactcode.aplicacion.funcionalidades.espacio.agente.AgenteViewModel
import pe.redactcode.aplicacion.funcionalidades.espacio.agente.PanelAgente
import pe.redactcode.aplicacion.funcionalidades.espacio.busqueda.BusquedaEspacioViewModel
import pe.redactcode.aplicacion.funcionalidades.espacio.busqueda.PanelBusqueda
import pe.redactcode.aplicacion.funcionalidades.espacio.control.ControlCodigoViewModel
import pe.redactcode.aplicacion.funcionalidades.espacio.control.PanelControl
import pe.redactcode.aplicacion.funcionalidades.espacio.explorador.ExploradorEspacioViewModel
import pe.redactcode.aplicacion.funcionalidades.espacio.explorador.PanelExplorador
import pe.redactcode.aplicacion.funcionalidades.espacio.extensiones.ExtensionesViewModel
import pe.redactcode.aplicacion.funcionalidades.espacio.extensiones.PanelExtensiones
import pe.redactcode.aplicacion.funcionalidades.espacio.paleta.ModoPaleta
import pe.redactcode.aplicacion.funcionalidades.terminal.TerminalViewModel
import pe.redactcode.nucleo.modelo.Lenguaje

enum class Lateral(val titulo: String, val icono: ImageVector) {
    EXPLORADOR("Explorador", Icons.Rounded.Folder),
    BUSQUEDA("Buscar", Icons.Rounded.Search),
    CONTROL("Control de código", Icons.Rounded.AccountTree),
    AGENTE("Agente de código", Icons.Rounded.SmartToy),
    EXTENSIONES("Extensiones", Icons.Rounded.Extension)
}

private const val UMBRAL_ANCHO_DP = 600

private fun tipoAvisoPara(mensaje: String): TipoAviso {
    val minusculas = mensaje.lowercase()
    return when {
        "error" in minusculas || "no se pudo" in minusculas || "falló" in minusculas -> TipoAviso.Error
        "guardado" in minusculas || "creado" in minusculas || "publicado" in minusculas -> TipoAviso.Exito
        else -> TipoAviso.Informativo
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PantallaEspacio(
    alVolver: () -> Unit,
    alAbrirMentor: () -> Unit,
    alPublicarGitHub: (Long, String) -> Unit,
    alAbrirAjustes: () -> Unit,
    alAbrirGitHub: () -> Unit,
    conExploradorAbierto: Boolean = false,
    vm: EditorViewModel = hiltViewModel(),
    explorador: ExploradorEspacioViewModel = hiltViewModel(),
    busqueda: BusquedaEspacioViewModel = hiltViewModel(),
    control: ControlCodigoViewModel = hiltViewModel(),
    terminal: TerminalViewModel = hiltViewModel(),
    depurador: DepuradorViewModel = hiltViewModel(),
    agente: AgenteViewModel = hiltViewModel(),
    extVm: ExtensionesViewModel = hiltViewModel()
) {
    val estado by vm.estado.collectAsStateWithLifecycle()
    val prefs by vm.preferencias.collectAsStateWithLifecycle()
    val modificadas by vm.modificadas.collectAsStateWithLifecycle()
    val extensiones by extVm.extensiones.collectAsStateWithLifecycle()
    val colores = Redact.colores
    val anim = Redact.movimiento.animaciones
    val densidad = LocalDensity.current
    val anchoVentanaPx = LocalWindowInfo.current.containerSize.width
    val ancha = with(densidad) { anchoVentanaPx.toDp().value.toInt() } >= UMBRAL_ANCHO_DP
    val alcance = rememberCoroutineScope()
    val contextoApp = LocalContext.current
    val controlador = rememberControladorEditores()
    val avisos = rememberEstadoAvisos()

    var lateral by rememberSaveable { mutableStateOf(Lateral.EXPLORADOR) }
    var lateralVisible by rememberSaveable { mutableStateOf(conExploradorAbierto) }
    var inicializado by rememberSaveable { mutableStateOf(false) }
    var paleta by remember { mutableStateOf<ModoPaleta?>(null) }
    var busquedaArchivo by remember { mutableStateOf(false) }
    var dialogoFragmento by remember { mutableStateOf(false) }
    var dialogoNuevoArchivo by remember { mutableStateOf(false) }
    var confirmarSalida by remember { mutableStateOf(false) }
    var confirmarSalirSinGuardar by remember { mutableStateOf(false) }
    var pendiente by remember { mutableStateOf<Triple<String, Int, Int>?>(null) }

    val fragmentos = remember(extensiones) { extensiones.filter { it.activa }.flatMap { it.manifiesto.fragmentos } }
    val temaElegido = remember(extensiones, prefs.temaEditor) {
        extensiones.filter { it.activa }.flatMap { e -> e.manifiesto.temas.mapIndexed { i, tema -> "${e.manifiesto.id}:$i" to tema } }.firstOrNull { it.first == prefs.temaEditor }?.second
    }
    val coloresEditor = remember(colores, temaElegido) { coloresEsquemaEditor(colores, temaElegido) }

    controlador.alEditarSinCopia = vm::alCambiarTexto
    controlador.alMoverCursor = vm::alMoverCursor
    controlador.fragmentos = fragmentos

    LaunchedEffect(Unit) {
        merge(explorador.mensajes, busqueda.mensajes, control.mensajes, terminal.mensajes, agente.mensajes, depurador.mensajes, extVm.mensajes).collect { texto ->
            avisos.mostrar(texto, tipoAvisoPara(texto))
        }
    }
    LaunchedEffect(estado.mensaje) {
        estado.mensaje?.let {
            avisos.mostrar(it, tipoAvisoPara(it))
            vm.mensaje(null)
        }
    }
    LaunchedEffect(explorador, vm) {
        explorador.refrescados.collect { vm.refrescarArchivos() }
    }
    EfectosEditorEspacio(
        vm = vm, controlador = controlador, explorador = explorador, busqueda = busqueda, control = control,
        terminal = terminal, agente = agente, diagnosticos = estado.diagnosticos, activa = estado.activa,
        pestanas = estado.pestanas, prefs = prefs, coloresEditor = coloresEditor, fragmentos = fragmentos,
        pendiente = pendiente, alLimpiarPendiente = { pendiente = null }
    )

    fun irAArchivo(ruta: String, linea: Int, columna: Int) { vm.abrir(ruta); pendiente = Triple(ruta, linea, columna) }
    val salir = { if (vm.hayCambiosSinGuardar()) confirmarSalida = true else alVolver() }
    val guardarTodo: () -> Unit = { alcance.launch { vm.guardarTodo() } }
    val pestana = estado.pestanaActiva
    val lenguajeActivo = pestana?.lenguaje ?: Lenguaje.TEXTO
    val hayHtml = remember(estado.archivosProyecto) { estado.archivosProyecto.any { it.endsWith(".html") } }

    val comandos = rememberComandosEspacio(
        vm = vm, controlador = controlador, explorador = explorador, busqueda = busqueda, depurador = depurador,
        alcance = alcance, contexto = contextoApp, activa = estado.activa, lenguajeActivo = lenguajeActivo,
        ejecutando = estado.ejecutando, hayHtml = hayHtml, proyectoId = estado.proyecto?.id,
        excluirBusqueda = prefs.excluirBusqueda, urlAntigravity = prefs.urlAntigravity,
        alAbrirPaleta = { paleta = it }, alAbrirBusquedaArchivo = { busquedaArchivo = true },
        alAbrirNuevoArchivo = { dialogoNuevoArchivo = true }, alAbrirFragmento = { dialogoFragmento = true },
        alIrAArchivo = ::irAArchivo, alMostrarLateral = { lateral = it; lateralVisible = true },
        alAlternarLateral = { lateralVisible = !lateralVisible }, alGuardarTodo = guardarTodo,
        alPublicarArchivo = { id, ruta -> alcance.launch { vm.guardarTodo(); alPublicarGitHub(id, ruta) } },
        alAbrirMentor = alAbrirMentor, alAbrirAjustes = alAbrirAjustes
    )

    BackHandler(enabled = true) {
        when {
            paleta != null -> paleta = null
            estado.comparacion != null -> vm.cerrarComparacion()
            busquedaArchivo -> { busquedaArchivo = false; controlador.detenerBusqueda() }
            lateralVisible && !ancha -> lateralVisible = false
            estado.panel != PanelEditor.NINGUNO -> vm.cerrarPanel()
            else -> salir()
        }
    }

    val anchoPanelLateral = if (Redact.objetivosGrandes) 320.dp else 300.dp

    Box(Modifier.fillMaxSize().background(colores.fondo)) {
        LaunchedEffect(ancha) { if (!inicializado) { inicializado = true; if (ancha) lateralVisible = true } }
        val contenidoLateral: @Composable (Modifier) -> Unit = { m ->
            Box(m) {
                when (lateral) {
                    Lateral.EXPLORADOR -> PanelExplorador(explorador, estado.proyecto?.nombre ?: "Proyecto", estado.activa, alAbrir = { vm.abrir(it); if (!ancha) lateralVisible = false }, alCompararCon = { vm.compararCon(it); if (!ancha) lateralVisible = false })
                    Lateral.BUSQUEDA -> PanelBusqueda(busqueda, alAbrir = { r, l, c -> irAArchivo(r, l, c); if (!ancha) lateralVisible = false })
                    Lateral.CONTROL -> PanelControl(control, prefs.confirmarPublicacion, alAbrirArchivo = { vm.abrir(it) }, alConectarGitHub = alAbrirGitHub, alGuardarTodo = guardarTodo)
                    Lateral.AGENTE -> PanelAgente(
                        vm = agente,
                        archivoActivo = estado.activa,
                        textosAbiertos = { vm.textosAbiertos() },
                        alAbrirAjustes = alAbrirAjustes,
                        alGuardarTodo = guardarTodo,
                        alEscribirEnEditor = { texto ->
                            estado.activa != null && controlador.insertarBloque(texto)
                        },
                        alDeshacerEscritura = { controlador.deshacer() }
                    )
                    Lateral.EXTENSIONES -> PanelExtensiones(extVm)
                }
            }
        }
        val insetsIme = WindowInsets.ime
        val insetsImeObjetivo = WindowInsets.imeAnimationTarget
        val insetsImeOrigen = WindowInsets.imeAnimationSource
        val insetsNav = WindowInsets.navigationBars
        val margenEditorPx by remember(insetsIme, insetsImeObjetivo, insetsImeOrigen, insetsNav, densidad) {
            derivedStateOf {
                val actualIme = insetsIme.getBottom(densidad)
                val objetivoIme = insetsImeObjetivo.getBottom(densidad)
                val origenIme = insetsImeOrigen.getBottom(densidad)
                val nav = insetsNav.getBottom(densidad)
                when {
                    actualIme == objetivoIme -> maxOf(actualIme, nav)
                    objetivoIme > origenIme -> maxOf(origenIme, nav)
                    objetivoIme < origenIme -> maxOf(objetivoIme, nav)
                    else -> maxOf(actualIme, nav)
                }
            }
        }
        val hayPanel = estado.panel != PanelEditor.NINGUNO
        var alturaPanel by remember(hayPanel) {
            mutableStateOf(if (hayPanel) AlturaPanelInferior.MEDIA else AlturaPanelInferior.CERRADA)
        }

        Row(Modifier.fillMaxSize().statusBarsPadding()) {
            if (ancha) {
                Box(Modifier.fillMaxHeight().imePadding().navigationBarsPadding()) {
                    BarraActividad(lateral, lateralVisible, { l -> if (lateralVisible && lateral == l) lateralVisible = false else { lateral = l; lateralVisible = true } }, salir, alAbrirAjustes, { paleta = ModoPaleta.COMANDOS })
                }
                AnimatedVisibility(lateralVisible, enter = if (anim) slideInHorizontally(tween(180)) { -it } + fadeIn(tween(180)) else fadeIn(snap()), exit = if (anim) slideOutHorizontally(tween(150)) { -it } + fadeOut(tween(150)) else fadeOut(snap())) {
                    Row(Modifier.fillMaxHeight().imePadding().navigationBarsPadding()) {
                        contenidoLateral(Modifier.width(anchoPanelLateral).fillMaxHeight().background(colores.celda))
                        Box(Modifier.width(1.dp).fillMaxHeight().background(colores.separador))
                    }
                }
            }
            Layout(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .then(if (hayPanel) Modifier.clipToBounds() else Modifier),
                contents = listOf(
                    {
                        ZonaEditor(
                            estado = estado,
                            prefs = prefs,
                            vm = vm,
                            controlador = controlador,
                            busquedaAbierta = busquedaArchivo,
                            alCambiarBusqueda = { busquedaArchivo = it },
                            alMostrarArchivos = { lateralVisible = true; lateral = Lateral.EXPLORADOR },
                            alAbrirProblemas = { vm.mostrarPanel(PanelEditor.PROBLEMAS) },
                            tema = temaElegido,
                            modifier = Modifier.fillMaxSize()
                        )
                    },
                    {
                        if (hayPanel) {
                            BoxWithConstraints(
                                Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        val margenBarra = maxOf(insetsIme.getBottom(densidad), insetsNav.getBottom(densidad))
                                        translationY = (margenEditorPx - margenBarra).toFloat()
                                    }
                            ) {
                                PanelInferiorEspacio(
                                    estado = estado,
                                    vm = vm,
                                    terminal = terminal,
                                    depurador = depurador,
                                    controlador = controlador,
                                    altoDisponible = maxHeight,
                                    alAbrirMentor = alAbrirMentor,
                                    modifier = Modifier.align(Alignment.BottomCenter),
                                    alCambiarAltura = { alturaPanel = it }
                                )
                            }
                        }
                    },
                    {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .graphicsLayer {
                                    val margenBarra = maxOf(insetsIme.getBottom(densidad), insetsNav.getBottom(densidad))
                                    translationY = (margenEditorPx - margenBarra).toFloat()
                                }
                                .windowInsetsPadding(insetsNav.only(WindowInsetsSides.Horizontal))
                        ) {
                            if (prefs.mostrarBarraEstado) {
                                BarraEstadoEspacio(
                                    vm = vm,
                                    lenguajeActivo = pestana?.lenguaje,
                                    motorValidacion = estado.motorValidacion,
                                    ejecutando = estado.ejecutando,
                                    validando = estado.validando,
                                    diagnosticosActivos = estado.diagnosticosActivos,
                                    ancha = ancha
                                ) { vm.mostrarPanel(PanelEditor.PROBLEMAS) }
                            }
                            if (pestana != null && prefs.barraSimbolos) {
                                Column(Modifier.fillMaxWidth().background(colores.celda)) {
                                    Box(Modifier.fillMaxWidth().height(1.dp).background(colores.separador))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        BotonIcono(Icons.AutoMirrored.Rounded.Undo, "Deshacer", { controlador.deshacer() })
                                        BotonIcono(Icons.AutoMirrored.Rounded.Redo, "Rehacer", { controlador.rehacer() })
                                        BarraSimbolos(controlador, pestana.lenguaje, Modifier.weight(1f), mostrarSeparadorSuperior = false)
                                    }
                                }
                            }
                        }
                    },
                    {
                        BarraSuperior(
                            activa = estado.activa,
                            nombreArchivo = pestana?.nombre,
                            nombreProyecto = estado.proyecto?.nombre,
                            lenguajeActivo = pestana?.lenguaje,
                            ejecutando = estado.ejecutando,
                            vm = vm,
                            controlador = controlador,
                            alVolver = salir,
                            alAlternarLateral = { lateralVisible = !lateralVisible },
                            alPaleta = { paleta = ModoPaleta.ARCHIVOS },
                            comandos = comandos,
                            mostrarBotonLateral = !ancha
                        )
                    }
                )
            ) { (mediblesEditor, mediblesPanel, mediblesInf, mediblesSup), restricciones ->
                val ancho = restricciones.maxWidth
                val altoTotal = restricciones.maxHeight
                val sueltas = Constraints(minWidth = 0, maxWidth = ancho, minHeight = 0, maxHeight = altoTotal)

                val placeableSup = mediblesSup.first().measure(sueltas)
                val placeableInf = mediblesInf.first().measure(sueltas)
                val hSup = placeableSup.height
                val hInf = placeableInf.height

                val margenEd = margenEditorPx.coerceIn(0, (altoTotal - hSup - hInf).coerceAtLeast(0))
                val altoWorkspace = (altoTotal - hSup - hInf - margenEd).coerceAtLeast(0)

                val placeablePanel = if (mediblesPanel.isNotEmpty()) {
                    mediblesPanel.first().measure(Constraints.fixed(ancho, altoWorkspace))
                } else {
                    null
                }

                val altoReservadoEditor = if (placeablePanel != null) {
                    val altoDisponibleDp = with(densidad) { altoWorkspace.toDp() }
                    val altoPanelPx = with(densidad) {
                        calcularAlturaObjetivoPanel(alturaPanel, altoDisponibleDp).roundToPx()
                    }
                    (altoWorkspace - altoPanelPx).coerceAtLeast(0)
                } else {
                    altoWorkspace
                }
                val placeableEditor = mediblesEditor.first().measure(Constraints.fixed(ancho, altoReservadoEditor))

                layout(ancho, altoTotal) {
                    val yInf = (altoTotal - hInf - margenEd).coerceAtLeast(hSup)
                    placeableEditor.placeRelative(0, hSup)
                    placeablePanel?.placeRelative(0, yInf - placeablePanel.height)
                    placeableInf.placeRelative(0, yInf)
                    placeableSup.placeRelative(0, 0)
                }
            }
        }
        if (!ancha) PanelLateralMovil(lateralVisible, lateral, anim, { lateral = it }, { lateralVisible = false }, alAbrirAjustes, contenidoLateral)

        DialogosEspacio(
            paleta = paleta,
            archivosProyecto = estado.archivosProyecto,
            comandos = comandos,
            comparacion = estado.comparacion,
            dialogoFragmento = dialogoFragmento,
            dialogoNuevoArchivo = dialogoNuevoArchivo,
            confirmarSalida = confirmarSalida,
            confirmarSalirSinGuardar = confirmarSalirSinGuardar,
            archivosModificados = modificadas.size,
            vm = vm,
            controlador = controlador,
            explorador = explorador,
            alCerrarPaleta = { paleta = null },
            alCerrarFragmento = { dialogoFragmento = false },
            alCerrarNuevoArchivo = { dialogoNuevoArchivo = false },
            alCerrarConfirmarSalida = { confirmarSalida = false },
            alGuardarYSalir = { confirmarSalida = false; alcance.launch { vm.guardarTodo(); alVolver() } },
            alSolicitarSalirSinGuardar = { confirmarSalida = false; confirmarSalirSinGuardar = true },
            alCerrarConfirmarSalirSinGuardar = { confirmarSalirSinGuardar = false },
            alSalirSinGuardar = { confirmarSalirSinGuardar = false; vm.descartarCambios(); alVolver() }
        )

        ContenedorAvisos(avisos)
    }
}
