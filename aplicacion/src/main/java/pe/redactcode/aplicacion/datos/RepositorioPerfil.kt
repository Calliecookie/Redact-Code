package pe.redactcode.aplicacion.datos

import kotlinx.coroutines.flow.Flow
import pe.redactcode.aplicacion.base.base_datos.PerfilDao
import pe.redactcode.aplicacion.base.base_datos.PerfilEntidad
import pe.redactcode.nucleo.modelo.Lenguaje
import pe.redactcode.nucleo.modelo.NivelExperiencia
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RepositorioPerfil @Inject constructor(private val perfilDao: PerfilDao) {
    val perfil: Flow<PerfilEntidad?> = perfilDao.observar()

    suspend fun obtener() = perfilDao.obtener()

    suspend fun crear(nombre: String, nivel: NivelExperiencia, lenguajes: List<Lenguaje>) {
        val limpio = nombre.trim()
        require(limpio.length in 1..40) { "El nombre debe tener entre 1 y 40 caracteres" }
        perfilDao.guardar(PerfilEntidad(nombre = limpio, nivel = nivel.name, lenguajesInteres = lenguajes.joinToString(",") { it.name }, creadoEn = System.currentTimeMillis()))
    }

    suspend fun actualizar(perfil: PerfilEntidad) = perfilDao.guardar(perfil)
}
