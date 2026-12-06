package pe.redactcode.aplicacion.funcionalidades.espacio.busqueda

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import pe.redactcode.aplicacion.base.preferencias.RepositorioPreferencias
import pe.redactcode.aplicacion.datos.RepositorioProyectos
import pe.redactcode.aplicacion.funcionalidades.espacio.ViewModelProyecto
import pe.redactcode.nucleo.ide.BusquedaGlobal
import pe.redactcode.nucleo.ide.OpcionesBusqueda
import pe.redactcode.nucleo.ide.ResultadoBusquedaGlobal
import javax.inject.Inject

data class EstadoBusqueda(
    val opciones: OpcionesBusqueda = OpcionesBusqueda(""),
    val reemplazo: String = "",
    val resultado: ResultadoBusquedaGlobal? = null,
    val buscando: Boolean = false
)

@HiltViewModel
class BusquedaEspacioViewModel @Inject constructor(
    estadoGuardado: SavedStateHandle,
    proyectos: RepositorioProyectos,
    private val repositorioPreferencias: RepositorioPreferencias
) : ViewModelProyecto(estadoGuardado, proyectos) {
    private val _estado = MutableStateFlow(EstadoBusqueda())
    val estado: StateFlow<EstadoBusqueda> = _estado.asStateFlow()
    private var trabajo: Job? = null

    init {
        viewModelScope.launch {
            val excluir = repositorioPreferencias.actuales().excluirBusqueda
            if (excluir.isNotBlank()) _estado.update { it.copy(opciones = it.opciones.copy(excluir = excluir)) }
        }
    }

    fun opciones(nuevas: OpcionesBusqueda) {
        _estado.update { it.copy(opciones = nuevas) }
        trabajo?.cancel()
        trabajo = viewModelScope.launch {
            delay(300)
            buscarAhora()
        }
    }

    fun reemplazo(texto: String) = _estado.update { it.copy(reemplazo = texto) }

    private suspend fun buscarAhora() {
        val raiz = carpeta() ?: return
        val o = _estado.value.opciones
        if (o.consulta.isEmpty()) { _estado.update { it.copy(resultado = null, buscando = false) }; return }
        _estado.update { it.copy(buscando = true) }
        val r = withContext(Dispatchers.IO) { BusquedaGlobal.buscar(BusquedaGlobal.archivosDeCarpeta(raiz), o) }
        _estado.update { it.copy(resultado = r, buscando = false) }
    }

    fun refrescar() = viewModelScope.launch { buscarAhora() }

    fun reemplazarEn(rutas: List<String>?) {
        viewModelScope.launch {
            val p = proyectoActual() ?: return@launch
            val e = _estado.value
            val objetivos = rutas ?: e.resultado?.archivos?.map { it.ruta }.orEmpty()
            var total = 0
            val cambiados = mutableListOf<String>()
            runCatching {
                objetivos.forEach { ruta ->
                    val texto = proyectos.leer(p, ruta)
                    val (nuevo, cantidad) = BusquedaGlobal.reemplazar(texto, e.opciones, e.reemplazo)
                    if (cantidad > 0) {
                        proyectos.guardar(p, ruta, nuevo)
                        total += cantidad
                        cambiados += ruta
                    }
                }
            }.onFailure { avisar(it.message) }
            avisar("$total reemplazo(s) en ${cambiados.size} archivo(s)")
            _archivosCambiados.emit(cambiados)
            buscarAhora()
        }
    }
}
