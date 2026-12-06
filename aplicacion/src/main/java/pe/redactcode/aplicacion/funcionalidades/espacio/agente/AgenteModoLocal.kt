package pe.redactcode.aplicacion.funcionalidades.espacio.agente

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import pe.redactcode.aplicacion.base.base_datos.ProyectoEntidad
import pe.redactcode.aplicacion.datos.RepositorioProyectos
import pe.redactcode.aplicacion.datos.asistente.PreparadorContexto
import pe.redactcode.aplicacion.datos.asistente.ProveedorAsistente
import pe.redactcode.aplicacion.datos.asistente.SolicitudAsistente
import pe.redactcode.aplicacion.datos.asistente.local.AlmacenConversaciones
import pe.redactcode.aplicacion.datos.asistente.local.ContadorContexto
import pe.redactcode.aplicacion.datos.asistente.local.ConversacionLocalGuardada
import pe.redactcode.aplicacion.datos.asistente.local.EscrituraMensajeLocal
import pe.redactcode.aplicacion.datos.asistente.local.ExtractorBloqueCodigo
import pe.redactcode.aplicacion.datos.asistente.local.FiltroAlcance
import pe.redactcode.aplicacion.datos.asistente.local.ProveedorLocal
import pe.redactcode.aplicacion.datos.asistente.local.ResumidorConversacion
import pe.redactcode.aplicacion.datos.asistente.local.TipoEscrituraMensaje
import pe.redactcode.nucleo.agentes.MensajeAgente
import pe.redactcode.nucleo.modelo.Lenguaje

internal class AgenteModoLocal(
    private val estado: MutableStateFlow<EstadoAgente>,
    private val obtenerProyectoId: () -> Long,
    private val obtenerProyectoActual: suspend () -> ProyectoEntidad?,
    private val proyectos: RepositorioProyectos,
    private val preparadorContexto: PreparadorContexto,
    private val leerEscribirDirecto: () -> Boolean,
    private val almacenConversaciones: AlmacenConversaciones?
) {
    @Volatile
    private var conversacionLocalCargada = false

    suspend fun leerInicialSiFalta(): ConversacionLocalGuardada? {
        if (conversacionLocalCargada || almacenConversaciones == null) return null
        conversacionLocalCargada = true
        return withContext(Dispatchers.IO) { almacenConversaciones.leer(obtenerProyectoId()) }
    }

    fun marcarCargada() {
        conversacionLocalCargada = true
    }

    suspend fun borrarGuardada() {
        val almacen = almacenConversaciones ?: return
        withContext(Dispatchers.IO) { almacen.borrar(obtenerProyectoId()) }
    }

    suspend fun compactarManual() {
        cargarConversacionLocalSiFalta()
        ejecutarCompactacion(automatica = false)
    }

    private suspend fun cargarConversacionLocalSiFalta() {
        if (conversacionLocalCargada || almacenConversaciones == null) return
        conversacionLocalCargada = true
        val cargada = withContext(Dispatchers.IO) { almacenConversaciones.leer(obtenerProyectoId()) }
        estado.update { actual ->
            if (actual.conversacion.isEmpty() && actual.resumenLocal.isEmpty() && (cargada.mensajes.isNotEmpty() || cargada.resumen.isNotEmpty())) {
                val escrituras = mapearEscriturasLocales(cargada.escrituras)
                val turnosActivos = cargada.mensajes.drop(cargada.inicioContexto)
                actual.copy(
                    conversacion = cargada.mensajes,
                    mensajesLocales = cargada.mensajesLocales,
                    escriturasLocales = escrituras,
                    resumenLocal = cargada.resumen,
                    inicioContextoLocal = cargada.inicioContexto,
                    contadorContexto = ContadorContexto.calcular(
                        PreparadorContexto.INSTRUCCIONES_LOCAL,
                        cargada.resumen,
                        turnosActivos
                    )
                )
            } else {
                actual
            }
        }
    }

    private suspend fun ejecutarCompactacion(automatica: Boolean) {
        estado.update { actual ->
            val antes = actual.contadorContexto.porcentaje
            val corte = indiceInicioUltimosIntercambios(actual.conversacion, AgenteViewModel.INTERCAMBIOS_RECIENTES_COMPACTAR)
            val nuevoInicio = maxOf(actual.inicioContextoLocal, corte)
            val nuevoResumen = if (nuevoInicio > actual.inicioContextoLocal) {
                val porResumir = actual.conversacion.subList(actual.inicioContextoLocal, nuevoInicio)
                val archivosEscritos = buildMap {
                    for (indiceRelativo in porResumir.indices) {
                        val estadoEscritura = actual.escriturasLocales[actual.inicioContextoLocal + indiceRelativo]
                        if (estadoEscritura is EstadoEscrituraLocal.Escrito) {
                            put(indiceRelativo, estadoEscritura.archivo)
                        }
                    }
                }
                ResumidorConversacion.resumirConEscrituras(
                    historial = porResumir,
                    archivosEscritos = archivosEscritos,
                    resumenPrevio = actual.resumenLocal
                )
            } else {
                actual.resumenLocal
            }
            val turnosActivos = actual.conversacion.drop(nuevoInicio)
            val nuevoContador = ContadorContexto.calcular(
                PreparadorContexto.INSTRUCCIONES_LOCAL,
                nuevoResumen,
                turnosActivos
            )
            val despues = nuevoContador.porcentaje
            val aviso = if (automatica) {
                AgenteViewModel.AVISO_COMPACTACION_AUTOMATICA
            } else {
                "Contexto liberado: $antes % → $despues %"
            }
            actual.copy(
                resumenLocal = nuevoResumen,
                inicioContextoLocal = nuevoInicio,
                contadorContexto = nuevoContador,
                avisoCompactacion = aviso,
                error = null
            )
        }
        persistir()
    }

    suspend fun enviar(
        instruccion: String,
        archivoActivo: String?,
        textosAbiertos: Map<String, String>,
        nombreVisible: String,
        proveedor: ProveedorAsistente
    ) {
        cargarConversacionLocalSiFalta()
        if (instruccion.trim() == AgenteViewModel.COMANDO_COMPACTAR) {
            estado.update { it.copy(proveedor = nombreVisible, modoLocal = true, error = null) }
            ejecutarCompactacion(automatica = false)
            return
        }
        val esOrdenBarra = instruccion.trimStart().startsWith("/")
        if (!esOrdenBarra && !FiltroAlcance.esDeProgramacion(instruccion, hayFragmento = archivoActivo != null)) {
            estado.update { actual ->
                val nuevaConversacion = actual.conversacion +
                    MensajeAgente(MensajeAgente.USUARIO, instruccion) +
                    MensajeAgente(MensajeAgente.ASISTENTE, FiltroAlcance.MENSAJE_RECHAZO)
                val inicio = actual.inicioContextoLocal.coerceIn(0, nuevaConversacion.size)
                val nuevoContador = ContadorContexto.calcular(
                    PreparadorContexto.INSTRUCCIONES_LOCAL,
                    actual.resumenLocal,
                    nuevaConversacion.drop(inicio)
                )
                actual.copy(
                    trabajando = false,
                    proveedor = nombreVisible,
                    modoLocal = true,
                    propuesta = null,
                    respuestaParcial = "",
                    error = null,
                    avisoCompactacion = null,
                    conversacion = nuevaConversacion,
                    mensajesLocales = actual.mensajesLocales + (nuevaConversacion.size - 1),
                    contadorContexto = nuevoContador
                )
            }
            persistir()
            return
        }
        estado.update { it.copy(avisoCompactacion = null, proveedor = nombreVisible, modoLocal = true) }
        if (estado.value.contadorContexto.queda < AgenteViewModel.MINIMO_TOKENS_LIBRES_PARA_ENVIAR) {
            ejecutarCompactacion(automatica = true)
        }
        val estadoPrevio = estado.value
        val resumenParaEnviar = estadoPrevio.resumenLocal
        val turnosParaEnviar = estadoPrevio.conversacion.drop(
            estadoPrevio.inicioContextoLocal.coerceIn(0, estadoPrevio.conversacion.size)
        )
        estado.update { actual ->
            val nuevaConversacion = actual.conversacion + MensajeAgente(MensajeAgente.USUARIO, instruccion)
            val inicio = actual.inicioContextoLocal.coerceIn(0, nuevaConversacion.size)
            actual.copy(
                trabajando = true,
                error = null,
                proveedor = nombreVisible,
                modoLocal = true,
                propuesta = null,
                respuestaParcial = "",
                escrituraPendiente = null,
                conversacion = nuevaConversacion,
                contadorContexto = ContadorContexto.calcular(
                    PreparadorContexto.INSTRUCCIONES_LOCAL,
                    actual.resumenLocal,
                    nuevaConversacion.drop(inicio)
                )
            )
        }
        val p = obtenerProyectoActual()
        val textoArchivo = if (archivoActivo != null) {
            textosAbiertos[archivoActivo] ?: p?.let {
                withContext(Dispatchers.IO) {
                    runCatching { proyectos.leer(it, archivoActivo) }.getOrNull()
                }
            }
        } else {
            null
        }
        val lenguaje = archivoActivo?.let { Lenguaje.desdeNombreArchivo(it) }
        val contexto = preparadorContexto.prepararLocal(
            pregunta = instruccion,
            lenguaje = lenguaje,
            textoArchivo = textoArchivo,
            resumen = resumenParaEnviar,
            turnosRecientes = turnosParaEnviar
        )
        val solicitud = SolicitudAsistente(
            sistema = contexto.sistema,
            mensajes = listOf(MensajeAgente(MensajeAgente.USUARIO, contexto.mensajeUsuario)),
            maxTokens = ProveedorLocal.MAXIMO_TOKENS_RESPUESTA.toLong()
        )
        val acumulado = StringBuilder()
        try {
            proveedor.enviarFlujo(solicitud).collect { fragmento ->
                if (fragmento.isNotEmpty()) {
                    acumulado.append(fragmento)
                    estado.update { it.copy(respuestaParcial = acumulado.toString()) }
                }
            }
            val textoFinal = acumulado.toString().trimEnd()
            if (textoFinal.isEmpty()) {
                estado.update {
                    it.copy(
                        trabajando = false,
                        respuestaParcial = "",
                        error = "El modelo local no devolvió respuesta"
                    )
                }
                persistir()
            } else {
                val codigoExtraido = if (leerEscribirDirecto() && !textoFinal.endsWith("(detenido)")) {
                    ExtractorBloqueCodigo.extraer(textoFinal)
                } else {
                    null
                }
                estado.update { actual ->
                    val nuevaConversacion = actual.conversacion + MensajeAgente(MensajeAgente.ASISTENTE, textoFinal)
                    val inicio = actual.inicioContextoLocal.coerceIn(0, nuevaConversacion.size)
                    actual.copy(
                        trabajando = false,
                        respuestaParcial = "",
                        propuesta = null,
                        conversacion = nuevaConversacion,
                        mensajesLocales = actual.mensajesLocales + (nuevaConversacion.size - 1),
                        escrituraPendiente = codigoExtraido,
                        contadorContexto = ContadorContexto.calcular(
                            PreparadorContexto.INSTRUCCIONES_LOCAL,
                            actual.resumenLocal,
                            nuevaConversacion.drop(inicio)
                        )
                    )
                }
                persistir()
            }
        } catch (e: CancellationException) {
            withContext(NonCancellable) {
                var cambio = false
                estado.update { actual ->
                    if (actual.trabajando && actual.modoLocal) {
                        cambio = true
                        val parcial = actual.respuestaParcial.trimEnd()
                        val textoDetenido = if (parcial.isEmpty()) "(detenido)" else "$parcial (detenido)"
                        val nuevaConversacion = actual.conversacion + MensajeAgente(MensajeAgente.ASISTENTE, textoDetenido)
                        val inicio = actual.inicioContextoLocal.coerceIn(0, nuevaConversacion.size)
                        actual.copy(
                            trabajando = false,
                            respuestaParcial = "",
                            conversacion = nuevaConversacion,
                            mensajesLocales = actual.mensajesLocales + (nuevaConversacion.size - 1),
                            contadorContexto = ContadorContexto.calcular(
                                PreparadorContexto.INSTRUCCIONES_LOCAL,
                                actual.resumenLocal,
                                nuevaConversacion.drop(inicio)
                            )
                        )
                    } else {
                        actual
                    }
                }
                if (cambio) persistir()
            }
            throw e
        } catch (e: Throwable) {
            estado.update {
                it.copy(
                    trabajando = false,
                    respuestaParcial = "",
                    error = e.message ?: "Error del proveedor"
                )
            }
            persistir()
        }
    }

    suspend fun persistir() {
        val almacen = almacenConversaciones ?: return
        val actual = estado.value
        if (!actual.modoLocal) return
        val guardada = ConversacionLocalGuardada(
            resumen = actual.resumenLocal,
            inicioContexto = actual.inicioContextoLocal,
            mensajes = actual.conversacion,
            mensajesLocales = actual.mensajesLocales,
            escrituras = mapearEscriturasGuardadas(actual.escriturasLocales)
        )
        val normalizada = withContext(Dispatchers.IO) {
            almacen.guardar(obtenerProyectoId(), guardada)
        }
        if (normalizada.mensajes.size != actual.conversacion.size || normalizada.resumen != actual.resumenLocal) {
            estado.update { estadoActual ->
                if (!estadoActual.modoLocal) return@update estadoActual
                val turnosActivos = normalizada.mensajes.drop(normalizada.inicioContexto)
                estadoActual.copy(
                    conversacion = normalizada.mensajes,
                    mensajesLocales = normalizada.mensajesLocales,
                    escriturasLocales = mapearEscriturasLocales(normalizada.escrituras),
                    resumenLocal = normalizada.resumen,
                    inicioContextoLocal = normalizada.inicioContexto,
                    contadorContexto = ContadorContexto.calcular(
                        PreparadorContexto.INSTRUCCIONES_LOCAL,
                        normalizada.resumen,
                        turnosActivos
                    )
                )
            }
        }
    }

    private fun indiceInicioUltimosIntercambios(mensajes: List<MensajeAgente>, intercambios: Int): Int {
        if (mensajes.isEmpty() || intercambios <= 0) return mensajes.size
        var contados = 0
        for (i in mensajes.indices.reversed()) {
            if (mensajes[i].rol == MensajeAgente.USUARIO) {
                contados++
                if (contados == intercambios) {
                    return i
                }
            }
        }
        return 0
    }

    fun mapearEscriturasGuardadas(
        origen: Map<Int, EstadoEscrituraLocal>
    ): Map<Int, EscrituraMensajeLocal> = buildMap {
        origen.forEach { (indice, estado) ->
            val convertido = when (estado) {
                is EstadoEscrituraLocal.Escrito -> EscrituraMensajeLocal(TipoEscrituraMensaje.ESCRITO, estado.archivo)
                EstadoEscrituraLocal.Deshecho -> EscrituraMensajeLocal(TipoEscrituraMensaje.DESHECHO)
                EstadoEscrituraLocal.SinArchivo -> EscrituraMensajeLocal(TipoEscrituraMensaje.SIN_ARCHIVO)
            }
            put(indice, convertido)
        }
    }

    fun mapearEscriturasLocales(
        origen: Map<Int, EscrituraMensajeLocal>
    ): Map<Int, EstadoEscrituraLocal> = buildMap {
        origen.forEach { (indice, estado) ->
            val convertido = when (estado.tipo) {
                TipoEscrituraMensaje.ESCRITO -> EstadoEscrituraLocal.Escrito(estado.archivo ?: "archivo")
                TipoEscrituraMensaje.DESHECHO -> EstadoEscrituraLocal.Deshecho
                TipoEscrituraMensaje.SIN_ARCHIVO -> EstadoEscrituraLocal.SinArchivo
            }
            put(indice, convertido)
        }
    }
}
