package pe.redactcode.aplicacion.navegacion

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import pe.redactcode.aplicacion.base.preferencias.RepositorioPreferencias
import pe.redactcode.aplicacion.datos.RepositorioProyectos
import javax.inject.Inject

@HiltViewModel
class ArranqueViewModel @Inject constructor(private val preferencias: RepositorioPreferencias, private val proyectos: RepositorioProyectos) : ViewModel() {
    suspend fun ultimoProyecto(): Long? {
        val p = preferencias.actuales()
        return p.ultimoProyectoId.takeIf { p.abrirUltimoProyecto && it > 0 && proyectos.obtener(it) != null }
    }
}
