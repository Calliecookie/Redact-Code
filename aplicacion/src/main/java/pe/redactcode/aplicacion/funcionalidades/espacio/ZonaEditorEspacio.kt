package pe.redactcode.aplicacion.funcionalidades.espacio

import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import pe.redactcode.aplicacion.base.diseno.LocalVibracionRedact
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.aTipoCompose
import pe.redactcode.aplicacion.base.diseno.componentes.EstadoVacio
import pe.redactcode.aplicacion.base.diseno.componentes.IndicadorCarga
import pe.redactcode.aplicacion.base.preferencias.PreferenciasUsuario
import pe.redactcode.aplicacion.funcionalidades.editor.ControladorEditores
import pe.redactcode.aplicacion.funcionalidades.editor.EditorViewModel
import pe.redactcode.aplicacion.funcionalidades.editor.EstadoEditor
import pe.redactcode.aplicacion.funcionalidades.editor.VistaEditor
import pe.redactcode.aplicacion.funcionalidades.editor.coloresEsquemaEditor
import pe.redactcode.aplicacion.funcionalidades.editor.gestos.BarraSeleccionInteligente
import pe.redactcode.aplicacion.funcionalidades.editor.gestos.CapaArrastreTexto
import pe.redactcode.aplicacion.funcionalidades.editor.gestos.ControladorGestosEditor
import pe.redactcode.aplicacion.funcionalidades.editor.gestos.GestorArrastreTexto
import pe.redactcode.aplicacion.funcionalidades.editor.gestos.PildoraSeguirEscribiendo
import pe.redactcode.aplicacion.funcionalidades.editor.gestos.TecladoInteligente
import pe.redactcode.aplicacion.funcionalidades.editor.gestos.hayTecladoFisico
import pe.redactcode.nucleo.extensiones.TemaExtension
import pe.redactcode.nucleo.ide.SimboloCodigo
import pe.redactcode.nucleo.modelo.Lenguaje
import pe.redactcode.nucleo.modelo.Severidad

@Composable
fun ZonaEditor(
    estado: EstadoEditor,
    prefs: PreferenciasUsuario,
    vm: EditorViewModel,
    controlador: ControladorEditores,
    busquedaAbierta: Boolean,
    alCambiarBusqueda: (Boolean) -> Unit,
    alMostrarArchivos: () -> Unit,
    alAbrirProblemas: () -> Unit,
    tema: TemaExtension?,
    modifier: Modifier = Modifier
) {
    val coloresRedact = Redact.colores
    val esquema = remember(coloresRedact, tema) { coloresEsquemaEditor(coloresRedact, tema) }
    val pestana = estado.pestanaActiva
    val erroresActivos = estado.diagnosticosActivos.count { it.severidad == Severidad.ERROR }
    val haptica = LocalHapticFeedback.current
    val vibracionInterfaz = LocalVibracionRedact.current
    val controladorGestos = remember(controlador) { ControladorGestosEditor() }
    val gestorArrastre = remember(controlador, controladorGestos) {
        GestorArrastreTexto(controlador, controladorGestos)
    }
    gestorArrastre.accionSoltar = prefs.alSoltarTexto
    gestorArrastre.ajustarSangria = prefs.ajustarSangriaAlSoltar
    gestorArrastre.lenguaje = pestana?.lenguaje ?: Lenguaje.TEXTO
    gestorArrastre.anchoTab = prefs.sangriaEspacios
    gestorArrastre.alVibrar = { tipo ->
        if (vibracionInterfaz && prefs.vibracionGestos) {
            tipo.aTipoCompose()?.let { haptica.performHapticFeedback(it) }
        }
    }
    LaunchedEffect(pestana?.ruta) {
        gestorArrastre.cancelarInmediato()
    }
    LaunchedEffect(prefs.dobleToqueMantener) {
        if (!prefs.dobleToqueMantener) gestorArrastre.cancelarInmediato()
    }
    Column(modifier.fillMaxWidth().background(coloresRedact.fondo)) {
        if (estado.pestanas.isNotEmpty() || pestana != null) {
            BarraPestanasYEstado(
                pestanas = estado.pestanas,
                activa = estado.activa,
                erroresActivos = erroresActivos,
                vm = vm,
                alActivar = vm::activar,
                alCerrar = { ruta ->
                    if (vm.estaModificada(ruta)) vm.guardar(ruta, silencioso = true)
                    controlador.cerrar(ruta)
                    vm.cerrarPestana(ruta)
                },
                alAbrirProblemas = alAbrirProblemas
            )
        }
        if (prefs.mostrarMigas && pestana != null) {
            MigasEditor(estado.proyecto?.nombre.orEmpty(), pestana.ruta, pestana.lenguaje, vm, esquema.fondo)
        }
        if (busquedaAbierta) {
            BarraBusquedaArchivo(controlador) {
                alCambiarBusqueda(false)
                controlador.detenerBusqueda()
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when {
                estado.cargando -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    IndicadorCarga()
                }
                estado.error != null -> EstadoVacio(
                    icono = Icons.Rounded.Folder,
                    titulo = "No disponible",
                    descripcion = estado.error
                )
                pestana == null -> EstadoVacio(
                    icono = Icons.Rounded.Folder,
                    titulo = "Ningún archivo abierto",
                    descripcion = "Abre un archivo desde el explorador o con la paleta de comandos.",
                    textoAccion = "Ver archivos",
                    alPulsarAccion = alMostrarArchivos
                )
                else -> VistaEditor(
                    controlador = controlador,
                    clave = pestana.ruta,
                    textoInicial = vm.textoParaVista(pestana.ruta),
                    lenguaje = pestana.lenguaje,
                    preferencias = prefs,
                    modifier = Modifier.fillMaxSize().background(esquema.fondo),
                    tema = tema,
                    gestosActivos = prefs.dobleToqueMantener,
                    controladorGestos = controladorGestos
                )
            }
            if (pestana != null) {
                CapaArrastreTexto(
                    gestor = gestorArrastre,
                    fondoEditor = esquema.fondo
                )
                BarraSeleccionInteligente(
                    activa = prefs.seleccionInteligente &&
                        !gestorArrastre.estado.activo &&
                        gestorArrastre.estado.menuPreguntar == null,
                    controlador = controlador,
                    lenguaje = pestana.lenguaje,
                    vibracionGestos = prefs.vibracionGestos,
                    gestor = controlador.seleccionInteligente
                )
            }
            CapaTecladoInteligente(
                controlador = controlador,
                gestorArrastre = gestorArrastre,
                ocultarTecladoInactivo = prefs.ocultarTecladoInactivo,
                esperaTecladoSegundos = prefs.esperaTecladoSegundos,
                botonSeguirEscribiendo = prefs.botonSeguirEscribiendo,
                busquedaAbierta = busquedaAbierta,
                hayPestana = pestana != null,
                modifier = Modifier.align(Alignment.BottomEnd).padding(Redact.espacio.doce)
            )
        }
    }
}

@Composable
private fun CapaTecladoInteligente(
    controlador: ControladorEditores,
    gestorArrastre: GestorArrastreTexto,
    ocultarTecladoInactivo: Boolean,
    esperaTecladoSegundos: Int,
    botonSeguirEscribiendo: Boolean,
    busquedaAbierta: Boolean,
    hayPestana: Boolean,
    modifier: Modifier = Modifier
) {
    val configuracion = LocalConfiguration.current
    val contexto = LocalContext.current
    val densidad = LocalDensity.current
    val insetsIme = WindowInsets.ime
    val tecladoVisible by remember(insetsIme, densidad) {
        derivedStateOf { insetsIme.getBottom(densidad) > 0 }
    }
    var mostrarImeConFisico by remember(contexto, configuracion) {
        mutableStateOf(
            runCatching {
                Settings.Secure.getInt(contexto.contentResolver, "show_ime_with_hard_keyboard", 0) == 1
            }.getOrDefault(false)
        )
    }
    LaunchedEffect(contexto, configuracion, tecladoVisible) {
        mostrarImeConFisico = withContext(Dispatchers.IO) {
            runCatching {
                Settings.Secure.getInt(contexto.contentResolver, "show_ime_with_hard_keyboard", 0) == 1
            }.getOrDefault(false)
        }
    }
    val tecladoFisico = hayTecladoFisico(
        configuracion.keyboard,
        configuracion.hardKeyboardHidden,
        mostrarTecladoEnPantallaConFisico = mostrarImeConFisico
    )
    gestorArrastre.tecladoVisibleAntes = tecladoVisible
    val tecladoVisibleActual by rememberUpdatedState(tecladoVisible)
    val busquedaActual by rememberUpdatedState(busquedaAbierta)
    val tecladoFisicoActual by rememberUpdatedState(tecladoFisico)
    LaunchedEffect(controlador, ocultarTecladoInactivo, esperaTecladoSegundos) {
        while (true) {
            controlador.actualizarTeclado(
                activo = ocultarTecladoInactivo,
                esperaSegundos = esperaTecladoSegundos,
                tecladoVisible = tecladoVisibleActual,
                tecladoFisico = tecladoFisicoActual,
                busquedaAbierta = busquedaActual
            )
            delay(TecladoInteligente.PERIODO_COMPROBACION_MS)
        }
    }
    PildoraSeguirEscribiendo(
        visible = ocultarTecladoInactivo && botonSeguirEscribiendo && !tecladoFisico &&
            controlador.teclado.ocultoPorInactividad && !tecladoVisible && hayPestana,
        linea = controlador.teclado.lineaOculta,
        alPulsar = controlador::seguirEscribiendo,
        modifier = modifier
    )
}

@Composable
private fun MigasEditor(
    nombreProyecto: String,
    ruta: String,
    lenguaje: Lenguaje,
    vm: EditorViewModel,
    fondo: Color
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val cursor by vm.cursor.collectAsStateWithLifecycle()
    val ep = remember(ruta) { vm.estadoPestana(ruta) }
    val version by ep?.versionEdicion?.collectAsStateWithLifecycle() ?: remember { mutableLongStateOf(0L) }
    val simbolos by produceState(emptyList<SimboloCodigo>(), ruta, version) {
        delay(300)
        val texto = vm.textoActual(ruta)
        value = withContext(Dispatchers.Default) { vm.analizadorSimbolos.extraer(lenguaje, texto) }
    }
    val actual = simbolos.lastOrNull { it.linea <= cursor.linea }
    val migas = (listOf(nombreProyecto) + ruta.split('/')).filter { it.isNotEmpty() }.joinToString("  ›  ") +
        (actual?.let { "  ›  ${it.nombre}" } ?: "")
    BasicText(
        migas,
        style = tipos.nota.copy(color = colores.textoSecundario),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .fillMaxWidth()
            .background(fondo)
            .padding(horizontal = espacio.doce, vertical = espacio.cuatro)
    )
}
