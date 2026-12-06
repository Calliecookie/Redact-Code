package pe.redactcode.aplicacion.funcionalidades.aprendizaje

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import pe.redactcode.aplicacion.base.base_datos.ProyectoEntidad
import pe.redactcode.aplicacion.datos.RepositorioProyectos
import pe.redactcode.nucleo.proyectos.CatalogoProyectosGuiados
import pe.redactcode.nucleo.proyectos.ProyectoGuiado
import javax.inject.Inject

@HiltViewModel
class AprenderViewModel @Inject constructor(proyectos: RepositorioProyectos) : ViewModel() {
    val catalogo: List<ProyectoGuiado> = CatalogoProyectosGuiados.proyectos
    val iniciados: StateFlow<Map<String, ProyectoEntidad>> = proyectos.observarGuiados()
        .map { lista -> lista.associateBy { it.proyectoGuiadoId!! } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())
}
