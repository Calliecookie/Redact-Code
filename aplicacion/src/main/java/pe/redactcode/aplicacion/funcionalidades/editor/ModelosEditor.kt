package pe.redactcode.aplicacion.funcionalidades.editor

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import pe.redactcode.aplicacion.base.base_datos.ProyectoEntidad
import pe.redactcode.nucleo.ide.ResultadoDiferencias
import pe.redactcode.nucleo.modelo.Diagnostico
import pe.redactcode.nucleo.modelo.Lenguaje
import pe.redactcode.nucleo.modelo.ResultadoEjecucion
import pe.redactcode.nucleo.revision.InformeRevision

data class Pestana(
    val ruta: String,
    val textoInicial: String
) {
    val nombre: String get() = ruta.substringAfterLast('/')
    val lenguaje: Lenguaje get() = Lenguaje.desdeNombreArchivo(nombre)
}

class EstadoPestana(
    val ruta: String,
    textoGuardadoInicial: String
) {
    private val _textoGuardado = MutableStateFlow(textoGuardadoInicial)
    val textoGuardado: StateFlow<String> = _textoGuardado.asStateFlow()

    private val _versionEdicion = MutableStateFlow(0L)
    val versionEdicion: StateFlow<Long> = _versionEdicion.asStateFlow()

    private val _cursor = MutableStateFlow(PosicionCursor(1, 1, ""))
    val cursor: StateFlow<PosicionCursor> = _cursor.asStateFlow()

    private val _modificada = MutableStateFlow(false)
    val modificada: StateFlow<Boolean> = _modificada.asStateFlow()

    fun incrementarVersion() {
        _versionEdicion.value = _versionEdicion.value + 1L
    }

    fun actualizarCursor(posicion: PosicionCursor) {
        _cursor.value = posicion
    }

    fun actualizarModificada(valor: Boolean) {
        if (_modificada.value != valor) _modificada.value = valor
    }

    fun actualizarGuardado(texto: String) {
        _textoGuardado.value = texto
        if (_modificada.value) _modificada.value = false
    }

    fun esTextoDistinto(texto: String): Boolean = _textoGuardado.value != texto
}

enum class PanelEditor(val titulo: String) {
    NINGUNO(""), PROBLEMAS("Problemas"), EJECUCION("Salida"), TERMINAL("Terminal"), DEPURACION("Depuración"), CONSOLA("Consola"), REVISION("Revisión"), VISTA_PREVIA("Vista previa")
}

data class CambioExterno(val ruta: String, val texto: String, val deshacible: Boolean)

data class Comparacion(val izquierda: String, val derecha: String, val resultado: ResultadoDiferencias)

data class LineaConsola(val nivel: String, val mensaje: String, val linea: Int)

data class EstadoEditor(
    val proyecto: ProyectoEntidad? = null,
    val pestanas: List<Pestana> = emptyList(),
    val activa: String? = null,
    val diagnosticos: Map<String, List<Diagnostico>> = emptyMap(),
    val validando: Boolean = false,
    val duracionValidacionMs: Long = 0,
    val motorValidacion: String = "",
    val panel: PanelEditor = PanelEditor.NINGUNO,
    val ejecutando: Boolean = false,
    val resultado: ResultadoEjecucion? = null,
    val entradaPrograma: String = "",
    val revisando: Boolean = false,
    val revision: InformeRevision? = null,
    val archivoVistaPrevia: String? = null,
    val versionVistaPrevia: Int = 0,
    val consolaWeb: List<LineaConsola> = emptyList(),
    val archivosProyecto: List<String> = emptyList(),
    val comparacion: Comparacion? = null,
    val mensaje: String? = null,
    val cargando: Boolean = true,
    val error: String? = null
) {
    val pestanaActiva: Pestana? get() = pestanas.firstOrNull { it.ruta == activa }
    val diagnosticosActivos: List<Diagnostico> get() = activa?.let { diagnosticos[it] }.orEmpty()
}
