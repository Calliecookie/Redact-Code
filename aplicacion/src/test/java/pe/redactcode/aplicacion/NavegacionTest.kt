package pe.redactcode.aplicacion

import android.app.Application
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.lifecycle.SavedStateHandle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import pe.redactcode.aplicacion.navegacion.Ajustes
import pe.redactcode.aplicacion.navegacion.Aprender
import pe.redactcode.aplicacion.navegacion.Editor
import pe.redactcode.aplicacion.navegacion.Fragmento
import pe.redactcode.aplicacion.navegacion.Fragmentos
import pe.redactcode.aplicacion.navegacion.GitHub
import pe.redactcode.aplicacion.navegacion.Guiado
import pe.redactcode.aplicacion.navegacion.Inicio
import pe.redactcode.aplicacion.navegacion.Mas
import pe.redactcode.aplicacion.navegacion.Mentor
import pe.redactcode.aplicacion.navegacion.Practica
import pe.redactcode.aplicacion.navegacion.Progreso
import pe.redactcode.aplicacion.navegacion.Proyectos
import pe.redactcode.aplicacion.navegacion.Publicar
import pe.redactcode.aplicacion.navegacion.Repaso
import pe.redactcode.aplicacion.navegacion.Reto
import pe.redactcode.aplicacion.navegacion.destinoDeExtra
import pe.redactcode.aplicacion.navegacion.destinosPestana
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class NavegacionTest {
    @get:Rule
    val compose = createComposeRule()

    private lateinit var nav: NavHostController

    private fun montar() {
        compose.setContent {
            nav = rememberNavController()
            NavHost(nav, startDestination = Inicio, enterTransition = { EnterTransition.None }, exitTransition = { ExitTransition.None }) {
                composable<Inicio> { BasicText("pantalla:Inicio") }
                composable<Proyectos> { BasicText("pantalla:Proyectos") }
                composable<Aprender> { BasicText("pantalla:Aprender") }
                composable<Practica> { BasicText("pantalla:Practica") }
                composable<Mas> { BasicText("pantalla:Mas") }
                composable<Editor> { BasicText("pantalla:Editor") }
                composable<Reto> { BasicText("pantalla:Reto") }
                composable<Guiado> { BasicText("pantalla:Guiado") }
                composable<Progreso> { BasicText("pantalla:Progreso") }
                composable<Mentor> { BasicText("pantalla:Mentor") }
                composable<Fragmentos> { BasicText("pantalla:Fragmentos") }
                composable<Fragmento> { BasicText("pantalla:Fragmento") }
                composable<Repaso> { BasicText("pantalla:Repaso") }
                composable<GitHub> { BasicText("pantalla:GitHub") }
                composable<Publicar> { BasicText("pantalla:Publicar") }
                composable<Ajustes> { BasicText("pantalla:Ajustes") }
            }
        }
        compose.waitForIdle()
    }

    private fun ir(destino: Any) {
        compose.runOnIdle { nav.navigate(destino) }
        compose.waitForIdle()
    }

    private fun atras() {
        compose.runOnIdle { nav.popBackStack() }
        compose.waitForIdle()
    }

    private fun mostrada(nombre: String) = compose.onNodeWithText("pantalla:$nombre").assertIsDisplayed()

    private fun fuente(ruta: String): File = File("src/main/java/pe/redactcode/aplicacion/$ruta").takeIf { it.exists() }
        ?: File("aplicacion/src/main/java/pe/redactcode/aplicacion/$ruta")

    @Test
    fun cadaRutaLlevaASuPantalla() {
        montar()
        mostrada("Inicio")
        val destinos = listOf<Pair<Any, String>>(
            Proyectos to "Proyectos", Aprender to "Aprender", Practica to "Practica", Mas to "Mas",
            Editor(1, "main.py") to "Editor", Reto("r1") to "Reto", Guiado("g1") to "Guiado",
            Progreso to "Progreso", Mentor to "Mentor", Fragmentos to "Fragmentos", Fragmento(3) to "Fragmento",
            Repaso to "Repaso", GitHub to "GitHub", Publicar(1, "main.py") to "Publicar", Ajustes to "Ajustes"
        )
        destinos.forEach { (ruta, pantalla) ->
            ir(ruta)
            mostrada(pantalla)
            assertTrue(pantalla, compose.runOnIdle { nav.currentDestination!!.hasRoute(ruta::class) })
        }
    }

    @Test
    fun todaRutaDeclaradaEstaRegistradaEnElGrafo() {
        val rutas = fuente("navegacion/Rutas.kt").readText()
        val grafo = fuente("navegacion/GrafoNavegacion.kt").readText()
        val nombres = Regex("@Serializable\\s+data (?:object|class) (\\w+)").findAll(rutas).map { it.groupValues[1] }.toList()
        assertEquals(16, nombres.size)
        nombres.forEach { assertTrue(it, grafo.contains("composable<$it>")) }
    }

    @Test
    fun ningunaRutaEsDeTexto() {
        val archivos = fuente("navegacion").walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()
        assertTrue(archivos.isNotEmpty())
        val prohibidos = listOf("composable(", "navigate(\"", "navArgument", "NavType", "object Rutas", "Rutas.", "{proyectoId}", "popBackStack(\"")
        archivos.forEach { archivo ->
            val texto = archivo.readText()
            prohibidos.forEach { assertFalse("${archivo.name} contiene $it", texto.contains(it)) }
        }
    }

    @Test
    fun elGrafoUsaLasTransicionesDelSistemaDeDiseno() {
        val grafo = fuente("navegacion/GrafoNavegacion.kt").readText()
        assertTrue(grafo.contains("rememberTransicionesRedact()"))
        listOf("transiciones.empujar.entra", "transiciones.empujar.sale", "transiciones.volver.entra", "transiciones.volver.sale", "transiciones.aparecer", "transiciones.desaparecer").forEach {
            assertTrue(it, grafo.contains(it))
        }
        listOf("enterTransition = ", "exitTransition = ", "popEnterTransition = ", "popExitTransition = ").forEach {
            assertTrue(it, grafo.contains(it))
        }
        assertFalse(grafo.contains("fadeIn"))
        assertFalse(grafo.contains("fadeOut"))
    }

    @Test
    fun editorConservaProyectoYRutaConEspaciosTildesYBarras() {
        montar()
        val ruta = "src/módulo uno/ñandú ü?x=1&y=2#frag%20.py"
        ir(Editor(7, ruta))
        val desdeEntrada = compose.runOnIdle { nav.currentBackStackEntry!!.toRoute<Editor>() }
        assertEquals(Editor(7, ruta), desdeEntrada)
        val desdeEstado = compose.runOnIdle { nav.currentBackStackEntry!!.savedStateHandle.toRoute<Editor>() }
        assertEquals(7L, desdeEstado.proyectoId)
        assertEquals(ruta, desdeEstado.ruta)
    }

    @Test
    fun editorSinRutaLlegaSinRuta() {
        montar()
        ir(Editor(9))
        val destino = compose.runOnIdle { nav.currentBackStackEntry!!.savedStateHandle.toRoute<Editor>() }
        assertEquals(9L, destino.proyectoId)
        assertNull(destino.ruta)
    }

    @Test
    fun publicarConservaLaRutaDelArchivo() {
        montar()
        val ruta = "docs/guía de uso/lééme final.md"
        ir(Publicar(4, ruta))
        val destino = compose.runOnIdle { nav.currentBackStackEntry!!.savedStateHandle.toRoute<Publicar>() }
        assertEquals(Publicar(4, ruta), destino)
    }

    @Test
    fun argumentosDeTextoYNumeroLlegaIntactos() {
        montar()
        ir(Reto("reto con ñ/ü 1"))
        assertEquals(Reto("reto con ñ/ü 1"), compose.runOnIdle { nav.currentBackStackEntry!!.savedStateHandle.toRoute<Reto>() })
        ir(Guiado("calculadora básica"))
        assertEquals(Guiado("calculadora básica"), compose.runOnIdle { nav.currentBackStackEntry!!.savedStateHandle.toRoute<Guiado>() })
        ir(Editor(12))
        assertEquals(Editor(12), compose.runOnIdle { nav.currentBackStackEntry!!.savedStateHandle.toRoute<Editor>() })
        ir(Fragmento(0))
        assertEquals(0L, compose.runOnIdle { nav.currentBackStackEntry!!.savedStateHandle.toRoute<Fragmento>() }.fragmentoId)
        ir(Fragmento(31))
        assertEquals(31L, compose.runOnIdle { nav.currentBackStackEntry!!.savedStateHandle.toRoute<Fragmento>() }.fragmentoId)
    }

    @Test
    fun elEstadoGuardadoDirectoSeLeeComoLoLeenLosViewModels() {
        val editor = SavedStateHandle(mapOf("proyectoId" to 3L)).toRoute<Editor>()
        assertEquals(Editor(3, null), editor)
    }

    @Test
    fun elDestinoRepasoDeLaNotificacionAbreElRepaso() {
        assertEquals(Repaso, destinoDeExtra("repaso"))
        assertNull(destinoDeExtra(null))
        assertNull(destinoDeExtra("otro"))
        montar()
        destinoDeExtra("repaso")?.let { ir(it) }
        mostrada("Repaso")
    }

    @Test
    fun atrasDesdeUnaPantallaDeDetalleVuelveASuPestana() {
        montar()
        ir(Proyectos)
        ir(Editor(5, "main.py"))
        mostrada("Editor")
        atras()
        mostrada("Proyectos")
        assertTrue(compose.runOnIdle { nav.currentDestination!!.hasRoute(Proyectos::class) })
    }

    @Test
    fun atrasDesdeAjustesVuelveAInicio() {
        montar()
        ir(Ajustes)
        mostrada("Ajustes")
        atras()
        mostrada("Inicio")
    }

    @Test
    fun reiniciarDesdeAjustesVuelveAInicioSinCerrarLaPila() {
        montar()
        ir(Mentor)
        ir(Ajustes)
        compose.runOnIdle { nav.popBackStack(Inicio, false) }
        compose.waitForIdle()
        mostrada("Inicio")
    }

    @Test
    fun hayCincoPestanasDistintas() {
        assertEquals(5, destinosPestana.size)
        assertEquals(5, destinosPestana.map { it::class }.toSet().size)
        assertTrue(destinosPestana.containsAll(listOf(Inicio, Proyectos, Aprender, Practica, Mas)))
    }
}
