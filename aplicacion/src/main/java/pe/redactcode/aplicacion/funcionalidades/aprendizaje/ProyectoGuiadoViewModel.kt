package pe.redactcode.aplicacion.funcionalidades.aprendizaje

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import pe.redactcode.aplicacion.base.base_datos.ProyectoEntidad
import pe.redactcode.aplicacion.datos.RepositorioProyectos
import pe.redactcode.aplicacion.datos.ServicioCodigo
import pe.redactcode.aplicacion.navegacion.Guiado
import pe.redactcode.nucleo.proyectos.CatalogoProyectosGuiados
import pe.redactcode.nucleo.proyectos.ProyectoGuiado
import pe.redactcode.nucleo.proyectos.ResultadoPaso
import pe.redactcode.nucleo.proyectos.VerificadorProyecto
import javax.inject.Inject

@HiltViewModel
class ProyectoGuiadoViewModel @Inject constructor(
    estadoGuardado: SavedStateHandle,
    private val proyectos: RepositorioProyectos,
    private val servicio: ServicioCodigo
) : ViewModel() {
    val guiado: ProyectoGuiado = checkNotNull(CatalogoProyectosGuiados.buscar(estadoGuardado.toRoute<Guiado>().guiadoId))
    val proyecto = MutableStateFlow<ProyectoEntidad?>(null)
    val resultados = MutableStateFlow<Map<Int, ResultadoPaso>>(emptyMap())
    val verificando = MutableStateFlow<Int?>(null)
    val mensaje = MutableStateFlow<String?>(null)

    init {
        viewModelScope.launch { proyecto.value = proyectos.proyectoDeGuiado(guiado.id) }
    }

    fun iniciar(alListo: (Long) -> Unit) {
        viewModelScope.launch {
            runCatching { proyectos.crearDesdeGuiado(guiado) }
                .onSuccess { id -> proyecto.value = proyectos.obtener(id); alListo(id) }
                .onFailure { mensaje.value = it.message }
        }
    }

    fun verificar(indice: Int) {
        val p = proyecto.value ?: return
        viewModelScope.launch {
            verificando.value = indice
            val verificador = VerificadorProyecto(servicio.ejecutoresPruebas) { ruta -> runCatching { proyectos.leer(p, ruta) }.getOrNull() }
            val resultado = verificador.verificar(guiado.pasos[indice])
            resultados.value = resultados.value + (indice to resultado)
            if (resultado.aprobado && p.pasoActual <= indice) {
                val actualizado = p.copy(pasoActual = indice + 1)
                proyectos.actualizar(actualizado)
                proyecto.value = actualizado
                mensaje.value = if (indice + 1 >= guiado.pasos.size) "¡Proyecto completado!" else "Paso completado"
            }
            verificando.value = null
        }
    }
}
