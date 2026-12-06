package pe.redactcode.aplicacion

import android.app.Application
import android.content.Context
import android.os.Looper
import android.util.Base64
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToKeyAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.WorkManager
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import pe.redactcode.aplicacion.base.archivos.GestorArchivos
import pe.redactcode.aplicacion.base.base_datos.BaseDatosRedactCode
import pe.redactcode.aplicacion.base.diseno.ColoresCristal
import pe.redactcode.aplicacion.base.diseno.PaletaCristal
import pe.redactcode.aplicacion.base.diseno.PaletaRedact
import pe.redactcode.aplicacion.base.diseno.TemaRedact
import pe.redactcode.aplicacion.base.ejecucion.MotorJavaScriptCompuesto
import pe.redactcode.aplicacion.base.ejecucion.MotorJavaScriptSandbox
import pe.redactcode.aplicacion.base.ejecucion.PuentePython
import pe.redactcode.aplicacion.base.preferencias.OrdenArchivos
import pe.redactcode.aplicacion.base.preferencias.RepositorioPreferencias
import pe.redactcode.aplicacion.base.seguridad.AlmacenCredenciales
import pe.redactcode.aplicacion.base.seguridad.AutenticadorBiometrico
import pe.redactcode.aplicacion.base.seguridad.CifradorKeystore
import pe.redactcode.aplicacion.base.seguridad.GestorPin
import pe.redactcode.aplicacion.datos.GestorCopiasSeguridad
import pe.redactcode.aplicacion.datos.RepositorioActividad
import pe.redactcode.aplicacion.datos.RepositorioExtensiones
import pe.redactcode.aplicacion.datos.RepositorioFragmentos
import pe.redactcode.aplicacion.datos.RepositorioGitHub
import pe.redactcode.aplicacion.datos.RepositorioPerfil
import pe.redactcode.aplicacion.datos.RepositorioProyectos
import pe.redactcode.aplicacion.datos.ServicioCodigo
import pe.redactcode.aplicacion.datos.asistente.ProveedorAsistenteAnthropic
import pe.redactcode.aplicacion.funcionalidades.ajustes.AjustesViewModel
import pe.redactcode.aplicacion.funcionalidades.ajustes.IndiceOpcionesAjustes
import pe.redactcode.aplicacion.funcionalidades.ajustes.PantallaAjustes
import pe.redactcode.aplicacion.funcionalidades.ajustes.SeccionAjustes
import pe.redactcode.aplicacion.funcionalidades.espacio.extensiones.ExtensionesViewModel
import pe.redactcode.aplicacion.funcionalidades.terminal.ServicioPuenteTerminal
import pe.redactcode.nucleo.extensiones.ClienteOpenVsx
import pe.redactcode.nucleo.github.ClienteGitHub
import pe.redactcode.nucleo.javascript.MotorRhino
import pe.redactcode.nucleo.javascript.ServicioJavaScript
import java.io.File
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

private class CifradorPruebaAjustes : CifradorKeystore() {
    private val clave = SecretKeySpec(ByteArray(32) { (it + 23).toByte() }, "AES")
    private val transformacion = "AES/GCM/NoPadding"

    override fun cifrar(texto: String): String {
        val cifrador = Cipher.getInstance(transformacion)
        cifrador.init(Cipher.ENCRYPT_MODE, clave)
        val datos = cifrador.doFinal(texto.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(cifrador.iv + datos, Base64.NO_WRAP)
    }

    override fun descifrar(cifrado: String): String {
        val bytes = Base64.decode(cifrado, Base64.NO_WRAP)
        val vector = bytes.copyOfRange(0, 12)
        val datos = bytes.copyOfRange(12, bytes.size)
        val cifrador = Cipher.getInstance(transformacion)
        cifrador.init(Cipher.DECRYPT_MODE, clave, GCMParameterSpec(128, vector))
        return String(cifrador.doFinal(datos), Charsets.UTF_8)
    }
}

private data class EntornoAjustesPrueba(
    val contexto: Context,
    val bd: BaseDatosRedactCode,
    val archivos: GestorArchivos,
    val preferencias: RepositorioPreferencias,
    val almacen: AlmacenCredenciales,
    val motor: MotorJavaScriptCompuesto,
    val gestorPin: GestorPin,
    val extensiones: RepositorioExtensiones,
    val vm: AjustesViewModel,
    val extensionesVm: ExtensionesViewModel
) {
    fun cerrar() {
        motor.cerrar()
        bd.close()
        archivos.raiz.deleteRecursively()
    }
}

private fun crearEntornoAjustes(): EntornoAjustesPrueba {
    val contexto = ApplicationProvider.getApplicationContext<Context>()
    if (!WorkManager.isInitialized()) {
        WorkManager.initialize(contexto, Configuration.Builder().build())
    }
    val bd = Room.inMemoryDatabaseBuilder(contexto, BaseDatosRedactCode::class.java).allowMainThreadQueries().build()
    val archivos = GestorArchivos(contexto).apply { raiz.deleteRecursively(); raiz.mkdirs() }
    val preferencias = RepositorioPreferencias(contexto)
    val almacen = AlmacenCredenciales(contexto, CifradorPruebaAjustes())
    val motor = MotorJavaScriptCompuesto(MotorJavaScriptSandbox(contexto), MotorRhino())
    runBlocking {
        preferencias.restablecer()
        almacen.eliminarTodo()
    }
    val proyectos = RepositorioProyectos(bd.proyectoDao(), bd.archivoDao(), archivos)
    val actividad = RepositorioActividad(bd.actividadDao())
    val fragmentos = RepositorioFragmentos(bd.fragmentoDao(), actividad)
    val perfiles = RepositorioPerfil(bd.perfilDao())
    val copias = GestorCopiasSeguridad(contexto, bd.proyectoDao(), bd.fragmentoDao(), archivos, proyectos, fragmentos)
    val servicio = ServicioCodigo(PuentePython(contexto), ServicioJavaScript(motor, motor), ProveedorAsistenteAnthropic(almacen, preferencias))
    val extensiones = RepositorioExtensiones(contexto, preferencias)
    val clienteGitHub = ClienteGitHub({ null })
    val repoGitHub = RepositorioGitHub(clienteGitHub, almacen, proyectos)
    val puenteTerminal = ServicioPuenteTerminal(contexto, servicio, preferencias, clienteGitHub, repoGitHub)
    val gestorPin = GestorPin(almacen)
    val vm = AjustesViewModel(
        contexto, preferencias, perfiles, gestorPin, AutenticadorBiometrico(contexto),
        almacen, copias, bd, archivos, servicio, extensiones, puenteTerminal
    )
    val extensionesVm = ExtensionesViewModel(extensiones, preferencias, ClienteOpenVsx())
    return EntornoAjustesPrueba(contexto, bd, archivos, preferencias, almacen, motor, gestorPin, extensiones, vm, extensionesVm)
}

@RunWith(ParameterizedRobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "w390dp-h844dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SeccionesAjustesParametrizadoTest(private val seccion: SeccionAjustes) {
    @get:Rule
    val compose = createComposeRule()

    private lateinit var entorno: EntornoAjustesPrueba

    @Before
    fun preparar() {
        entorno = crearEntornoAjustes()
    }

    @After
    fun cerrar() {
        entorno.cerrar()
    }

    @Test
    fun seccionSeAbreDesdeListaYMuestraSusOpciones() {
        compose.setContent {
            TemaRedact(oscuro = true, animaciones = false) {
                PantallaAjustes(
                    alAbrirGitHub = {},
                    alReiniciar = {},
                    vm = entorno.vm,
                    extensionesVm = entorno.extensionesVm
                )
            }
        }
        compose.waitForIdle()
        compose.onNodeWithText(seccion.titulo).performScrollTo().performClick()
        compose.waitForIdle()

        val textosEsperados = when (seccion) {
            SeccionAjustes.APARIENCIA -> listOf(
                "Claro",
                "Oscuro",
                "Automático",
                "Efecto cristal",
                "Luces de fondo",
                "Animaciones",
                "Reducir movimiento",
                "Vibración en la interfaz",
                "Máxima",
                "60 Hz",
                "Ahorro",
                "Mostrar ruta de navegación",
                "Mostrar barra de estado",
                "Barra de símbolos",
                "Alto contraste"
            )
            SeccionAjustes.TIPOGRAFIA -> listOf(
                "Escala del texto de la interfaz",
                "JetBrains Mono",
                "Monoespaciada del sistema",
                "Tamaño de fuente del editor",
                "Interlineado",
                "Ligaduras de fuente"
            )
            SeccionAjustes.ACCESIBILIDAD -> listOf(
                "Escala del texto de la interfaz",
                "Alto contraste",
                "Objetivos táctiles grandes",
                "Animaciones"
            )
            SeccionAjustes.EDITOR -> listOf(
                "2 espacios",
                "4 espacios",
                "8 espacios",
                "Cierre automático",
                "Autocompletado",
                "Ajuste de línea",
                "Formatear al guardar",
                "Números de línea",
                "Resaltar línea actual",
                "Mostrar espacios",
                "Encabezado fijo",
                "Validar mientras escribes"
            )
            SeccionAjustes.TECLADO_GESTOS -> listOf(
                "Ocultar al dejar de escribir",
                "Esperar",
                "Botón «Seguir escribiendo»",
                "Vibración en gestos"
            )
            SeccionAjustes.LENGUAJES -> listOf(
                "Python",
                "JavaScript",
                "HTML",
                "CSS",
                "JSON",
                "HTML, CSS y JSON",
                "Pausa antes de validar"
            )
            SeccionAjustes.TERMINAL -> listOf(
                "Tiempo máximo por comando",
                "Tamaño de fuente de la terminal",
                "Tiempo máximo de un programa"
            )
            SeccionAjustes.ARCHIVOS -> listOf(
                "Orden del explorador",
                "Mostrar extensiones",
                "Confirmar antes de eliminar",
                "Desactivado",
                "Al cambiar de pestaña",
                "Tras una pausa",
                "Excluir de la búsqueda",
                "Exportar copia",
                "Restaurar copia"
            )
            SeccionAjustes.IA -> listOf(
                "Clave de API",
                "Modelo",
                "Dirección del servicio",
                "Permitir enviar código a proveedores de IA"
            )
            SeccionAjustes.REDACT_AI -> listOf(
                "Estado del modelo",
                "Importar modelo",
                "Usar Redact AI en el asistente",
                "Escribir el código directo en el archivo",
                "Dispositivo",
                "Memoria libre ahora",
                "Eliminar modelo",
                "Borrar todas las conversaciones"
            )
            SeccionAjustes.AGENTES -> listOf(
                "Claude (Anthropic)",
                "Compatible con OpenAI",
                "Leer el proyecto",
                "Crear archivos",
                "Modificar archivos",
                "Eliminar archivos",
                "Proponer comandos de terminal",
                "Máximo de archivos de contexto",
                "Actualizar",
                "Borrar registro",
                "Dirección del panel",
                "Abrir el panel en el navegador"
            )
            SeccionAjustes.EXTENSIONES -> listOf(
                "Instalar desde archivo",
                "Catálogo Open VSX"
            )
            SeccionAjustes.GENERAL -> listOf(
                "Nombre",
                "Principiante",
                "Intermedio",
                "Avanzado",
                "Abrir el último proyecto al iniciar"
            )
            SeccionAjustes.GIT -> listOf(
                "Nombre del autor",
                "Correo del autor",
                "Rama inicial",
                "Avisar que el contenido saldrá del dispositivo",
                "Cuenta de GitHub"
            )
            SeccionAjustes.NOTIFICACIONES -> listOf(
                "Recordatorio diario de repaso",
                "Hora del recordatorio"
            )
            SeccionAjustes.PRIVACIDAD -> listOf(
                "Bloqueo con PIN",
                "TUS DATOS"
            )
            SeccionAjustes.AVANZADO -> listOf(
                "Restablecer ajustes",
                "Borrar todos los datos"
            )
            SeccionAjustes.ACERCA -> listOf(
                "Dispositivo",
                "Python",
                "JavaScript",
                "Licencia",
                "Licencias de terceros"
            )
        }

        if (seccion == SeccionAjustes.APARIENCIA) {
            val claves = mapOf(
                "tema_apariencia" to listOf("Claro", "Oscuro", "Automático"),
                "efectos_apariencia" to listOf("Efecto cristal", "Luces de fondo"),
                "movimiento_apariencia" to listOf("Animaciones", "Reducir movimiento", "Vibración en la interfaz"),
                "frecuencia_apariencia" to listOf("Máxima", "60 Hz", "Ahorro"),
                "interfaz_apariencia" to listOf("Mostrar ruta de navegación", "Mostrar barra de estado", "Barra de símbolos", "Alto contraste")
            )
            claves.forEach { (clave, textos) ->
                compose.onNode(hasScrollToKeyAction()).performScrollToKey(clave)
                compose.waitForIdle()
                textos.forEach { texto ->
                    compose.onNodeWithText(texto).performScrollTo().assertIsDisplayed()
                }
            }
            return
        }

        if (seccion == SeccionAjustes.EXTENSIONES) {
            compose.onNodeWithText("Instalar desde archivo").performScrollTo().assertIsDisplayed()
            compose.onNodeWithContentDescription("Catálogo Open VSX").performScrollTo().assertIsDisplayed()
            return
        }

        textosEsperados.forEach { texto ->
            compose.onAllNodesWithText(texto, ignoreCase = seccion == SeccionAjustes.PRIVACIDAD && texto == "TUS DATOS")[0]
                .performScrollTo()
                .assertIsDisplayed()
        }
        if (seccion == SeccionAjustes.ACERCA) {
            compose.onNodeWithText("Redact Code ${BuildConfig.VERSION_NAME}").performScrollTo().assertIsDisplayed()
        }
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun secciones(): List<Array<Any>> = SeccionAjustes.entries.map { arrayOf(it) }
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "w390dp-h844dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AjustesRedisenoTest {
    @get:Rule
    val compose = createComposeRule()

    private lateinit var entorno: EntornoAjustesPrueba

    @Before
    fun preparar() {
        entorno = crearEntornoAjustes()
    }

    @After
    fun cerrar() {
        entorno.cerrar()
    }

    private fun esperarHasta(tiempoMs: Long = 5_000, condicion: () -> Boolean) {
        compose.waitUntil(tiempoMs) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            condicion()
        }
        compose.waitForIdle()
    }

    private fun contraste(a: Color, b: Color): Double {
        val la = a.luminance().toDouble()
        val lb = b.luminance().toDouble()
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }

    private fun combinacionesDeLuces(c: ColoresCristal): List<List<Color>> {
        val luces = listOf(c.luzAzul, c.luzVerde, c.luzVioleta)
        val resultado = ArrayList<List<Color>>()
        resultado.add(emptyList())
        for (l in luces) resultado.add(listOf(l))
        for (i in luces.indices) {
            for (j in luces.indices) {
                if (i != j) {
                    resultado.add(listOf(luces[i], luces[j]))
                    val k = 3 - i - j
                    resultado.add(listOf(luces[i], luces[j], luces[k]))
                }
            }
        }
        return resultado
    }

    private fun textoSinCortesHorizontales(texto: String, etiquetaRaiz: String = "raizAjustes") {
        val nodos = compose.onAllNodesWithText(texto, useUnmergedTree = true).fetchSemanticsNodes()
        assertTrue("No se encontró '$texto'", nodos.isNotEmpty())
        val limitesRaiz = compose.onNodeWithTag(etiquetaRaiz).fetchSemanticsNode().boundsInRoot
        nodos.forEach { nodo ->
            val limitesTexto = nodo.boundsInRoot
            assertTrue(
                "Texto '$texto' cortado a la izquierda: $limitesTexto fuera de $limitesRaiz",
                limitesTexto.left >= limitesRaiz.left - 1f
            )
            assertTrue(
                "Texto '$texto' cortado a la derecha: $limitesTexto fuera de $limitesRaiz",
                limitesTexto.right <= limitesRaiz.right + 1f
            )
        }
    }

    private fun archivoFuente(rutaRelativa: String): File =
        File("src/main/java/pe/redactcode/aplicacion/$rutaRelativa").takeIf { it.exists() }
            ?: File("aplicacion/src/main/java/pe/redactcode/aplicacion/$rutaRelativa")

    @Test
    fun cambiarPreferenciaEnCadaTipoDeControlLlegaAlViewModelConElMismoValor() {
        compose.setContent {
            TemaRedact(oscuro = true, animaciones = false) {
                PantallaAjustes(
                    alAbrirGitHub = {},
                    alReiniciar = {},
                    vm = entorno.vm,
                    extensionesVm = entorno.extensionesVm
                )
            }
        }
        compose.waitForIdle()

        compose.onNodeWithText("Editor").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Ajuste de línea").performScrollTo().performClick()
        esperarHasta { runBlocking { entorno.preferencias.actuales().ajusteLinea } }
        compose.onNodeWithText("8 espacios").performScrollTo().performClick()
        esperarHasta { runBlocking { entorno.preferencias.actuales().sangriaEspacios == 8 } }

        compose.onNodeWithContentDescription("Volver a Ajustes").performClick()
        compose.waitForIdle()

        compose.onNodeWithText("Terminal").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Tamaño de fuente de la terminal")
            .performScrollTo()
            .performSemanticsAction(SemanticsActions.SetProgress) { it(18f) }
        esperarHasta { runBlocking { entorno.preferencias.actuales().tamanoFuenteTerminal == 18 } }

        compose.onNodeWithContentDescription("Volver a Ajustes").performClick()
        compose.waitForIdle()

        compose.onNodeWithText("Archivos").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Orden del explorador").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Última modificación").performClick()
        esperarHasta { runBlocking { entorno.preferencias.actuales().ordenArchivos == OrdenArchivos.MODIFICACION } }

        compose.onNodeWithContentDescription("Volver a Ajustes").performClick()
        compose.waitForIdle()

        compose.onNodeWithText("Git y GitHub").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Rama inicial").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Nombre de la rama").performTextReplacement("desarrollo")
        compose.onNodeWithText("Guardar").performClick()
        esperarHasta { runBlocking { entorno.preferencias.actuales().ramaPredeterminada == "desarrollo" } }

        val guardadas = runBlocking { RepositorioPreferencias(entorno.contexto).actuales() }
        assertTrue(guardadas.ajusteLinea)
        assertEquals(8, guardadas.sangriaEspacios)
        assertEquals(18, guardadas.tamanoFuenteTerminal)
        assertEquals(OrdenArchivos.MODIFICACION, guardadas.ordenArchivos)
        assertEquals("desarrollo", guardadas.ramaPredeterminada)
    }

    @Test
    fun busquedaEncuentraPorTituloDescripcionYOpcionYMuestraSinResultados() {
        assertEquals(18, SeccionAjustes.entries.size)
        SeccionAjustes.entries.forEach { seccion ->
            assertTrue(
                "Falta entrada de búsqueda para ${seccion.name}",
                IndiceOpcionesAjustes.any { it.seccion == seccion }
            )
        }

        compose.setContent {
            TemaRedact(oscuro = true, animaciones = false) {
                PantallaAjustes(
                    alAbrirGitHub = {},
                    alReiniciar = {},
                    vm = entorno.vm,
                    extensionesVm = entorno.extensionesVm
                )
            }
        }
        compose.waitForIdle()

        compose.onNode(hasSetTextAction()).performTextReplacement("Tipografía")
        compose.waitForIdle()
        compose.onNode(hasText("Tipografía") and hasClickAction() and hasSetTextAction().not()).performClick()
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Volver a Ajustes").assertIsDisplayed()
        compose.onNodeWithText("JetBrains Mono").performScrollTo().assertIsDisplayed()
        compose.onNodeWithContentDescription("Volver a Ajustes").performClick()
        compose.waitForIdle()

        compose.onNode(hasSetTextAction()).performTextReplacement("Motores")
        compose.waitForIdle()
        compose.onNode(hasText("Lenguajes") and hasClickAction() and hasSetTextAction().not()).performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Pausa antes de validar").performScrollTo().assertIsDisplayed()
        compose.onNodeWithContentDescription("Volver a Ajustes").performClick()
        compose.waitForIdle()

        compose.onNode(hasSetTextAction()).performTextReplacement("PIN")
        compose.waitForIdle()
        compose.onNode(hasText("Bloqueo con PIN") and hasClickAction() and hasSetTextAction().not()).performClick()
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Volver a Ajustes").assertIsDisplayed()
        compose.onNodeWithText("Bloqueo con PIN").assertIsDisplayed()
        compose.onNodeWithContentDescription("Volver a Ajustes").performClick()
        compose.waitForIdle()

        compose.onNode(hasSetTextAction()).performTextReplacement("Redact AI")
        compose.waitForIdle()
        compose.onAllNodes(hasText("Redact AI") and hasClickAction() and hasSetTextAction().not())[0].performClick()
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Volver a Ajustes").assertIsDisplayed()
        compose.onNodeWithText("Importar modelo").performScrollTo().assertIsDisplayed()
        compose.onNodeWithContentDescription("Volver a Ajustes").performClick()
        compose.waitForIdle()

        compose.onNode(hasSetTextAction()).performTextReplacement("zzzz_inexistente")
        compose.waitForIdle()
        compose.onNodeWithText("Sin resultados").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w900dp-h844dp")
    fun pantallaAnchaMuestraDosPanelesYActualizaPanelDerecho() {
        compose.setContent {
            TemaRedact(oscuro = true, animaciones = false) {
                PantallaAjustes(
                    alAbrirGitHub = {},
                    alReiniciar = {},
                    vm = entorno.vm,
                    extensionesVm = entorno.extensionesVm
                )
            }
        }
        compose.waitForIdle()

        compose.onNodeWithText("Efecto cristal").performScrollTo().assertIsDisplayed()
        val finIzquierdo = compose.onNodeWithText("Privacidad y seguridad").fetchSemanticsNode().boundsInRoot.right
        val izquierdaDerecho = compose.onNodeWithText("Efecto cristal").fetchSemanticsNode().boundsInRoot.left
        assertTrue(izquierdaDerecho > finIzquierdo)

        compose.onNodeWithText("Editor").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Cierre automático").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Privacidad y seguridad").assertExists()

        compose.onNodeWithText("Redact AI").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Importar modelo").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun camposDeSecretoOcultanElTexto() {
        compose.setContent {
            TemaRedact(oscuro = true, animaciones = false) {
                PantallaAjustes(
                    alAbrirGitHub = {},
                    alReiniciar = {},
                    vm = entorno.vm,
                    extensionesVm = entorno.extensionesVm
                )
            }
        }
        compose.waitForIdle()

        compose.onNodeWithText("Inteligencia artificial").performScrollTo().performClick()
        compose.waitForIdle()
        repeat(2) { indiceClave ->
            compose.onAllNodesWithText("Clave de API")[indiceClave].performScrollTo().performClick()
            compose.waitForIdle()
            compose.onNodeWithContentDescription("Clave").assert(
                SemanticsMatcher.keyIsDefined(SemanticsProperties.Password)
            )
            compose.onNodeWithText("Cancelar").performClick()
            compose.waitForIdle()
        }

        compose.onNodeWithContentDescription("Volver a Ajustes").performClick()
        compose.waitForIdle()

        compose.onNodeWithText("Privacidad y seguridad").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Bloqueo con PIN").performClick()
        compose.waitForIdle()
        compose.onNodeWithContentDescription("PIN (4 a 8 dígitos)").assert(
            SemanticsMatcher.keyIsDefined(SemanticsProperties.Password)
        )
        compose.onNodeWithContentDescription("Confirmar PIN").assert(
            SemanticsMatcher.keyIsDefined(SemanticsProperties.Password)
        )
        compose.onNodeWithContentDescription("PIN (4 a 8 dígitos)").performTextInput("1234")
        compose.onNodeWithContentDescription("Confirmar PIN").performTextInput("1234")
        compose.onNodeWithText("Guardar").performClick()
        esperarHasta { runBlocking { entorno.preferencias.actuales().bloqueoPin } }

        compose.onNodeWithText("Cambiar PIN").performClick()
        compose.waitForIdle()
        compose.onNodeWithContentDescription("PIN actual").assert(
            SemanticsMatcher.keyIsDefined(SemanticsProperties.Password)
        )
        compose.onNodeWithText("Cancelar").performClick()
        compose.waitForIdle()

        compose.onNodeWithText("Bloqueo con PIN").performClick()
        compose.waitForIdle()
        compose.onNodeWithContentDescription("PIN actual").assert(
            SemanticsMatcher.keyIsDefined(SemanticsProperties.Password)
        )
    }

    @Test
    fun contrasteAACumpleEnOscuroClaroYAltoContrasteConFondoLuces() {
        val variantes = listOf(
            "claro" to (PaletaRedact.para(oscuro = false, altoContraste = false) to PaletaCristal.para(oscuro = false, altoContraste = false)),
            "oscuro" to (PaletaRedact.para(oscuro = true, altoContraste = false) to PaletaCristal.para(oscuro = true, altoContraste = false)),
            "claro alto contraste" to (PaletaRedact.para(oscuro = false, altoContraste = true) to PaletaCristal.para(oscuro = false, altoContraste = true)),
            "oscuro alto contraste" to (PaletaRedact.para(oscuro = true, altoContraste = true) to PaletaCristal.para(oscuro = true, altoContraste = true))
        )
        val fallos = ArrayList<String>()
        for ((nombre, par) in variantes) {
            val (colores, cristal) = par
            listOf(colores.fondo, colores.celda, colores.acentoSuave).forEach { base ->
                if (contraste(colores.texto, base) < 4.5) fallos.add("$nombre texto sobre base")
                if (contraste(colores.textoSecundario, base) < 4.5) fallos.add("$nombre textoSecundario sobre base")
            }
            for (pila in combinacionesDeLuces(cristal)) {
                var fondo = colores.fondo
                for (luz in pila) fondo = luz.compositeOver(fondo)
                val panel = cristal.panel.compositeOver(fondo)
                val control = cristal.control.compositeOver(fondo)
                if (contraste(colores.texto, fondo) < 4.5) fallos.add("$nombre texto sobre fondoLuces")
                listOf(panel, control).forEach { superficie ->
                    if (contraste(colores.texto, superficie) < 4.5) fallos.add("$nombre texto sobre superficie")
                    if (contraste(colores.textoSecundario, superficie) < 4.5) fallos.add("$nombre textoSecundario sobre superficie")
                }
                val respaldo = cristal.panel.copy(alpha = maxOf(cristal.panel.alpha, 0.92f)).compositeOver(fondo)
                if (contraste(colores.error, respaldo) < 4.5) fallos.add("$nombre error sobre respaldo")
                if (contraste(colores.sobreAcento, colores.error) < 4.5) fallos.add("$nombre sobreAcento sobre error")
                if (contraste(colores.sobreAcento, colores.acento) < 4.5) fallos.add("$nombre sobreAcento sobre acento")
            }
        }
        assertTrue(fallos.joinToString("\n"), fallos.isEmpty())
    }

    @Test
    fun listaPrincipalYTresSeccionesCumplen48DpY200PorCientoEnTodosLosTemas() {
        val modos = listOf(
            true to false,
            false to false,
            true to true,
            false to true
        )
        var indiceModo by mutableIntStateOf(0)
        compose.setContent {
            val densidad = LocalDensity.current
            val (oscuro, altoContraste) = modos[indiceModo]
            key(indiceModo) {
                CompositionLocalProvider(LocalDensity provides Density(densidad.density, 2f)) {
                    TemaRedact(
                        oscuro = oscuro,
                        escalaTexto = 1f,
                        altoContraste = altoContraste,
                        animaciones = false
                    ) {
                        Box(Modifier.width(360.dp).height(800.dp).testTag("raizAjustes")) {
                            PantallaAjustes(
                                alAbrirGitHub = {},
                                alReiniciar = {},
                                vm = entorno.vm,
                                extensionesVm = entorno.extensionesVm
                            )
                        }
                    }
                }
            }
        }

        for (indice in modos.indices) {
            indiceModo = indice
            compose.waitForIdle()
            compose.onNodeWithText("Tu perfil").performScrollTo().assertHeightIsAtLeast(48.dp)
            textoSinCortesHorizontales("Ajustes")
            textoSinCortesHorizontales("Tu perfil")
            compose.onNodeWithText("Editor").performScrollTo().assertHeightIsAtLeast(48.dp)
            textoSinCortesHorizontales("Editor")

            compose.onNodeWithText("Editor").performClick()
            compose.waitForIdle()
            compose.onNodeWithContentDescription("Volver a Ajustes").assertHeightIsAtLeast(48.dp)
            compose.onNodeWithContentDescription("Cierre automático").performScrollTo().assertHeightIsAtLeast(48.dp)
            textoSinCortesHorizontales("Cierre automático")
            compose.onNodeWithContentDescription("Volver a Ajustes").performClick()
            compose.waitForIdle()

            compose.onNodeWithText("Tipografía").performScrollTo().assertHeightIsAtLeast(48.dp).performClick()
            compose.waitForIdle()
            compose.onNodeWithContentDescription("Escala del texto de la interfaz").performScrollTo().assertHeightIsAtLeast(48.dp)
            textoSinCortesHorizontales("Escala del texto de la interfaz")
            compose.onNodeWithText("Monoespaciada del sistema").performScrollTo().assertHeightIsAtLeast(48.dp)
            textoSinCortesHorizontales("Monoespaciada del sistema")
            compose.onNodeWithContentDescription("Volver a Ajustes").performClick()
            compose.waitForIdle()

            compose.onNodeWithText("Privacidad y seguridad").performScrollTo().assertHeightIsAtLeast(48.dp).performClick()
            compose.waitForIdle()
            compose.onNodeWithContentDescription("Bloqueo con PIN").performScrollTo().assertHeightIsAtLeast(48.dp)
            textoSinCortesHorizontales("Bloqueo con PIN")
            compose.onNodeWithContentDescription("Volver a Ajustes").performClick()
            compose.waitForIdle()
        }
    }

    @Test
    fun filaLicenciasTercerosAbreTextoConLlamaCppYLgpl() {
        compose.setContent {
            TemaRedact(oscuro = true, animaciones = false) {
                PantallaAjustes(
                    alAbrirGitHub = {},
                    alReiniciar = {},
                    vm = entorno.vm,
                    extensionesVm = entorno.extensionesVm
                )
            }
        }
        compose.waitForIdle()

        compose.onNodeWithText("Acerca de").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Licencias de terceros").performScrollTo().performClick()
        compose.waitForIdle()

        compose.onNodeWithTag("textoLicenciasTerceros")
            .assert(hasText("llama.cpp", substring = true))
            .assert(hasText("LGPL", substring = true))
            .assert(hasText("llamacpp-kotlin", substring = true))
            .assert(hasText("PSF", substring = true))
            .assert(hasText("Dagger/Hilt", substring = true))

        compose.onNodeWithText("LGPL-2.1").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("textoLicenciasTerceros")
            .assert(hasText("GNU LESSER GENERAL PUBLIC LICENSE", substring = true))

        compose.onNodeWithText("PSF").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("textoLicenciasTerceros")
            .assert(hasText("PYTHON SOFTWARE FOUNDATION LICENSE", substring = true))

        compose.onNodeWithContentDescription("Cerrar").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("textoLicenciasTerceros").assertDoesNotExist()
    }

    @Test
    fun archivosDeAjustesNoImportanClasicoNiMaterial3NiTienenComentarios() {
        val raizAjustes = archivoFuente("funcionalidades/ajustes")
        assertTrue(raizAjustes.exists())
        val archivos = raizAjustes.walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()
        assertTrue(archivos.isNotEmpty())
        val errores = ArrayList<String>()
        val regexMaterial3 = Regex("""import\s+androidx\.compose\.material3\.(?!Icons\b)""")
        val regexCadenas = Regex("\"(?:\\\\.|[^\"\\\\])*\"")
        archivos.forEach { archivo ->
            val contenido = archivo.readText()
            val sinCadenas = contenido.replace(regexCadenas, "\"\"")
            if (contenido.contains("base.diseno.clasico")) errores.add("${archivo.name}: importa base.diseno.clasico")
            if (regexMaterial3.containsMatchIn(contenido)) errores.add("${archivo.name}: importa material3")
            if (sinCadenas.contains("//") || sinCadenas.contains("/*")) errores.add("${archivo.name}: contiene comentarios")
        }
        assertTrue(errores.joinToString("\n"), errores.isEmpty())
    }
}
