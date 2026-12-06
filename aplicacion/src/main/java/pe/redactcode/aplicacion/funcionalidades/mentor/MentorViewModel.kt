package pe.redactcode.aplicacion.funcionalidades.mentor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pe.redactcode.aplicacion.datos.RepositorioAprendizaje
import pe.redactcode.aplicacion.datos.ServicioCodigo
import pe.redactcode.nucleo.mentor.RespuestaMentor
import pe.redactcode.nucleo.mentor.SolicitudMentor
import pe.redactcode.nucleo.mentor.TipoSolicitud
import pe.redactcode.nucleo.modelo.CategoriaConcepto
import pe.redactcode.nucleo.modelo.Diagnostico
import pe.redactcode.nucleo.modelo.Lenguaje
import pe.redactcode.nucleo.revision.Hallazgo
import javax.inject.Inject

data class EstadoMentor(
    val tipo: TipoSolicitud = TipoSolicitud.EXPLICAR_CODIGO,
    val lenguaje: Lenguaje = Lenguaje.PYTHON,
    val codigo: String = "",
    val pregunta: String = "",
    val concepto: CategoriaConcepto = CategoriaConcepto.VARIABLES,
    val diagnostico: Diagnostico? = null,
    val hallazgos: List<Hallazgo> = emptyList(),
    val cargando: Boolean = false,
    val respuesta: RespuestaMentor? = null,
    val error: String? = null
)

@HiltViewModel
class MentorViewModel @Inject constructor(
    private val servicio: ServicioCodigo,
    private val aprendizaje: RepositorioAprendizaje
) : ViewModel() {
    val estado = MutableStateFlow(EstadoMentor())

    init {
        SolicitudMentorCompartida.tomar()?.let { p ->
            estado.value = EstadoMentor(tipo = p.tipo, lenguaje = p.lenguaje, codigo = p.codigo, diagnostico = p.diagnostico, hallazgos = p.hallazgos)
            consultar()
        }
    }

    fun tipo(t: TipoSolicitud) = estado.update { it.copy(tipo = t, respuesta = null) }
    fun lenguaje(l: Lenguaje) = estado.update { it.copy(lenguaje = l) }
    fun codigo(c: String) = estado.update { it.copy(codigo = c, diagnostico = null, hallazgos = emptyList()) }
    fun pregunta(p: String) = estado.update { it.copy(pregunta = p) }
    fun concepto(c: CategoriaConcepto) = estado.update { it.copy(concepto = c) }

    fun consultar() {
        val e = estado.value
        viewModelScope.launch {
            estado.update { it.copy(cargando = true, error = null) }
            try {
                val contexto = aprendizaje.contexto()
                var diagnostico = e.diagnostico
                var hallazgos = e.hallazgos
                if ((e.tipo == TipoSolicitud.EXPLICAR_ERROR || e.tipo == TipoSolicitud.SUGERIR_CORRECCION) && diagnostico == null && e.codigo.isNotBlank()) {
                    diagnostico = servicio.validar(e.lenguaje, e.codigo).errores.firstOrNull()
                }
                if ((e.tipo == TipoSolicitud.RECOMENDAR_MEJORAS || e.tipo == TipoSolicitud.MALAS_PRACTICAS) && hallazgos.isEmpty() && e.codigo.isNotBlank()) {
                    val diagnosticos = servicio.validar(e.lenguaje, e.codigo).diagnosticos
                    hallazgos = servicio.revisar(e.lenguaje, e.codigo, diagnosticos).hallazgos
                }
                val respuesta = servicio.mentor.responder(
                    SolicitudMentor(e.tipo, e.lenguaje, e.codigo, contexto, diagnostico, if (e.tipo == TipoSolicitud.EXPLICAR_CONCEPTO || e.tipo == TipoSolicitud.PROPONER_EJERCICIO) e.concepto else null, hallazgos, e.pregunta)
                )
                estado.update { it.copy(cargando = false, respuesta = respuesta, diagnostico = diagnostico, hallazgos = hallazgos) }
            } catch (ex: Exception) {
                estado.update { it.copy(cargando = false, error = ex.message ?: "No se pudo generar la explicación") }
            }
        }
    }
}
