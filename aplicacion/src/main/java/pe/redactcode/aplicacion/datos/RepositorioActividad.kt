package pe.redactcode.aplicacion.datos

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import pe.redactcode.aplicacion.base.base_datos.ActividadDao
import pe.redactcode.aplicacion.base.base_datos.ActividadDiariaEntidad
import pe.redactcode.nucleo.aprendizaje.CalculadoraRacha
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

data class ResumenActividad(
    val rachaActual: Int,
    val mejorRacha: Int,
    val minutosHoy: Int,
    val minutosSemana: Int,
    val retosSemana: Int,
    val semana: List<Pair<LocalDate, Int>>,
    val historial: List<ActividadDiariaEntidad>,
    val diasActivos: Int
)

@Singleton
class RepositorioActividad @Inject constructor(private val actividadDao: ActividadDao) {
    private val exclusion = Mutex()

    private suspend fun modificar(transformar: (ActividadDiariaEntidad) -> ActividadDiariaEntidad) = exclusion.withLock {
        val hoy = LocalDate.now().comoDia()
        val actual = actividadDao.obtener(hoy) ?: ActividadDiariaEntidad(fecha = hoy)
        actividadDao.guardar(transformar(actual))
    }

    suspend fun registrarTiempo(segundos: Long) { if (segundos > 0) modificar { it.copy(segundosPractica = it.segundosPractica + segundos.coerceAtMost(900)) } }
    suspend fun registrarEjecucion() = modificar { it.copy(ejecuciones = it.ejecuciones + 1) }
    suspend fun registrarGuardado() = modificar { it.copy(archivosGuardados = it.archivosGuardados + 1) }
    suspend fun registrarRetoResuelto() = modificar { it.copy(retosResueltos = it.retosResueltos + 1) }
    suspend fun registrarRepaso() = modificar { it.copy(repasosCompletados = it.repasosCompletados + 1) }

    val resumen: Flow<ResumenActividad> = actividadDao.observarTodas().map { todas ->
        val hoy = LocalDate.now()
        val activos = todas.filter { it.segundosPractica >= 60 || it.retosResueltos > 0 || it.archivosGuardados > 0 || it.repasosCompletados > 0 }.map { it.fecha.comoFecha() }
        val porDia = todas.associateBy { it.fecha }
        val semana = (6 downTo 0).map { hoy.minusDays(it.toLong()) }.map { dia -> dia to ((porDia[dia.comoDia()]?.segundosPractica ?: 0) / 60).toInt() }
        ResumenActividad(
            rachaActual = CalculadoraRacha.rachaActual(activos, hoy),
            mejorRacha = CalculadoraRacha.mejorRacha(activos),
            minutosHoy = ((porDia[hoy.comoDia()]?.segundosPractica ?: 0) / 60).toInt(),
            minutosSemana = semana.sumOf { it.second },
            retosSemana = (0..6).sumOf { porDia[hoy.minusDays(it.toLong()).comoDia()]?.retosResueltos ?: 0 },
            semana = semana,
            historial = todas,
            diasActivos = activos.size
        )
    }
}
