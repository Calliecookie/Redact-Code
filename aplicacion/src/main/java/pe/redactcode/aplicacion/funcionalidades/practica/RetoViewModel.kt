package pe.redactcode.aplicacion.funcionalidades.practica

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import pe.redactcode.aplicacion.base.base_datos.IntentoRetoEntidad
import pe.redactcode.aplicacion.base.preferencias.PreferenciasUsuario
import pe.redactcode.aplicacion.base.preferencias.RepositorioPreferencias
import pe.redactcode.aplicacion.datos.RepositorioRetos
import pe.redactcode.aplicacion.datos.RetoConEstado
import pe.redactcode.aplicacion.navegacion.Reto
import pe.redactcode.nucleo.retos.ResultadoPruebas
import javax.inject.Inject

@HiltViewModel
class RetoViewModel @Inject constructor(
    estadoGuardado: SavedStateHandle,
    private val repositorio: RepositorioRetos,
    preferencias: RepositorioPreferencias
) : ViewModel() {
    private val retoId: String = estadoGuardado.toRoute<Reto>().retoId
    val reto: StateFlow<RetoConEstado?> = repositorio.observar(retoId).stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val intentos: StateFlow<List<IntentoRetoEntidad>> = repositorio.intentos(retoId).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val preferencias: StateFlow<PreferenciasUsuario> = preferencias.preferencias.stateIn(viewModelScope, SharingStarted.Eagerly, PreferenciasUsuario())
    val resultado = MutableStateFlow<ResultadoPruebas?>(null)
    val evaluando = MutableStateFlow(false)
    var codigoActual: String = ""

    fun evaluar() {
        val r = reto.value ?: return
        viewModelScope.launch {
            evaluando.value = true
            resultado.value = runCatching { repositorio.evaluar(r, codigoActual) }.getOrElse { ResultadoPruebas(emptyList(), it.message ?: "Error al evaluar", null, "", 0) }
            evaluando.value = false
        }
    }

    fun guardarBorrador() {
        val r = reto.value ?: return
        viewModelScope.launch { repositorio.guardarCodigo(r.definicion.id, codigoActual) }
    }
}
