package pe.redactcode.aplicacion.funcionalidades.fragmentos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import pe.redactcode.aplicacion.base.base_datos.FragmentoConRepaso
import pe.redactcode.aplicacion.datos.PlantillaProyecto
import pe.redactcode.aplicacion.datos.RepositorioFragmentos
import pe.redactcode.aplicacion.datos.RepositorioProyectos
import pe.redactcode.nucleo.modelo.Lenguaje
import javax.inject.Inject

@HiltViewModel
class FragmentosViewModel @Inject constructor(
    private val repositorio: RepositorioFragmentos,
    private val proyectos: RepositorioProyectos
) : ViewModel() {
    val consulta = MutableStateFlow("")
    val etiqueta = MutableStateFlow<String?>(null)
    val lenguaje = MutableStateFlow<Lenguaje?>(null)
    val mensaje = MutableStateFlow<String?>(null)
    val todos: StateFlow<List<FragmentoConRepaso>> = repositorio.fragmentos.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val filtrados: StateFlow<List<FragmentoConRepaso>?> = combine(repositorio.fragmentos, consulta, etiqueta, lenguaje) { lista, q, e, l ->
        lista.filter { f ->
            (q.isBlank() || f.fragmento.titulo.contains(q, true) || f.fragmento.codigo.contains(q, true) || f.fragmento.descripcion.contains(q, true)) &&
                (e == null || e in f.fragmento.listaEtiquetas) &&
                (l == null || Lenguaje.desdeClave(f.fragmento.lenguaje) == l)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val pendientes: StateFlow<List<FragmentoConRepaso>> = repositorio.pendientes().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun eliminar(id: Long) = viewModelScope.launch { repositorio.eliminar(id); mensaje.value = "Fragmento eliminado" }

    fun abrirEnEditor(f: FragmentoConRepaso, alAbrir: (Long, String) -> Unit) {
        viewModelScope.launch {
            runCatching {
                val existente = proyectos.proyectos.first().firstOrNull { it.nombre == "Mis fragmentos" }
                val proyecto = existente ?: proyectos.obtener(proyectos.crear("Mis fragmentos", "Fragmentos abiertos desde la biblioteca", PlantillaProyecto.VACIO, emptyMap()))!!
                val lenguaje = Lenguaje.desdeClave(f.fragmento.lenguaje)
                val base = f.fragmento.titulo.lowercase().map { if (it.isLetterOrDigit()) it else '_' }.joinToString("").trim('_').take(40).ifEmpty { "fragmento" }
                val ruta = "${base}_${f.fragmento.id}.${lenguaje.extensionPrincipal}"
                proyectos.guardar(proyecto, ruta, f.fragmento.codigo)
                proyecto.id to ruta
            }.onSuccess { (id, ruta) -> alAbrir(id, ruta) }.onFailure { mensaje.value = it.message }
        }
    }
}
