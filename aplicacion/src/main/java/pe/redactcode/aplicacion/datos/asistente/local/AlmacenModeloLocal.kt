package pe.redactcode.aplicacion.datos.asistente.local

import android.content.ContentResolver
import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import android.os.StatFs
import android.provider.OpenableColumns
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton

data class InfoModeloLocal(
    val nombre: String,
    val tamanoBytes: Long,
    val importadoEn: Long,
    val archivo: File
)

@Serializable
private data class MetadatosModeloLocal(
    val nombre: String,
    val tamanoBytes: Long,
    val importadoEn: Long
)

@Singleton
open class AlmacenModeloLocal protected constructor(
    private val carpetaBase: File,
    private val preferencias: SharedPreferences,
    private val resolvedorContenido: ContentResolver,
    private val espacioDisponible: (File) -> Long,
    private val relojMs: () -> Long
) {
    @Inject
    constructor(@ApplicationContext contexto: Context) : this(
        carpetaBase = File(contexto.filesDir, CARPETA_MODELO),
        preferencias = contexto.getSharedPreferences(NOMBRE_PREFERENCIAS, Context.MODE_PRIVATE),
        resolvedorContenido = contexto.contentResolver,
        espacioDisponible = { carpeta ->
            val destino = if (carpeta.exists()) carpeta else carpeta.parentFile ?: carpeta
            StatFs(destino.absolutePath).availableBytes
        },
        relojMs = { System.currentTimeMillis() }
    )

    private val json = Json { ignoreUnknownKeys = true }

    @Volatile
    private var alLiberar: (() -> Unit)? = null

    internal fun registrarLiberador(accion: () -> Unit) {
        alLiberar = accion
    }

    open fun activo(): Boolean = preferencias.getBoolean(CLAVE_ACTIVO, false)

    open fun cambiarActivo(activo: Boolean) {
        preferencias.edit().putBoolean(CLAVE_ACTIVO, activo).apply()
    }

    open fun escribirDirecto(): Boolean = preferencias.getBoolean(CLAVE_ESCRIBIR_DIRECTO, true)

    open fun cambiarEscribirDirecto(escribir: Boolean) {
        preferencias.edit().putBoolean(CLAVE_ESCRIBIR_DIRECTO, escribir).apply()
    }

    open fun modelo(): InfoModeloLocal? {
        val archivoModelo = File(carpetaBase, NOMBRE_ARCHIVO_MODELO)
        val archivoMetadatos = File(carpetaBase, NOMBRE_ARCHIVO_METADATOS)
        if (!archivoModelo.exists() || !archivoMetadatos.exists()) return null
        val metadatos = runCatching {
            json.decodeFromString<MetadatosModeloLocal>(archivoMetadatos.readText(Charsets.UTF_8))
        }.getOrNull() ?: return null
        return InfoModeloLocal(
            nombre = metadatos.nombre,
            tamanoBytes = metadatos.tamanoBytes,
            importadoEn = metadatos.importadoEn,
            archivo = archivoModelo
        )
    }

    open fun importar(uri: Uri, progreso: (Float) -> Unit = {}): InfoModeloLocal {
        val (nombreArchivo, tamanoDeclarado) = obtenerDatosUri(uri)
        if (nombreArchivo.isNullOrBlank() || !nombreArchivo.endsWith(".gguf", ignoreCase = true)) {
            throw ErrorProveedorLocal.ArchivoNoValido("El archivo debe tener extensión .gguf")
        }
        carpetaBase.mkdirs()
        if (tamanoDeclarado > 0L && espacioDisponible(carpetaBase) < tamanoDeclarado + MARGEN_ESPACIO_BYTES) {
            throw ErrorProveedorLocal.ArchivoNoValido("No hay espacio libre suficiente para importar el modelo")
        }
        val entrada = resolvedorContenido.openInputStream(uri)
            ?: throw ErrorProveedorLocal.ArchivoNoValido("No se pudo leer el archivo seleccionado")
        val temporal = File(carpetaBase, NOMBRE_TEMPORAL)
        if (temporal.exists()) temporal.delete()
        var copiados = 0L
        try {
            entrada.use { flujo ->
                val cabecera = ByteArray(4)
                val leidosCabecera = leerExacto(flujo, cabecera)
                if (leidosCabecera < 4 || !esFirmaGguf(cabecera)) {
                    throw ErrorProveedorLocal.ArchivoNoValido("El archivo no tiene una firma GGUF válida")
                }
                if (espacioDisponible(carpetaBase) < MARGEN_ESPACIO_BYTES) {
                    throw ErrorProveedorLocal.ArchivoNoValido("No hay espacio libre suficiente para importar el modelo")
                }
                FileOutputStream(temporal).use { salida ->
                    salida.write(cabecera, 0, leidosCabecera)
                    copiados += leidosCabecera
                    val buffer = ByteArray(TAMANO_BUFFER)
                    var ultimoAviso = 0L
                    while (true) {
                        val leidos = flujo.read(buffer)
                        if (leidos < 0) break
                        if (leidos == 0) continue
                        salida.write(buffer, 0, leidos)
                        copiados += leidos
                        if (tamanoDeclarado > 0L && copiados - ultimoAviso >= INTERVALO_PROGRESO_BYTES) {
                            ultimoAviso = copiados
                            progreso((copiados.toFloat() / tamanoDeclarado.toFloat()).coerceIn(0f, 0.99f))
                        }
                    }
                    salida.flush()
                }
            }
            if (espacioDisponible(carpetaBase) < MARGEN_ESPACIO_BYTES) {
                throw ErrorProveedorLocal.ArchivoNoValido("No hay espacio libre suficiente para importar el modelo")
            }
            val archivoFinal = File(carpetaBase, NOMBRE_ARCHIVO_MODELO)
            if (archivoFinal.exists()) archivoFinal.delete()
            if (!temporal.renameTo(archivoFinal)) {
                temporal.copyTo(archivoFinal, overwrite = true)
                temporal.delete()
            }
            val ahora = relojMs()
            val metadatos = MetadatosModeloLocal(
                nombre = nombreArchivo,
                tamanoBytes = copiados,
                importadoEn = ahora
            )
            File(carpetaBase, NOMBRE_ARCHIVO_METADATOS).writeText(
                json.encodeToString(MetadatosModeloLocal.serializer(), metadatos),
                Charsets.UTF_8
            )
            progreso(1f)
            return InfoModeloLocal(
                nombre = metadatos.nombre,
                tamanoBytes = metadatos.tamanoBytes,
                importadoEn = metadatos.importadoEn,
                archivo = archivoFinal
            )
        } catch (t: Throwable) {
            temporal.delete()
            if (t is kotlinx.coroutines.CancellationException) throw t
            if (t is ErrorProveedorLocal) throw t
            throw ErrorProveedorLocal.ArchivoNoValido("No se pudo importar el archivo GGUF")
        }
    }

    open fun eliminar() {
        alLiberar?.invoke()
        File(carpetaBase, NOMBRE_TEMPORAL).delete()
        File(carpetaBase, NOMBRE_ARCHIVO_MODELO).delete()
        File(carpetaBase, NOMBRE_ARCHIVO_METADATOS).delete()
    }

    private fun obtenerDatosUri(uri: Uri): Pair<String?, Long> {
        var nombre: String? = null
        var tamano = -1L
        if (uri.scheme == ContentResolver.SCHEME_CONTENT) {
            runCatching {
                resolvedorContenido.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
            }.getOrNull()?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idxNombre = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idxNombre >= 0) nombre = cursor.getString(idxNombre)
                    val idxTamano = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (idxTamano >= 0 && !cursor.isNull(idxTamano)) tamano = cursor.getLong(idxTamano)
                }
            }
        }
        if (nombre.isNullOrBlank()) {
            nombre = uri.lastPathSegment?.substringAfterLast('/')?.substringAfterLast('\\')
        }
        if (tamano < 0L && uri.scheme == ContentResolver.SCHEME_FILE) {
            val ruta = uri.path
            if (!ruta.isNullOrBlank()) {
                val archivo = File(ruta)
                if (archivo.exists()) tamano = archivo.length()
            }
        }
        return nombre to tamano
    }

    private fun leerExacto(flujo: java.io.InputStream, destino: ByteArray): Int {
        var total = 0
        while (total < destino.size) {
            val leidos = flujo.read(destino, total, destino.size - total)
            if (leidos < 0) break
            total += leidos
        }
        return total
    }

    private fun esFirmaGguf(cabecera: ByteArray): Boolean =
        cabecera.size >= 4 &&
            cabecera[0] == 'G'.code.toByte() &&
            cabecera[1] == 'G'.code.toByte() &&
            cabecera[2] == 'U'.code.toByte() &&
            cabecera[3] == 'F'.code.toByte()

    companion object {
        private const val CARPETA_MODELO = "redact-ai"
        private const val NOMBRE_PREFERENCIAS = "redact_ai"
        private const val CLAVE_ACTIVO = "activo"
        private const val CLAVE_ESCRIBIR_DIRECTO = "escribir_directo"
        private const val NOMBRE_ARCHIVO_MODELO = "modelo.gguf"
        private const val NOMBRE_ARCHIVO_METADATOS = "modelo.json"
        private const val NOMBRE_TEMPORAL = "modelo.gguf.tmp"
        private const val MARGEN_ESPACIO_BYTES = 100L * 1024L * 1024L
        private const val TAMANO_BUFFER = 64 * 1024
        private const val INTERVALO_PROGRESO_BYTES = 256L * 1024L

        fun paraPruebas(
            carpetaBase: File,
            preferencias: SharedPreferences,
            resolvedorContenido: ContentResolver,
            espacioDisponible: (File) -> Long,
            relojMs: () -> Long = { System.currentTimeMillis() }
        ): AlmacenModeloLocal = AlmacenModeloLocal(
            carpetaBase = carpetaBase,
            preferencias = preferencias,
            resolvedorContenido = resolvedorContenido,
            espacioDisponible = espacioDisponible,
            relojMs = relojMs
        )
    }
}
