package pe.redactcode.aplicacion.funcionalidades.espacio.explorador

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pe.redactcode.aplicacion.base.archivos.CoincidenciaBusqueda
import pe.redactcode.aplicacion.base.archivos.NodoArchivo
import pe.redactcode.aplicacion.base.preferencias.OrdenArchivos
import pe.redactcode.aplicacion.base.preferencias.PreferenciasUsuario
import pe.redactcode.aplicacion.base.preferencias.RepositorioPreferencias
import pe.redactcode.aplicacion.datos.RepositorioProyectos
import pe.redactcode.aplicacion.funcionalidades.espacio.ViewModelProyecto
import javax.inject.Inject

data class EstadoExplorador(
    val nodos: List<NodoArchivo> = emptyList(),
    val expandidas: Set<String> = emptySet(),
    val cargando: Boolean = true,
    val resultadosBusqueda: List<CoincidenciaBusqueda>? = null
)

@HiltViewModel
class ExploradorEspacioViewModel @Inject constructor(
    estadoGuardado: SavedStateHandle,
    proyectos: RepositorioProyectos,
    private val repositorioPreferencias: RepositorioPreferencias
) : ViewModelProyecto(estadoGuardado, proyectos) {
    private val _estado = MutableStateFlow(EstadoExplorador())
    val estado: StateFlow<EstadoExplorador> = _estado.asStateFlow()
    val preferencias: StateFlow<PreferenciasUsuario> = repositorioPreferencias.preferencias.stateIn(viewModelScope, SharingStarted.Eagerly, PreferenciasUsuario())
    private val _renombrados = MutableSharedFlow<Pair<String, String>>(extraBufferCapacity = 8)
    val renombrados: SharedFlow<Pair<String, String>> = _renombrados.asSharedFlow()
    private val _eliminados = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val eliminados: SharedFlow<String> = _eliminados.asSharedFlow()
    private val _creados = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val creados: SharedFlow<String> = _creados.asSharedFlow()
    private val _refrescados = MutableSharedFlow<Unit>(extraBufferCapacity = 8)
    val refrescados: SharedFlow<Unit> = _refrescados.asSharedFlow()

    init {
        refrescar()
        viewModelScope.launch {
            repositorioPreferencias.preferencias.map { it.ordenArchivos }.distinctUntilChanged().drop(1).collect { refrescar() }
        }
    }

    fun refrescar() {
        viewModelScope.launch {
            val p = proyectoActual() ?: return@launch
            val nodos = runCatching { proyectos.arbol(p, repositorioPreferencias.actuales().ordenArchivos) }.getOrDefault(emptyList())
            _estado.update { it.copy(nodos = nodos, cargando = false) }
            _refrescados.emit(Unit)
        }
    }

    fun ordenar(orden: OrdenArchivos) {
        viewModelScope.launch { repositorioPreferencias.ordenArchivos(orden) }
    }

    fun buscar(consulta: String) {
        if (consulta.isBlank()) {
            _estado.update { it.copy(resultadosBusqueda = null) }
            return
        }
        viewModelScope.launch {
            val p = proyectoActual() ?: return@launch
            val resultados = runCatching { proyectos.buscar(p, consulta) }.getOrDefault(emptyList())
            _estado.update { it.copy(resultadosBusqueda = resultados) }
        }
    }

    fun alternar(ruta: String) = _estado.update { it.copy(expandidas = if (ruta in it.expandidas) it.expandidas - ruta else it.expandidas + ruta) }

    fun expandirHasta(ruta: String) {
        val partes = ruta.split('/').dropLast(1)
        val prefijos = partes.indices.map { partes.subList(0, it + 1).joinToString("/") }
        _estado.update { it.copy(expandidas = it.expandidas + prefijos) }
    }

    fun crear(padre: String, nombre: String, carpeta: Boolean) {
        viewModelScope.launch {
            val p = proyectoActual() ?: return@launch
            runCatching { if (carpeta) proyectos.crearCarpeta(p, padre, nombre) else proyectos.crearArchivo(p, padre, nombre) }
                .onSuccess { ruta ->
                    if (padre.isNotBlank()) _estado.update { it.copy(expandidas = it.expandidas + padre) }
                    refrescar()
                    if (!carpeta) _creados.emit(ruta)
                }
                .onFailure { avisar(it.message) }
        }
    }

    fun renombrar(ruta: String, nombre: String) {
        viewModelScope.launch {
            val p = proyectoActual() ?: return@launch
            runCatching { proyectos.renombrar(p, ruta, nombre) }
                .onSuccess { nueva -> refrescar(); _renombrados.emit(ruta to nueva) }
                .onFailure { avisar(it.message) }
        }
    }

    fun mover(ruta: String, destino: String) {
        viewModelScope.launch {
            val p = proyectoActual() ?: return@launch
            runCatching { proyectos.mover(p, ruta, destino) }
                .onSuccess { nueva -> refrescar(); _renombrados.emit(ruta to nueva); avisar("Elemento movido") }
                .onFailure { avisar(it.message) }
        }
    }

    fun eliminar(ruta: String) {
        viewModelScope.launch {
            val p = proyectoActual() ?: return@launch
            runCatching { proyectos.eliminar(p, ruta) }
                .onSuccess { refrescar(); _eliminados.emit(ruta); avisar("Eliminado: $ruta") }
                .onFailure { avisar(it.message) }
        }
    }

    fun carpetas(): List<String> {
        fun recorrer(n: List<NodoArchivo>): List<String> = n.filter { it.esCarpeta }.flatMap { listOf(it.rutaRelativa) + recorrer(it.hijos) }
        return listOf("") + recorrer(_estado.value.nodos)
    }
}
