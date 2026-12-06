package pe.redactcode.aplicacion.base.seguridad

import android.content.Context
import androidx.core.content.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AlmacenCredenciales @Inject constructor(
    @ApplicationContext contexto: Context,
    private val cifrador: CifradorKeystore
) {
    private val preferencias = contexto.getSharedPreferences("credenciales_cifradas", Context.MODE_PRIVATE)

    suspend fun guardar(clave: String, valor: String) = withContext(Dispatchers.IO) {
        preferencias.edit { putString(clave, cifrador.cifrar(valor)) }
    }

    suspend fun leer(clave: String): String? = withContext(Dispatchers.IO) {
        val cifrado = preferencias.getString(clave, null) ?: return@withContext null
        try {
            cifrador.descifrar(cifrado)
        } catch (e: Exception) {
            preferencias.edit { remove(clave) }
            null
        }
    }

    fun leerSincrono(clave: String): String? {
        val cifrado = preferencias.getString(clave, null) ?: return null
        return try { cifrador.descifrar(cifrado) } catch (e: Exception) { null }
    }

    fun existe(clave: String): Boolean = preferencias.contains(clave)

    suspend fun eliminar(clave: String) = withContext(Dispatchers.IO) { preferencias.edit { remove(clave) } }

    suspend fun eliminarTodo() = withContext(Dispatchers.IO) { preferencias.edit { clear() } }

    companion object {
        const val TOKEN_GITHUB = "token_github"
        const val USUARIO_GITHUB = "usuario_github"
        const val CLAVE_IA = "clave_proveedor_ia"
        const val CLAVE_COMPATIBLE = "clave_proveedor_compatible"
        const val HASH_PIN = "hash_pin"
        const val SAL_PIN = "sal_pin"
        const val INTENTOS_PIN = "intentos_pin"
        const val BLOQUEO_PIN = "bloqueo_pin"
    }
}
