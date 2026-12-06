package pe.redactcode.aplicacion.funcionalidades.editor

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pe.redactcode.aplicacion.base.preferencias.PreferenciasUsuario
import pe.redactcode.aplicacion.datos.RepositorioFragmentos
import pe.redactcode.aplicacion.datos.RepositorioProyectos
import pe.redactcode.aplicacion.datos.ServicioCodigo
import pe.redactcode.aplicacion.funcionalidades.mentor.SolicitudMentorCompartida
import pe.redactcode.nucleo.ide.AnalizadorEstructura
import pe.redactcode.nucleo.ide.Diferencias
import pe.redactcode.nucleo.ide.Formateador
import pe.redactcode.nucleo.ide.SimboloCodigo
import pe.redactcode.nucleo.mentor.CorrectorAutomatico
import pe.redactcode.nucleo.mentor.PropuestaCorreccion
import pe.redactcode.nucleo.mentor.TipoSolicitud
import pe.redactcode.nucleo.modelo.Diagnostico
import pe.redactcode.nucleo.modelo.Lenguaje

class AsistenciaEditor(
    private val alcance: CoroutineScope,
    private val estado: MutableStateFlow<EstadoEditor>,
    private val preferencias: StateFlow<PreferenciasUsuario>,
    private val cambiosExternos: MutableSharedFlow<CambioExterno>,
    private val proyectos: RepositorioProyectos,
    private val servicio: ServicioCodigo,
    private val fragmentos: RepositorioFragmentos,
    private val textoActual: (String) -> String,
    private val textoGuardado: (String) -> String,
    private val tieneProveedorTexto: () -> Boolean,
    private val alCambiarTexto: (String, String) -> Unit,
    private val obtenerSeleccionActual: () -> String,
    private val mensaje: (String?) -> Unit
) {
    fun formatear(): Boolean {
        val pestana = estado.value.pestanaActiva ?: return false
        val texto = textoActual(pestana.ruta)
        val r = Formateador.formatear(pestana.lenguaje, texto, preferencias.value.sangriaEspacios)
        when {
            r.error != null -> mensaje(r.error)
            !r.cambiado -> mensaje("El documento ya tiene el formato correcto")
            else -> {
                if (!tieneProveedorTexto()) alCambiarTexto(pestana.ruta, r.texto)
                cambiosExternos.tryEmit(CambioExterno(pestana.ruta, r.texto, deshacible = true))
                mensaje(r.metodo)
            }
        }
        return r.cambiado
    }

    val analizadorSimbolos: AnalizadorEstructura get() = servicio.analizadorSimbolos

    fun simbolosActivos(): List<SimboloCodigo> =
        estado.value.pestanaActiva?.let { servicio.analizadorSimbolos.extraer(it.lenguaje, textoActual(it.ruta)) }.orEmpty()

    suspend fun buscarDefinicion(nombre: String): Triple<String, Int, Int>? {
        val e = estado.value
        val proyecto = e.proyecto ?: return null
        e.pestanaActiva?.let { p ->
            servicio.analizadorSimbolos.definicion(p.lenguaje, textoActual(p.ruta), nombre)?.let { return Triple(p.ruta, it.linea, it.columna) }
        }
        for (ruta in e.archivosProyecto) {
            val lenguaje = Lenguaje.desdeNombreArchivo(ruta)
            if (lenguaje != e.pestanaActiva?.lenguaje) continue
            val texto = if (e.pestanas.any { it.ruta == ruta }) textoActual(ruta)
            else runCatching { proyectos.leer(proyecto, ruta) }.getOrNull() ?: continue
            servicio.analizadorSimbolos.definicion(lenguaje, texto, nombre)?.let { return Triple(ruta, it.linea, it.columna) }
        }
        return null
    }

    fun compararCon(otra: String) {
        val e = estado.value
        val proyecto = e.proyecto ?: return
        val activa = e.pestanaActiva ?: return
        alcance.launch {
            val textoOtra = if (e.pestanas.any { it.ruta == otra }) textoActual(otra)
            else runCatching { proyectos.leer(proyecto, otra) }.getOrElse { mensaje(it.message); return@launch }
            estado.update { it.copy(comparacion = Comparacion(otra, activa.ruta, Diferencias.comparar(textoOtra, textoActual(activa.ruta)))) }
        }
    }

    fun compararConGuardado() {
        val activa = estado.value.pestanaActiva ?: return
        estado.update {
            it.copy(comparacion = Comparacion("${activa.nombre} (guardado)", "${activa.nombre} (actual)", Diferencias.comparar(textoGuardado(activa.ruta), textoActual(activa.ruta))))
        }
    }

    fun cerrarComparacion() = estado.update { it.copy(comparacion = null) }

    fun revisar() {
        val pestana = estado.value.pestanaActiva ?: return
        alcance.launch {
            estado.update { it.copy(revisando = true, panel = PanelEditor.REVISION) }
            val texto = textoActual(pestana.ruta)
            val diagnosticos = servicio.validar(pestana.lenguaje, texto).diagnosticos
            val informe = runCatching { servicio.revisar(pestana.lenguaje, texto, diagnosticos) }.getOrNull()
            estado.update { it.copy(revisando = false, revision = informe) }
        }
    }

    fun propuesta(diagnostico: Diagnostico): PropuestaCorreccion? {
        val pestana = estado.value.pestanaActiva ?: return null
        return CorrectorAutomatico.proponer(diagnostico, textoActual(pestana.ruta))
    }

    fun aplicarPropuesta(propuesta: PropuestaCorreccion): String? {
        val pestana = estado.value.pestanaActiva ?: return null
        val lineas = textoActual(pestana.ruta).split("\n").toMutableList()
        if (propuesta.linea - 1 !in lineas.indices) return null
        lineas[propuesta.linea - 1] = propuesta.corregida
        return lineas.joinToString("\n")
    }

    fun prepararMentor(tipo: TipoSolicitud, diagnostico: Diagnostico? = null) {
        val e = estado.value
        val pestana = e.pestanaActiva ?: return
        val seleccion = obtenerSeleccionActual()
        val codigo = seleccion.ifBlank { textoActual(pestana.ruta) }
        SolicitudMentorCompartida.establecer(tipo, pestana.lenguaje, codigo, diagnostico, e.revision?.hallazgos.orEmpty())
    }

    fun guardarFragmento(titulo: String, etiquetas: String) {
        val pestana = estado.value.pestanaActiva ?: return
        val seleccion = obtenerSeleccionActual()
        val codigo = seleccion.ifBlank { textoActual(pestana.ruta) }
        alcance.launch {
            runCatching { fragmentos.guardar(null, titulo, "Guardado desde ${pestana.nombre}", codigo, pestana.lenguaje, etiquetas.split(','), true) }
                .onSuccess { mensaje("Fragmento guardado en tu biblioteca") }
                .onFailure { mensaje(it.message ?: "No se pudo guardar el fragmento") }
        }
    }
}
