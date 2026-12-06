package pe.redactcode.aplicacion.base.seguridad

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AutenticadorBiometrico @Inject constructor(@ApplicationContext private val contexto: Context) {
    private val autenticadores = BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.BIOMETRIC_WEAK

    fun disponible(): Boolean = BiometricManager.from(contexto).canAuthenticate(autenticadores) == BiometricManager.BIOMETRIC_SUCCESS

    fun autenticar(actividad: FragmentActivity, alExito: () -> Unit, alError: (String) -> Unit) {
        val prompt = BiometricPrompt(actividad, ContextCompat.getMainExecutor(actividad), object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(resultado: BiometricPrompt.AuthenticationResult) = alExito()
            override fun onAuthenticationError(codigo: Int, mensaje: CharSequence) = alError(mensaje.toString())
        })
        val informacion = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Desbloquear Redact Code")
            .setSubtitle("Confirma tu identidad para continuar")
            .setNegativeButtonText("Usar PIN")
            .setAllowedAuthenticators(autenticadores)
            .build()
        prompt.authenticate(informacion)
    }
}
