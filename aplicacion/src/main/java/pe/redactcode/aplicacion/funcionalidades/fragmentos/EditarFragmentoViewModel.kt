package pe.redactcode.aplicacion.funcionalidades.fragmentos

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import pe.redactcode.aplicacion.base.base_datos.HistorialRepasoEntidad
import pe.redactcode.aplicacion.datos.RepositorioFragmentos
import pe.redactcode.aplicacion.navegacion.Fragmento
import pe.redactcode.nucleo.modelo.Lenguaje
import javax.inject.Inject

@HiltViewModel
class EditarFragmentoViewModel @Inject constructor(
    estadoGuardado: SavedStateHandle,
    private val repositorio: RepositorioFragmentos
) : ViewModel() {
    val id: Long? = estadoGuardado.toRoute<Fragmento>().fragmentoId.takeIf { it > 0 }
    val titulo = MutableStateFlow("")
    val descripcion = MutableStateFlow("")
    val codigo = MutableStateFlow("")
    val etiquetas = MutableStateFlow("")
    val lenguaje = MutableStateFlow(Lenguaje.PYTHON)
    val repaso = MutableStateFlow(true)
    val historial = MutableStateFlow<List<HistorialRepasoEntidad>>(emptyList())
    val error = MutableStateFlow<String?>(null)

    init {
        id?.let { identificador ->
            viewModelScope.launch {
                repositorio.obtener(identificador)?.fragmento?.let { f ->
                    titulo.value = f.titulo; descripcion.value = f.descripcion; codigo.value = f.codigo
                    etiquetas.value = f.etiquetas.replace(",", ", "); lenguaje.value = Lenguaje.desdeClave(f.lenguaje); repaso.value = f.repasoActivo
                }
                historial.value = repositorio.historial(identificador)
            }
        }
    }

    fun guardar(alTerminar: () -> Unit) {
        viewModelScope.launch {
            runCatching { repositorio.guardar(id, titulo.value, descripcion.value, codigo.value, lenguaje.value, etiquetas.value.split(','), repaso.value) }
                .onSuccess { alTerminar() }.onFailure { error.value = it.message }
        }
    }
}
