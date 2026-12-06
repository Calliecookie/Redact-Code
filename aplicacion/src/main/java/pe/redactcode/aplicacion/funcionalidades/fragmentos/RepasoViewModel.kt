package pe.redactcode.aplicacion.funcionalidades.fragmentos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import pe.redactcode.aplicacion.base.base_datos.FragmentoConRepaso
import pe.redactcode.aplicacion.datos.RepositorioFragmentos
import javax.inject.Inject

@HiltViewModel
class RepasoViewModel @Inject constructor(private val repositorio: RepositorioFragmentos) : ViewModel() {
    val pendientes: StateFlow<List<FragmentoConRepaso>?> = repositorio.pendientes().stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val mostrarRespuesta = MutableStateFlow(false)
    val completados = MutableStateFlow(0)

    fun calificar(id: Long, calidad: Int) {
        viewModelScope.launch {
            repositorio.repasar(id, calidad)
            completados.value++
            mostrarRespuesta.value = false
        }
    }
}
