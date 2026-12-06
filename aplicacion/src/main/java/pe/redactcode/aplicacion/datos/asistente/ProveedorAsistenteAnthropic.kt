package pe.redactcode.aplicacion.datos.asistente

import com.anthropic.client.AnthropicClient
import com.anthropic.client.okhttp.AnthropicOkHttpClient
import com.anthropic.core.JsonValue
import com.anthropic.errors.AnthropicIoException
import com.anthropic.errors.AnthropicServiceException
import com.anthropic.errors.PermissionDeniedException
import com.anthropic.errors.RateLimitException
import com.anthropic.errors.UnauthorizedException
import com.anthropic.models.messages.MessageCreateParams
import com.anthropic.models.messages.OutputConfig
import com.anthropic.models.messages.StopReason
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import pe.redactcode.aplicacion.base.preferencias.PreferenciasUsuario
import pe.redactcode.aplicacion.base.preferencias.RepositorioPreferencias
import pe.redactcode.aplicacion.base.seguridad.AlmacenCredenciales
import pe.redactcode.nucleo.agentes.ErrorAgente
import pe.redactcode.nucleo.agentes.MensajeAgente
import java.time.Duration
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProveedorAsistenteAnthropic private constructor(
    private val credenciales: AlmacenCredenciales,
    private val preferencias: RepositorioPreferencias,
    private val urlBase: String?
) : ProveedorAsistente {
    @Inject
    constructor(
        credenciales: AlmacenCredenciales,
        preferencias: RepositorioPreferencias
    ) : this(credenciales, preferencias, null)

    override val id = PreferenciasUsuario.PROVEEDOR_IA_ANTHROPIC
    override val nombre = "Claude (Anthropic)"
    override val requiereRed = true

    override suspend fun disponible(): Boolean {
        val p = preferencias.actuales()
        return p.proveedorIA == id && p.consentimientoIA && credenciales.leer(AlmacenCredenciales.CLAVE_IA) != null
    }

    override suspend fun enviar(solicitud: SolicitudAsistente): RespuestaAsistente = withContext(Dispatchers.IO) {
        val (cliente, modelo, parametros) = prepararLlamada(solicitud)
        try {
            val respuesta = cliente.messages().create(parametros)
            if (respuesta.stopReason().map { it == StopReason.REFUSAL }.orElse(false)) {
                throw ErrorAgente("El proveedor rechazó la solicitud")
            }
            if (solicitud.rechazarEnMaximoTokens && respuesta.stopReason().map { it == StopReason.MAX_TOKENS }.orElse(false)) {
                throw ErrorAgente("La respuesta se cortó por longitud; pide cambios más pequeños o en menos archivos")
            }
            val texto = respuesta.content().mapNotNull { bloque -> bloque.text().map { it.text() }.orElse(null) }.joinToString("\n").trim()
            if (texto.isEmpty()) throw ErrorAgente("El proveedor no devolvió texto")
            RespuestaAsistente(texto, respuesta.model().asString())
        } catch (_: UnauthorizedException) {
            throw ErrorAgente("La clave de API no es válida")
        } catch (_: PermissionDeniedException) {
            throw ErrorAgente("La clave no tiene permiso para usar el modelo $modelo")
        } catch (_: RateLimitException) {
            throw ErrorAgente("Se alcanzó el límite de solicitudes; intenta más tarde")
        } catch (e: AnthropicServiceException) {
            throw ErrorAgente("El servicio respondió con el código ${e.statusCode()}")
        } catch (_: AnthropicIoException) {
            throw ErrorAgente("No hay conexión con el servicio de IA")
        } finally {
            cliente.close()
        }
    }

    override fun enviarFlujo(solicitud: SolicitudAsistente): Flow<String> = flow {
        val (cliente, modelo, parametros) = prepararLlamada(solicitud)
        try {
            cliente.messages().createStreaming(parametros).use { flujo ->
                val iterador = flujo.stream().iterator()
                var recibioTexto = false
                while (iterador.hasNext()) {
                    val evento = iterador.next()
                    val fragmento = evento.contentBlockDelta()
                        .flatMap { it.delta().text() }
                        .map { it.text() }
                        .orElse(null)
                    if (!fragmento.isNullOrEmpty()) {
                        recibioTexto = true
                        emit(fragmento)
                    }
                }
                if (!recibioTexto) throw ErrorAgente("El proveedor no devolvió texto")
            }
        } catch (_: UnauthorizedException) {
            throw ErrorAgente("La clave de API no es válida")
        } catch (_: PermissionDeniedException) {
            throw ErrorAgente("La clave no tiene permiso para usar el modelo $modelo")
        } catch (_: RateLimitException) {
            throw ErrorAgente("Se alcanzó el límite de solicitudes; intenta más tarde")
        } catch (e: AnthropicServiceException) {
            throw ErrorAgente("El servicio respondió con el código ${e.statusCode()}")
        } catch (_: AnthropicIoException) {
            throw ErrorAgente("No hay conexión con el servicio de IA")
        } finally {
            cliente.close()
        }
    }.flowOn(Dispatchers.IO)

    private data class LlamadaAnthropic(
        val cliente: AnthropicClient,
        val modelo: String,
        val parametros: MessageCreateParams
    )

    private suspend fun prepararLlamada(solicitud: SolicitudAsistente): LlamadaAnthropic {
        val clave = credenciales.leer(AlmacenCredenciales.CLAVE_IA)
            ?: throw ErrorAgente("No hay una clave de API configurada")
        val modelo = preferencias.actuales().modeloIA.ifBlank { PreferenciasUsuario.MODELO_IA_PREDETERMINADO }
        val constructorCliente = AnthropicOkHttpClient.builder()
            .apiKey(clave)
            .timeout(Duration.ofSeconds(solicitud.tiempoEsperaSegundos))
            .maxRetries(2)
        if (!urlBase.isNullOrBlank()) {
            constructorCliente.baseUrl(urlBase)
        }
        val constructorParams = MessageCreateParams.builder()
            .model(modelo)
            .maxTokens(solicitud.maxTokens)
            .system(solicitud.sistema)
            .outputConfig(OutputConfig.builder().effort(OutputConfig.Effort.MEDIUM).build())
            .putAdditionalHeader("anthropic-beta", "server-side-fallback-2026-07-01")
            .putAdditionalBodyProperty("fallbacks", JsonValue.from("default"))
        solicitud.mensajes.forEach { m ->
            if (m.rol == MensajeAgente.ASISTENTE) {
                constructorParams.addAssistantMessage(m.texto)
            } else {
                constructorParams.addUserMessage(m.texto)
            }
        }
        return LlamadaAnthropic(constructorCliente.build(), modelo, constructorParams.build())
    }

    companion object {
        internal fun conUrlBase(
            credenciales: AlmacenCredenciales,
            preferencias: RepositorioPreferencias,
            urlBase: String
        ) = ProveedorAsistenteAnthropic(credenciales, preferencias, urlBase)
    }
}
