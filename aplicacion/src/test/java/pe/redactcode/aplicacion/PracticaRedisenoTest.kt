package pe.redactcode.aplicacion

import android.app.Application
import android.net.Uri
import android.os.Looper
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToKeyAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityOptionsCompat
import androidx.lifecycle.SavedStateHandle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
import pe.redactcode.aplicacion.base.base_datos.IntentoRetoEntidad
import pe.redactcode.aplicacion.base.diseno.PaletaRedact
import pe.redactcode.aplicacion.base.diseno.TemaRedact
import pe.redactcode.aplicacion.base.ejecucion.MotorJavaScriptCompuesto
import pe.redactcode.aplicacion.base.ejecucion.MotorJavaScriptSandbox
import pe.redactcode.aplicacion.base.ejecucion.PuentePython
import pe.redactcode.aplicacion.base.preferencias.RepositorioPreferencias
import pe.redactcode.aplicacion.base.seguridad.AlmacenCredenciales
import pe.redactcode.aplicacion.base.seguridad.CifradorKeystore
import pe.redactcode.aplicacion.datos.RepositorioActividad
import pe.redactcode.aplicacion.datos.RepositorioAprendizaje
import pe.redactcode.aplicacion.datos.RepositorioPerfil
import pe.redactcode.aplicacion.datos.RepositorioProyectos
import pe.redactcode.aplicacion.datos.RepositorioRetos
import pe.redactcode.aplicacion.datos.ServicioCodigo
import pe.redactcode.aplicacion.datos.asistente.ProveedorAsistenteAnthropic
import pe.redactcode.aplicacion.funcionalidades.practica.PantallaPractica
import pe.redactcode.aplicacion.funcionalidades.practica.PantallaReto
import pe.redactcode.aplicacion.funcionalidades.practica.PracticaViewModel
import pe.redactcode.aplicacion.funcionalidades.practica.RetoViewModel
import pe.redactcode.aplicacion.funcionalidades.proyectos.colorLenguaje
import pe.redactcode.aplicacion.navegacion.LocalRellenoInferiorPestanas
import pe.redactcode.aplicacion.navegacion.Practica
import pe.redactcode.aplicacion.navegacion.Reto
import pe.redactcode.nucleo.javascript.MotorRhino
import pe.redactcode.nucleo.javascript.ServicioJavaScript
import pe.redactcode.nucleo.modelo.Lenguaje
import pe.redactcode.nucleo.retos.CatalogoRetos
import pe.redactcode.nucleo.retos.ResultadoCaso
import pe.redactcode.nucleo.retos.ResultadoPruebas
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PracticaRedisenoTest {
    @get:Rule
    val compose = createComposeRule()

    private lateinit var contexto: Application
    private lateinit var bd: BaseDatosRedactCode
    private lateinit var gestor: GestorArchivos
    private lateinit var motor: MotorJavaScriptCompuesto
    private lateinit var preferencias: RepositorioPreferencias
    private lateinit var retos: RepositorioRetos

    @Before
    fun preparar() {
        contexto = ApplicationProvider.getApplicationContext()
        bd = Room.inMemoryDatabaseBuilder(contexto, BaseDatosRedactCode::class.java).allowMainThreadQueries().build()
        gestor = GestorArchivos(contexto).apply { raiz.deleteRecursively(); raiz.mkdirs() }
        motor = MotorJavaScriptCompuesto(MotorJavaScriptSandbox(contexto), MotorRhino())
        preferencias = RepositorioPreferencias(contexto)
        val proveedor = ProveedorAsistenteAnthropic(AlmacenCredenciales(contexto, CifradorKeystore()), preferencias)
        val servicio = ServicioCodigo(PuentePython(contexto), ServicioJavaScript(motor, motor), proveedor)
        val proyectos = RepositorioProyectos(bd.proyectoDao(), bd.archivoDao(), gestor)
        val actividad = RepositorioActividad(bd.actividadDao())
        val perfil = RepositorioPerfil(bd.perfilDao())
        val aprendizaje = RepositorioAprendizaje(bd.registroErrorDao(), bd.retoDao(), bd.perfilAprendizajeDao(), perfil, proyectos)
        retos = RepositorioRetos(bd.retoDao(), servicio, actividad, aprendizaje)
        runBlocking { retos.sincronizarCatalogo() }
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
        registroResultados: ActivityResultRegistry? = null,
        contenido: @Composable () -> Unit
    ) {
        compose.setContent {
            val densidad = LocalDensity.current
            val propietario = registroResultados?.let {
                object : ActivityResultRegistryOwner {
                    override val activityResultRegistry: ActivityResultRegistry = it
                }
            }
            val cuerpo: @Composable () -> Unit = {
                CompositionLocalProvider(
                    LocalDensity provides Density(densidad.density, escalaFuente),
                    LocalRellenoInferiorPestanas provides 80.dp
                ) {
                    TemaRedact(oscuro = oscuro, animaciones = false) {
                        Box(Modifier.width(ancho.dp).height(alto.dp).testTag("raizPractica")) {
                            contenido()
                        }
                    }
                }
            }
            if (propietario != null) {
                CompositionLocalProvider(LocalActivityResultRegistryOwner provides propietario, content = cuerpo)
            } else {
                cuerpo()
            }
        }
    }

    private fun textoSinCortesHorizontales(texto: String) {
        val nodos = compose.onAllNodesWithText(texto, useUnmergedTree = true).fetchSemanticsNodes()
        assertTrue("No se encontro '$texto'", nodos.isNotEmpty())
        val limitesRaiz = compose.onNodeWithTag("raizPractica").fetchSemanticsNode().boundsInRoot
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
    fun filtrosDePracticaFiltranYPermitenLimpiar() {
        runBlocking {
            val primero = bd.retoDao().obtenerPorId("js-fund-doble")!!
            bd.retoDao().guardar(primero.copy(resuelto = true, mejorPuntaje = 100))
        }
        val vm = PracticaViewModel(retos, contexto)
        montar {
            PantallaPractica(alAbrirReto = {}, vm = vm)
        }
        esperarHasta { compose.onAllNodesWithText("Tu primer saludo").fetchSemanticsNodes().isNotEmpty() }

        compose.onNodeWithText("Resuelto").assertIsDisplayed()
        compose.onNodeWithText("Pendientes").performClick()
        esperarHasta { compose.onAllNodesWithText("El doble").fetchSemanticsNodes().isEmpty() }

        compose.onNodeWithText("Avanzado").performScrollTo().performClick()
        esperarHasta { compose.onAllNodesWithText("Búsqueda binaria").fetchSemanticsNodes().isNotEmpty() }
        assertTrue(compose.onAllNodesWithText("Tu primer saludo").fetchSemanticsNodes().isEmpty())

        compose.onNodeWithText("Python").performScrollTo().performClick()
        compose.onNodeWithText("Objetos").performScrollTo().performClick()
        esperarHasta { compose.onAllNodesWithText("Sin retos").fetchSemanticsNodes().isNotEmpty() }

        compose.onNodeWithText("Limpiar filtros").assertIsDisplayed().performClick()
        esperarHasta { compose.onAllNodesWithText("El doble").fetchSemanticsNodes().isNotEmpty() }
    }

    @Test
    fun cambioDePestanaEntreRetosEHistorial() {
        val vm = PracticaViewModel(retos, contexto)
        montar {
            PantallaPractica(alAbrirReto = {}, vm = vm)
        }
        esperarHasta { compose.onAllNodesWithText("Tu primer saludo").fetchSemanticsNodes().isNotEmpty() }

        compose.onNodeWithText("Historial").performClick()
        esperarHasta { compose.onAllNodesWithText("Sin intentos").fetchSemanticsNodes().isNotEmpty() }

        runBlocking {
            bd.retoDao().registrarIntento(
                IntentoRetoEntidad(
                    retoId = "js-fund-doble",
                    fecha = System.currentTimeMillis(),
                    aprobado = true,
                    puntaje = 100,
                    aprobados = 3,
                    total = 3,
                    duracionMs = 45,
                    codigo = "function doble(n) { return n * 2; }"
                )
            )
            bd.retoDao().registrarIntento(
                IntentoRetoEntidad(
                    retoId = "py-fund-saludo",
                    fecha = System.currentTimeMillis() - 10_000,
                    aprobado = false,
                    puntaje = 33,
                    aprobados = 1,
                    total = 3,
                    duracionMs = 90,
                    codigo = "def saludar(nombre): return ''"
                )
            )
        }

        esperarHasta { compose.onAllNodesWithText("El doble").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("3/3 · 100%").assertIsDisplayed()
        compose.onNodeWithText("1/3 · 33%").assertIsDisplayed()

        compose.onNodeWithText("Retos").performClick()
        esperarHasta { compose.onAllNodesWithText("Pendientes").fetchSemanticsNodes().isNotEmpty() }
    }

    @Test
    fun navegarYEvaluarRetoConFalloYSuperado() {
        val vmPractica = PracticaViewModel(retos, contexto)
        lateinit var vmReto: RetoViewModel

        montar {
            val nav = rememberNavController()
            NavHost(nav, startDestination = Practica) {
                composable<Practica> {
                    PantallaPractica(
                        alAbrirReto = { nav.navigate(Reto(it)) },
                        vm = vmPractica
                    )
                }
                composable<Reto> { entrada ->
                    val id = entrada.toRoute<Reto>().retoId
                    vmReto = androidx.compose.runtime.remember(id) {
                        RetoViewModel(
                            SavedStateHandle(mapOf("retoId" to id)),
                            retos,
                            preferencias
                        )
                    }
                    PantallaReto(
                        alVolver = { nav.popBackStack() },
                        vm = vmReto
                    )
                }
            }
        }
        esperarHasta { compose.onAllNodesWithText("El doble").fetchSemanticsNodes().isNotEmpty() }

        compose.onNodeWithText("El doble").performScrollTo().performClick()
        esperarHasta { compose.onAllNodesWithText("EJEMPLOS").fetchSemanticsNodes().isNotEmpty() }

        compose.onNodeWithText("doble(4) → 8").assertIsDisplayed()
        compose.onNodeWithText("Además hay 1 prueba(s) oculta(s).").assertIsDisplayed()

        compose.onNode(hasScrollToKeyAction()).performScrollToKey("pistas_reto")
        compose.onNodeWithText("Ver pista 1").performClick()
        esperarHasta { compose.onAllNodesWithText("1. Usa return n * 2;").fetchSemanticsNodes().isNotEmpty() }

        compose.onNode(hasScrollToKeyAction()).performScrollToKey("ir_al_codigo")
        compose.onNodeWithText("Ir al código").performClick()
        esperarHasta { compose.onAllNodesWithText("Evaluar").fetchSemanticsNodes().isNotEmpty() }

        vmReto.codigoActual = "function doble(n) { console.log(\"TRAZA_TEST\"); return n + 1; }"
        compose.onNodeWithText("Evaluar").performClick()
        esperarHasta(8_000) { compose.onAllNodesWithText("CASOS DE PRUEBA").fetchSemanticsNodes().isNotEmpty() }

        compose.onNodeWithText("0 de 3 pruebas aprobadas").assertIsDisplayed()
        compose.onNodeWithText("Prueba 1").assertIsDisplayed()
        compose.onNode(hasScrollToKeyAction()).performScrollToKey("salida_resultado")
        compose.onNodeWithText("TRAZA_TEST", substring = true).assertIsDisplayed()

        vmReto.codigoActual = "function doble(n) { return n * 2; }"
        compose.onNode(hasScrollToKeyAction()).performScrollToKey("reevaluar_resultado")
        compose.onNodeWithText("Evaluar").performClick()
        esperarHasta(8_000) { compose.onAllNodesWithText("¡Reto superado!").fetchSemanticsNodes().size >= 2 }

        assertEquals(2, compose.onAllNodesWithText("¡Reto superado!").fetchSemanticsNodes().size)
        val actualizado = runBlocking { bd.retoDao().obtenerPorId("js-fund-doble")!! }
        assertTrue(actualizado.resuelto)

        compose.mainClock.autoAdvance = false
        compose.onNodeWithContentDescription("Restablecer código inicial").performClick()
        compose.mainClock.advanceTimeByFrame()
        compose.waitForIdle()
        assertEquals(CatalogoRetos.buscar("js-fund-doble")!!.codigoInicial, vmReto.codigoActual)
        compose.onNodeWithText("Código restablecido").assertIsDisplayed()
        compose.mainClock.autoAdvance = true

        compose.onNodeWithContentDescription("Volver a Práctica").performClick()
        esperarHasta { compose.onAllNodesWithText("Práctica").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("El doble").assertIsDisplayed()
    }

    @Test
    fun importarRetosDesdeJsonEnMenuSuperior() {
        val archivoJson = File(contexto.cacheDir, "retos_extra.json").apply {
            writeText(
                """
                {
                  "formato": "redactcode.retos",
                  "version": 1,
                  "nombre": "Extra",
                  "retos": [
                    {
                      "id": "js-extra-triple",
                      "titulo": "El triple",
                      "enunciado": "Devuelve el triple de n.",
                      "categoria": "FUNCIONES",
                      "dificultad": "basico",
                      "lenguaje": "javascript",
                      "funcion": "triple",
                      "codigoInicial": "function triple(n) {\n  return 0;\n}",
                      "pistas": ["Multiplica n por 3"],
                      "pruebas": [
                        { "entrada": [2], "esperado": 6, "oculto": false }
                      ],
                      "minutosEstimados": 3
                    }
                  ]
                }
                """.trimIndent()
            )
        }
        val registro = object : ActivityResultRegistry() {
            override fun <I, O> onLaunch(
                requestCode: Int,
                contract: ActivityResultContract<I, O>,
                input: I,
                options: ActivityOptionsCompat?
            ) {
                dispatchResult(requestCode, Uri.fromFile(archivoJson))
            }
        }
        val vm = PracticaViewModel(retos, contexto)
        montar(registroResultados = registro) {
            PantallaPractica(alAbrirReto = {}, vm = vm)
        }
        esperarHasta { compose.onAllNodesWithText("El doble").fetchSemanticsNodes().isNotEmpty() }

        compose.mainClock.autoAdvance = false
        compose.onNodeWithContentDescription("Más opciones").assertIsDisplayed().performClick()
        compose.mainClock.advanceTimeByFrame()
        compose.waitForIdle()
        compose.onNodeWithText("Importar retos desde JSON").assertIsDisplayed().performClick()
        compose.mainClock.autoAdvance = true

        esperarHasta {
            vm.retos.value?.any { it.definicion.id == "js-extra-triple" } == true
        }
        compose.onNode(hasScrollToKeyAction()).performScrollToKey("js-extra-triple")
        compose.onNodeWithText("El triple").assertIsDisplayed()
        archivoJson.delete()
    }

    @Test
    @Config(qualifiers = "w400dp-h900dp")
    fun practicaNoSeCortaA360DpConTextoAl200PorCiento() {
        runBlocking {
            val doble = bd.retoDao().obtenerPorId("js-fund-doble")!!
            bd.retoDao().guardar(doble.copy(resuelto = true, mejorPuntaje = 100))
            bd.retoDao().registrarIntento(
                IntentoRetoEntidad(
                    retoId = "js-fund-doble",
                    fecha = System.currentTimeMillis(),
                    aprobado = true,
                    puntaje = 100,
                    aprobados = 3,
                    total = 3,
                    duracionMs = 30,
                    codigo = "function doble(n) { return n * 2; }"
                )
            )
        }
        val vm = PracticaViewModel(retos, contexto)
        montar(oscuro = true, escalaFuente = 2f, ancho = 360, alto = 800) {
            PantallaPractica(alAbrirReto = {}, vm = vm)
        }
        esperarHasta { compose.onAllNodesWithText("Tu primer saludo").fetchSemanticsNodes().isNotEmpty() }

        textoSinCortesHorizontales("Práctica")
        textoSinCortesHorizontales("Retos")
        textoSinCortesHorizontales("Historial")
        textoSinCortesHorizontales("Pendientes")
        textoSinCortesHorizontales("Tu primer saludo")
        textoSinCortesHorizontales("Pendiente")

        compose.onNodeWithText("Historial").performClick()
        esperarHasta { compose.onAllNodesWithText("El doble").fetchSemanticsNodes().isNotEmpty() }
        textoSinCortesHorizontales("INTENTOS RECIENTES")
        textoSinCortesHorizontales("El doble")
        textoSinCortesHorizontales("3/3 · 100%")
    }

    @Test
    @Config(qualifiers = "w400dp-h900dp")
    fun retoNoSeCortaA360DpConTextoAl200PorCiento() {
        val definicion = CatalogoRetos.buscar("js-fund-doble")!!
        val vm = RetoViewModel(SavedStateHandle(mapOf("retoId" to definicion.id)), retos, preferencias)
        vm.resultado.value = ResultadoPruebas(
            casos = definicion.pruebas.mapIndexed { indice, caso ->
                ResultadoCaso(indice, caso, aprobado = indice == 0, obtenido = "8", error = if (indice == 0) null else "Valor incorrecto")
            },
            errorGeneral = null,
            lineaError = null,
            salida = "",
            duracionMs = 42
        )

        montar(oscuro = false, escalaFuente = 2f, ancho = 360, alto = 800) {
            PantallaReto(alVolver = {}, vm = vm)
        }
        esperarHasta { compose.onAllNodesWithText("CASOS DE PRUEBA").fetchSemanticsNodes().isNotEmpty() }

        textoSinCortesHorizontales("1 de 3 pruebas aprobadas")
        textoSinCortesHorizontales("CASOS DE PRUEBA")
        textoSinCortesHorizontales("Prueba 1")
        textoSinCortesHorizontales("Aprobado")

        compose.onNodeWithText("Enunciado").performClick()
        esperarHasta { compose.onAllNodesWithText("EJEMPLOS").fetchSemanticsNodes().isNotEmpty() }
        textoSinCortesHorizontales("EJEMPLOS")
        compose.onNode(hasScrollToKeyAction()).performScrollToKey("ir_al_codigo")
        textoSinCortesHorizontales("Ir al código")
    }

    @Test
    fun estadosYBadgesDePracticaCumplenContrasteAA() {
        val variantes = listOf(
            "claro" to PaletaRedact.para(oscuro = false, altoContraste = false),
            "oscuro" to PaletaRedact.para(oscuro = true, altoContraste = false),
            "claro alto contraste" to PaletaRedact.para(oscuro = false, altoContraste = true),
            "oscuro alto contraste" to PaletaRedact.para(oscuro = true, altoContraste = true)
        )
        for ((nombre, colores) in variantes) {
            val sobreCelda = listOf(
                "texto" to colores.texto,
                "textoSecundario" to colores.textoSecundario,
                "exito" to colores.exito,
                "error" to colores.error,
                "python" to colorLenguaje(Lenguaje.PYTHON, colores),
                "javascript" to colorLenguaje(Lenguaje.JAVASCRIPT, colores)
            )
            for ((etiqueta, color) in sobreCelda) {
                val ratio = contraste(color, colores.celda)
                assertTrue("$etiqueta sobre celda en $nombre: $ratio", ratio >= 4.5)
            }
            val ratioTintado = contraste(colores.textoTintado, colores.acentoSuave)
            assertTrue("textoTintado sobre acentoSuave en $nombre: $ratioTintado", ratioTintado >= 4.5)
        }
    }

    @Test
    fun archivosRedisenadosDePracticaNoImportanDisenoClasicoNiMaterial3() {
        val rutas = listOf(
            "funcionalidades/practica/PantallaPractica.kt",
            "funcionalidades/practica/PantallaReto.kt",
            "funcionalidades/practica/PracticaViewModel.kt",
            "funcionalidades/practica/RetoViewModel.kt",
            "navegacion/NavegacionPrincipal.kt"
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
