package pe.redactcode.aplicacion.datos

import pe.redactcode.aplicacion.base.ejecucion.PuentePython
import pe.redactcode.aplicacion.datos.asistente.PreparadorContexto
import pe.redactcode.aplicacion.datos.asistente.ProveedorAsistente
import pe.redactcode.aplicacion.datos.asistente.SolicitudAsistente
import pe.redactcode.nucleo.agentes.ErrorAgente
import pe.redactcode.nucleo.agentes.MensajeAgente
import pe.redactcode.nucleo.ide.ExtractorSimbolos
import pe.redactcode.nucleo.javascript.ServicioJavaScript
import pe.redactcode.nucleo.mentor.AnalizadorEstructura
import pe.redactcode.nucleo.mentor.ConstructorPrompt
import pe.redactcode.nucleo.mentor.EstructuraCodigo
import pe.redactcode.nucleo.mentor.ExplicadorLineas
import pe.redactcode.nucleo.mentor.MentorLocal
import pe.redactcode.nucleo.mentor.MentorProgramacion
import pe.redactcode.nucleo.mentor.ProveedorIA
import pe.redactcode.nucleo.mentor.RespuestaMentor
import pe.redactcode.nucleo.mentor.SolicitudMentor
import pe.redactcode.nucleo.modelo.Diagnostico
import pe.redactcode.nucleo.modelo.Lenguaje
import pe.redactcode.nucleo.modelo.ResultadoEjecucion
import pe.redactcode.nucleo.modelo.ResultadoValidacion
import pe.redactcode.nucleo.retos.EjecutorPruebas
import pe.redactcode.nucleo.revision.InformeRevision
import pe.redactcode.nucleo.revision.RevisorCodigo
import pe.redactcode.nucleo.validacion.Validador
import pe.redactcode.nucleo.validacion.ValidadorCss
import pe.redactcode.nucleo.validacion.ValidadorHtml
import pe.redactcode.nucleo.validacion.ValidadorJson
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ServicioCodigo @Inject constructor(
    val python: PuentePython,
    val javaScript: ServicioJavaScript,
    proveedorExterno: ProveedorAsistente,
    preparadorContexto: PreparadorContexto = PreparadorContexto(),
    val analizadorSimbolos: pe.redactcode.nucleo.ide.AnalizadorEstructura = ExtractorSimbolos
) {
    private val validadores: Map<Lenguaje, Validador> = mapOf(
        Lenguaje.PYTHON to python,
        Lenguaje.JAVASCRIPT to javaScript,
        Lenguaje.HTML to ValidadorHtml(),
        Lenguaje.CSS to ValidadorCss(),
        Lenguaje.JSON to ValidadorJson()
    )

    val ejecutoresPruebas: Map<Lenguaje, EjecutorPruebas> = mapOf(Lenguaje.PYTHON to python, Lenguaje.JAVASCRIPT to javaScript)

    private val revisor = RevisorCodigo(javaScript.fuenteHallazgos, python.fuenteHallazgos)

    val analizadorEstructura = AnalizadorEstructura { lenguaje, codigo ->
        when (lenguaje) {
            Lenguaje.PYTHON -> python.estructura(codigo)
            Lenguaje.JAVASCRIPT -> javaScript.estructura(codigo)
            Lenguaje.HTML -> ExplicadorLineas.estructuraHtml(codigo)
            Lenguaje.CSS -> ExplicadorLineas.estructuraCss(codigo)
            Lenguaje.JSON -> ExplicadorLineas.estructuraJson(codigo)
            Lenguaje.TEXTO -> EstructuraCodigo("El texto plano no tiene estructura de código")
        }
    }

    private val mentorLocal = MentorLocal(analizadorEstructura)

    private val proveedorMentor = object : ProveedorIA {
        override val id = proveedorExterno.id
        override val nombre = proveedorExterno.nombre
        override val requiereRed = proveedorExterno.requiereRed

        override suspend fun disponible(): Boolean = proveedorExterno.disponible()

        override suspend fun responder(solicitud: SolicitudMentor): RespuestaMentor {
            val contexto = preparadorContexto.prepararMentor(solicitud)
            val respuesta = try {
                proveedorExterno.enviar(
                    SolicitudAsistente(
                        sistema = contexto.sistema,
                        mensajes = listOf(MensajeAgente(MensajeAgente.USUARIO, contexto.mensajeUsuario)),
                        maxTokens = 8000L,
                        tiempoEsperaSegundos = 120L,
                        rechazarEnMaximoTokens = false
                    )
                )
            } catch (e: ErrorAgente) {
                throw IllegalStateException(e.message, e)
            }
            return RespuestaMentor(
                titulo = solicitud.tipo.nombreVisible,
                secciones = ConstructorPrompt.interpretar(respuesta.texto),
                proveedor = "$nombre · ${respuesta.modelo}",
                esLocal = false,
                aviso = "Respuesta generada por un servicio externo de IA. Verifica la información antes de aplicarla."
            )
        }
    }

    val mentor = MentorProgramacion(mentorLocal, proveedorMentor) { proveedorMentor.disponible() }

    suspend fun validar(lenguaje: Lenguaje, codigo: String): ResultadoValidacion {
        val validador = validadores[lenguaje] ?: return ResultadoValidacion(lenguaje, emptyList(), 0, "Sin validador")
        return try {
            validador.validar(codigo)
        } catch (e: Exception) {
            ResultadoValidacion(lenguaje, emptyList(), 0, "Validador no disponible: ${e.message?.take(80)}")
        }
    }

    suspend fun revisar(lenguaje: Lenguaje, codigo: String, diagnosticos: List<Diagnostico>): InformeRevision = revisor.revisar(lenguaje, codigo, diagnosticos)

    suspend fun ejecutarPython(codigo: String, entrada: String, limiteSegundos: Int): ResultadoEjecucion = python.ejecutar(codigo, entrada, limiteSegundos)

    suspend fun ejecutarJavaScript(codigo: String, limiteSegundos: Int): ResultadoEjecucion = javaScript.ejecutar(codigo, limiteSegundos * 1000L)

    fun cancelarPython() = python.cancelar()
}
