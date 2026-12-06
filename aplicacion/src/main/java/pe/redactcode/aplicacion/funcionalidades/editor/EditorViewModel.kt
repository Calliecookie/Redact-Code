package pe.redactcode.aplicacion.funcionalidades.editor

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import pe.redactcode.aplicacion.base.base_datos.ProyectoEntidad
import pe.redactcode.aplicacion.base.preferencias.GuardadoAutomatico
import pe.redactcode.aplicacion.base.preferencias.PreferenciasUsuario
import pe.redactcode.aplicacion.base.preferencias.RepositorioPreferencias
import pe.redactcode.aplicacion.datos.RepositorioActividad
import pe.redactcode.aplicacion.datos.RepositorioAprendizaje
import pe.redactcode.aplicacion.datos.RepositorioFragmentos
import pe.redactcode.aplicacion.datos.RepositorioProyectos
import pe.redactcode.aplicacion.datos.ServicioCodigo
import pe.redactcode.aplicacion.navegacion.Editor
import pe.redactcode.nucleo.ide.AnalizadorEstructura
import pe.redactcode.nucleo.ide.Formateador
import pe.redactcode.nucleo.ide.SimboloCodigo
import pe.redactcode.nucleo.mentor.PropuestaCorreccion
import pe.redactcode.nucleo.mentor.TipoSolicitud
import pe.redactcode.nucleo.modelo.Diagnostico
import pe.redactcode.nucleo.modelo.Lenguaje
import javax.inject.Inject

@HiltViewModel
class EditorViewModel @Inject constructor(
    estadoGuardado: SavedStateHandle,
    private val proyectos: RepositorioProyectos,
    servicio: ServicioCodigo,
    private val actividad: RepositorioActividad,
    private val aprendizaje: RepositorioAprendizaje,
    fragmentos: RepositorioFragmentos,
    private val repositorioPreferencias: RepositorioPreferencias
) : ViewModel() {
    private val destino = estadoGuardado.toRoute<Editor>()
    private val proyectoId: Long = destino.proyectoId
    private val rutaInicial: String? = destino.ruta?.takeIf { it.isNotBlank() }

    private val _estado = MutableStateFlow(EstadoEditor())
    val estado: StateFlow<EstadoEditor> = _estado.asStateFlow()

    private val estadosPestana = LinkedHashMap<String, EstadoPestana>()
    private val textosRespaldo = LinkedHashMap<String, String>()

    private val _cursor = MutableStateFlow(PosicionCursor(1, 1, ""))
    val cursor: StateFlow<PosicionCursor> = _cursor.asStateFlow()

    private val _modificadas = MutableStateFlow<Set<String>>(emptySet())
    val modificadas: StateFlow<Set<String>> = _modificadas.asStateFlow()

    val preferencias: StateFlow<PreferenciasUsuario> = repositorioPreferencias.preferencias.stateIn(viewModelScope, SharingStarted.Eagerly, PreferenciasUsuario())

    private val _cambiosExternos = MutableSharedFlow<CambioExterno>(extraBufferCapacity = 64)
    val cambiosExternos: SharedFlow<CambioExterno> = _cambiosExternos.asSharedFlow()
    private var proveedorTexto: ((String) -> String?)? = null
    private var proveedorSeleccion: (() -> String)? = null
    private var verificadorModificada: ((String, String) -> Boolean)? = null
    private var trabajoGuardado: Job? = null
    private var trabajoValidacion: Job? = null
    private var ultimaEdicion = 0L

    private val ejecucion = EjecucionEditor(
        viewModelScope, _estado, preferencias, proyectoId, proyectos, servicio,
        actividad, aprendizaje, ::textoActual, ::estaModificada, ::guardarInterno, ::guardarTodo, ::mensaje
    )

    private val asistencia = AsistenciaEditor(
        viewModelScope, _estado, preferencias, _cambiosExternos, proyectos, servicio, fragmentos,
        ::textoActual, ::textoGuardado, { proveedorTexto != null }, ::alCambiarTexto,
        { proveedorSeleccion?.invoke().orEmpty().ifBlank { _cursor.value.seleccion } }, ::mensaje
    )

    init {
        viewModelScope.launch {
            val proyecto = proyectos.obtener(proyectoId)
            if (proyecto == null) {
                _estado.update { it.copy(cargando = false, error = "El proyecto ya no existe") }
                return@launch
            }
            val archivos = runCatching { proyectos.archivos.listarArchivos(proyecto.carpeta) }.getOrDefault(emptyList())
            _estado.update { it.copy(proyecto = proyecto, archivosProyecto = archivos, cargando = false) }
            repositorioPreferencias.ultimoProyecto(proyecto.id)
            val ruta = rutaInicial ?: archivos.firstOrNull { it == "main.py" || it == "index.html" || it == "app.js" } ?: archivos.firstOrNull()
            if (ruta != null) abrir(ruta)
        }
        viewModelScope.launch {
            while (isActive) {
                delay(30_000)
                if (System.currentTimeMillis() - ultimaEdicion < 120_000) actividad.registrarTiempo(30)
            }
        }
    }

    fun vincularEditor(
        obtenerTexto: (String) -> String?,
        obtenerSeleccion: () -> String,
        verificarModificada: (String, String) -> Boolean
    ) {
        proveedorTexto = obtenerTexto
        proveedorSeleccion = obtenerSeleccion
        verificadorModificada = verificarModificada
    }

    fun desvincularEditor(respaldo: Map<String, String?>) {
        respaldo.forEach { (ruta, texto) ->
            if (texto != null) textosRespaldo[ruta] = texto
        }
        proveedorTexto = null
        proveedorSeleccion = null
        verificadorModificada = null
    }

    fun estadoPestana(ruta: String): EstadoPestana? = estadosPestana[ruta]
    fun estaModificada(ruta: String?): Boolean = ruta != null && ruta in _modificadas.value
    fun hayCambiosSinGuardar(): Boolean = _modificadas.value.isNotEmpty()

    fun descartarCambios() {
        trabajoGuardado?.cancel()
        trabajoGuardado = null
        trabajoValidacion?.cancel()
        trabajoValidacion = null
        textosRespaldo.clear()
        proveedorTexto = null
        proveedorSeleccion = null
        verificadorModificada = null
        estadosPestana.values.forEach { it.actualizarModificada(false) }
        _modificadas.value = emptySet()
    }

    fun textoActual(ruta: String): String =
        proveedorTexto?.invoke(ruta) ?: textosRespaldo[ruta] ?: textoGuardado(ruta)

    fun textoParaVista(ruta: String): String =
        textosRespaldo[ruta] ?: textoGuardado(ruta)

    fun textosAbiertos(): Map<String, String> = _estado.value.pestanas.associate { it.ruta to textoActual(it.ruta) }

    private fun textoGuardado(ruta: String): String =
        estadosPestana[ruta]?.textoGuardado?.value
            ?: _estado.value.pestanas.firstOrNull { it.ruta == ruta }?.textoInicial.orEmpty()

    private fun actualizarSetModificada(ruta: String, modificada: Boolean) {
        estadosPestana[ruta]?.actualizarModificada(modificada)
        val actual = _modificadas.value
        val yaEsta = ruta in actual
        if (modificada && !yaEsta) _modificadas.value = actual + ruta
        else if (!modificada && yaEsta) _modificadas.value = actual - ruta
    }

    fun abrir(ruta: String) {
        val proyecto = _estado.value.proyecto ?: return
        val extension = ruta.substringAfterLast('/').substringAfterLast('.', "").lowercase()
        if (extension.isNotEmpty() && extension !in Lenguaje.extensionesEditables) {
            mensaje("«${ruta.substringAfterLast('/')}» no es un archivo de texto editable")
            return
        }
        if (_estado.value.pestanas.any { it.ruta == ruta }) {
            activar(ruta)
            return
        }
        viewModelScope.launch {
            try {
                val texto = proyectos.leer(proyecto, ruta)
                proyectos.registrarApertura(proyecto, ruta)
                estadosPestana[ruta] = EstadoPestana(ruta, texto)
                textosRespaldo.remove(ruta)
                _cursor.value = PosicionCursor(1, 1, "")
                _estado.update { it.copy(pestanas = it.pestanas + Pestana(ruta, texto), activa = ruta) }
                ejecucion.validarAhora(ruta)
            } catch (e: Exception) {
                mensaje(e.message ?: "No se pudo abrir el archivo")
            }
        }
    }

    fun activar(ruta: String) {
        val anterior = _estado.value.activa
        if (anterior != null && anterior != ruta && preferencias.value.guardadoAutomatico != GuardadoAutomatico.DESACTIVADO) {
            if (estaModificada(anterior)) guardar(anterior, silencioso = true)
        }
        _cursor.value = estadosPestana[ruta]?.cursor?.value ?: PosicionCursor(1, 1, "")
        _estado.update { it.copy(activa = ruta) }
    }

    fun recargarDesdeDisco(rutas: Collection<String>? = null) {
        val proyecto = _estado.value.proyecto ?: return
        viewModelScope.launch {
            val archivos = runCatching { proyectos.archivos.listarArchivos(proyecto.carpeta) }.getOrDefault(emptyList())
            _estado.update { it.copy(archivosProyecto = archivos) }
            var conflictos = 0
            _estado.value.pestanas.filter { rutas == null || it.ruta in rutas }.forEach { p ->
                val modificada = estaModificada(p.ruta)
                if (p.ruta !in archivos) {
                    if (!modificada) cerrarPestana(p.ruta)
                    return@forEach
                }
                val texto = runCatching { proyectos.leer(proyecto, p.ruta) }.getOrNull() ?: return@forEach
                val ep = estadosPestana[p.ruta]
                if (ep != null && !ep.esTextoDistinto(texto)) return@forEach
                if (modificada) { conflictos++; return@forEach }
                ep?.actualizarGuardado(texto)
                textosRespaldo.remove(p.ruta)
                actualizarSetModificada(p.ruta, false)
                _cambiosExternos.emit(CambioExterno(p.ruta, texto, deshacible = false))
                ejecucion.validarAhora(p.ruta)
            }
            if (conflictos > 0) mensaje("$conflictos archivo(s) cambiaron en disco pero tienen cambios sin guardar; se conservó tu versión")
        }
    }

    fun rutaRenombrada(anterior: String, nueva: String) {
        fun mapear(r: String) = when {
            r == anterior -> nueva
            r.startsWith("$anterior/") -> nueva + r.removePrefix(anterior)
            else -> r
        }
        val nuevosEstados = LinkedHashMap<String, EstadoPestana>()
        estadosPestana.forEach { (ruta, ep) ->
            val destinoRuta = mapear(ruta)
            if (destinoRuta == ruta) {
                nuevosEstados[ruta] = ep
            } else {
                val copia = EstadoPestana(destinoRuta, ep.textoGuardado.value).apply {
                    actualizarCursor(ep.cursor.value)
                    actualizarModificada(ep.modificada.value)
                }
                nuevosEstados[destinoRuta] = copia
            }
        }
        estadosPestana.clear()
        estadosPestana.putAll(nuevosEstados)
        val nuevosRespaldos = textosRespaldo.mapKeys { mapear(it.key) }
        textosRespaldo.clear()
        textosRespaldo.putAll(nuevosRespaldos)
        _modificadas.value = _modificadas.value.map(::mapear).toSet()
        _estado.update { e ->
            e.copy(
                pestanas = e.pestanas.map { it.copy(ruta = mapear(it.ruta)) },
                activa = e.activa?.let(::mapear),
                diagnosticos = e.diagnosticos.mapKeys { mapear(it.key) }
            )
        }
        refrescarArchivos()
    }

    fun rutaEliminada(ruta: String): List<String> {
        val afectadas = _estado.value.pestanas.map { it.ruta }.filter { it == ruta || it.startsWith("$ruta/") }
        afectadas.forEach(::cerrarPestana)
        refrescarArchivos()
        return afectadas
    }

    fun formatear(): Boolean = asistencia.formatear()
    val analizadorSimbolos: AnalizadorEstructura get() = asistencia.analizadorSimbolos
    fun simbolosActivos(): List<SimboloCodigo> = asistencia.simbolosActivos()
    suspend fun buscarDefinicion(nombre: String): Triple<String, Int, Int>? = asistencia.buscarDefinicion(nombre)
    fun compararCon(otra: String) = asistencia.compararCon(otra)
    fun compararConGuardado() = asistencia.compararConGuardado()
    fun cerrarComparacion() = asistencia.cerrarComparacion()
    fun abrirPanel(panel: PanelEditor) = ejecucion.abrirPanel(panel)

    fun cerrarPestana(ruta: String) {
        estadosPestana.remove(ruta)
        textosRespaldo.remove(ruta)
        _modificadas.value = _modificadas.value - ruta
        _estado.update { e ->
            val restantes = e.pestanas.filterNot { it.ruta == ruta }
            val nuevaActiva = if (e.activa == ruta) restantes.lastOrNull()?.ruta else e.activa
            if (e.activa == ruta) {
                _cursor.value = nuevaActiva?.let { estadosPestana[it]?.cursor?.value } ?: PosicionCursor(1, 1, "")
            }
            e.copy(pestanas = restantes, activa = nuevaActiva, diagnosticos = e.diagnosticos - ruta)
        }
    }

    fun alCambiarTexto(ruta: String) = registrarCambioTexto(ruta, null)

    fun alCambiarTexto(ruta: String, texto: String) {
        textosRespaldo[ruta] = texto
        registrarCambioTexto(ruta, texto)
    }

    private fun registrarCambioTexto(ruta: String, textoExplicito: String?) {
        ultimaEdicion = System.currentTimeMillis()
        val ep = estadosPestana[ruta]
        if (ep != null) {
            ep.incrementarVersion()
            val modificada = if (textoExplicito != null) {
                ep.esTextoDistinto(textoExplicito)
            } else {
                verificadorModificada?.invoke(ruta, ep.textoGuardado.value)
                    ?: textosRespaldo[ruta]?.let { ep.esTextoDistinto(it) }
                    ?: false
            }
            actualizarSetModificada(ruta, modificada)
        }
        val p = preferencias.value
        if (p.validacionEnVivo) {
            trabajoValidacion?.cancel()
            trabajoValidacion = viewModelScope.launch {
                delay(p.retrasoValidacionMs.toLong())
                ejecucion.validarAhora(ruta)
            }
        }
        if (p.guardadoAutomatico == GuardadoAutomatico.CON_RETRASO) {
            trabajoGuardado?.cancel()
            trabajoGuardado = viewModelScope.launch {
                delay(1500)
                guardar(ruta, silencioso = true)
            }
        }
    }

    fun alMoverCursor(ruta: String, posicion: PosicionCursor) {
        estadosPestana[ruta]?.actualizarCursor(posicion)
        if (_estado.value.activa == ruta || _estado.value.activa == null) _cursor.value = posicion
    }

    fun alMoverCursor(posicion: PosicionCursor) {
        _estado.value.activa?.let { estadosPestana[it]?.actualizarCursor(posicion) }
        _cursor.value = posicion
    }

    fun validar() = ejecucion.validar()

    fun guardar(ruta: String? = _estado.value.activa, silencioso: Boolean = false) {
        val proyecto = _estado.value.proyecto ?: return
        val pestana = _estado.value.pestanas.firstOrNull { it.ruta == ruta } ?: return
        viewModelScope.launch {
            guardarInterno(proyecto, pestana)
            if (!silencioso) mensaje("${pestana.nombre} guardado")
        }
    }

    private suspend fun guardarInterno(proyecto: ProyectoEntidad, pestana: Pestana) {
        var texto = textoActual(pestana.ruta)
        if (preferencias.value.formatearAlGuardar && pestana.lenguaje in setOf(Lenguaje.JSON, Lenguaje.CSS, Lenguaje.HTML)) {
            val r = Formateador.formatear(pestana.lenguaje, texto, preferencias.value.sangriaEspacios)
            if (r.error == null && r.cambiado) {
                texto = r.texto
                textosRespaldo[pestana.ruta] = texto
                _cambiosExternos.emit(CambioExterno(pestana.ruta, texto, deshacible = true))
            }
        }
        try {
            proyectos.guardar(proyecto, pestana.ruta, texto)
            estadosPestana[pestana.ruta]?.actualizarGuardado(texto)
            textosRespaldo.remove(pestana.ruta)
            actualizarSetModificada(pestana.ruta, false)
            actividad.registrarGuardado()
            aprendizaje.registrarDiagnosticos(_estado.value.diagnosticos[pestana.ruta].orEmpty(), "${proyecto.id}:${pestana.ruta}")
        } catch (e: Exception) {
            mensaje(e.message ?: "No se pudo guardar")
        }
    }

    suspend fun guardarTodo() {
        val proyecto = _estado.value.proyecto ?: return
        _estado.value.pestanas.filter { estaModificada(it.ruta) }.forEach { guardarInterno(proyecto, it) }
    }

    fun mostrarPanel(panel: PanelEditor) = ejecucion.mostrarPanel(panel)
    fun cerrarPanel() = ejecucion.cerrarPanel()
    fun cambiarEntrada(texto: String) = ejecucion.cambiarEntrada(texto)
    fun ejecutar() = ejecucion.ejecutar()
    fun ejecutarComoScript() = ejecucion.ejecutarComoScript()
    fun detenerEjecucion() = ejecucion.detenerEjecucion()
    fun abrirVistaPrevia() = ejecucion.abrirVistaPrevia()
    fun recargarVistaPrevia() = ejecucion.recargarVistaPrevia()
    fun agregarConsola(linea: LineaConsola) = ejecucion.agregarConsola(linea)
    fun revisar() = asistencia.revisar()
    fun propuesta(diagnostico: Diagnostico): PropuestaCorreccion? = asistencia.propuesta(diagnostico)
    fun aplicarPropuesta(propuesta: PropuestaCorreccion): String? = asistencia.aplicarPropuesta(propuesta)
    fun prepararMentor(tipo: TipoSolicitud, diagnostico: Diagnostico? = null) = asistencia.prepararMentor(tipo, diagnostico)
    fun guardarFragmento(titulo: String, etiquetas: String) = asistencia.guardarFragmento(titulo, etiquetas)

    fun refrescarArchivos() {
        val proyecto = _estado.value.proyecto ?: return
        viewModelScope.launch {
            val archivos = runCatching { proyectos.archivos.listarArchivos(proyecto.carpeta) }.getOrDefault(emptyList())
            _estado.update { it.copy(archivosProyecto = archivos) }
        }
    }

    fun crearArchivo(nombre: String) {
        val proyecto = _estado.value.proyecto ?: return
        viewModelScope.launch {
            runCatching { proyectos.crearArchivo(proyecto, "", nombre) }
                .onSuccess { ruta -> refrescarArchivos(); abrir(ruta) }
                .onFailure { mensaje(it.message ?: "No se pudo crear el archivo") }
        }
    }

    fun mensaje(texto: String?) = _estado.update { it.copy(mensaje = texto) }
    fun carpetaRaiz(): java.io.File = proyectos.archivos.raiz
}
