package pe.redactcode.aplicacion.funcionalidades.github

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import pe.redactcode.aplicacion.base.base_datos.ProyectoEntidad
import pe.redactcode.aplicacion.datos.RepositorioGitHub
import pe.redactcode.aplicacion.datos.RepositorioProyectos
import pe.redactcode.aplicacion.navegacion.Publicar
import javax.inject.Inject

@HiltViewModel
class PublicarGitHubViewModel @Inject constructor(
    estadoGuardado: SavedStateHandle,
    private val github: RepositorioGitHub,
    private val proyectos: RepositorioProyectos
) : ViewModel() {
    private val destino = estadoGuardado.toRoute<Publicar>()
    private val proyectoId: Long = destino.proyectoId
    val ruta: String = destino.ruta
    val proyecto = MutableStateFlow<ProyectoEntidad?>(null)
    val repositorio = MutableStateFlow("")
    val rama = MutableStateFlow("main")
    val mensajeCommit = MutableStateFlow("Actualiza ${ruta.substringAfterLast('/')} desde Redact Code")
    val estado = MutableStateFlow<String?>(null)
    val publicando = MutableStateFlow(false)
    val conectado = MutableStateFlow(false)

    init {
        viewModelScope.launch {
            github.cargarEstado()
            conectado.value = github.usuario.value != null
            val p = proyectos.obtener(proyectoId)
            proyecto.value = p
            p?.githubRepositorio?.let { repositorio.value = it }
            p?.githubRama?.let { rama.value = it }
            if (p?.githubRepositorio == null) github.usuario.value?.let { repositorio.value = "$it/" }
        }
    }

    fun publicar() {
        val p = proyecto.value ?: return
        viewModelScope.launch {
            publicando.value = true
            estado.value = runCatching { github.publicar(p, ruta, mensajeCommit.value, repositorio.value.trim(), rama.value.trim()) }
                .fold({ "Commit ${it.commit.sha.take(7)} publicado en ${repositorio.value}@${rama.value}" }, { "Error: ${it.message}" })
            publicando.value = false
        }
    }
}
