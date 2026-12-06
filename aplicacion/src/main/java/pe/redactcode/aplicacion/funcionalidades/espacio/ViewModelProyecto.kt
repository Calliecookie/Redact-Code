package pe.redactcode.aplicacion.funcionalidades.espacio

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.navigation.toRoute
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import pe.redactcode.aplicacion.base.base_datos.ProyectoEntidad
import pe.redactcode.aplicacion.datos.RepositorioProyectos
import pe.redactcode.aplicacion.navegacion.Editor
import java.io.File

abstract class ViewModelProyecto(
    estadoGuardado: SavedStateHandle,
    protected val proyectos: RepositorioProyectos
) : ViewModel() {
    protected val proyectoId: Long = estadoGuardado.toRoute<Editor>().proyectoId
    protected var proyecto: ProyectoEntidad? = null
    protected val _mensajes = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val mensajes: SharedFlow<String> = _mensajes.asSharedFlow()
    protected val _archivosCambiados = MutableSharedFlow<List<String>?>(extraBufferCapacity = 16)
    val archivosCambiados: SharedFlow<List<String>?> = _archivosCambiados.asSharedFlow()

    protected suspend fun proyectoActual(): ProyectoEntidad? = proyecto ?: proyectos.obtener(proyectoId).also { proyecto = it }

    protected suspend fun carpeta(): File? = proyectoActual()?.let { proyectos.archivos.carpetaProyecto(it.carpeta) }

    protected fun avisar(texto: String?) { texto?.let { _mensajes.tryEmit(it) } }
}
