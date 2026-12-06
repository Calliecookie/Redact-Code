package pe.redactcode.aplicacion.funcionalidades.terminal

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import pe.redactcode.aplicacion.base.preferencias.PreferenciasUsuario
import pe.redactcode.aplicacion.base.preferencias.RepositorioPreferencias
import pe.redactcode.aplicacion.datos.RepositorioProyectos
import pe.redactcode.aplicacion.datos.ServicioCodigo
import pe.redactcode.aplicacion.funcionalidades.espacio.ViewModelProyecto
import pe.redactcode.nucleo.ide.ComandoInterno
import pe.redactcode.nucleo.ide.ResultadoComando
import pe.redactcode.nucleo.ide.TerminalLocal
import pe.redactcode.nucleo.modelo.EstadoEjecucion
import pe.redactcode.nucleo.modelo.Lenguaje
import java.io.File
import javax.inject.Inject

enum class TipoLineaTerminal { COMANDO, SALIDA, ERROR, INFO }

data class LineaTerminal(val texto: String, val tipo: TipoLineaTerminal)

data class EstadoTerminal(
    val lineas: List<LineaTerminal> = emptyList(),
    val ruta: String = "~",
    val ejecutando: Boolean = false,
    val consola: List<LineaTerminal> = emptyList(),
    val lenguajeConsola: Lenguaje = Lenguaje.JAVASCRIPT,
    val evaluando: Boolean = false
)

@HiltViewModel
class TerminalViewModel @Inject constructor(
    estadoGuardado: SavedStateHandle,
    proyectos: RepositorioProyectos,
    private val servicio: ServicioCodigo,
    private val repositorioPreferencias: RepositorioPreferencias,
    private val gestorSesiones: GestorSesionesTerminal
) : ViewModelProyecto(estadoGuardado, proyectos) {
    val sesionesPty = gestorSesiones.sesiones(proyectoId)

    private var creandoSesion = false

    fun asegurarSesion() {
        if (!creandoSesion && gestorSesiones.sesiones(proyectoId).value.isEmpty()) nuevaSesion()
    }

    fun nuevaSesion() {
        creandoSesion = true
        viewModelScope.launch {
            try {
                val raiz = carpeta() ?: return@launch
                if (gestorSesiones.crear(proyectoId, raiz) == null) avisar("Se alcanzó el límite de sesiones de terminal")
            } finally {
                creandoSesion = false
            }
        }
    }

    fun cerrarSesion(id: Int) {
        gestorSesiones.cerrar(proyectoId, id)
    }

    private val _estado = MutableStateFlow(EstadoTerminal())
    val estado: StateFlow<EstadoTerminal> = _estado.asStateFlow()
    val preferencias: StateFlow<PreferenciasUsuario> = repositorioPreferencias.preferencias.stateIn(viewModelScope, SharingStarted.Eagerly, PreferenciasUsuario())
    private var terminal: TerminalLocal? = null
    private val entradasJs = ArrayDeque<String>()
    private var indiceHistorial = -1

    private suspend fun terminal(): TerminalLocal? {
        terminal?.let { return it }
        val raiz = carpeta() ?: return null
        val internos = mapOf(
            "python" to ComandoInterno { args, dir -> ejecutarArchivo(args, dir, Lenguaje.PYTHON) },
            "python3" to ComandoInterno { args, dir -> ejecutarArchivo(args, dir, Lenguaje.PYTHON) },
            "node" to ComandoInterno { args, dir -> ejecutarArchivo(args, dir, Lenguaje.JAVASCRIPT) }
        )
        return TerminalLocal(raiz, internos = internos).also {
            terminal = it
            _estado.update { e -> e.copy(lineas = listOf(LineaTerminal("Terminal de Redact Code · escribe help para ver los comandos", TipoLineaTerminal.INFO))) }
        }
    }

    private suspend fun ejecutarArchivo(args: List<String>, dir: File, lenguaje: Lenguaje): ResultadoComando {
        val nombre = args.firstOrNull() ?: return ResultadoComando("", "Uso: ${if (lenguaje == Lenguaje.PYTHON) "python" else "node"} archivo\n", 2)
        val raiz = carpeta() ?: return ResultadoComando("", "Proyecto no disponible\n", 1)
        val archivo = File(dir, nombre).canonicalFile
        if (!archivo.path.startsWith(raiz.canonicalPath)) return ResultadoComando("", "El archivo está fuera del proyecto\n", 1)
        if (!archivo.isFile) return ResultadoComando("", "No existe el archivo $nombre\n", 1)
        val codigo = withContext(Dispatchers.IO) { archivo.readText() }
        val limite = repositorioPreferencias.actuales().limiteEjecucionSegundos
        val r = if (lenguaje == Lenguaje.PYTHON) { servicio.python.usarEntorno(proyectoId); servicio.ejecutarPython(codigo, "", limite) } else servicio.ejecutarJavaScript(codigo, limite)
        val salida = r.salida.let { if (it.isEmpty() || it.endsWith("\n")) it else "$it\n" }
        val errores = r.errores.let { if (it.isEmpty() || it.endsWith("\n")) it else "$it\n" }
        return ResultadoComando(salida, errores, if (r.estado == EstadoEjecucion.EXITO) 0 else 1)
    }

    fun iniciar() = viewModelScope.launch { val t = terminal(); _estado.update { it.copy(ruta = t?.rutaVisible ?: "~") } }

    fun ejecutar(linea: String) {
        if (linea.isBlank() || _estado.value.ejecutando) return
        viewModelScope.launch {
            val t = terminal() ?: return@launch
            indiceHistorial = -1
            _estado.update { it.copy(ejecutando = true, lineas = it.lineas + LineaTerminal("${t.rutaVisible} $ $linea", TipoLineaTerminal.COMANDO)) }
            val r = t.ejecutar(linea, repositorioPreferencias.actuales().limiteTerminalSegundos)
            _estado.update { e ->
                val nuevas = if (r.limpiar) emptyList() else buildList {
                    addAll(e.lineas)
                    r.salida.trimEnd('\n').takeIf { it.isNotEmpty() }?.let { add(LineaTerminal(it, TipoLineaTerminal.SALIDA)) }
                    r.error.trimEnd('\n').takeIf { it.isNotEmpty() }?.let { add(LineaTerminal(it, TipoLineaTerminal.ERROR)) }
                    if (r.codigo != 0 && r.error.isEmpty()) add(LineaTerminal("Código de salida ${r.codigo}", TipoLineaTerminal.INFO))
                }
                e.copy(lineas = nuevas.takeLast(2000), ejecutando = false, ruta = t.rutaVisible)
            }
            if (linea.trim().split(' ').firstOrNull() in setOf("touch", "rm", "mv", "cp", "mkdir", "rmdir", "echo", "sed", "tee", "python", "node")) _archivosCambiados.emit(null)
        }
    }

    fun cancelar() { terminal?.cancelar() }

    fun historial(arriba: Boolean): String? {
        val h = terminal?.historial ?: return null
        if (h.isEmpty()) return null
        indiceHistorial = if (arriba) (if (indiceHistorial < 0) h.lastIndex else (indiceHistorial - 1).coerceAtLeast(0)) else (indiceHistorial + 1).takeIf { it <= h.lastIndex } ?: -1
        return if (indiceHistorial < 0) "" else h[indiceHistorial]
    }

    fun autocompletar(linea: String): String? {
        val opciones = terminal?.autocompletar(linea).orEmpty()
        if (opciones.size != 1) {
            if (opciones.size > 1) _estado.update { it.copy(lineas = it.lineas + LineaTerminal(opciones.joinToString("   "), TipoLineaTerminal.INFO)) }
            return null
        }
        val partes = TerminalLocal.dividir(linea)
        val base = if (linea.endsWith(" ")) linea else linea.dropLast(partes.lastOrNull()?.length ?: 0)
        return base + opciones.first()
    }

    fun limpiar() = _estado.update { it.copy(lineas = emptyList()) }

    fun lenguajeConsola(l: Lenguaje) = _estado.update { it.copy(lenguajeConsola = l) }

    fun evaluar(entrada: String) {
        if (entrada.isBlank() || _estado.value.evaluando) return
        val lenguaje = _estado.value.lenguajeConsola
        viewModelScope.launch {
            _estado.update { it.copy(evaluando = true, consola = it.consola + LineaTerminal((if (lenguaje == Lenguaje.PYTHON) ">>> " else "> ") + entrada, TipoLineaTerminal.COMANDO)) }
            val limite = repositorioPreferencias.actuales().limiteEjecucionSegundos
            val r = if (lenguaje == Lenguaje.PYTHON) { servicio.python.usarEntorno(proyectoId); servicio.python.consola(entrada, limite) } else {
                val previo = entradasJs.joinToString("\n")
                val programa = "var __l=console.log,__e=console.error,__w=console.warn,__i=console.info;" +
                    "console.log=console.error=console.warn=console.info=function(){};\n" + previo +
                    "\nconsole.log=__l;console.error=__e;console.warn=__w;console.info=__i;\n" +
                    "var __r=eval(${pe.redactcode.nucleo.javascript.ArnesJavaScript.literal(entrada)});if(__r!==undefined)console.log(__r);"
                servicio.ejecutarJavaScript(programa, limite).also { if (it.estado == EstadoEjecucion.EXITO) { entradasJs.addLast(entrada); while (entradasJs.size > 100) entradasJs.removeFirst() } }
            }
            _estado.update { e ->
                val nuevas = buildList {
                    addAll(e.consola)
                    r.salida.trimEnd('\n').takeIf { it.isNotEmpty() }?.let { add(LineaTerminal(it, TipoLineaTerminal.SALIDA)) }
                    r.errores.trimEnd('\n').takeIf { it.isNotEmpty() }?.let { add(LineaTerminal(it, TipoLineaTerminal.ERROR)) }
                }
                e.copy(consola = nuevas.takeLast(1000), evaluando = false)
            }
        }
    }

    fun reiniciarConsola() {
        viewModelScope.launch {
            entradasJs.clear()
            runCatching { servicio.python.reiniciarConsola() }
            _estado.update { it.copy(consola = listOf(LineaTerminal("Sesión reiniciada", TipoLineaTerminal.INFO))) }
        }
    }
}
