package pe.redactcode.aplicacion.funcionalidades.aprendizaje

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import pe.redactcode.aplicacion.base.base_datos.PerfilEntidad
import pe.redactcode.aplicacion.datos.RepositorioActividad
import pe.redactcode.aplicacion.datos.RepositorioAprendizaje
import pe.redactcode.aplicacion.datos.RepositorioPerfil
import pe.redactcode.aplicacion.datos.ResumenActividad
import pe.redactcode.nucleo.aprendizaje.PerfilCalculado
import pe.redactcode.nucleo.aprendizaje.Recomendacion
import javax.inject.Inject

data class EstadoProgreso(
    val perfil: PerfilCalculado? = null,
    val recomendaciones: List<Recomendacion> = emptyList(),
    val cargando: Boolean = true
)

@HiltViewModel
class ProgresoViewModel @Inject constructor(
    private val aprendizaje: RepositorioAprendizaje,
    actividad: RepositorioActividad,
    private val repositorioPerfil: RepositorioPerfil
) : ViewModel() {
    val estado = MutableStateFlow(EstadoProgreso())
    val resumen: StateFlow<ResumenActividad?> = actividad.resumen.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val retosResueltos: StateFlow<Int> = aprendizaje.retosResueltos.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)
    val perfilUsuario: StateFlow<PerfilEntidad?> = repositorioPerfil.perfil.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun cargar() {
        viewModelScope.launch {
            val perfil = aprendizaje.calcular()
            estado.value = EstadoProgreso(perfil, aprendizaje.recomendaciones(perfil), false)
        }
    }

    fun objetivos(minutos: Int, retos: Int) {
        val p = perfilUsuario.value ?: return
        viewModelScope.launch { repositorioPerfil.actualizar(p.copy(objetivoMinutosDiarios = minutos.coerceIn(5, 240), objetivoRetosSemanales = retos.coerceIn(1, 50))) }
    }
}
