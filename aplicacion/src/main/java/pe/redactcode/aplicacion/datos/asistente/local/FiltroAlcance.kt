package pe.redactcode.aplicacion.datos.asistente.local

import java.text.Normalizer

object FiltroAlcance {
    const val MENSAJE_RECHAZO = "Solo ayudo con programación. Escribe tu pregunta sobre código o selecciona un fragmento."

    private val caracteresCodigo = charArrayOf('{', '}', '(', ')', ';', '=', '<', '>', '[', ']', '`')

    private val fragmentosSintaxis = listOf(
        "def ",
        "function ",
        "function(",
        "print(",
        "console.log",
        "return ",
        "import ",
        "class ",
        "select ",
        "from ",
        "where ",
        "base de datos"
    )

    private val frasesProgramacion = listOf(
        Regex("\\bhola\\s+mundo\\b"),
        Regex("\\bpagina\\s+web\\b")
    )

    private val palabrasClave = setOf(
        "python", "javascript", "js", "html", "css", "json", "sql", "kotlin", "java",
        "typescript", "ts", "bash", "shell", "git", "regex", "api", "http", "https",
        "codigo", "programacion", "programar", "programa", "programas",
        "script", "app", "aplicacion", "calculadora", "juego", "formulario",
        "boton", "pantalla", "input", "imprimir", "numero", "numeros",
        "suma", "resta", "multiplicacion", "division", "ordenar", "buscar", "contador", "menu",
        "funcion", "funciones", "metodo", "metodos", "variable", "variables",
        "constante", "constantes", "parametro", "parametros", "argumento", "argumentos",
        "error", "errores", "excepcion", "excepciones", "fallo", "bug", "depurar", "depuracion",
        "compilar", "compilacion", "interprete", "ejecutar", "ejecucion", "sintaxis",
        "bucle", "bucles", "ciclo", "ciclos", "iteracion", "iterar", "recursivo", "recursion",
        "condicional", "condicionales", "lista", "listas", "arreglo", "arreglos", "array", "arrays",
        "diccionario", "diccionarios", "mapa", "mapas", "conjunto", "conjuntos", "tupla", "tuplas",
        "clase", "clases", "objeto", "objetos", "instancia", "herencia", "interfaz", "interfaces",
        "modulo", "modulos", "paquete", "paquetes", "biblioteca", "bibliotecas", "libreria", "librerias",
        "algoritmo", "algoritmos", "estructura", "consulta", "consultas", "tabla", "tablas",
        "archivo", "archivos", "repositorio", "commit", "rama", "ramas",
        "string", "integer", "float", "boolean", "null", "undefined", "nan",
        "loop", "loops", "function", "functions", "list", "dict", "object", "objects",
        "compile", "debug", "query", "code", "syntax", "exception", "async", "await", "promise", "callback",
        "indexerror", "syntaxerror", "typeerror", "referenceerror", "valueerror", "keyerror"
    )

    private val expresionPalabra = Regex("[a-z0-9_]+")
    private val expresionAcentos = Regex("\\p{InCombiningDiacriticalMarks}+")

    fun esDeProgramacion(pregunta: String, hayFragmento: Boolean): Boolean {
        if (hayFragmento) return true
        if (pregunta.isBlank()) return false
        if (pregunta.trimStart().startsWith("/")) return true
        if (pregunta.any { it in caracteresCodigo }) return true
        val minusculas = normalizar(pregunta)
        if (fragmentosSintaxis.any { minusculas.contains(it) }) return true
        if (frasesProgramacion.any { it.containsMatchIn(minusculas) }) return true
        return expresionPalabra.findAll(minusculas).any { it.value in palabrasClave }
    }

    private fun normalizar(texto: String): String {
        val descompuesto = Normalizer.normalize(texto.lowercase(), Normalizer.Form.NFD)
        return expresionAcentos.replace(descompuesto, "")
    }
}
