package pe.redactcode.aplicacion.funcionalidades.bienvenida

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import pe.redactcode.aplicacion.base.preferencias.ModoTema
import pe.redactcode.aplicacion.base.preferencias.RepositorioPreferencias
import pe.redactcode.aplicacion.base.seguridad.AutenticadorBiometrico
import pe.redactcode.aplicacion.base.seguridad.GestorPin
import pe.redactcode.aplicacion.datos.RepositorioPerfil
import pe.redactcode.aplicacion.trabajos.TrabajadorRecordatorioRepaso
import pe.redactcode.nucleo.modelo.Lenguaje
import pe.redactcode.nucleo.modelo.NivelExperiencia
import javax.inject.Inject

@HiltViewModel
class BienvenidaViewModel @Inject constructor(
    private val perfil: RepositorioPerfil,
    private val preferencias: RepositorioPreferencias,
    private val pin: GestorPin,
    val biometria: AutenticadorBiometrico,
    @dagger.hilt.android.qualifiers.ApplicationContext private val contexto: android.content.Context
) : ViewModel() {
    fun finalizar(
        nombre: String, nivel: NivelExperiencia, lenguajes: List<Lenguaje>, tema: ModoTema,
        pinNuevo: String?, usarBiometria: Boolean, recordatorios: Boolean, alTerminar: () -> Unit, alError: (String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                perfil.crear(nombre, nivel, lenguajes)
                preferencias.modoTema(tema)
                if (!pinNuevo.isNullOrEmpty()) {
                    pin.establecer(pinNuevo)
                    preferencias.bloqueoPin(true)
                    preferencias.bloqueoBiometrico(usarBiometria && biometria.disponible())
                }
                preferencias.recordatoriosRepaso(recordatorios)
                if (recordatorios) TrabajadorRecordatorioRepaso.programar(contexto, preferencias.actuales().horaRecordatorio)
                preferencias.bienvenidaCompletada(true)
                alTerminar()
            } catch (e: Exception) {
                alError(e.message ?: "No se pudo crear el perfil")
            }
        }
    }

    fun pinValido(valor: String) = pin.esPinValido(valor)
}
