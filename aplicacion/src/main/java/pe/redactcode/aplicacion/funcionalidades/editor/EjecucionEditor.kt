package pe.redactcode.aplicacion.funcionalidades.editor

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pe.redactcode.aplicacion.base.base_datos.ProyectoEntidad
import pe.redactcode.aplicacion.base.preferencias.PreferenciasUsuario
import pe.redactcode.aplicacion.datos.RepositorioActividad
import pe.redactcode.aplicacion.datos.RepositorioAprendizaje
import pe.redactcode.aplicacion.datos.RepositorioProyectos
import pe.redactcode.aplicacion.datos.ServicioCodigo
import pe.redactcode.nucleo.modelo.EstadoEjecucion
import pe.redactcode.nucleo.modelo.Lenguaje
import pe.redactcode.nucleo.modelo.ResultadoEjecucion
import pe.redactcode.nucleo.validacion.ClasificadorMensajes

class EjecucionEditor(
    private val alcance: CoroutineScope,
    private val estado: MutableStateFlow<EstadoEditor>,
    private val preferencias: StateFlow<PreferenciasUsuario>,
    private val proyectoId: Long,
    private val proyectos: RepositorioProyectos,
    private val servicio: ServicioCodigo,
    private val actividad: RepositorioActividad,
    private val aprendizaje: RepositorioAprendizaje,
    private val textoActual: (String) -> String,
    private val estaModificada: (String?) -> Boolean,
    private val guardarInterno: suspend (ProyectoEntidad, Pestana) -> Unit,
    private val guardarTodo: suspend () -> Unit,
    private val mensaje: (String?) -> Unit
) {
    private var trabajoEjecucion: Job? = null

    suspend fun validarAhora(ruta: String) {
        val pestana = estado.value.pestanas.firstOrNull { it.ruta == ruta } ?: return
        if (pestana.lenguaje.name in preferencias.value.lenguajesSinValidacion) {
            estado.update { it.copy(diagnosticos = it.diagnosticos + (ruta to emptyList()), motorValidacion = "Validación desactivada para ${pestana.lenguaje.nombreVisible}") }
            return
        }
        estado.update { it.copy(validando = true) }
        val resultado = servicio.validar(pestana.lenguaje, textoActual(ruta))
        estado.update { it.copy(validando = false, diagnosticos = it.diagnosticos + (ruta to resultado.diagnosticos), duracionValidacionMs = resultado.duracionMs, motorValidacion = resultado.motor) }
    }

    fun validar() {
        val ruta = estado.value.activa ?: return
        alcance.launch { validarAhora(ruta) }
    }

    fun abrirPanel(panel: PanelEditor) = estado.update { it.copy(panel = panel) }
    fun mostrarPanel(panel: PanelEditor) = estado.update { it.copy(panel = if (it.panel == panel) PanelEditor.NINGUNO else panel) }
    fun cerrarPanel() = estado.update { it.copy(panel = PanelEditor.NINGUNO) }
    fun cambiarEntrada(texto: String) = estado.update { it.copy(entradaPrograma = texto) }

    fun ejecutar() {
        val e = estado.value
        val pestana = e.pestanaActiva ?: return
        val proyecto = e.proyecto ?: return
        when (pestana.lenguaje) {
            Lenguaje.HTML, Lenguaje.CSS -> abrirVistaPrevia()
            Lenguaje.JAVASCRIPT -> alcance.launch {
                val usadoPorHtml = e.archivosProyecto.filter { it.endsWith(".html") }.any { html ->
                    runCatching { proyectos.leer(proyecto, html) }.getOrDefault("").contains(pestana.nombre)
                }
                if (usadoPorHtml) abrirVistaPrevia() else ejecutarCodigo(pestana, proyecto)
            }
            Lenguaje.PYTHON -> ejecutarCodigo(pestana, proyecto)
            else -> mensaje("Los archivos ${pestana.lenguaje.nombreVisible} no se ejecutan; se validan automáticamente")
        }
    }

    fun ejecutarComoScript() {
        val e = estado.value
        val pestana = e.pestanaActiva ?: return
        val proyecto = e.proyecto ?: return
        ejecutarCodigo(pestana, proyecto)
    }

    private fun ejecutarCodigo(pestana: Pestana, proyecto: ProyectoEntidad) {
        trabajoEjecucion?.cancel()
        trabajoEjecucion = alcance.launch {
            estado.update { it.copy(ejecutando = true, panel = PanelEditor.EJECUCION, resultado = ResultadoEjecucion(EstadoEjecucion.EN_CURSO)) }
            val texto = textoActual(pestana.ruta)
            val validacion = servicio.validar(pestana.lenguaje, texto)
            estado.update { it.copy(diagnosticos = it.diagnosticos + (pestana.ruta to validacion.diagnosticos)) }
            if (!validacion.esValido) {
                val primero = validacion.errores.first()
                aprendizaje.registrarDiagnosticos(validacion.errores, "${proyecto.id}:${pestana.ruta}", "EJECUCION")
                estado.update {
                    it.copy(ejecutando = false, resultado = ResultadoEjecucion(EstadoEjecucion.ERROR, "", "${primero.titulo} (línea ${primero.linea}): ${primero.mensajeOriginal}", primero.tipo, primero.linea))
                }
                return@launch
            }
            if (estaModificada(pestana.ruta)) guardarInterno(proyecto, pestana)
            val limite = preferencias.value.limiteEjecucionSegundos
            val resultado = when (pestana.lenguaje) {
                Lenguaje.PYTHON -> { servicio.python.usarEntorno(proyectoId); servicio.ejecutarPython(texto, estado.value.entradaPrograma, limite) }
                else -> servicio.ejecutarJavaScript(texto, limite)
            }
            actividad.registrarEjecucion()
            if (resultado.estado == EstadoEjecucion.ERROR || resultado.estado == EstadoEjecucion.TIEMPO_AGOTADO) {
                val excepcion = resultado.excepcion ?: if (resultado.estado == EstadoEjecucion.TIEMPO_AGOTADO) "TiempoAgotado" else "Error"
                val codigo = if (pestana.lenguaje == Lenguaje.PYTHON) ClasificadorMensajes.excepcionPython(excepcion) else ClasificadorMensajes.excepcionJavaScript(excepcion)
                aprendizaje.registrarCodigo(codigo, pestana.lenguaje, "EJECUCION")
            }
            estado.update { it.copy(ejecutando = false, resultado = resultado) }
        }
    }

    fun detenerEjecucion() {
        servicio.cancelarPython()
        trabajoEjecucion?.cancel()
        estado.update { it.copy(ejecutando = false, resultado = (it.resultado ?: ResultadoEjecucion(EstadoEjecucion.CANCELADO)).copy(estado = EstadoEjecucion.CANCELADO)) }
    }

    fun abrirVistaPrevia() {
        val e = estado.value
        alcance.launch {
            guardarTodo()
            val activa = e.pestanaActiva?.ruta
            val html = when {
                activa != null && activa.endsWith(".html") -> activa
                e.archivosProyecto.contains("index.html") -> "index.html"
                else -> e.archivosProyecto.firstOrNull { it.endsWith(".html") }
            }
            if (html == null) {
                mensaje("Crea un archivo .html para ver la vista previa")
                return@launch
            }
            estado.update { it.copy(archivoVistaPrevia = html, panel = PanelEditor.VISTA_PREVIA, versionVistaPrevia = it.versionVistaPrevia + 1, consolaWeb = emptyList()) }
        }
    }

    fun recargarVistaPrevia() {
        alcance.launch {
            guardarTodo()
            estado.update { it.copy(versionVistaPrevia = it.versionVistaPrevia + 1, consolaWeb = emptyList()) }
        }
    }

    fun agregarConsola(linea: LineaConsola) = estado.update { it.copy(consolaWeb = (it.consolaWeb + linea).takeLast(300)) }
}
