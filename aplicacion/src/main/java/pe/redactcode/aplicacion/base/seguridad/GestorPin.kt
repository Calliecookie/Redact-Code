package pe.redactcode.aplicacion.base.seguridad

import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GestorPin @Inject constructor(private val almacen: AlmacenCredenciales) {
    private var intentosFallidos = 0
    private var bloqueadoHasta = 0L
    internal var reloj: () -> Long = { System.currentTimeMillis() }

    val tienePin: Boolean get() = almacen.existe(AlmacenCredenciales.HASH_PIN)

    fun esPinValido(pin: String) = pin.length in 4..8 && pin.all { it.isDigit() }

    suspend fun establecer(pin: String) {
        require(esPinValido(pin)) { "El PIN debe tener entre 4 y 8 dígitos" }
        val sal = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val hash = derivar(pin, sal)
        almacen.guardar(AlmacenCredenciales.SAL_PIN, Base64.encodeToString(sal, Base64.NO_WRAP))
        almacen.guardar(AlmacenCredenciales.HASH_PIN, Base64.encodeToString(hash, Base64.NO_WRAP))
    }

    suspend fun eliminar() {
        almacen.eliminar(AlmacenCredenciales.HASH_PIN)
        almacen.eliminar(AlmacenCredenciales.SAL_PIN)
        almacen.eliminar(AlmacenCredenciales.INTENTOS_PIN)
        almacen.eliminar(AlmacenCredenciales.BLOQUEO_PIN)
        intentosFallidos = 0
        bloqueadoHasta = 0L
    }

    fun segundosBloqueo(): Long = ((bloqueadoHasta - reloj()) / 1000).coerceAtLeast(0)

    suspend fun consultarSegundosBloqueo(): Long {
        cargarEstado()
        return segundosBloqueo()
    }

    private var estadoCargado = false

    private suspend fun cargarEstado() {
        if (estadoCargado) return
        intentosFallidos = almacen.leer(AlmacenCredenciales.INTENTOS_PIN)?.toIntOrNull() ?: 0
        bloqueadoHasta = almacen.leer(AlmacenCredenciales.BLOQUEO_PIN)?.toLongOrNull() ?: 0L
        val maximo = reloj() + 30_000L * (intentosFallidos - 4).coerceAtLeast(0)
        if (bloqueadoHasta > maximo) bloqueadoHasta = maximo
        estadoCargado = true
    }

    private suspend fun guardarEstado() {
        almacen.guardar(AlmacenCredenciales.INTENTOS_PIN, intentosFallidos.toString())
        almacen.guardar(AlmacenCredenciales.BLOQUEO_PIN, bloqueadoHasta.toString())
    }

    suspend fun verificar(pin: String): Boolean {
        cargarEstado()
        if (segundosBloqueo() > 0) return false
        val sal = almacen.leer(AlmacenCredenciales.SAL_PIN)?.let { Base64.decode(it, Base64.NO_WRAP) } ?: return false
        val esperado = almacen.leer(AlmacenCredenciales.HASH_PIN)?.let { Base64.decode(it, Base64.NO_WRAP) } ?: return false
        val correcto = MessageDigest.isEqual(esperado, derivar(pin, sal))
        if (correcto) {
            intentosFallidos = 0
            bloqueadoHasta = 0L
        } else {
            intentosFallidos++
            if (intentosFallidos >= 5) {
                bloqueadoHasta = reloj() + 30_000L * (intentosFallidos - 4)
            }
        }
        guardarEstado()
        return correcto
    }

    private suspend fun derivar(pin: String, sal: ByteArray): ByteArray = withContext(Dispatchers.Default) {
        val especificacion = PBEKeySpec(pin.toCharArray(), sal, 60_000, 256)
        SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(especificacion).encoded
    }
}
