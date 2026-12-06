package pe.redactcode.aplicacion.datos.asistente.local

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import pe.redactcode.nucleo.agentes.MensajeAgente
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import javax.inject.Inject
import javax.inject.Singleton

enum class TipoEscrituraMensaje {
    ESCRITO,
    DESHECHO,
    SIN_ARCHIVO
}

data class EscrituraMensajeLocal(
    val tipo: TipoEscrituraMensaje,
    val archivo: String? = null
)

data class ConversacionLocalGuardada(
    val resumen: String = "",
    val inicioContexto: Int = 0,
    val mensajes: List<MensajeAgente> = emptyList(),
    val mensajesLocales: Set<Int> = emptySet(),
    val escrituras: Map<Int, EscrituraMensajeLocal> = emptyMap()
)

@Serializable
private data class ArchivoConversacionLocal(
    val version: Int = 1,
    val resumen: String = "",
    val inicioContexto: Int = 0,
    val mensajes: List<MensajeConversacionSerializado> = emptyList()
)

@Serializable
private data class MensajeConversacionSerializado(
    val rol: String,
    val texto: String,
    val local: Boolean = true,
    val estadoEscritura: EscrituraSerializada? = null
)

@Serializable
private data class EscrituraSerializada(
    val tipo: String,
    val archivo: String? = null
)

@Singleton
open class AlmacenConversaciones protected constructor(
    private val carpetaBase: File
) {
    @Inject
    constructor(@ApplicationContext contexto: Context) : this(
        carpetaBase = File(File(contexto.filesDir, CARPETA_BASE), CARPETA_CONVERSACIONES)
    )

    private val json = Json { ignoreUnknownKeys = true }
    private val bloqueo = Any()

    open fun leer(proyectoId: Long): ConversacionLocalGuardada = synchronized(bloqueo) {
        val archivo = archivoProyecto(proyectoId)
        if (!archivo.exists() || !archivo.isFile) return@synchronized ConversacionLocalGuardada()
        val decodificado = runCatching {
            json.decodeFromString<ArchivoConversacionLocal>(archivo.readText(Charsets.UTF_8))
        }.getOrNull() ?: return@synchronized ConversacionLocalGuardada()
        if (decodificado.version != VERSION_FORMATO) return@synchronized ConversacionLocalGuardada()
        val mensajes = ArrayList<MensajeAgente>(decodificado.mensajes.size)
        val locales = LinkedHashSet<Int>()
        val escrituras = LinkedHashMap<Int, EscrituraMensajeLocal>()
        decodificado.mensajes.forEachIndexed { indice, item ->
            val rol = if (item.rol == MensajeAgente.ASISTENTE) MensajeAgente.ASISTENTE else MensajeAgente.USUARIO
            mensajes.add(MensajeAgente(rol, item.texto))
            if (item.local) locales.add(indice)
            item.estadoEscritura?.let { est ->
                val escritura = when (est.tipo) {
                    TIPO_ESCRITO -> EscrituraMensajeLocal(TipoEscrituraMensaje.ESCRITO, est.archivo?.takeIf { it.isNotBlank() } ?: "archivo")
                    TIPO_DESHECHO -> EscrituraMensajeLocal(TipoEscrituraMensaje.DESHECHO)
                    TIPO_SIN_ARCHIVO -> EscrituraMensajeLocal(TipoEscrituraMensaje.SIN_ARCHIVO)
                    else -> null
                }
                if (escritura != null) escrituras[indice] = escritura
            }
        }
        normalizarLimite(
            ConversacionLocalGuardada(
                resumen = decodificado.resumen,
                inicioContexto = decodificado.inicioContexto.coerceIn(0, mensajes.size),
                mensajes = mensajes,
                mensajesLocales = locales,
                escrituras = escrituras
            )
        )
    }

    open fun guardar(proyectoId: Long, conversacion: ConversacionLocalGuardada): ConversacionLocalGuardada = synchronized(bloqueo) {
        val normalizada = normalizarLimite(conversacion)
        carpetaBase.mkdirs()
        val destino = archivoProyecto(proyectoId)
        val temporal = File(carpetaBase, "${destino.name}.tmp")
        val serializado = ArchivoConversacionLocal(
            version = VERSION_FORMATO,
            resumen = normalizada.resumen,
            inicioContexto = normalizada.inicioContexto,
            mensajes = normalizada.mensajes.mapIndexed { indice, mensaje ->
                MensajeConversacionSerializado(
                    rol = mensaje.rol,
                    texto = mensaje.texto,
                    local = indice in normalizada.mensajesLocales,
                    estadoEscritura = normalizada.escrituras[indice]?.let { est ->
                        val tipoTexto = when (est.tipo) {
                            TipoEscrituraMensaje.ESCRITO -> TIPO_ESCRITO
                            TipoEscrituraMensaje.DESHECHO -> TIPO_DESHECHO
                            TipoEscrituraMensaje.SIN_ARCHIVO -> TIPO_SIN_ARCHIVO
                        }
                        EscrituraSerializada(tipoTexto, est.archivo)
                    }
                )
            }
        )
        val contenido = json.encodeToString(ArchivoConversacionLocal.serializer(), serializado)
        temporal.writeText(contenido, Charsets.UTF_8)
        runCatching {
            Files.move(
                temporal.toPath(),
                destino.toPath(),
                StandardCopyOption.REPLACE_EXISTING,
                StandardCopyOption.ATOMIC_MOVE
            )
        }.onFailure {
            runCatching {
                Files.move(
                    temporal.toPath(),
                    destino.toPath(),
                    StandardCopyOption.REPLACE_EXISTING
                )
            }.onFailure {
                temporal.copyTo(destino, overwrite = true)
                temporal.delete()
            }
        }
        normalizada
    }

    open fun borrar(proyectoId: Long) = synchronized(bloqueo) {
        val archivo = archivoProyecto(proyectoId)
        File(carpetaBase, "${archivo.name}.tmp").delete()
        archivo.delete()
        Unit
    }

    open fun borrarTodas() = synchronized(bloqueo) {
        if (!carpetaBase.exists()) return@synchronized
        carpetaBase.listFiles()?.forEach { it.delete() }
    }

    private fun archivoProyecto(proyectoId: Long): File = File(carpetaBase, "$proyectoId.json")

    private fun normalizarLimite(conversacion: ConversacionLocalGuardada): ConversacionLocalGuardada {
        val total = conversacion.mensajes.size
        if (total <= MAXIMO_MENSAJES) {
            return conversacion.copy(inicioContexto = conversacion.inicioContexto.coerceIn(0, total))
        }
        val excedente = total - MAXIMO_MENSAJES
        val inicioPrevio = conversacion.inicioContexto.coerceIn(0, total)
        val mensajesParaResumen = if (excedente > inicioPrevio) {
            conversacion.mensajes.subList(inicioPrevio, excedente)
        } else {
            emptyList()
        }
        val archivosParaResumen = buildMap {
            for (indiceRelativo in mensajesParaResumen.indices) {
                val indiceReal = inicioPrevio + indiceRelativo
                val est = conversacion.escrituras[indiceReal]
                if (est?.tipo == TipoEscrituraMensaje.ESCRITO && !est.archivo.isNullOrBlank()) {
                    put(indiceRelativo, est.archivo)
                }
            }
        }
        val nuevoResumen = if (mensajesParaResumen.isNotEmpty()) {
            ResumidorConversacion.resumirConEscrituras(
                historial = mensajesParaResumen,
                archivosEscritos = archivosParaResumen,
                resumenPrevio = conversacion.resumen
            )
        } else {
            conversacion.resumen
        }
        val restantes = conversacion.mensajes.subList(excedente, total).toList()
        val nuevosLocales = conversacion.mensajesLocales
            .mapNotNull { idx -> val nuevo = idx - excedente; if (nuevo in restantes.indices) nuevo else null }
            .toSet()
        val nuevasEscrituras = buildMap {
            conversacion.escrituras.forEach { (idx, est) ->
                val nuevo = idx - excedente
                if (nuevo in restantes.indices) put(nuevo, est)
            }
        }
        val nuevoInicio = (inicioPrevio - excedente).coerceIn(0, restantes.size)
        return ConversacionLocalGuardada(
            resumen = nuevoResumen,
            inicioContexto = nuevoInicio,
            mensajes = restantes,
            mensajesLocales = nuevosLocales,
            escrituras = nuevasEscrituras
        )
    }

    companion object {
        const val VERSION_FORMATO = 1
        const val MAXIMO_MENSAJES = 200
        private const val CARPETA_BASE = "redact-ai"
        private const val CARPETA_CONVERSACIONES = "conversaciones"
        private const val TIPO_ESCRITO = "escrito"
        private const val TIPO_DESHECHO = "deshecho"
        private const val TIPO_SIN_ARCHIVO = "sin_archivo"

        fun paraPruebas(carpetaBase: File): AlmacenConversaciones = AlmacenConversaciones(carpetaBase)
    }
}
