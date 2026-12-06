package pe.redactcode.aplicacion.funcionalidades.espacio

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import pe.redactcode.aplicacion.funcionalidades.ajustes.abrirEnNavegador
import pe.redactcode.aplicacion.funcionalidades.depuracion.DepuradorViewModel
import pe.redactcode.aplicacion.funcionalidades.editor.ControladorEditores
import pe.redactcode.aplicacion.funcionalidades.editor.EditorViewModel
import pe.redactcode.aplicacion.funcionalidades.editor.PanelEditor
import pe.redactcode.aplicacion.funcionalidades.espacio.busqueda.BusquedaEspacioViewModel
import pe.redactcode.aplicacion.funcionalidades.espacio.explorador.ExploradorEspacioViewModel
import pe.redactcode.aplicacion.funcionalidades.espacio.paleta.ComandoIde
import pe.redactcode.aplicacion.funcionalidades.espacio.paleta.ModoPaleta
import pe.redactcode.nucleo.ide.OpcionesBusqueda
import pe.redactcode.nucleo.mentor.TipoSolicitud
import pe.redactcode.nucleo.modelo.Lenguaje

@Composable
fun rememberComandosEspacio(
    vm: EditorViewModel,
    controlador: ControladorEditores,
    explorador: ExploradorEspacioViewModel,
    busqueda: BusquedaEspacioViewModel,
    depurador: DepuradorViewModel,
    alcance: CoroutineScope,
    contexto: Context,
    activa: String?,
    lenguajeActivo: Lenguaje,
    ejecutando: Boolean,
    hayHtml: Boolean,
    proyectoId: Long?,
    excluirBusqueda: String,
    urlAntigravity: String,
    alAbrirPaleta: (ModoPaleta) -> Unit,
    alAbrirBusquedaArchivo: () -> Unit,
    alAbrirNuevoArchivo: () -> Unit,
    alAbrirFragmento: () -> Unit,
    alIrAArchivo: (String, Int, Int) -> Unit,
    alMostrarLateral: (Lateral) -> Unit,
    alAlternarLateral: () -> Unit,
    alGuardarTodo: () -> Unit,
    alPublicarArchivo: (Long, String) -> Unit,
    alAbrirMentor: () -> Unit,
    alAbrirAjustes: () -> Unit
): List<ComandoIde> {
    val abrirPaletaActual by rememberUpdatedState(alAbrirPaleta)
    val abrirBusquedaActual by rememberUpdatedState(alAbrirBusquedaArchivo)
    val abrirNuevoActual by rememberUpdatedState(alAbrirNuevoArchivo)
    val abrirFragmentoActual by rememberUpdatedState(alAbrirFragmento)
    val irAArchivoActual by rememberUpdatedState(alIrAArchivo)
    val mostrarLateralActual by rememberUpdatedState(alMostrarLateral)
    val alternarLateralActual by rememberUpdatedState(alAlternarLateral)
    val guardarTodoActual by rememberUpdatedState(alGuardarTodo)
    val publicarActual by rememberUpdatedState(alPublicarArchivo)
    val abrirMentorActual by rememberUpdatedState(alAbrirMentor)
    val abrirAjustesActual by rememberUpdatedState(alAbrirAjustes)

    return remember(
        vm,
        controlador,
        explorador,
        busqueda,
        depurador,
        alcance,
        contexto,
        activa,
        lenguajeActivo,
        ejecutando,
        hayHtml,
        proyectoId,
        excluirBusqueda,
        urlAntigravity
    ) {
        val hayActiva = activa != null
        fun irADefinicion() {
            val ruta = activa ?: return
            val pos = controlador.cursorActivo() ?: return
            val nombre = vm.analizadorSimbolos.palabraEn(vm.textoActual(ruta), pos.first, pos.second)
            if (nombre == null) { vm.mensaje("Coloca el cursor sobre un identificador"); return }
            alcance.launch {
                val d = vm.buscarDefinicion(nombre)
                if (d == null) vm.mensaje("No se encontró la definición de «$nombre»") else irAArchivoActual(d.first, d.second, d.third)
            }
        }
        fun buscarReferencias() {
            val ruta = activa ?: return
            val pos = controlador.cursorActivo() ?: return
            val nombre = vm.analizadorSimbolos.palabraEn(vm.textoActual(ruta), pos.first, pos.second)
            if (nombre == null) { vm.mensaje("Coloca el cursor sobre un identificador"); return }
            busqueda.opciones(OpcionesBusqueda(nombre, distinguirMayusculas = true, palabraCompleta = true, excluir = excluirBusqueda))
            mostrarLateralActual(Lateral.BUSQUEDA)
        }
        listOf(
            ComandoIde("guardar", "Guardar", "Archivo", enMenu = false, estaHabilitado = { vm.estaModificada(activa) }) { vm.guardar() },
            ComandoIde("guardar_todo", "Guardar todo", "Archivo", estaHabilitado = { vm.hayCambiosSinGuardar() }) { guardarTodoActual() },
            ComandoIde("nuevo_archivo", "Nuevo archivo", "Archivo", enMenu = true) { abrirNuevoActual() },
            ComandoIde("cerrar_pestana", "Cerrar pestaña", "Archivo", habilitado = hayActiva) {
                activa?.let { r ->
                    if (vm.estaModificada(r)) vm.guardar(r, true)
                    controlador.cerrar(r)
                    vm.cerrarPestana(r)
                }
            },
            ComandoIde("ir_archivo", "Ir a archivo…", "Navegación") { abrirPaletaActual(ModoPaleta.ARCHIVOS) },
            ComandoIde("ir_linea", "Ir a línea…", "Navegación", habilitado = hayActiva) { abrirPaletaActual(ModoPaleta.LINEA) },
            ComandoIde("ir_simbolo", "Ir a símbolo del archivo…", "Navegación", habilitado = hayActiva) { abrirPaletaActual(ModoPaleta.SIMBOLOS) },
            ComandoIde("ir_definicion", "Ir a definición", "Navegación", habilitado = hayActiva) { irADefinicion() },
            ComandoIde("referencias", "Buscar referencias", "Navegación", habilitado = hayActiva) { buscarReferencias() },
            ComandoIde("deshacer", "Deshacer", "Editar", habilitado = hayActiva) { controlador.deshacer() },
            ComandoIde("rehacer", "Rehacer", "Editar", habilitado = hayActiva) { controlador.rehacer() },
            ComandoIde("buscar_archivo", "Buscar y reemplazar en el archivo", "Editar", enMenu = true, habilitado = hayActiva) { abrirBusquedaActual() },
            ComandoIde("buscar_proyecto", "Buscar en el proyecto", "Editar") { mostrarLateralActual(Lateral.BUSQUEDA) },
            ComandoIde("seleccionar_todo", "Seleccionar todo", "Editar", habilitado = hayActiva) { controlador.seleccionarTodo() },
            ComandoIde("duplicar", "Duplicar línea o selección", "Editar", habilitado = hayActiva) { controlador.duplicarLinea() },
            ComandoIde("subir_linea", "Mover línea arriba", "Editar", habilitado = hayActiva) { controlador.moverLinea(true) },
            ComandoIde("bajar_linea", "Mover línea abajo", "Editar", habilitado = hayActiva) { controlador.moverLinea(false) },
            ComandoIde("comentar", "Alternar comentario", "Editar", habilitado = hayActiva) { controlador.alternarComentario(lenguajeActivo) },
            ComandoIde("formatear", "Formatear documento", "Editar", enMenu = true, habilitado = hayActiva) { vm.formatear() },
            ComandoIde("comparar_guardado", "Comparar con la versión guardada", "Editar", enMenu = true, estaHabilitado = { vm.estaModificada(activa) }) { vm.compararConGuardado() },
            ComandoIde("ejecutar", "Ejecutar archivo", "Ejecutar", habilitado = hayActiva && !ejecutando) { vm.ejecutar() },
            ComandoIde("detener", "Detener ejecución", "Ejecutar", habilitado = ejecutando) { vm.detenerEjecucion() },
            ComandoIde("ejecutar_script", "Ejecutar como script", "Ejecutar", enMenu = lenguajeActivo == Lenguaje.JAVASCRIPT, habilitado = lenguajeActivo == Lenguaje.JAVASCRIPT) { vm.ejecutarComoScript() },
            ComandoIde("vista_previa", "Abrir vista previa web", "Ejecutar", habilitado = hayHtml) { vm.abrirVistaPrevia() },
            ComandoIde("ver_explorador", "Mostrar explorador", "Ver") { mostrarLateralActual(Lateral.EXPLORADOR) },
            ComandoIde("ver_control", "Mostrar control de código", "Ver") { mostrarLateralActual(Lateral.CONTROL) },
            ComandoIde("ver_agente", "Mostrar agente de código", "Ver") { mostrarLateralActual(Lateral.AGENTE) },
            ComandoIde("ver_extensiones", "Mostrar extensiones", "Ver") { mostrarLateralActual(Lateral.EXTENSIONES) },
            ComandoIde("alternar_lateral", "Alternar panel lateral", "Ver") { alternarLateralActual() },
            ComandoIde("panel_problemas", "Mostrar problemas", "Ver", enMenu = true) { vm.abrirPanel(PanelEditor.PROBLEMAS) },
            ComandoIde("panel_salida", "Mostrar salida", "Ver") { vm.abrirPanel(PanelEditor.EJECUCION) },
            ComandoIde("panel_terminal", "Mostrar terminal", "Ver") { vm.abrirPanel(PanelEditor.TERMINAL) },
            ComandoIde("panel_depuracion", "Mostrar depuración de Python", "Ver") { vm.abrirPanel(PanelEditor.DEPURACION) },
            ComandoIde("alternar_punto", "Alternar punto de interrupción en la línea del cursor", "Herramientas", habilitado = hayActiva) {
                if (activa != null) {
                    depurador.alternarPunto(activa, (controlador.editorActivo?.cursor?.leftLine ?: 0) + 1)
                    vm.abrirPanel(PanelEditor.DEPURACION)
                }
            },
            ComandoIde("panel_consola", "Mostrar consola JavaScript/Python", "Ver") { vm.abrirPanel(PanelEditor.CONSOLA) },
            ComandoIde("alternar_panel", "Alternar panel inferior", "Ver") {
                if (vm.estado.value.panel == PanelEditor.NINGUNO) vm.abrirPanel(PanelEditor.PROBLEMAS) else vm.cerrarPanel()
            },
            ComandoIde("revisar", "Revisar calidad del código", "Herramientas", enMenu = true, habilitado = hayActiva) { vm.revisar() },
            ComandoIde("mentor_explicar", "Explicar con el mentor", "Mentor", enMenu = true, habilitado = hayActiva) {
                vm.prepararMentor(TipoSolicitud.EXPLICAR_CODIGO)
                abrirMentorActual()
            },
            ComandoIde("mentor_lineas", "Explicar línea por línea", "Mentor", enMenu = true, habilitado = hayActiva) {
                vm.prepararMentor(TipoSolicitud.LINEA_POR_LINEA)
                abrirMentorActual()
            },
            ComandoIde("fragmento", "Guardar como fragmento", "Mentor", enMenu = true, habilitado = hayActiva) { abrirFragmentoActual() },
            ComandoIde("publicar_archivo", "Publicar este archivo en GitHub", "GitHub", enMenu = true, habilitado = hayActiva && proyectoId != null) {
                if (proyectoId != null && activa != null) publicarActual(proyectoId, activa)
            },
            ComandoIde("antigravity", "Abrir panel de Google Antigravity en el navegador", "Agentes") {
                abrirEnNavegador(contexto, urlAntigravity) { vm.mensaje(it) }
            },
            ComandoIde("ajustes", "Abrir ajustes", "Ajustes", enMenu = true) { abrirAjustesActual() }
        )
    }
}
