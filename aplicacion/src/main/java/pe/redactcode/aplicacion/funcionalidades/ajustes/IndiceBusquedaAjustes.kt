package pe.redactcode.aplicacion.funcionalidades.ajustes

import java.text.Normalizer
import java.util.Locale

data class OpcionAjuste(
    val seccion: SeccionAjustes,
    val titulo: String
)

data class ResultadosBusquedaAjustes(
    val secciones: List<SeccionAjustes>,
    val opciones: List<OpcionAjuste>
) {
    val vacio: Boolean get() = secciones.isEmpty() && opciones.isEmpty()
}

val IndiceOpcionesAjustes: List<OpcionAjuste> = listOf(
    OpcionAjuste(SeccionAjustes.APARIENCIA, "Tema"),
    OpcionAjuste(SeccionAjustes.APARIENCIA, "Efecto cristal"),
    OpcionAjuste(SeccionAjustes.APARIENCIA, "Luces de fondo"),
    OpcionAjuste(SeccionAjustes.APARIENCIA, "Animaciones"),
    OpcionAjuste(SeccionAjustes.APARIENCIA, "Reducir movimiento"),
    OpcionAjuste(SeccionAjustes.APARIENCIA, "Vibración en la interfaz"),
    OpcionAjuste(SeccionAjustes.APARIENCIA, "Frecuencia de pantalla"),
    OpcionAjuste(SeccionAjustes.APARIENCIA, "Mostrar ruta de navegación"),
    OpcionAjuste(SeccionAjustes.APARIENCIA, "Mostrar barra de estado"),
    OpcionAjuste(SeccionAjustes.APARIENCIA, "Barra de símbolos"),
    OpcionAjuste(SeccionAjustes.APARIENCIA, "Alto contraste"),
    OpcionAjuste(SeccionAjustes.TIPOGRAFIA, "Escala del texto de la interfaz"),
    OpcionAjuste(SeccionAjustes.TIPOGRAFIA, "Fuente del código"),
    OpcionAjuste(SeccionAjustes.TIPOGRAFIA, "Tamaño de fuente del editor"),
    OpcionAjuste(SeccionAjustes.TIPOGRAFIA, "Interlineado"),
    OpcionAjuste(SeccionAjustes.TIPOGRAFIA, "Ligaduras de fuente"),
    OpcionAjuste(SeccionAjustes.TIPOGRAFIA, "Vista previa"),
    OpcionAjuste(SeccionAjustes.ACCESIBILIDAD, "Escala del texto de la interfaz"),
    OpcionAjuste(SeccionAjustes.ACCESIBILIDAD, "Alto contraste"),
    OpcionAjuste(SeccionAjustes.ACCESIBILIDAD, "Objetivos táctiles grandes"),
    OpcionAjuste(SeccionAjustes.ACCESIBILIDAD, "Animaciones"),
    OpcionAjuste(SeccionAjustes.EDITOR, "Sangría"),
    OpcionAjuste(SeccionAjustes.EDITOR, "Cierre automático"),
    OpcionAjuste(SeccionAjustes.EDITOR, "Autocompletado"),
    OpcionAjuste(SeccionAjustes.EDITOR, "Ajuste de línea"),
    OpcionAjuste(SeccionAjustes.EDITOR, "Formatear al guardar"),
    OpcionAjuste(SeccionAjustes.EDITOR, "Números de línea"),
    OpcionAjuste(SeccionAjustes.EDITOR, "Resaltar línea actual"),
    OpcionAjuste(SeccionAjustes.EDITOR, "Mostrar espacios"),
    OpcionAjuste(SeccionAjustes.EDITOR, "Encabezado fijo"),
    OpcionAjuste(SeccionAjustes.EDITOR, "Validar mientras escribes"),
    OpcionAjuste(SeccionAjustes.TECLADO_GESTOS, "Ocultar al dejar de escribir"),
    OpcionAjuste(SeccionAjustes.TECLADO_GESTOS, "Esperar"),
    OpcionAjuste(SeccionAjustes.TECLADO_GESTOS, "Botón «Seguir escribiendo»"),
    OpcionAjuste(SeccionAjustes.TECLADO_GESTOS, "Vibración en gestos"),
    OpcionAjuste(SeccionAjustes.LENGUAJES, "Python"),
    OpcionAjuste(SeccionAjustes.LENGUAJES, "JavaScript"),
    OpcionAjuste(SeccionAjustes.LENGUAJES, "HTML"),
    OpcionAjuste(SeccionAjustes.LENGUAJES, "CSS"),
    OpcionAjuste(SeccionAjustes.LENGUAJES, "JSON"),
    OpcionAjuste(SeccionAjustes.LENGUAJES, "HTML, CSS y JSON"),
    OpcionAjuste(SeccionAjustes.LENGUAJES, "Pausa antes de validar"),
    OpcionAjuste(SeccionAjustes.TERMINAL, "Tiempo máximo por comando"),
    OpcionAjuste(SeccionAjustes.TERMINAL, "Tamaño de fuente de la terminal"),
    OpcionAjuste(SeccionAjustes.TERMINAL, "Tiempo máximo de un programa"),
    OpcionAjuste(SeccionAjustes.ARCHIVOS, "Orden del explorador"),
    OpcionAjuste(SeccionAjustes.ARCHIVOS, "Mostrar extensiones"),
    OpcionAjuste(SeccionAjustes.ARCHIVOS, "Confirmar antes de eliminar"),
    OpcionAjuste(SeccionAjustes.ARCHIVOS, "Guardado automático"),
    OpcionAjuste(SeccionAjustes.ARCHIVOS, "Excluir de la búsqueda"),
    OpcionAjuste(SeccionAjustes.ARCHIVOS, "Exportar copia"),
    OpcionAjuste(SeccionAjustes.ARCHIVOS, "Restaurar copia"),
    OpcionAjuste(SeccionAjustes.IA, "Clave de API de Anthropic"),
    OpcionAjuste(SeccionAjustes.IA, "Modelo de Claude"),
    OpcionAjuste(SeccionAjustes.IA, "Eliminar clave"),
    OpcionAjuste(SeccionAjustes.IA, "Dirección del servicio"),
    OpcionAjuste(SeccionAjustes.IA, "Modelo compatible con OpenAI"),
    OpcionAjuste(SeccionAjustes.IA, "Clave del proveedor compatible"),
    OpcionAjuste(SeccionAjustes.IA, "Permitir enviar código a proveedores de IA"),
    OpcionAjuste(SeccionAjustes.IA, "Usar Claude en el mentor"),
    OpcionAjuste(SeccionAjustes.REDACT_AI, "Estado del modelo"),
    OpcionAjuste(SeccionAjustes.REDACT_AI, "Importar modelo"),
    OpcionAjuste(SeccionAjustes.REDACT_AI, "Usar Redact AI en el asistente"),
    OpcionAjuste(SeccionAjustes.REDACT_AI, "Escribir el código directo en el archivo"),
    OpcionAjuste(SeccionAjustes.REDACT_AI, "Memoria del teléfono"),
    OpcionAjuste(SeccionAjustes.REDACT_AI, "Eliminar modelo"),
    OpcionAjuste(SeccionAjustes.REDACT_AI, "Borrar todas las conversaciones"),
    OpcionAjuste(SeccionAjustes.AGENTES, "Proveedor del agente"),
    OpcionAjuste(SeccionAjustes.AGENTES, "Leer el proyecto"),
    OpcionAjuste(SeccionAjustes.AGENTES, "Crear archivos"),
    OpcionAjuste(SeccionAjustes.AGENTES, "Modificar archivos"),
    OpcionAjuste(SeccionAjustes.AGENTES, "Eliminar archivos"),
    OpcionAjuste(SeccionAjustes.AGENTES, "Proponer comandos de terminal"),
    OpcionAjuste(SeccionAjustes.AGENTES, "Registro de comandos"),
    OpcionAjuste(SeccionAjustes.AGENTES, "Máximo de archivos de contexto"),
    OpcionAjuste(SeccionAjustes.AGENTES, "Dirección del panel de Antigravity"),
    OpcionAjuste(SeccionAjustes.AGENTES, "Abrir el panel en el navegador"),
    OpcionAjuste(SeccionAjustes.EXTENSIONES, "Instalar desde archivo"),
    OpcionAjuste(SeccionAjustes.EXTENSIONES, "Catálogo Open VSX"),
    OpcionAjuste(SeccionAjustes.EXTENSIONES, "Tema del editor"),
    OpcionAjuste(SeccionAjustes.GENERAL, "Nombre"),
    OpcionAjuste(SeccionAjustes.GENERAL, "Nivel de experiencia"),
    OpcionAjuste(SeccionAjustes.GENERAL, "Abrir el último proyecto al iniciar"),
    OpcionAjuste(SeccionAjustes.GIT, "Nombre del autor"),
    OpcionAjuste(SeccionAjustes.GIT, "Correo del autor"),
    OpcionAjuste(SeccionAjustes.GIT, "Rama inicial"),
    OpcionAjuste(SeccionAjustes.GIT, "Avisar que el contenido saldrá del dispositivo"),
    OpcionAjuste(SeccionAjustes.GIT, "Cuenta de GitHub"),
    OpcionAjuste(SeccionAjustes.NOTIFICACIONES, "Recordatorio diario de repaso"),
    OpcionAjuste(SeccionAjustes.NOTIFICACIONES, "Hora del recordatorio"),
    OpcionAjuste(SeccionAjustes.PRIVACIDAD, "Bloqueo con PIN"),
    OpcionAjuste(SeccionAjustes.PRIVACIDAD, "Cambiar PIN"),
    OpcionAjuste(SeccionAjustes.PRIVACIDAD, "Desbloqueo biométrico"),
    OpcionAjuste(SeccionAjustes.PRIVACIDAD, "Bloquear al volver de segundo plano"),
    OpcionAjuste(SeccionAjustes.AVANZADO, "Restablecer ajustes"),
    OpcionAjuste(SeccionAjustes.AVANZADO, "Borrar todos los datos"),
    OpcionAjuste(SeccionAjustes.ACERCA, "Versión de Redact Code"),
    OpcionAjuste(SeccionAjustes.ACERCA, "Dispositivo"),
    OpcionAjuste(SeccionAjustes.ACERCA, "Python"),
    OpcionAjuste(SeccionAjustes.ACERCA, "JavaScript"),
    OpcionAjuste(SeccionAjustes.ACERCA, "Licencia"),
    OpcionAjuste(SeccionAjustes.ACERCA, "Licencias de terceros")
)

private val regexMarcas = "\\p{Mn}+".toRegex()

internal fun normalizarBusquedaAjustes(texto: String): String =
    Normalizer.normalize(texto.trim(), Normalizer.Form.NFD)
        .replace(regexMarcas, "")
        .lowercase(Locale.ROOT)

fun buscarEnAjustes(consulta: String): ResultadosBusquedaAjustes {
    val termino = normalizarBusquedaAjustes(consulta)
    if (termino.isEmpty()) return ResultadosBusquedaAjustes(emptyList(), emptyList())
    val secciones = SeccionAjustes.entries.filter { s ->
        normalizarBusquedaAjustes(s.titulo).contains(termino) ||
            normalizarBusquedaAjustes(s.descripcion).contains(termino)
    }
    val opciones = IndiceOpcionesAjustes.filter { o ->
        normalizarBusquedaAjustes(o.titulo).contains(termino)
    }
    return ResultadosBusquedaAjustes(secciones, opciones)
}
