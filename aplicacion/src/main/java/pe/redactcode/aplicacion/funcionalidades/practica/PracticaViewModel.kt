package pe.redactcode.aplicacion.funcionalidades.practica

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import pe.redactcode.aplicacion.base.base_datos.IntentoRetoEntidad
import pe.redactcode.aplicacion.datos.RepositorioRetos
import pe.redactcode.aplicacion.datos.RetoConEstado
import pe.redactcode.nucleo.modelo.CategoriaConcepto
import pe.redactcode.nucleo.modelo.Lenguaje
import pe.redactcode.nucleo.retos.Dificultad
import javax.inject.Inject

val categoriasPractica = listOf(
    CategoriaConcepto.FUNDAMENTOS, CategoriaConcepto.VARIABLES, CategoriaConcepto.CONDICIONALES, CategoriaConcepto.BUCLES,
    CategoriaConcepto.FUNCIONES, CategoriaConcepto.LISTAS, CategoriaConcepto.CADENAS, CategoriaConcepto.OBJETOS,
    CategoriaConcepto.ALGORITMOS, CategoriaConcepto.ESTRUCTURAS_DATOS
)

data class FiltrosRetos(val categoria: CategoriaConcepto? = null, val dificultad: Dificultad? = null, val lenguaje: Lenguaje? = null, val soloPendientes: Boolean = false)

@HiltViewModel
class PracticaViewModel @Inject constructor(
    private val repositorio: RepositorioRetos,
    @ApplicationContext private val contexto: Context
) : ViewModel() {
    val filtros = MutableStateFlow(FiltrosRetos())
    val retos: StateFlow<List<RetoConEstado>?> = combine(repositorio.retos, filtros) { lista, f ->
        lista.filter { r ->
            (f.categoria == null || r.definicion.categoria == f.categoria) &&
                (f.dificultad == null || r.definicion.dificultad == f.dificultad) &&
                (f.lenguaje == null || r.definicion.lenguaje == f.lenguaje) &&
                (!f.soloPendientes || !r.entidad.resuelto)
        }.sortedWith(compareBy({ it.definicion.dificultad.orden }, { categoriasPractica.indexOf(it.definicion.categoria) }))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val totales: StateFlow<Pair<Int, Int>> = repositorio.retos.combine(filtros) { l, _ -> l.count { it.entidad.resuelto } to l.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0 to 0)
    val titulosRetos: StateFlow<Map<String, String>> = repositorio.retos
        .map { lista -> lista.associate { it.definicion.id to it.definicion.titulo } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())
    val historial: StateFlow<List<IntentoRetoEntidad>> = repositorio.historial.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val mensaje = MutableStateFlow<String?>(null)

    fun importar(uri: android.net.Uri) {
        viewModelScope.launch {
            val resultado = runCatching {
                val texto = withContext(Dispatchers.IO) {
                    contexto.contentResolver.openInputStream(uri)?.use { flujo ->
                        val bytes = flujo.readBytes()
                        require(bytes.size <= 2 * 1024 * 1024) { "El archivo supera 2 MB" }
                        String(bytes, Charsets.UTF_8)
                    } ?: error("No se pudo leer el archivo")
                }
                repositorio.importar(texto)
            }
            mensaje.value = resultado.fold(
                { r -> "Se importaron ${r.retos.size} retos" + if (r.errores.isNotEmpty()) ". Avisos: ${r.errores.take(2).joinToString("; ")}" else "" },
                { it.message ?: "No se pudo importar" }
            )
        }
    }
}
