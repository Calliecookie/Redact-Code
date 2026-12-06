package pe.redactcode.aplicacion.datos

import kotlinx.coroutines.flow.Flow
import pe.redactcode.aplicacion.base.base_datos.FragmentoCodigoEntidad
import pe.redactcode.aplicacion.base.base_datos.FragmentoConRepaso
import pe.redactcode.aplicacion.base.base_datos.FragmentoDao
import pe.redactcode.aplicacion.base.base_datos.HistorialRepasoEntidad
import pe.redactcode.aplicacion.base.base_datos.RepasoEntidad
import pe.redactcode.nucleo.aprendizaje.AlgoritmoSm2
import pe.redactcode.nucleo.aprendizaje.EstadoRepaso
import pe.redactcode.nucleo.modelo.Lenguaje
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RepositorioFragmentos @Inject constructor(
    private val fragmentoDao: FragmentoDao,
    private val actividad: RepositorioActividad
) {
    val fragmentos: Flow<List<FragmentoConRepaso>> = fragmentoDao.observarTodos()

    fun pendientes(): Flow<List<FragmentoConRepaso>> = fragmentoDao.observarPendientes(LocalDate.now().comoDia())

    suspend fun contarPendientes(): Int = fragmentoDao.contarPendientes(LocalDate.now().comoDia())

    suspend fun obtener(id: Long) = fragmentoDao.obtener(id)

    suspend fun historial(id: Long) = fragmentoDao.historial(id)

    suspend fun guardar(id: Long?, titulo: String, descripcion: String, codigo: String, lenguaje: Lenguaje, etiquetas: List<String>, repasoActivo: Boolean): Long {
        require(titulo.isNotBlank()) { "El título es obligatorio" }
        require(codigo.isNotBlank()) { "El código no puede estar vacío" }
        val ahora = System.currentTimeMillis()
        val textoEtiquetas = etiquetas.map { it.trim().lowercase() }.filter { it.isNotEmpty() }.distinct().joinToString(",")
        return if (id == null) {
            val nuevo = fragmentoDao.insertar(FragmentoCodigoEntidad(titulo = titulo.trim(), descripcion = descripcion.trim(), codigo = codigo, lenguaje = lenguaje.name, etiquetas = textoEtiquetas, repasoActivo = repasoActivo, creadoEn = ahora, modificadoEn = ahora))
            fragmentoDao.guardarRepaso(RepasoEntidad(fragmentoId = nuevo, proximaFecha = LocalDate.now().plusDays(1).comoDia()))
            nuevo
        } else {
            val existente = fragmentoDao.obtener(id)?.fragmento ?: throw IllegalArgumentException("El fragmento ya no existe")
            fragmentoDao.actualizar(existente.copy(titulo = titulo.trim(), descripcion = descripcion.trim(), codigo = codigo, lenguaje = lenguaje.name, etiquetas = textoEtiquetas, repasoActivo = repasoActivo, modificadoEn = ahora))
            if (fragmentoDao.repasoDe(id) == null) fragmentoDao.guardarRepaso(RepasoEntidad(fragmentoId = id, proximaFecha = LocalDate.now().plusDays(1).comoDia()))
            id
        }
    }

    suspend fun eliminar(id: Long) = fragmentoDao.eliminar(id)

    suspend fun repasar(fragmentoId: Long, calidad: Int): RepasoEntidad {
        val hoy = LocalDate.now()
        val actual = fragmentoDao.repasoDe(fragmentoId) ?: RepasoEntidad(fragmentoId = fragmentoId, proximaFecha = hoy.comoDia())
        val estado = AlgoritmoSm2.calcular(EstadoRepaso(actual.repeticiones, actual.intervaloDias, actual.factorFacilidad, actual.proximaFecha.comoFecha()), calidad, hoy)
        val nuevo = actual.copy(repeticiones = estado.repeticiones, intervaloDias = estado.intervaloDias, factorFacilidad = estado.factorFacilidad, proximaFecha = estado.proximaFecha.comoDia(), ultimaFecha = hoy.comoDia())
        fragmentoDao.guardarRepaso(nuevo)
        fragmentoDao.registrarHistorial(HistorialRepasoEntidad(fragmentoId = fragmentoId, fecha = hoy.comoDia(), calidad = calidad, intervaloResultante = estado.intervaloDias))
        actividad.registrarRepaso()
        return nuevo
    }
}
