package pe.redactcode.aplicacion.navegacion.acceso

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import pe.redactcode.aplicacion.base.preferencias.PreferenciasUsuario
import pe.redactcode.aplicacion.base.preferencias.RepositorioPreferencias
import pe.redactcode.aplicacion.datos.RepositorioPerfil
import javax.inject.Inject

sealed interface EstadoAcceso {
    data object Cargando : EstadoAcceso
    data object Bienvenida : EstadoAcceso
    data class Bloqueado(val biometria: Boolean) : EstadoAcceso
    data object Libre : EstadoAcceso
}

@HiltViewModel
class AccesoViewModel @Inject constructor(preferencias: RepositorioPreferencias, perfil: RepositorioPerfil) : ViewModel() {
    private val desbloqueado = MutableStateFlow(false)

    val estado: StateFlow<EstadoAcceso> = combine(preferencias.preferencias, perfil.perfil, desbloqueado) { p: PreferenciasUsuario, perfilActual, libre ->
        when {
            !p.bienvenidaCompletada || perfilActual == null -> EstadoAcceso.Bienvenida
            p.bloqueoPin && !libre -> EstadoAcceso.Bloqueado(p.bloqueoBiometrico)
            else -> EstadoAcceso.Libre
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, EstadoAcceso.Cargando)

    fun desbloquear() { desbloqueado.value = true }
    fun bloquear() { desbloqueado.value = false }
}
