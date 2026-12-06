package pe.redactcode.aplicacion.base

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.system.Os
import android.system.OsConstants
import java.io.File
import kotlin.math.roundToInt

data class PerfilDispositivo(
    val memoriaTotalBytes: Long,
    val abiPrincipal: String,
    val tamanoPaginaBytes: Long,
    val versionAndroid: String,
    val sdkInt: Int
) {
    val memoriaGb: Int
        get() = (memoriaTotalBytes / 1_000_000_000.0).roundToInt()

    val tamanoPaginaKb: Long
        get() = (tamanoPaginaBytes / 1024L).coerceAtLeast(1L)

    val desenfoquePorDefecto: Boolean
        get() = sdkInt >= Build.VERSION_CODES.S && memoriaGb >= 6

    fun resumen(): String {
        val memoria = if (memoriaTotalBytes >= 1_000_000_000L || memoriaGb > 0) {
            "$memoriaGb GB"
        } else {
            "${(memoriaTotalBytes / 1_000_000L).coerceAtLeast(0L)} MB"
        }
        val abi = abiPrincipal.ifBlank { "desconocida" }
        return "$memoria · $abi · páginas de $tamanoPaginaKb KB · Android $versionAndroid"
    }

    companion object {
        @Volatile
        private var cache: PerfilDispositivo? = null

        fun obtener(contexto: Context): PerfilDispositivo {
            val actual = cache
            val sdk = Build.VERSION.SDK_INT
            if (actual != null && actual.sdkInt == sdk) return actual
            val leido = leer(contexto)
            cache = leido
            return leido
        }

        private fun leer(contexto: Context): PerfilDispositivo {
            val am = contexto.applicationContext?.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
                ?: contexto.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            val info = ActivityManager.MemoryInfo()
            am?.getMemoryInfo(info)
            val memoria = if (info.totalMem > 0L) info.totalMem else leerMemTotalProc()
            val abi = Build.SUPPORTED_ABIS.firstOrNull()?.takeIf { it.isNotBlank() }
                ?: System.getProperty("os.arch").orEmpty()
            val pagina = runCatching { Os.sysconf(OsConstants._SC_PAGESIZE) }.getOrDefault(4096L)
                .takeIf { it > 0L } ?: 4096L
            val version = Build.VERSION.RELEASE.orEmpty().ifBlank { Build.VERSION.SDK_INT.toString() }
            return PerfilDispositivo(
                memoriaTotalBytes = memoria,
                abiPrincipal = abi,
                tamanoPaginaBytes = pagina,
                versionAndroid = version,
                sdkInt = Build.VERSION.SDK_INT
            )
        }

        private fun leerMemTotalProc(): Long = runCatching {
            val linea = File("/proc/meminfo").useLines { lineas ->
                lineas.firstOrNull { it.startsWith("MemTotal:") }
            } ?: return@runCatching 0L
            val kb = linea.removePrefix("MemTotal:").trim().substringBefore(' ').toLongOrNull() ?: 0L
            kb * 1024L
        }.getOrDefault(0L)
    }
}
