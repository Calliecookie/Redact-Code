package pe.redactcode.aplicacion.funcionalidades.espacio.control

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import pe.redactcode.aplicacion.base.preferencias.RepositorioPreferencias
import pe.redactcode.aplicacion.datos.RepositorioGitHub
import pe.redactcode.aplicacion.datos.RepositorioProyectos
import pe.redactcode.aplicacion.funcionalidades.espacio.ViewModelProyecto
import pe.redactcode.nucleo.control.CambioTrabajo
import pe.redactcode.nucleo.control.CommitLocal
import pe.redactcode.nucleo.control.DiferenciaArchivo
import pe.redactcode.nucleo.github.AutorGit
import pe.redactcode.nucleo.github.ClienteGitHub
import pe.redactcode.nucleo.github.ResumenCommitGitHub
import pe.redactcode.nucleo.github.SincronizadorGitHub
import pe.redactcode.nucleo.github.VinculoRemoto
import javax.inject.Inject

data class EstadoControl(
    val inicializado: Boolean = false,
    val rama: String = "",
    val ramas: List<String> = emptyList(),
    val cambios: List<CambioTrabajo> = emptyList(),
    val historial: List<CommitLocal> = emptyList(),
    val vinculo: VinculoRemoto? = null,
    val pendientes: Int = 0,
    val historialRemoto: List<ResumenCommitGitHub> = emptyList(),
    val diferencia: DiferenciaArchivo? = null,
    val diferenciasCommit: Pair<CommitLocal, List<DiferenciaArchivo>>? = null,
    val conflictos: List<String> = emptyList(),
    val ocupado: String? = null,
    val usuarioGitHub: String? = null
)

@HiltViewModel
class ControlCodigoViewModel @Inject constructor(
    estadoGuardado: SavedStateHandle,
    proyectos: RepositorioProyectos,
    private val repositorioPreferencias: RepositorioPreferencias,
    private val cliente: ClienteGitHub,
    private val github: RepositorioGitHub
) : ViewModelProyecto(estadoGuardado, proyectos) {
    private val _estado = MutableStateFlow(EstadoControl())
    val estado: StateFlow<EstadoControl> = _estado.asStateFlow()
    private var sincronizador: SincronizadorGitHub? = null

    init { refrescar() }

    private suspend fun sync(): SincronizadorGitHub? {
        sincronizador?.let { return it }
        val raiz = carpeta() ?: return null
        return SincronizadorGitHub(cliente, raiz).also { sincronizador = it }
    }

    fun refrescar() {
        viewModelScope.launch {
            val s = sync() ?: return@launch
            github.cargarEstado()
            val nuevo = withContext(Dispatchers.IO) {
                val vcs = s.vcs
                if (!vcs.inicializado()) EstadoControl(inicializado = false, usuarioGitHub = github.usuario.value)
                else EstadoControl(
                    inicializado = true,
                    rama = vcs.ramaActual(),
                    ramas = vcs.ramas(),
                    cambios = vcs.estado(),
                    historial = vcs.historial(100),
                    vinculo = s.vinculo(),
                    pendientes = s.pendientesDePublicar().let { it.first.size + it.second.size },
                    usuarioGitHub = github.usuario.value
                )
            }
            _estado.update { nuevo.copy(diferencia = it.diferencia, diferenciasCommit = it.diferenciasCommit, conflictos = it.conflictos, historialRemoto = it.historialRemoto) }
        }
    }

    private fun operar(descripcion: String, cambiaArchivos: Boolean, bloque: suspend (SincronizadorGitHub) -> String?) {
        viewModelScope.launch {
            val s = sync() ?: return@launch
            _estado.update { it.copy(ocupado = descripcion) }
            runCatching { withContext(Dispatchers.IO) { bloque(s) } }
                .onSuccess { avisar(it) }
                .onFailure { avisar(it.message ?: "No se pudo completar la operación") }
            _estado.update { it.copy(ocupado = null) }
            if (cambiaArchivos) _archivosCambiados.emit(null)
            refrescar()
        }
    }

    private suspend fun autor(): Pair<String, String> {
        val p = repositorioPreferencias.actuales()
        return p.gitAutor.ifBlank { github.usuario.value ?: "Redact Code" } to p.gitCorreo
    }

    fun inicializar() = operar("Inicializando", false) {
        it.vcs.inicializar(repositorioPreferencias.actuales().ramaPredeterminada.ifBlank { "main" })
        "Control de versiones inicializado"
    }

    fun confirmar(mensaje: String, rutas: Set<String>?) = operar("Confirmando", false) {
        val (nombre, correo) = autor()
        val c = it.vcs.confirmar(mensaje, nombre, correo, rutas)
        "Commit ${c.id.take(7)} creado"
    }

    fun descartar(ruta: String) = operar("Descartando", true) { it.vcs.descartar(ruta); "Cambios descartados en $ruta" }

    fun verDiferencia(ruta: String) {
        viewModelScope.launch {
            val s = sync() ?: return@launch
            val d = runCatching { withContext(Dispatchers.IO) { s.vcs.diferenciaTrabajo(ruta) } }.getOrNull()
            _estado.update { it.copy(diferencia = d) }
        }
    }

    fun verCommit(c: CommitLocal) {
        viewModelScope.launch {
            val s = sync() ?: return@launch
            val d = runCatching { withContext(Dispatchers.IO) { s.vcs.diferenciasCommit(c.id) } }.getOrElse { avisar(it.message); return@launch }
            _estado.update { it.copy(diferenciasCommit = c to d) }
        }
    }

    fun cerrarDiferencias() = _estado.update { it.copy(diferencia = null, diferenciasCommit = null) }

    fun crearRama(nombre: String) = operar("Creando rama", false) { it.vcs.crearRama(nombre.trim()); "Rama ${nombre.trim()} creada" }

    fun cambiarRama(nombre: String) = operar("Cambiando de rama", true) { it.vcs.cambiarRama(nombre); "Ahora estás en $nombre" }

    fun eliminarRama(nombre: String) = operar("Eliminando rama", false) { it.vcs.eliminarRama(nombre); "Rama $nombre eliminada" }

    fun vincular(completo: String, rama: String) = operar("Vinculando con GitHub", false) {
        val partes = completo.trim().removePrefix("https://github.com/").removeSuffix(".git").split('/')
        if (partes.size != 2 || partes.any { p -> p.isBlank() }) throw IllegalArgumentException("Escribe el repositorio como dueño/nombre")
        it.vincular(partes[0], partes[1], rama.trim().ifBlank { "main" })
        "Vinculado con ${partes[0]}/${partes[1]}"
    }

    fun desvincular() = operar("Desvinculando", false) { it.desvincular(); "El proyecto ya no está vinculado" }

    fun traer() = operar("Trayendo cambios", true) { s ->
        val r = s.traer(autor().first)
        _estado.update { e -> e.copy(conflictos = r.conflictos) }
        when {
            r.yaActualizado -> "Ya estás al día con el remoto"
            r.conflictos.isNotEmpty() -> "Conflictos en ${r.conflictos.size} archivo(s): no se aplicó ningún cambio"
            else -> "Traídos ${r.actualizados.size} archivo(s) actualizados y ${r.eliminados.size} eliminados"
        }
    }

    fun publicar(mensaje: String, ramaNueva: String?) = operar("Publicando en GitHub", false) { s ->
        val (nombre, correo) = autor()
        val r = s.publicar(mensaje, if (correo.isNotBlank()) AutorGit(nombre, correo) else null, ramaNueva?.trim()?.ifBlank { null })
        "Publicado ${r.shaCommit.take(7)}: ${r.modificados.size} modificado(s), ${r.eliminados.size} eliminado(s)"
    }

    fun cargarHistorialRemoto() {
        viewModelScope.launch {
            val v = sync()?.vinculo() ?: return@launch
            runCatching { cliente.historial(v.dueno, v.repositorio, v.rama) }
                .onSuccess { lista -> _estado.update { it.copy(historialRemoto = lista) } }
                .onFailure { avisar(it.message) }
        }
    }

    fun limpiarConflictos() = _estado.update { it.copy(conflictos = emptyList()) }
}
