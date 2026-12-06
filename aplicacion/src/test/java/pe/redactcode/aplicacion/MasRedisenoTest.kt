package pe.redactcode.aplicacion

import android.app.Application
import android.content.ClipboardManager
import android.content.Context
import android.os.Looper
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.hasScrollToKeyAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import pe.redactcode.aplicacion.base.archivos.GestorArchivos
import pe.redactcode.aplicacion.base.base_datos.BaseDatosRedactCode
import pe.redactcode.aplicacion.base.base_datos.FragmentoCodigoEntidad
import pe.redactcode.aplicacion.base.base_datos.RepasoEntidad
import pe.redactcode.aplicacion.base.diseno.ColoresIcono
import pe.redactcode.aplicacion.base.diseno.PaletaRedact
import pe.redactcode.aplicacion.base.diseno.TemaRedact
import pe.redactcode.aplicacion.base.ejecucion.MotorJavaScriptCompuesto
import pe.redactcode.aplicacion.base.ejecucion.MotorJavaScriptSandbox
import pe.redactcode.aplicacion.base.ejecucion.PuentePython
import pe.redactcode.aplicacion.base.preferencias.RepositorioPreferencias
import pe.redactcode.aplicacion.base.seguridad.AlmacenCredenciales
import pe.redactcode.aplicacion.base.seguridad.CifradorKeystore
import pe.redactcode.aplicacion.datos.PlantillaProyecto
import pe.redactcode.aplicacion.datos.RepositorioActividad
import pe.redactcode.aplicacion.datos.RepositorioAprendizaje
import pe.redactcode.aplicacion.datos.RepositorioFragmentos
import pe.redactcode.aplicacion.datos.RepositorioGitHub
import pe.redactcode.aplicacion.datos.RepositorioPerfil
import pe.redactcode.aplicacion.datos.RepositorioProyectos
import pe.redactcode.aplicacion.datos.ServicioCodigo
import pe.redactcode.aplicacion.datos.asistente.ProveedorAsistenteAnthropic
import pe.redactcode.aplicacion.datos.comoDia
import pe.redactcode.aplicacion.funcionalidades.fragmentos.EditarFragmentoViewModel
import pe.redactcode.aplicacion.funcionalidades.fragmentos.FragmentosViewModel
import pe.redactcode.aplicacion.funcionalidades.fragmentos.PantallaEditarFragmento
import pe.redactcode.aplicacion.funcionalidades.fragmentos.PantallaFragmentos
import pe.redactcode.aplicacion.funcionalidades.fragmentos.PantallaRepaso
import pe.redactcode.aplicacion.funcionalidades.fragmentos.RepasoViewModel
import pe.redactcode.aplicacion.funcionalidades.github.GitHubViewModel
import pe.redactcode.aplicacion.funcionalidades.github.PantallaGitHub
import pe.redactcode.aplicacion.funcionalidades.github.PantallaPublicarGitHub
import pe.redactcode.aplicacion.funcionalidades.github.PublicarGitHubViewModel
import pe.redactcode.aplicacion.funcionalidades.mentor.MentorViewModel
import pe.redactcode.aplicacion.funcionalidades.mentor.PantallaMentor
import pe.redactcode.aplicacion.navegacion.Ajustes
import pe.redactcode.aplicacion.navegacion.Fragmentos
import pe.redactcode.aplicacion.navegacion.GitHub
import pe.redactcode.aplicacion.navegacion.LocalRellenoInferiorPestanas
import pe.redactcode.aplicacion.navegacion.Mas
import pe.redactcode.aplicacion.navegacion.Mentor
import pe.redactcode.aplicacion.navegacion.PantallaMas
import pe.redactcode.aplicacion.navegacion.Progreso
import pe.redactcode.aplicacion.navegacion.Publicar
import pe.redactcode.nucleo.github.ClienteGitHub
import pe.redactcode.nucleo.javascript.MotorRhino
import pe.redactcode.nucleo.javascript.ServicioJavaScript
import pe.redactcode.nucleo.modelo.Lenguaje
import java.io.File
import java.time.LocalDate
import java.util.Base64

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "w400dp-h900dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MasRedisenoTest {
    @get:Rule
    val compose = createComposeRule()

    private lateinit var contexto: Application
    private lateinit var bd: BaseDatosRedactCode
    private lateinit var gestor: GestorArchivos
    private lateinit var motor: MotorJavaScriptCompuesto
    private lateinit var preferencias: RepositorioPreferencias
    private lateinit var credenciales: AlmacenCredenciales
    private lateinit var servicio: ServicioCodigo
    private lateinit var proyectos: RepositorioProyectos
    private lateinit var actividad: RepositorioActividad
    private lateinit var perfil: RepositorioPerfil
    private lateinit var aprendizaje: RepositorioAprendizaje
    private lateinit var fragmentos: RepositorioFragmentos
    private var despachadorGitHub: (String) -> Pair<Int, String> = { 404 to "{}" }
    private lateinit var repoGitHub: RepositorioGitHub

    private class CifradorPrueba : CifradorKeystore() {
        override fun cifrar(texto: String): String =
            Base64.getEncoder().encodeToString(texto.toByteArray(Charsets.UTF_8))

        override fun descifrar(cifrado: String): String =
            String(Base64.getDecoder().decode(cifrado), Charsets.UTF_8)
    }

    @Before
    fun preparar() {
        contexto = ApplicationProvider.getApplicationContext()
        bd = Room.inMemoryDatabaseBuilder(contexto, BaseDatosRedactCode::class.java).allowMainThreadQueries().build()
        gestor = GestorArchivos(contexto).apply { raiz.deleteRecursively(); raiz.mkdirs() }
        motor = MotorJavaScriptCompuesto(MotorJavaScriptSandbox(contexto), MotorRhino())
        preferencias = RepositorioPreferencias(contexto)
        credenciales = AlmacenCredenciales(contexto, CifradorPrueba())
        runBlocking { credenciales.eliminarTodo() }
        servicio = ServicioCodigo(
            PuentePython(contexto),
            ServicioJavaScript(motor, motor),
            ProveedorAsistenteAnthropic(credenciales, preferencias)
        )
        proyectos = RepositorioProyectos(bd.proyectoDao(), bd.archivoDao(), gestor)
        actividad = RepositorioActividad(bd.actividadDao())
        perfil = RepositorioPerfil(bd.perfilDao())
        aprendizaje = RepositorioAprendizaje(bd.registroErrorDao(), bd.retoDao(), bd.perfilAprendizajeDao(), perfil, proyectos)
        fragmentos = RepositorioFragmentos(bd.fragmentoDao(), actividad)
        val clienteHttp = OkHttpClient.Builder()
            .addInterceptor { cadena ->
                val url = cadena.request().url
                val ruta = url.encodedPath + (url.encodedQuery?.let { "?$it" } ?: "")
                val (codigo, cuerpo) = despachadorGitHub(ruta)
                Response.Builder()
                    .request(cadena.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(codigo)
                    .message(if (codigo in 200..299) "OK" else "Error")
                    .body(cuerpo.toResponseBody("application/json".toMediaType()))
                    .build()
            }
            .build()
        val cliente = ClienteGitHub(
            proveedorToken = { credenciales.leerSincrono(AlmacenCredenciales.TOKEN_GITHUB) },
            urlBase = "https://api.github.com/",
            clienteBase = clienteHttp
        )
        repoGitHub = RepositorioGitHub(cliente, credenciales, proyectos)
    }

    @After
    fun cerrar() {
        bd.close()
        motor.cerrar()
        gestor.raiz.deleteRecursively()
    }

    private fun contraste(a: Color, b: Color): Double {
        val la = a.luminance().toDouble()
        val lb = b.luminance().toDouble()
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }

    private fun esperarHasta(tiempoMs: Long = 5_000, condicion: () -> Boolean) {
        compose.waitUntil(tiempoMs) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            condicion()
        }
        compose.waitForIdle()
    }

    private fun montar(
        oscuro: Boolean = true,
        escalaFuente: Float = 1f,
        ancho: Int = 390,
        alto: Int = 844,
        contenido: @Composable () -> Unit
    ) {
        compose.setContent {
            val densidad = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(densidad.density, escalaFuente),
                LocalRellenoInferiorPestanas provides 80.dp
            ) {
                TemaRedact(oscuro = oscuro, animaciones = false) {
                    Box(Modifier.width(ancho.dp).height(alto.dp).testTag("raizMas")) {
                        contenido()
                    }
                }
            }
        }
    }

    private fun textoSinCortesHorizontales(texto: String) {
        val nodos = compose.onAllNodesWithText(texto, useUnmergedTree = true).fetchSemanticsNodes()
        assertTrue("No se encontro '$texto'", nodos.isNotEmpty())
        val limitesRaiz = compose.onNodeWithTag("raizMas").fetchSemanticsNode().boundsInRoot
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

    @Test
    fun cadaEntradaDeMasAbreSuPantalla() {
        lateinit var nav: NavHostController
        montar {
            nav = rememberNavController()
            NavHost(nav, startDestination = Mas) {
                composable<Mas> { PantallaMas(nav) }
                composable<Mentor> { BasicText("destino:Mentor") }
                composable<Fragmentos> { BasicText("destino:Fragmentos") }
                composable<Progreso> { BasicText("destino:Progreso") }
                composable<GitHub> { BasicText("destino:GitHub") }
                composable<Ajustes> { BasicText("destino:Ajustes") }
            }
        }
        compose.waitForIdle()

        val entradas = listOf(
            "Mentor de programación" to Mentor::class,
            "Biblioteca de fragmentos" to Fragmentos::class,
            "Progreso" to Progreso::class,
            "GitHub" to GitHub::class,
            "Ajustes" to Ajustes::class
        )

        entradas.forEach { (titulo, ruta) ->
            compose.onNodeWithText(titulo).assertIsDisplayed().performClick()
            compose.waitForIdle()
            assertTrue("No abrio $titulo", compose.runOnIdle { nav.currentDestination!!.hasRoute(ruta) })
            compose.runOnIdle { nav.popBackStack() }
            compose.waitForIdle()
            assertTrue(compose.runOnIdle { nav.currentDestination!!.hasRoute(Mas::class) })
        }
    }

    @Test
    fun mentorMuestraEstadoVacioYRespondeLocalmente() {
        val vm = MentorViewModel(servicio, aprendizaje)
        montar {
            PantallaMentor(alVolver = {}, alAbrirReto = {}, vm = vm)
        }
        compose.onNodeWithText("¿En qué te ayudo?").performScrollTo().assertIsDisplayed()

        compose.onNode(hasScrollToKeyAction()).performScrollToKey("lenguajes_mentor")
        compose.onNodeWithText("JavaScript").performClick()
        compose.onNodeWithContentDescription("Código").performScrollTo().performTextInput("const x = 10;\nconsole.log(x);")
        compose.onNodeWithText("Preguntar al mentor").performScrollTo().performClick()

        esperarHasta { vm.estado.value.respuesta != null }
        compose.onNode(hasScrollToKeyAction()).performScrollToKey("lineas_mentor")
        compose.onNodeWithText("LÍNEA POR LÍNEA").assertIsDisplayed()

        compose.onNode(hasScrollToKeyAction()).performScrollToKey("tipos_mentor")
        compose.onNodeWithText("Explicar concepto").performScrollTo().performClick()
        compose.waitForIdle()
        assertTrue(compose.onAllNodesWithText("Pega o escribe tu código aquí").fetchSemanticsNodes().isEmpty())
        compose.onNodeWithText("Variables").assertIsDisplayed()
    }

    @Test
    fun accionesDeFragmentosFuncionan() {
        var idEditado: Long? = -1L
        var repasoAbierto = 0
        var proyectoAbierto: Pair<Long, String>? = null

        val ahora = System.currentTimeMillis()
        val idUno = runBlocking {
            val id = bd.fragmentoDao().insertar(
                FragmentoCodigoEntidad(
                    titulo = "Saludo Python",
                    descripcion = "Imprime saludo",
                    codigo = "def saludar():\n    print('Hola')",
                    lenguaje = Lenguaje.PYTHON.name,
                    etiquetas = "basico,texto",
                    repasoActivo = true,
                    creadoEn = ahora,
                    modificadoEn = ahora
                )
            )
            bd.fragmentoDao().guardarRepaso(RepasoEntidad(fragmentoId = id, proximaFecha = LocalDate.now().comoDia()))
            id
        }

        val vm = FragmentosViewModel(fragmentos, proyectos)
        montar {
            PantallaFragmentos(
                alEditar = { idEditado = it },
                alRepasar = { repasoAbierto++ },
                alAbrirArchivo = { p, r -> proyectoAbierto = p to r },
                vm = vm
            )
        }
        esperarHasta { compose.onAllNodesWithText("Saludo Python").fetchSemanticsNodes().isNotEmpty() }
        esperarHasta { compose.onAllNodesWithText("1 para repasar hoy").fetchSemanticsNodes().isNotEmpty() }

        compose.onNodeWithText("1 para repasar hoy").assertIsDisplayed().performClick()
        assertEquals(1, repasoAbierto)

        compose.mainClock.autoAdvance = false
        compose.onNodeWithContentDescription("Opciones de Saludo Python").performClick()
        compose.mainClock.advanceTimeByFrame()
        compose.waitForIdle()
        compose.onNodeWithText("Copiar código").assertIsDisplayed().performClick()
        compose.mainClock.autoAdvance = true

        val portapapeles = contexto.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        assertEquals("def saludar():\n    print('Hola')", portapapeles.primaryClip?.getItemAt(0)?.text?.toString())

        compose.mainClock.autoAdvance = false
        compose.onNodeWithContentDescription("Opciones de Saludo Python").performClick()
        compose.mainClock.advanceTimeByFrame()
        compose.waitForIdle()
        compose.onNodeWithText("Editar").performClick()
        compose.mainClock.autoAdvance = true
        assertEquals(idUno, idEditado)

        compose.mainClock.autoAdvance = false
        compose.onNodeWithContentDescription("Opciones de Saludo Python").performClick()
        compose.mainClock.advanceTimeByFrame()
        compose.waitForIdle()
        compose.onNodeWithText("Abrir en el editor").performClick()
        compose.mainClock.autoAdvance = true
        esperarHasta { proyectoAbierto != null }
        assertTrue(proyectoAbierto!!.second.endsWith(".py"))

        compose.mainClock.autoAdvance = false
        compose.onNodeWithContentDescription("Opciones de Saludo Python").performClick()
        compose.mainClock.advanceTimeByFrame()
        compose.waitForIdle()
        compose.onNodeWithText("Eliminar").performClick()
        compose.mainClock.advanceTimeByFrame()
        compose.waitForIdle()
        compose.onNodeWithText("Eliminar fragmento").assertIsDisplayed()
        compose.onNodeWithText("Eliminar").performClick()
        compose.mainClock.autoAdvance = true

        esperarHasta { compose.onAllNodesWithText("Sin fragmentos").fetchSemanticsNodes().isNotEmpty() }
        assertNull(runBlocking { bd.fragmentoDao().obtener(idUno) })
    }

    @Test
    fun editarFragmentoYRepasoFuncionan() {
        var guardo = false
        var enRepaso by mutableStateOf(false)
        val vmEditar = EditarFragmentoViewModel(SavedStateHandle(mapOf("fragmentoId" to 0L)), fragmentos)
        val vmRepaso = RepasoViewModel(fragmentos)
        montar {
            if (!enRepaso) {
                PantallaEditarFragmento(alVolver = { guardo = true }, vm = vmEditar)
            } else {
                PantallaRepaso(alVolver = {}, vm = vmRepaso)
            }
        }
        compose.onNodeWithText("Nuevo fragmento").assertIsDisplayed()
        compose.onNodeWithContentDescription("Título").performTextInput("Suma rápida")
        compose.onNodeWithContentDescription("Código").performScrollTo().performTextInput("def suma(a, b): return a + b")
        compose.onNode(hasScrollToKeyAction()).performScrollToKey("guardar_fragmento")
        compose.onNodeWithText("Guardar").performClick()
        esperarHasta { guardo }

        val lista = runBlocking { fragmentos.fragmentos.first() }
        assertEquals(1, lista.size)
        val idNuevo = lista.first().fragmento.id
        runBlocking {
            val repasoExistente = bd.fragmentoDao().repasoDe(idNuevo)
            val repasoActualizado = (repasoExistente ?: RepasoEntidad(fragmentoId = idNuevo, proximaFecha = LocalDate.now().comoDia()))
                .copy(proximaFecha = LocalDate.now().comoDia())
            bd.fragmentoDao().guardarRepaso(repasoActualizado)
        }

        enRepaso = true
        esperarHasta { compose.onAllNodesWithText("Suma rápida").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Mostrar código").performClick()
        esperarHasta { compose.onAllNodesWithText("Bien").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Bien").performClick()
        esperarHasta { compose.onAllNodesWithText("¡Repaso al día!").fetchSemanticsNodes().isNotEmpty() }
    }

    @Test
    fun githubMuestraErrorConTokenInvalidoYMuestraRepositoriosYAlertaAlDesconectar() {
        var autenticado = false
        despachadorGitHub = { ruta ->
            when (ruta) {
                "/user" -> if (autenticado) {
                    200 to """{"login":"dev_pe","name":"Dev"}"""
                } else {
                    401 to """{"message":"Bad credentials"}"""
                }
                "/user/repos?per_page=100&sort=updated&page=1" -> 200 to """
                    [
                      {"id":1,"name":"secreto","full_name":"dev_pe/secreto","private":true,"description":"Repo privado","default_branch":"main","owner":{"login":"dev_pe"}},
                      {"id":2,"name":"publico","full_name":"dev_pe/publico","private":false,"description":"Repo publico","default_branch":"main","owner":{"login":"dev_pe"}}
                    ]
                """.trimIndent()
                "/repos/dev_pe/secreto/branches?per_page=100" -> 200 to """[{"name":"main","commit":{"sha":"abc123"},"protected":false}]"""
                "/repos/dev_pe/secreto/contents?ref=main" -> 200 to """[{"name":"main.py","path":"main.py","sha":"s1","type":"file","size":12}]"""
                else -> 404 to "{}"
            }
        }

        val vm = GitHubViewModel(repoGitHub)
        montar {
            PantallaGitHub(alVolver = {}, alAbrirProyecto = {}, vm = vm)
        }
        compose.onNodeWithText("Conecta tu cuenta con un token personal").assertIsDisplayed()
        compose.onNodeWithContentDescription("Token de GitHub").performScrollTo().performTextInput("token_falso_de_prueba_123456")
        compose.onNodeWithText("Conectar").performScrollTo().assertIsEnabled().performClick()

        esperarHasta {
            compose.onAllNodesWithText("El token no es válido o expiró. Vuelve a conectar tu cuenta.").fetchSemanticsNodes().isNotEmpty()
        }

        autenticado = true
        compose.onNodeWithText("Conectar").performClick()
        esperarHasta { compose.onAllNodesWithText("Conectado como @dev_pe").fetchSemanticsNodes().isNotEmpty() }

        esperarHasta { compose.onAllNodesWithText("dev_pe/secreto").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("dev_pe/secreto").assertIsDisplayed()
        compose.onNodeWithText("Privado").assertIsDisplayed()

        compose.onNodeWithText("dev_pe/secreto").performClick()
        esperarHasta { compose.onAllNodesWithText("main.py").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Clonar el repositorio completo").assertIsDisplayed()

        compose.onNodeWithContentDescription("Desconectar cuenta").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Desconectar cuenta").assertIsDisplayed()
        compose.onNodeWithText("Desconectar").performClick()

        esperarHasta { compose.onAllNodesWithText("Conecta tu cuenta con un token personal").fetchSemanticsNodes().isNotEmpty() }
    }

    @Test
    fun pantallasDeMasNoSeCortanA360DpConTextoAl200PorCiento() {
        runBlocking {
            val id = bd.fragmentoDao().insertar(
                FragmentoCodigoEntidad(
                    titulo = "Utilidad",
                    descripcion = "Ejemplo",
                    codigo = "print(1)",
                    lenguaje = Lenguaje.PYTHON.name,
                    etiquetas = "demo",
                    repasoActivo = true,
                    creadoEn = 1L,
                    modificadoEn = 1L
                )
            )
            bd.fragmentoDao().guardarRepaso(RepasoEntidad(fragmentoId = id, proximaFecha = LocalDate.now().comoDia()))
        }
        val idProyecto = runBlocking { proyectos.crear("Demo", "", PlantillaProyecto.PYTHON) }
        val vmMentor = MentorViewModel(servicio, aprendizaje)
        val vmFragmentos = FragmentosViewModel(fragmentos, proyectos)
        val vmEditar = EditarFragmentoViewModel(SavedStateHandle(mapOf("fragmentoId" to 0L)), fragmentos)
        val vmRepaso = RepasoViewModel(fragmentos)
        val vmGitHub = GitHubViewModel(repoGitHub)
        val vmPublicar = PublicarGitHubViewModel(
            SavedStateHandle(mapOf("proyectoId" to idProyecto, "ruta" to "main.py")),
            repoGitHub,
            proyectos
        )

        var pantallaActual by mutableStateOf(0)
        var oscuroActual by mutableStateOf(true)

        compose.setContent {
            val densidad = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(densidad.density, 2f),
                LocalRellenoInferiorPestanas provides 80.dp
            ) {
                TemaRedact(oscuro = oscuroActual, animaciones = false) {
                    Box(Modifier.width(360.dp).height(800.dp).testTag("raizMas")) {
                        when (pantallaActual) {
                            0 -> PantallaMas(rememberNavController())
                            1 -> PantallaMentor(alVolver = {}, alAbrirReto = {}, vm = vmMentor)
                            2 -> PantallaFragmentos(alEditar = {}, alRepasar = {}, alAbrirArchivo = { _, _ -> }, vm = vmFragmentos)
                            3 -> PantallaEditarFragmento(alVolver = {}, vm = vmEditar)
                            4 -> PantallaRepaso(alVolver = {}, vm = vmRepaso)
                            5 -> PantallaGitHub(alVolver = {}, alAbrirProyecto = {}, vm = vmGitHub)
                            6 -> PantallaPublicarGitHub(alVolver = {}, alConectar = {}, vm = vmPublicar)
                        }
                    }
                }
            }
        }

        compose.waitForIdle()
        textoSinCortesHorizontales("Más")
        textoSinCortesHorizontales("Mentor de programación")
        compose.onNode(hasScrollToKeyAction()).performScrollToKey("ajustes_mas")
        textoSinCortesHorizontales("Ajustes")

        oscuroActual = false
        pantallaActual = 1
        compose.waitForIdle()
        textoSinCortesHorizontales("Mentor de programación")
        compose.onNode(hasScrollToKeyAction()).performScrollToKey("boton_consultar_mentor")
        textoSinCortesHorizontales("Preguntar al mentor")

        oscuroActual = true
        pantallaActual = 2
        esperarHasta { compose.onAllNodesWithText("Utilidad").fetchSemanticsNodes().isNotEmpty() }
        esperarHasta { compose.onAllNodesWithText("1 para repasar hoy").fetchSemanticsNodes().isNotEmpty() }
        textoSinCortesHorizontales("Biblioteca de fragmentos")
        textoSinCortesHorizontales("1 para repasar hoy")
        textoSinCortesHorizontales("Utilidad")

        oscuroActual = false
        pantallaActual = 3
        compose.waitForIdle()
        textoSinCortesHorizontales("Nuevo fragmento")
        compose.onNode(hasScrollToKeyAction()).performScrollToKey("guardar_fragmento")
        textoSinCortesHorizontales("Guardar")

        oscuroActual = true
        pantallaActual = 4
        esperarHasta { compose.onAllNodesWithText("Utilidad").fetchSemanticsNodes().isNotEmpty() }
        textoSinCortesHorizontales("Repaso")
        textoSinCortesHorizontales("Utilidad")

        oscuroActual = false
        pantallaActual = 5
        compose.waitForIdle()
        textoSinCortesHorizontales("GitHub")
        compose.onNodeWithText("Conectar").performScrollTo()
        textoSinCortesHorizontales("Conectar")

        oscuroActual = true
        pantallaActual = 6
        compose.waitForIdle()
        textoSinCortesHorizontales("Publicar en GitHub")
        textoSinCortesHorizontales("Cuenta sin conectar")
    }

    @Test
    fun coloresYContrasteDePantallasCumplenAA() {
        val coloresCuadro = ColoresIcono.todos
        coloresCuadro.forEach { fondo ->
            val ratio = contraste(Color.White, fondo)
            assertTrue("Contraste insuficiente blanco sobre $fondo: $ratio", ratio >= 4.5)
        }

        val variantes = listOf(
            "claro" to PaletaRedact.para(oscuro = false, altoContraste = false),
            "oscuro" to PaletaRedact.para(oscuro = true, altoContraste = false),
            "claro alto contraste" to PaletaRedact.para(oscuro = false, altoContraste = true),
            "oscuro alto contraste" to PaletaRedact.para(oscuro = true, altoContraste = true)
        )
        for ((nombre, colores) in variantes) {
            val pares = listOf(
                "texto/celda" to (colores.texto to colores.celda),
                "textoSecundario/celda" to (colores.textoSecundario to colores.celda),
                "error/celda" to (colores.error to colores.celda),
                "exito/celda" to (colores.exito to colores.celda),
                "textoTintado/acentoSuave" to (colores.textoTintado to colores.acentoSuave)
            )
            pares.forEach { (etiqueta, par) ->
                val ratio = contraste(par.first, par.second)
                assertTrue("$etiqueta en $nombre: $ratio", ratio >= 4.5)
            }
        }
    }

    @Test
    fun archivosRedisenadosDeMasYSecundariasNoImportanDisenoClasicoNiMaterial3() {
        val rutas = listOf(
            "navegacion/PantallaMas.kt",
            "navegacion/NavegacionPrincipal.kt",
            "funcionalidades/mentor/PantallaMentor.kt",
            "funcionalidades/mentor/MentorViewModel.kt",
            "funcionalidades/fragmentos/PantallaFragmentos.kt",
            "funcionalidades/fragmentos/PantallaEditarFragmento.kt",
            "funcionalidades/fragmentos/PantallaRepaso.kt",
            "funcionalidades/fragmentos/FragmentosViewModel.kt",
            "funcionalidades/fragmentos/EditarFragmentoViewModel.kt",
            "funcionalidades/fragmentos/RepasoViewModel.kt",
            "funcionalidades/github/PantallaGitHub.kt",
            "funcionalidades/github/PantallaPublicarGitHub.kt",
            "funcionalidades/github/GitHubViewModel.kt",
            "funcionalidades/github/PublicarGitHubViewModel.kt"
        )
        rutas.forEach { relativa ->
            val archivo = File("src/main/java/pe/redactcode/aplicacion/$relativa").takeIf { it.exists() }
                ?: File("aplicacion/src/main/java/pe/redactcode/aplicacion/$relativa")
            val contenido = archivo.readText()
            assertFalse("${archivo.name} importa clasico", contenido.contains("base.diseno.clasico"))
            assertFalse("${archivo.name} importa material3", contenido.contains("androidx.compose.material3"))
        }
    }
}
