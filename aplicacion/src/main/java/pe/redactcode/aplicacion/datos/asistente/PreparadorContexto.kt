package pe.redactcode.aplicacion.datos.asistente

import pe.redactcode.nucleo.agentes.AgenteCodigo
import pe.redactcode.nucleo.agentes.MensajeAgente
import pe.redactcode.nucleo.agentes.PermisosAgente
import pe.redactcode.nucleo.ide.ExtractorSimbolos
import pe.redactcode.nucleo.mentor.ConstructorPrompt
import pe.redactcode.nucleo.mentor.SolicitudMentor
import pe.redactcode.nucleo.modelo.Lenguaje
import javax.inject.Inject
import javax.inject.Singleton

data class ContextoPreparado(
    val sistema: String,
    val mensajeUsuario: String,
    val incluidos: List<String> = emptyList(),
    val omitidos: List<String> = emptyList()
)

sealed interface EntradaContexto {
    data class Mentor(val solicitud: SolicitudMentor) : EntradaContexto
    data class Agente(
        val instruccion: String,
        val archivos: Map<String, String>,
        val archivoActivo: String?,
        val textosAbiertos: Map<String, String>,
        val permisos: PermisosAgente
    ) : EntradaContexto
    data class Mensaje(
        val instrucciones: String,
        val archivo: String? = null,
        val seleccion: String? = null,
        val error: String? = null
    ) : EntradaContexto
}

@Singleton
class PreparadorContexto @Inject constructor() {
    fun preparar(entrada: EntradaContexto): ContextoPreparado = when (entrada) {
        is EntradaContexto.Mentor -> prepararMentor(entrada.solicitud)
        is EntradaContexto.Agente -> prepararAgente(
            entrada.instruccion,
            entrada.archivos,
            entrada.archivoActivo,
            entrada.textosAbiertos,
            entrada.permisos
        )
        is EntradaContexto.Mensaje -> ContextoPreparado(
            sistema = "",
            mensajeUsuario = prepararMensaje(
                entrada.instrucciones,
                entrada.archivo,
                entrada.seleccion,
                entrada.error
            )
        )
    }

    fun prepararMentor(solicitud: SolicitudMentor): ContextoPreparado = ContextoPreparado(
        sistema = ConstructorPrompt.sistema(solicitud.contexto),
        mensajeUsuario = ConstructorPrompt.usuario(solicitud)
    )

    fun prepararAgente(
        instruccion: String,
        archivos: Map<String, String>,
        archivoActivo: String?,
        textosAbiertos: Map<String, String>,
        permisos: PermisosAgente
    ): ContextoPreparado {
        val prioridad = listOfNotNull(archivoActivo) + textosAbiertos.keys.filter { it != archivoActivo }
        val contexto = AgenteCodigo.contexto(archivos, prioridad, permisos)
        val mensaje = buildString {
            appendLine(contexto.texto)
            archivoActivo?.let { appendLine("Archivo activo en el editor: $it") }
            appendLine()
            appendLine("Instrucción del usuario: $instruccion")
        }
        return ContextoPreparado(
            sistema = AgenteCodigo.sistema(permisos),
            mensajeUsuario = mensaje,
            incluidos = contexto.incluidos,
            omitidos = contexto.omitidos
        )
    }

    fun prepararMensaje(
        instrucciones: String,
        archivo: String? = null,
        seleccion: String? = null,
        error: String? = null
    ): String = buildString {
        if (instrucciones.isNotBlank()) appendLine(instrucciones)
        if (!archivo.isNullOrBlank()) appendLine("Archivo:\n$archivo")
        if (!seleccion.isNullOrBlank()) appendLine("Selección:\n$seleccion")
        if (!error.isNullOrBlank()) appendLine("Error:\n$error")
    }.trimEnd()

    fun prepararLocal(
        pregunta: String,
        lenguaje: Lenguaje?,
        textoArchivo: String?,
        resumen: String = "",
        turnosRecientes: List<MensajeAgente> = emptyList()
    ): ContextoPreparado {
        var fragmento = limitarFragmentoLocal(extraerFragmentoRelevante(pregunta, lenguaje, textoArchivo))
        var resumenActual = resumen.trim()
        val turnos = turnosRecientes.filter { it.texto.isNotBlank() }.toMutableList()
        var mensaje = construirMensajeLocal(lenguaje, fragmento, pregunta, resumenActual, turnos)
        val tokensSistema = estimarTokens(INSTRUCCIONES_LOCAL)
        while (tokensSistema + estimarTokens(mensaje) > PRESUPUESTO_TOKENS_LOCAL && turnos.isNotEmpty()) {
            turnos.removeAt(0)
            mensaje = construirMensajeLocal(lenguaje, fragmento, pregunta, resumenActual, turnos)
        }
        while (tokensSistema + estimarTokens(mensaje) > PRESUPUESTO_TOKENS_LOCAL && fragmento.isNotEmpty()) {
            val exceso = tokensSistema + estimarTokens(mensaje) - PRESUPUESTO_TOKENS_LOCAL
            val recorte = maxOf(exceso * 3, 1)
            fragmento = if (fragmento.length <= recorte) "" else fragmento.dropLast(recorte).trimEnd()
            mensaje = construirMensajeLocal(lenguaje, fragmento, pregunta, resumenActual, turnos)
        }
        while (tokensSistema + estimarTokens(mensaje) > PRESUPUESTO_TOKENS_LOCAL && resumenActual.isNotEmpty()) {
            val lineas = resumenActual.lines()
            resumenActual = if (lineas.size > 1) {
                lineas.drop(1).joinToString("\n")
            } else {
                val exceso = tokensSistema + estimarTokens(mensaje) - PRESUPUESTO_TOKENS_LOCAL
                val recorte = maxOf(exceso * 3, 1)
                if (resumenActual.length <= recorte) "" else resumenActual.drop(recorte)
            }
            mensaje = construirMensajeLocal(lenguaje, fragmento, pregunta, resumenActual, turnos)
        }
        return ContextoPreparado(
            sistema = INSTRUCCIONES_LOCAL,
            mensajeUsuario = mensaje
        )
    }

    private fun limitarFragmentoLocal(fragmento: String): String {
        if (fragmento.isEmpty() || estimarTokens(fragmento) <= MAXIMO_TOKENS_FRAGMENTO_LOCAL) {
            return fragmento
        }
        return fragmento.take(MAXIMO_TOKENS_FRAGMENTO_LOCAL * 3).trimEnd()
    }

    private fun extraerFragmentoRelevante(
        pregunta: String,
        lenguaje: Lenguaje?,
        textoArchivo: String?
    ): String {
        if (textoArchivo.isNullOrBlank()) return ""
        val lenguajeEfectivo = lenguaje ?: Lenguaje.TEXTO
        val simbolos = ExtractorSimbolos.extraer(lenguajeEfectivo, textoArchivo)
        val objetivo = simbolos.firstOrNull { simbolo ->
            Regex("\\b${Regex.escape(simbolo.nombre)}\\b").containsMatchIn(pregunta)
        }
        val lineas = textoArchivo.lines()
        if (objetivo != null) {
            val inicio = (objetivo.linea - 1).coerceIn(0, lineas.size)
            val siguiente = simbolos.firstOrNull { it.linea > objetivo.linea && it.profundidad <= objetivo.profundidad }
            val finBruto = if (siguiente != null) (siguiente.linea - 1).coerceIn(inicio, lineas.size) else lineas.size
            var fin = minOf(finBruto, inicio + MAXIMO_LINEAS_FRAGMENTO)
            while (fin > inicio + 1 && lineas[fin - 1].isBlank()) {
                fin--
            }
            return lineas.subList(inicio, fin).joinToString("\n")
        }
        if (contieneCodigo(pregunta)) return ""
        return lineas.take(MAXIMO_LINEAS_FRAGMENTO).joinToString("\n")
    }

    private fun contieneCodigo(pregunta: String): Boolean {
        if (pregunta.contains("```")) return true
        if (pregunta.lines().size >= 3) return true
        val marcas = listOf("{", "}", ";", "=", "=>", "def ", "function ", "class ", "print(", "console.log")
        return marcas.any { pregunta.contains(it) }
    }

    private fun construirMensajeLocal(
        lenguaje: Lenguaje?,
        fragmento: String,
        pregunta: String,
        resumen: String,
        turnos: List<MensajeAgente>
    ): String = buildString {
        if (resumen.isNotBlank()) {
            appendLine("Resumen previo:")
            appendLine(resumen)
        }
        if (turnos.isNotEmpty()) {
            appendLine("Conversación reciente:")
            for (turno in turnos) {
                val etiqueta = if (turno.rol == MensajeAgente.ASISTENTE) "Asistente" else "Usuario"
                appendLine("$etiqueta: ${turno.texto.trim()}")
            }
        }
        if (lenguaje != null && lenguaje != Lenguaje.TEXTO) {
            appendLine("Lenguaje: ${lenguaje.nombreVisible}")
        }
        if (fragmento.isNotBlank()) {
            appendLine("Código:")
            appendLine(fragmento)
        }
        append("Pregunta: ")
        append(pregunta.trim())
    }.trim()

    companion object {
        const val PRESUPUESTO_TOKENS_LOCAL = 1664
        const val MAXIMO_TOKENS_FRAGMENTO_LOCAL = 600
        const val MAXIMO_LINEAS_FRAGMENTO = 60
        const val INSTRUCCIONES_LOCAL = "Eres Redact AI, el asistente de código de Redact Code. Solo ayudas con programación: explicar código, encontrar y corregir errores, completar funciones, dar consejos de estilo y buenas prácticas. Respondes en el idioma de la persona, con frases cortas. Si la pregunta no trata de programación, di amablemente que solo ayudas con código. Muestra el código corregido en un bloque, indicando qué cambió y por qué. Si no estás seguro, dilo; no inventes funciones ni bibliotecas. No pidas ni repitas datos personales, claves ni contraseñas."

        fun estimarTokens(texto: String): Int = (texto.length + 2) / 3
    }
}
