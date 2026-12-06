package pe.redactcode.aplicacion.funcionalidades.inicio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import pe.redactcode.aplicacion.base.base_datos.FragmentoConRepaso
import pe.redactcode.aplicacion.base.base_datos.PerfilEntidad
import pe.redactcode.aplicacion.base.base_datos.ProyectoEntidad
import pe.redactcode.aplicacion.datos.ArchivoReciente
import pe.redactcode.aplicacion.datos.RepositorioActividad
import pe.redactcode.aplicacion.datos.RepositorioAprendizaje
import pe.redactcode.aplicacion.datos.RepositorioFragmentos
import pe.redactcode.aplicacion.datos.RepositorioPerfil
import pe.redactcode.aplicacion.datos.RepositorioProyectos
import pe.redactcode.aplicacion.datos.ResumenActividad
import pe.redactcode.nucleo.aprendizaje.Recomendacion
import javax.inject.Inject

@HiltViewModel
class InicioViewModel @Inject constructor(
    perfil: RepositorioPerfil,
    proyectos: RepositorioProyectos,
    actividad: RepositorioActividad,
    fragmentos: RepositorioFragmentos,
    private val aprendizaje: RepositorioAprendizaje
) : ViewModel() {
    val perfil: StateFlow<PerfilEntidad?> = perfil.perfil.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val recientes: StateFlow<List<ArchivoReciente>> = proyectos.recientes.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val proyectos: StateFlow<List<ProyectoEntidad>> = proyectos.proyectos.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val resumen: StateFlow<ResumenActividad?> = actividad.resumen.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val repasos: StateFlow<List<FragmentoConRepaso>> = fragmentos.pendientes().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _recomendaciones = MutableStateFlow<List<Recomendacion>>(emptyList())
    val recomendaciones: StateFlow<List<Recomendacion>> = _recomendaciones.asStateFlow()

    fun actualizar() {
        viewModelScope.launch {
            runCatching { aprendizaje.recomendaciones(aprendizaje.calcular()) }.onSuccess { _recomendaciones.value = it }
        }
    }
}
