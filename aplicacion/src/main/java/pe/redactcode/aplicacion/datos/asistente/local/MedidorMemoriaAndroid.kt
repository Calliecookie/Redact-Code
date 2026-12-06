package pe.redactcode.aplicacion.datos.asistente.local

import android.app.ActivityManager
import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MedidorMemoriaAndroid @Inject constructor(
    @ApplicationContext private val contexto: Context
) : MedidorMemoria {
    override fun estado(): EstadoMemoria {
        val administrador = contexto.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            ?: return EstadoMemoria(0L, 0L, true)
        val info = ActivityManager.MemoryInfo()
        administrador.getMemoryInfo(info)
        return EstadoMemoria(
            disponibleBytes = info.availMem,
            umbralBytes = info.threshold,
            memoriaBaja = info.lowMemory
        )
    }
}
