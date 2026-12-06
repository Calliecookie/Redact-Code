package pe.redactcode.aplicacion.funcionalidades.ajustes

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import pe.redactcode.aplicacion.base.archivos.GestorArchivos
import pe.redactcode.aplicacion.base.base_datos.BaseDatosRedactCode
import pe.redactcode.aplicacion.base.base_datos.PerfilEntidad
import pe.redactcode.aplicacion.base.preferencias.PreferenciasUsuario
import pe.redactcode.aplicacion.base.preferencias.ProveedorAgenteTipo
import pe.redactcode.aplicacion.base.preferencias.RepositorioPreferencias
import pe.redactcode.aplicacion.base.seguridad.AlmacenCredenciales
import pe.redactcode.aplicacion.base.seguridad.AutenticadorBiometrico
import pe.redactcode.aplicacion.base.seguridad.GestorPin
import pe.redactcode.aplicacion.datos.GestorCopiasSeguridad
import pe.redactcode.aplicacion.datos.RepositorioExtensiones
import pe.redactcode.aplicacion.datos.RepositorioPerfil
import pe.redactcode.aplicacion.datos.ServicioCodigo
import pe.redactcode.aplicacion.trabajos.TrabajadorRecordatorioRepaso
import pe.redactcode.nucleo.modelo.NivelExperiencia
import javax.inject.Inject

@HiltViewModel
class AjustesViewModel @Inject constructor(
    @ApplicationContext private val contexto: Context,
    val repositorio: RepositorioPreferencias,
    private val perfiles: RepositorioPerfil,
    private val pin: GestorPin,
    val biometria: AutenticadorBiometrico,
    private val credenciales: AlmacenCredenciales,
    private val copias: GestorCopiasSeguridad,
    private val baseDatos: BaseDatosRedactCode,
    private val archivos: GestorArchivos,
    private val servicio: ServicioCodigo,
    val extensiones: RepositorioExtensiones,
    private val puenteTerminal: pe.redactcode.aplicacion.funcionalidades.terminal.ServicioPuenteTerminal
) : ViewModel() {
    val registroComandos = MutableStateFlow<List<pe.redactcode.nucleo.terminal.EntradaRegistro>>(emptyList())

    fun cargarRegistro() {
        viewModelScope.launch { registroComandos.value = withContext(kotlinx.coroutines.Dispatchers.IO) { puenteTerminal.registro.leer(40) } }
    }

    fun borrarRegistro() {
        viewModelScope.launch { withContext(kotlinx.coroutines.Dispatchers.IO) { puenteTerminal.registro.borrar() }; registroComandos.value = emptyList() }
    }

    val preferencias: StateFlow<PreferenciasUsuario> = repositorio.preferencias.stateIn(viewModelScope, SharingStarted.Eagerly, PreferenciasUsuario())
    val perfil: StateFlow<PerfilEntidad?> = perfiles.perfil.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val mensaje = MutableStateFlow<String?>(null)
    val tieneClaveIA = MutableStateFlow(false)
    val tieneClaveCompatible = MutableStateFlow(false)
    val versionPython = MutableStateFlow("cargando…")

    init {
        viewModelScope.launch {
            tieneClaveIA.value = credenciales.leer(AlmacenCredenciales.CLAVE_IA) != null
            tieneClaveCompatible.value = credenciales.leer(AlmacenCredenciales.CLAVE_COMPATIBLE) != null
        }
        viewModelScope.launch { versionPython.value = runCatching { servicio.python.version() }.getOrElse { "no disponible" } }
    }

    val motorJavaScript: String get() = servicio.javaScript.nombreMotorEjecucion

    fun cambiar(bloque: suspend RepositorioPreferencias.() -> Unit) = viewModelScope.launch { repositorio.bloque() }

    fun actualizarPerfil(nombre: String? = null, nivel: NivelExperiencia? = null) {
        val p = perfil.value ?: return
        viewModelScope.launch { perfiles.actualizar(p.copy(nombre = nombre?.take(40) ?: p.nombre, nivel = nivel?.name ?: p.nivel)) }
    }

    val tienePin: Boolean get() = pin.tienePin

    suspend fun establecerPin(valor: String, pinActual: String = ""): Boolean {
        if (!pin.esPinValido(valor)) {
            mensaje.value = "El PIN debe tener entre 4 y 8 dígitos"
            return false
        }
        if (pin.tienePin && !pin.verificar(pinActual)) return false
        return runCatching {
            pin.establecer(valor)
            repositorio.bloqueoPin(true)
        }.onSuccess {
            mensaje.value = "PIN actualizado"
        }.onFailure {
            mensaje.value = it.message
        }.isSuccess
    }

    suspend fun quitarPin(pinActual: String): Boolean {
        if (!pin.verificar(pinActual)) return false
        pin.eliminar()
        repositorio.bloqueoPin(false)
        repositorio.bloqueoBiometrico(false)
        repositorio.bloquearAlSalir(false)
        mensaje.value = "Bloqueo desactivado"
        return true
    }

    suspend fun consultarSegundosBloqueo(): Long = pin.consultarSegundosBloqueo()

    fun pinValido(v: String) = pin.esPinValido(v)

    fun recordatorios(activo: Boolean, hora: Int) = viewModelScope.launch {
        repositorio.recordatoriosRepaso(activo)
        repositorio.horaRecordatorio(hora)
        if (activo) TrabajadorRecordatorioRepaso.programar(contexto, hora) else TrabajadorRecordatorioRepaso.cancelar(contexto)
    }

    fun guardarClave(clave: String, valor: String) = viewModelScope.launch {
        credenciales.guardar(clave, valor.trim())
        if (clave == AlmacenCredenciales.CLAVE_IA) tieneClaveIA.value = true else tieneClaveCompatible.value = true
        mensaje.value = "Clave guardada de forma cifrada"
    }

    fun eliminarClaveIA() = viewModelScope.launch {
        credenciales.eliminar(AlmacenCredenciales.CLAVE_IA)
        repositorio.proveedorIA(PreferenciasUsuario.PROVEEDOR_IA_LOCAL)
        if (preferencias.value.proveedorAgente == ProveedorAgenteTipo.ANTHROPIC) repositorio.consentimientoIA(false)
        tieneClaveIA.value = false
    }

    fun eliminarClaveCompatible() = viewModelScope.launch {
        credenciales.eliminar(AlmacenCredenciales.CLAVE_COMPATIBLE)
        tieneClaveCompatible.value = false
    }

    fun exportar(uri: android.net.Uri) = viewModelScope.launch {
        mensaje.value = runCatching { copias.exportar(uri) }.fold({ "Copia creada: ${it.proyectos} proyectos, ${it.archivos} archivos, ${it.fragmentos} fragmentos" }, { "No se pudo exportar: ${it.message}" })
    }

    fun importar(uri: android.net.Uri) = viewModelScope.launch {
        mensaje.value = runCatching { copias.importar(uri) }.fold({ "Restaurados ${it.proyectos} proyectos y ${it.fragmentos} fragmentos" }, { "No se pudo importar: ${it.message}" })
    }

    fun restablecerAjustes() = viewModelScope.launch {
        repositorio.restablecerAjustes()
        mensaje.value = "Ajustes restablecidos a sus valores iniciales"
    }

    fun borrarTodo(alTerminar: () -> Unit) = viewModelScope.launch {
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            baseDatos.clearAllTables()
            archivos.raiz.deleteRecursively()
        }
        credenciales.eliminarTodo()
        repositorio.restablecer()
        TrabajadorRecordatorioRepaso.cancelar(contexto)
        alTerminar()
    }
}
