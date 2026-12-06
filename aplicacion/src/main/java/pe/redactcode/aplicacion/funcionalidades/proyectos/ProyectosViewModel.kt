package pe.redactcode.aplicacion.funcionalidades.proyectos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import pe.redactcode.aplicacion.base.base_datos.ProyectoEntidad
import pe.redactcode.aplicacion.datos.PlantillaProyecto
import pe.redactcode.aplicacion.datos.RepositorioProyectos
import javax.inject.Inject

@HiltViewModel
class ProyectosViewModel @Inject constructor(@dagger.hilt.android.qualifiers.ApplicationContext private val contexto: android.content.Context, private val repositorio: RepositorioProyectos) : ViewModel() {
    private val consulta = MutableStateFlow("")
    val textoBusqueda: StateFlow<String> = consulta.asStateFlow()
    val proyectos: StateFlow<List<ProyectoEntidad>> = combine(repositorio.proyectos, consulta) { lista, q ->
        if (q.isBlank()) lista else lista.filter { it.nombre.contains(q, true) || it.descripcion.contains(q, true) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    private val refrescoConteo = MutableStateFlow(0)
    val conteoArchivos: StateFlow<Map<Long, Int>> = combine(repositorio.proyectos, refrescoConteo) { lista, _ ->
        lista.associate { proyecto ->
            val cantidad = runCatching { repositorio.archivos.listarArchivos(proyecto.carpeta).size }.getOrDefault(0)
            proyecto.id to cantidad
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())
    val mensaje = MutableStateFlow<String?>(null)

    fun buscar(q: String) { consulta.value = q }

    fun crear(nombre: String, descripcion: String, plantilla: PlantillaProyecto, alCrear: (Long) -> Unit) {
        viewModelScope.launch {
            runCatching { repositorio.crear(nombre, descripcion, plantilla) }
                .onSuccess { id ->
                    refrescoConteo.value++
                    alCrear(id)
                }
                .onFailure { mensaje.value = it.message }
        }
    }

    fun importarZip(uri: android.net.Uri, alImportar: (Long) -> Unit) {
        viewModelScope.launch {
            mensaje.value = "Importando…"
            val nombre = contexto.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c -> if (c.moveToFirst()) c.getString(0) else null } ?: "Proyecto importado"
            runCatching {
                val entrada = contexto.contentResolver.openInputStream(uri) ?: throw IllegalStateException("No se pudo leer el archivo")
                entrada.use { repositorio.importarZip(it, nombre) }
            }.onSuccess { (id, resumen) ->
                refrescoConteo.value++
                mensaje.value = "Importados ${resumen.archivos} archivo(s)" + if (resumen.omitidos.isNotEmpty()) " · ${resumen.omitidos.size} omitido(s)" else ""
                alImportar(id)
            }.onFailure { mensaje.value = it.message ?: "No se pudo importar el ZIP" }
        }
    }

    fun renombrar(p: ProyectoEntidad, nombre: String) = viewModelScope.launch { runCatching { repositorio.renombrarProyecto(p, nombre) }.onFailure { mensaje.value = it.message } }
    fun eliminar(p: ProyectoEntidad) = viewModelScope.launch { runCatching { repositorio.eliminarProyecto(p) }.onSuccess { mensaje.value = "Proyecto eliminado" }.onFailure { mensaje.value = it.message } }
}
