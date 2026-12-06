package pe.redactcode.aplicacion.funcionalidades.espacio

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.merge
import pe.redactcode.aplicacion.base.preferencias.PreferenciasUsuario
import pe.redactcode.aplicacion.funcionalidades.editor.ColoresEsquemaEditor
import pe.redactcode.aplicacion.funcionalidades.editor.ControladorEditores
import pe.redactcode.aplicacion.funcionalidades.editor.EditorViewModel
import pe.redactcode.aplicacion.funcionalidades.editor.Pestana
import pe.redactcode.aplicacion.funcionalidades.espacio.agente.AgenteViewModel
import pe.redactcode.aplicacion.funcionalidades.espacio.busqueda.BusquedaEspacioViewModel
import pe.redactcode.aplicacion.funcionalidades.espacio.control.ControlCodigoViewModel
import pe.redactcode.aplicacion.funcionalidades.espacio.explorador.ExploradorEspacioViewModel
import pe.redactcode.aplicacion.funcionalidades.terminal.TerminalViewModel
import pe.redactcode.nucleo.extensiones.FragmentoExtension
import pe.redactcode.nucleo.modelo.Diagnostico

@Composable
fun EfectosEditorEspacio(
    vm: EditorViewModel,
    controlador: ControladorEditores,
    explorador: ExploradorEspacioViewModel,
    busqueda: BusquedaEspacioViewModel,
    control: ControlCodigoViewModel,
    terminal: TerminalViewModel,
    agente: AgenteViewModel,
    diagnosticos: Map<String, List<Diagnostico>>,
    activa: String?,
    pestanas: List<Pestana>,
    prefs: PreferenciasUsuario,
    coloresEditor: ColoresEsquemaEditor,
    fragmentos: List<FragmentoExtension>,
    pendiente: Triple<String, Int, Int>?,
    alLimpiarPendiente: () -> Unit
) {
    DisposableEffect(vm, controlador) {
        vm.vincularEditor(controlador::texto, controlador::seleccionActiva, controlador::estaModificado)
        onDispose {
            controlador.ocultarTeclado()
            val respaldo = controlador.claves().associateWith { ruta ->
                if (vm.estaModificada(ruta)) controlador.texto(ruta) else null
            }
            vm.desvincularEditor(respaldo)
        }
    }
    LaunchedEffect(Unit) { vm.cambiosExternos.collect { controlador.reemplazarDocumento(it.ruta, it.texto) } }
    LaunchedEffect(Unit) {
        explorador.renombrados.collect { (anterior, nueva) ->
            controlador.claves().filter { it == anterior || it.startsWith("$anterior/") }.forEach {
                controlador.renombrarClave(it, nueva + it.removePrefix(anterior))
            }
            vm.rutaRenombrada(anterior, nueva)
        }
    }
    LaunchedEffect(Unit) { explorador.eliminados.collect { ruta -> vm.rutaEliminada(ruta).forEach(controlador::cerrar) } }
    LaunchedEffect(Unit) { explorador.creados.collect { ruta -> vm.refrescarArchivos(); vm.abrir(ruta) } }
    LaunchedEffect(Unit) {
        merge(busqueda.archivosCambiados, control.archivosCambiados, terminal.archivosCambiados, agente.archivosCambiados).collect { rutas ->
            vm.recargarDesdeDisco(rutas)
            explorador.refrescar()
        }
    }
    LaunchedEffect(diagnosticos, activa) { diagnosticos.forEach { (ruta, lista) -> controlador.aplicarDiagnosticos(ruta, lista) } }
    LaunchedEffect(prefs, coloresEditor, fragmentos) { controlador.reconfigurarTodos(pestanas.associate { it.ruta to it.lenguaje }, prefs, coloresEditor) }
    LaunchedEffect(pendiente, activa) {
        val p = pendiente ?: return@LaunchedEffect
        var intentos = 0
        while (intentos < 40) {
            if (activa == p.first && p.first in controlador.claves()) {
                delay(80)
                controlador.irA(p.second, p.third)
                alLimpiarPendiente()
                break
            }
            delay(60)
            intentos++
        }
    }
}
