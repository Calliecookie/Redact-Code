package pe.redactcode.aplicacion.navegacion.acceso

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import pe.redactcode.aplicacion.base.preferencias.RepositorioPreferencias
import pe.redactcode.aplicacion.base.seguridad.AutenticadorBiometrico
import pe.redactcode.aplicacion.base.seguridad.GestorPin
import javax.inject.Inject

@HiltViewModel
class BloqueoViewModel @Inject constructor(
    private val pin: GestorPin,
    val biometria: AutenticadorBiometrico,
    val preferencias: RepositorioPreferencias
) : ViewModel() {
    suspend fun verificar(valor: String): Boolean = pin.verificar(valor)
    suspend fun segundosBloqueo(): Long = pin.consultarSegundosBloqueo()
}
