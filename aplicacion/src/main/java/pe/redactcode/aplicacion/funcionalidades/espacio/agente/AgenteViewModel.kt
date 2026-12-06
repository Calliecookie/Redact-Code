package pe.redactcode.aplicacion.funcionalidades.espacio.agente

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import pe.redactcode.aplicacion.base.archivos.GestorArchivos
import pe.redactcode.aplicacion.base.preferencias.RepositorioPreferencias
import pe.redactcode.aplicacion.datos.RepositorioProyectos
import pe.redactcode.aplicacion.datos.asistente.FabricaAsistente
import pe.redactcode.aplicacion.datos.asistente.PreparadorContexto
import pe.redactcode.aplicacion.datos.asistente.SolicitudAsistente
import pe.redactcode.aplicacion.datos.asistente.local.AlmacenConversaciones
import pe.redactcode.aplicacion.datos.asistente.local.AlmacenModeloLocal
import pe.redactcode.aplicacion.datos.asistente.local.ContadorContexto
import pe.redactcode.aplicacion.datos.asistente.local.EstadoContexto
import pe.redactcode.aplicacion.datos.asistente.local.EstadoModeloLocal
import pe.redactcode.aplicacion.datos.asistente.local.GestorModeloLocal
import pe.redactcode.aplicacion.funcionalidades.espacio.ViewModelProyecto
import pe.redactcode.nucleo.agentes.AccionCambio
import pe.redactcode.nucleo.agentes.AgenteCodigo
import pe.redactcode.nucleo.agentes.CambioPropuesto
import pe.redactcode.nucleo.agentes.MensajeAgente
import pe.redactcode.nucleo.agentes.PropuestaAgente
import pe.redactcode.nucleo.ide.Diferencias
import pe.redactcode.nucleo.modelo.Lenguaje
import javax.inject.Inject

sealed interface EstadoEscrituraLocal {
    data class Escrito(val archivo: String) : EstadoEscrituraLocal
    data object Deshecho : EstadoEscrituraLocal
    data object SinArchivo : EstadoEscrituraLocal
}

data class EstadoAgente(
    val conversacion: List<MensajeAgente> = emptyList(),
    val propuesta: PropuestaAgente? = null,
    val decisiones: Map<String, Boolean> = emptyMap(),
    val trabajando: Boolean = false,
    val proveedor: String? = null,
    val modoLocal: Boolean = false,
    val respuestaParcial: String = "",
    val mensajesLocales: Set<Int> = emptySet(),
    val escrituraPendiente: String? = null,
    val escriturasLocales: Map<Int, EstadoEscrituraLocal> = emptyMap(),
    val resumenLocal: String = "",
    val inicioContextoLocal: Int = 0,
    val contadorContexto: EstadoContexto = ContadorContexto.calcular(
        PreparadorContexto.INSTRUCCIONES_LOCAL,
        "",
        emptyList()
    ),
    val avisoCompactacion: String? = null,
    val incluidos: List<String> = emptyList(),
    val omitidos: List<String> = emptyList(),
    val error: String? = null,
    val resultadosComandos: Map<String, ResultadoComandoAgente> = emptyMap(),
    val comandoEnCurso: String? = null,
    val comandosDescartados: Set<String> = emptySet()
)

data class ResultadoComandoAgente(val salida: String, val codigo: Int)

@HiltViewModel
class AgenteViewModel(
    estadoGuardado: SavedStateHandle,
    proyectos: RepositorioProyectos,
    private val fabrica: FabricaAsistente,
    private val preparadorContexto: PreparadorContexto,
    private val puente: pe.redactcode.aplicacion.funcionalidades.terminal.ServicioPuenteTerminal,
    private val repositorioPreferencias: RepositorioPreferencias,
    val estadoModeloLocal: StateFlow<EstadoModeloLocal> = MutableStateFlow(EstadoModeloLocal.SinCargar),
    private val leerEscribirDirecto: () -> Boolean = { true },
    private val almacenConversaciones: AlmacenConversaciones? = null
) : ViewModelProyecto(estadoGuardado, proyectos) {
    @Inject
    constructor(
        estadoGuardado: SavedStateHandle,
        proyectos: RepositorioProyectos,
        fabrica: FabricaAsistente,
        preparadorContexto: PreparadorContexto,
        puente: pe.redactcode.aplicacion.funcionalidades.terminal.ServicioPuenteTerminal,
        repositorioPreferencias: RepositorioPreferencias,
        gestorModeloLocal: GestorModeloLocal,
        almacenModeloLocal: AlmacenModeloLocal,
        almacenConversaciones: AlmacenConversaciones
    ) : this(
        estadoGuardado = estadoGuardado,
        proyectos = proyectos,
        fabrica = fabrica,
        preparadorContexto = preparadorContexto,
        puente = puente,
        repositorioPreferencias = repositorioPreferencias,
        estadoModeloLocal = gestorModeloLocal.estado,
        leerEscribirDirecto = almacenModeloLocal::escribirDirecto,
        almacenConversaciones = almacenConversaciones
    )

    private var trabajoComando: Job? = null
    private val _estado = MutableStateFlow(EstadoAgente())
    val estado: StateFlow<EstadoAgente> = _estado.asStateFlow()
    private var trabajo: Job? = null
    private val modoLocal = AgenteModoLocal(
        estado = _estado,
        obtenerProyectoId = { proyectoId },
        obtenerProyectoActual = { proyectoActual() },
        proyectos = proyectos,
        preparadorContexto = preparadorContexto,
        leerEscribirDirecto = leerEscribirDirecto,
        almacenConversaciones = almacenConversaciones
    )

    init {
        refrescarProveedor()
    }

    fun refrescarProveedor() {
        viewModelScope.launch {
            val (proveedor, _, nombreVisible) = fabrica.obtener()
            val esLocal = proveedor?.requiereRed == false
            val cargada = if (esLocal) modoLocal.leerInicialSiFalta() else null
            _estado.update { actual ->
                if (cargada != null && actual.conversacion.isEmpty() && actual.resumenLocal.isEmpty()) {
                    val escrituras = modoLocal.mapearEscriturasLocales(cargada.escrituras)
                    val turnosActivos = cargada.mensajes.drop(cargada.inicioContexto)
                    actual.copy(
                        proveedor = nombreVisible.ifBlank { null },
                        modoLocal = true,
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
                    actual.copy(
                        proveedor = nombreVisible.ifBlank { null },
                        modoLocal = esLocal
                    )
                }
            }
        }
    }

    fun ejecutarComando(comando: String) {
        if (_estado.value.comandoEnCurso != null) return
        trabajoComando = viewModelScope.launch {
            val prefs = repositorioPreferencias.actuales()
            if (!prefs.agenteEjecutarComandos) { avisar("El permiso para ejecutar comandos del agente está desactivado"); return@launch }
            if (_estado.value.propuesta?.comandos?.any { it.comando == comando } != true) return@launch
            val raiz = carpeta() ?: return@launch
            _estado.update { it.copy(comandoEnCurso = comando) }
            val r = runCatching { puente.ejecutarLinea(proyectoId, raiz, comando, "agente", prefs.limiteTerminalSegundos) }
            val texto = r.fold({ (it.salida + it.error).trimEnd().ifEmpty { "(sin salida)" } + if (it.tiempoAgotado) "\nTiempo agotado" else "" }, { "Error: ${it.message}" })
            val codigo = r.getOrNull()?.codigo ?: 1
            _estado.update { it.copy(comandoEnCurso = null, resultadosComandos = it.resultadosComandos + (comando to ResultadoComandoAgente(texto, codigo))) }
            _archivosCambiados.emit(null)
        }
    }

    fun cancelarComando() {
        puente.cancelarLinea()
        trabajoComando?.cancel()
        _estado.update { it.copy(comandoEnCurso = null) }
    }

    fun descartarComando(comando: String) = _estado.update { it.copy(comandosDescartados = it.comandosDescartados + comando) }

    fun enviar(instruccion: String, archivoActivo: String?, textosAbiertos: Map<String, String>) {
        if (instruccion.isBlank() || _estado.value.trabajando) return
        trabajo = viewModelScope.launch {
            val (proveedor, motivo, nombreVisible) = fabrica.obtener()
            if (proveedor == null) {
                _estado.update { it.copy(error = motivo, proveedor = null, modoLocal = false) }
                return@launch
            }
            if (!proveedor.requiereRed) {
                modoLocal.enviar(instruccion, archivoActivo, textosAbiertos, nombreVisible, proveedor)
                return@launch
            }
            val p = proyectoActual() ?: return@launch
            val permisos = fabrica.permisos()
            _estado.update { it.copy(trabajando = true, error = null, proveedor = nombreVisible, modoLocal = false, respuestaParcial = "", escrituraPendiente = null) }
            val archivos = withContext(Dispatchers.IO) {
                proyectos.archivos.listarArchivos(p.carpeta).filter { Lenguaje.desdeNombreArchivo(it) != Lenguaje.TEXTO || it.substringAfterLast('.') in Lenguaje.extensionesEditables }
                    .associateWith { ruta -> textosAbiertos[ruta] ?: runCatching { proyectos.leer(p, ruta) }.getOrDefault("") }
            }
            val contexto = preparadorContexto.prepararAgente(instruccion, archivos, archivoActivo, textosAbiertos, permisos)
            val historial = _estado.value.conversacion.takeLast(6)
            val mensajes = historial + MensajeAgente(MensajeAgente.USUARIO, contexto.mensajeUsuario)
            runCatching {
                proveedor.enviar(
                    SolicitudAsistente(
                        sistema = contexto.sistema,
                        mensajes = mensajes,
                        maxTokens = 16000L,
                        tiempoEsperaSegundos = 240L,
                        rechazarEnMaximoTokens = true
                    )
                ).texto
            }
                .onSuccess { respuesta ->
                    val propuesta = AgenteCodigo.interpretar(respuesta, archivos, permisos) { ruta -> GestorArchivos.validarNombre(ruta.substringAfterLast('/'), esArchivo = true) }
                    _estado.update {
                        it.copy(
                            trabajando = false,
                            conversacion = (historial + MensajeAgente(MensajeAgente.USUARIO, instruccion) + MensajeAgente(MensajeAgente.ASISTENTE, propuesta.resumen)),
                            propuesta = propuesta,
                            resultadosComandos = emptyMap(),
                            comandosDescartados = emptySet(),
                            decisiones = propuesta.cambios.associate { c -> c.ruta to true },
                            incluidos = contexto.incluidos,
                            omitidos = contexto.omitidos
                        )
                    }
                }
                .onFailure { e -> _estado.update { it.copy(trabajando = false, error = e.message ?: "Error del proveedor") } }
        }
    }

    fun compactarManual() {
        if (_estado.value.trabajando || !_estado.value.modoLocal) return
        viewModelScope.launch {
            modoLocal.compactarManual()
        }
    }

    fun cancelar() {
        val trabajoActual = trabajo
        trabajo = null
        trabajoActual?.cancel()
        var cambioLocal = false
        _estado.update { actual ->
            if (actual.trabajando && actual.modoLocal) {
                cambioLocal = true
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
                actual.copy(trabajando = false, respuestaParcial = "")
            }
        }
        if (cambioLocal) {
            viewModelScope.launch { modoLocal.persistir() }
        }
    }

    fun decidir(ruta: String, aceptar: Boolean) = _estado.update { it.copy(decisiones = it.decisiones + (ruta to aceptar)) }

    fun aplicar(bloquesPorRuta: Map<String, Set<Int>> = emptyMap()) {
        val e = _estado.value
        val propuesta = e.propuesta ?: return
        viewModelScope.launch {
            val p = proyectoActual() ?: return@launch
            val aplicados = mutableListOf<String>()
            val errores = mutableListOf<String>()
            propuesta.cambios.filter { e.decisiones[it.ruta] == true }.forEach { c: CambioPropuesto ->
                runCatching {
                    when (c.accion) {
                        AccionCambio.ELIMINAR -> proyectos.eliminar(p, c.ruta)
                        AccionCambio.CREAR -> {
                            val padre = c.ruta.substringBeforeLast('/', "")
                            if (padre.isNotEmpty()) withContext(Dispatchers.IO) { proyectos.archivos.resolver(p.carpeta, padre).mkdirs() }
                            if (proyectos.archivos.existe(p.carpeta, c.ruta)) proyectos.guardar(p, c.ruta, c.nuevo.orEmpty())
                            else proyectos.archivos.crearArchivo(p.carpeta, padre, c.ruta.substringAfterLast('/'), c.nuevo.orEmpty())
                        }
                        AccionCambio.MODIFICAR -> {
                            val bloques = bloquesPorRuta[c.ruta]
                            val final = if (bloques == null) c.nuevo.orEmpty() else Diferencias.aplicarBloques(c.anterior.orEmpty(), c.nuevo.orEmpty(), c.diferencias, bloques)
                            proyectos.guardar(p, c.ruta, final)
                        }
                    }
                    aplicados += c.ruta
                }.onFailure { errores += "${c.ruta}: ${it.message}" }
            }
            avisar(if (errores.isEmpty()) "Se aplicaron ${aplicados.size} cambio(s)" else "Aplicados ${aplicados.size}; errores: ${errores.joinToString("; ")}")
            _estado.update { it.copy(propuesta = null, decisiones = emptyMap()) }
            _archivosCambiados.emit(null)
        }
    }

    fun descartarPropuesta() = _estado.update { it.copy(propuesta = null, decisiones = emptyMap()) }

    fun confirmarEscritura(exito: Boolean, nombreArchivo: String?) {
        var huboCambio = false
        _estado.update { actual ->
            if (actual.escrituraPendiente == null) return@update actual
            huboCambio = true
            val indice = actual.conversacion.lastIndex
            val estadoEscritura = when {
                exito && !nombreArchivo.isNullOrBlank() -> EstadoEscrituraLocal.Escrito(nombreArchivo)
                exito -> EstadoEscrituraLocal.Escrito("archivo")
                else -> EstadoEscrituraLocal.SinArchivo
            }
            val nuevasEscrituras = if (indice >= 0) {
                actual.escriturasLocales + (indice to estadoEscritura)
            } else {
                actual.escriturasLocales
            }
            actual.copy(
                escrituraPendiente = null,
                escriturasLocales = nuevasEscrituras
            )
        }
        if (huboCambio && _estado.value.modoLocal) {
            viewModelScope.launch { modoLocal.persistir() }
        }
    }

    fun marcarEscrituraDeshecha(indice: Int) {
        var huboCambio = false
        _estado.update { actual ->
            if (actual.escriturasLocales[indice] !is EstadoEscrituraLocal.Escrito) return@update actual
            huboCambio = true
            actual.copy(escriturasLocales = actual.escriturasLocales + (indice to EstadoEscrituraLocal.Deshecho))
        }
        if (huboCambio && _estado.value.modoLocal) {
            viewModelScope.launch { modoLocal.persistir() }
        }
    }

    fun nuevaConversacion() {
        trabajo?.cancel()
        val eraLocal = _estado.value.modoLocal
        modoLocal.marcarCargada()
        _estado.update { EstadoAgente() }
        if (eraLocal && almacenConversaciones != null) {
            viewModelScope.launch {
                modoLocal.borrarGuardada()
                refrescarProveedor()
            }
        } else {
            refrescarProveedor()
        }
    }

    companion object {
        const val COMANDO_COMPACTAR = "/compactar"
        const val INTERCAMBIOS_RECIENTES_COMPACTAR = 2
        const val MINIMO_TOKENS_LIBRES_PARA_ENVIAR = 300
        const val AVISO_COMPACTACION_AUTOMATICA = "Se compactó la conversación para seguir"
    }
}
