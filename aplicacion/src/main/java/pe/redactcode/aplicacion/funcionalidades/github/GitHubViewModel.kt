package pe.redactcode.aplicacion.funcionalidades.github

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pe.redactcode.aplicacion.datos.RepositorioGitHub
import pe.redactcode.nucleo.github.EntradaContenido
import pe.redactcode.nucleo.github.RamaGitHub
import pe.redactcode.nucleo.github.RepositorioGitHub as RepoGitHub
import javax.inject.Inject

data class EstadoGitHub(
    val usuario: String? = null,
    val cargando: Boolean = false,
    val repositorios: List<RepoGitHub> = emptyList(),
    val repositorio: RepoGitHub? = null,
    val ramas: List<RamaGitHub> = emptyList(),
    val rama: String? = null,
    val ruta: String = "",
    val contenido: List<EntradaContenido> = emptyList(),
    val seleccionados: Set<String> = emptySet(),
    val mensaje: String? = null,
    val error: String? = null
)

@HiltViewModel
class GitHubViewModel @Inject constructor(private val repositorio: RepositorioGitHub) : ViewModel() {
    val estado = MutableStateFlow(EstadoGitHub())

    init {
        viewModelScope.launch {
            repositorio.cargarEstado()
            estado.update { it.copy(usuario = repositorio.usuario.value) }
            if (repositorio.usuario.value != null) cargarRepositorios()
        }
    }

    private fun ejecutar(bloque: suspend () -> Unit) {
        viewModelScope.launch {
            estado.update { it.copy(cargando = true, error = null) }
            try { bloque() } catch (e: Exception) { estado.update { it.copy(error = e.message ?: "Error de GitHub") } }
            estado.update { it.copy(cargando = false) }
        }
    }

    fun conectar(token: String) = ejecutar {
        val usuario = repositorio.conectar(token)
        estado.update { it.copy(usuario = usuario) }
        cargarRepositorios()
    }

    fun desconectar() = ejecutar {
        repositorio.desconectar()
        estado.value = EstadoGitHub()
    }

    fun cargarRepositorios() = ejecutar { estado.update { it.copy(repositorios = repositorio.repositorios()) } }

    fun elegirRepositorio(repo: RepoGitHub) = ejecutar {
        val ramas = repositorio.ramas(repo)
        val rama = repo.ramaPrincipal.takeIf { r -> ramas.any { it.name == r } } ?: ramas.firstOrNull()?.name ?: repo.ramaPrincipal
        estado.update { it.copy(repositorio = repo, ramas = ramas, rama = rama, ruta = "", seleccionados = emptySet()) }
        listar("")
    }

    fun elegirRama(rama: String) = ejecutar {
        estado.update { it.copy(rama = rama, ruta = "", seleccionados = emptySet()) }
        listar("")
    }

    fun navegar(ruta: String) = ejecutar { listar(ruta) }

    private suspend fun listar(ruta: String) {
        val e = estado.value
        val repo = e.repositorio ?: return
        val contenido = repositorio.listar(repo, ruta, e.rama ?: repo.ramaPrincipal)
        estado.update { it.copy(ruta = ruta, contenido = contenido) }
    }

    fun alternar(ruta: String) = estado.update { it.copy(seleccionados = if (ruta in it.seleccionados) it.seleccionados - ruta else it.seleccionados + ruta) }

    fun volverRepositorios() = estado.update { it.copy(repositorio = null, contenido = emptyList(), seleccionados = emptySet()) }

    fun clonar(alAbrir: (Long) -> Unit) = ejecutar {
        val e = estado.value
        val repo = e.repositorio ?: return@ejecutar
        val id = repositorio.clonar(repo, e.rama ?: repo.ramaPrincipal)
        estado.update { it.copy(mensaje = "Repositorio clonado. Sincroniza desde Control de código en el editor.") }
        alAbrir(id)
    }

    fun descargar(alAbrir: (Long) -> Unit) = ejecutar {
        val e = estado.value
        val repo = e.repositorio ?: return@ejecutar
        val id = repositorio.descargarEnProyecto(repo, e.rama ?: repo.ramaPrincipal, e.seleccionados.toList(), null)
        estado.update { it.copy(seleccionados = emptySet(), mensaje = "Archivos descargados en un proyecto local") }
        alAbrir(id)
    }
}
