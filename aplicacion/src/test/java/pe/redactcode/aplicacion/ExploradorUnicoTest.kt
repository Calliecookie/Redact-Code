package pe.redactcode.aplicacion

import android.app.Application
import android.content.Context
import android.os.Looper
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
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
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import pe.redactcode.aplicacion.base.archivos.GestorArchivos
import pe.redactcode.aplicacion.base.archivos.NodoArchivo
import pe.redactcode.aplicacion.base.base_datos.BaseDatosRedactCode
import pe.redactcode.aplicacion.base.base_datos.ProyectoEntidad
import pe.redactcode.aplicacion.base.diseno.TemaRedact
import pe.redactcode.aplicacion.base.preferencias.OrdenArchivos
import pe.redactcode.aplicacion.base.preferencias.RepositorioPreferencias
import pe.redactcode.aplicacion.datos.PlantillaProyecto
import pe.redactcode.aplicacion.datos.RepositorioProyectos
import pe.redactcode.aplicacion.funcionalidades.espacio.explorador.ExploradorEspacioViewModel
import pe.redactcode.aplicacion.funcionalidades.espacio.explorador.PanelExplorador
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class ExploradorUnicoTest {
    @get:Rule
    val compose = createComposeRule()

    private lateinit var contexto: Context
    private lateinit var bd: BaseDatosRedactCode
    private lateinit var archivos: GestorArchivos
    private lateinit var proyectos: RepositorioProyectos
    private lateinit var preferencias: RepositorioPreferencias
    private val abiertos = mutableListOf<String>()
    private var montado = false

    @Before
    fun preparar() {
        contexto = ApplicationProvider.getApplicationContext()
        bd = Room.inMemoryDatabaseBuilder(contexto, BaseDatosRedactCode::class.java).allowMainThreadQueries().build()
        archivos = GestorArchivos(contexto).apply { raiz.deleteRecursively(); raiz.mkdirs() }
        proyectos = RepositorioProyectos(bd.proyectoDao(), bd.archivoDao(), archivos)
        preferencias = RepositorioPreferencias(contexto)
        runBlocking { preferencias.restablecer() }
    }

    @After
    fun cerrar() {
        bd.close()
        archivos.raiz.deleteRecursively()
    }

    private fun proyecto(plantilla: PlantillaProyecto): ProyectoEntidad = runBlocking {
        proyectos.obtener(proyectos.crear("Prueba", "", plantilla))!!
    }

    private fun modelo(p: ProyectoEntidad) =
        ExploradorEspacioViewModel(SavedStateHandle(mapOf("proyectoId" to p.id)), proyectos, preferencias)

    private fun aplanar(nodos: List<NodoArchivo>): List<NodoArchivo> = nodos.flatMap { listOf(it) + aplanar(it.hijos) }

    private fun rutas(vm: ExploradorEspacioViewModel): List<String> = aplanar(vm.estado.value.nodos).map { it.rutaRelativa }

    private fun esperar(condicion: () -> Boolean) {
        val limite = System.currentTimeMillis() + 10_000
        while (System.currentTimeMillis() < limite) {
            shadowOf(Looper.getMainLooper()).idle()
            if (montado) compose.waitForIdle()
            if (condicion()) return
            Thread.sleep(25)
        }
        assertTrue("Tiempo agotado esperando la condición", condicion())
    }

    private fun montar(vm: ExploradorEspacioViewModel) {
        compose.setContent {
            TemaRedact(oscuro = true, animaciones = false) {
                PanelExplorador(vm, "Prueba", null, alAbrir = { abiertos += it }, alCompararCon = {})
            }
        }
        montado = true
        esperar { !vm.estado.value.cargando && vm.estado.value.nodos.isNotEmpty() }
        compose.waitForIdle()
    }

    private fun confirmar(texto: String) {
        compose.onNode(hasText(texto) and hasClickAction()).performClick()
    }

    private fun escribirYConfirmar(nombre: String, confirmacion: String = "Aceptar") {
        compose.onNode(hasSetTextAction()).performTextReplacement(nombre)
        confirmar(confirmacion)
    }

    private fun fuente(ruta: String): File = File("src/main/java/pe/redactcode/aplicacion/$ruta").takeIf { it.exists() }
        ?: File("aplicacion/src/main/java/pe/redactcode/aplicacion/$ruta")

    @Test
    fun nuevoArchivoYNuevaCarpetaDesdeElEncabezadoDelPanel() {
        val p = proyecto(PlantillaProyecto.PYTHON)
        val vm = modelo(p)
        montar(vm)
        compose.onNodeWithContentDescription("Nuevo archivo").performClick()
        escribirYConfirmar("util.py")
        esperar { "util.py" in rutas(vm) }
        compose.onNodeWithContentDescription("Nueva carpeta").performClick()
        escribirYConfirmar("src")
        esperar { "src" in rutas(vm) }
        assertTrue(File(archivos.carpetaProyecto(p.carpeta), "util.py").isFile)
        assertTrue(File(archivos.carpetaProyecto(p.carpeta), "src").isDirectory)
    }

    @Test
    fun nuevoArchivoYNuevaCarpetaDentroDeUnaCarpetaDesdeSuMenu() {
        val p = proyecto(PlantillaProyecto.PYTHON)
        runBlocking { proyectos.crearCarpeta(p, "", "src") }
        val vm = modelo(p)
        montar(vm)
        compose.onNodeWithContentDescription("Opciones de src").performClick()
        compose.onNodeWithText("Nuevo archivo").performClick()
        escribirYConfirmar("util.py")
        esperar { "src/util.py" in rutas(vm) }
        compose.onNodeWithContentDescription("Opciones de src").performClick()
        compose.onNodeWithText("Nueva carpeta").performClick()
        escribirYConfirmar("datos")
        esperar { "src/datos" in rutas(vm) }
        assertTrue(File(archivos.carpetaProyecto(p.carpeta), "src/util.py").isFile)
        assertTrue(File(archivos.carpetaProyecto(p.carpeta), "src/datos").isDirectory)
    }

    @Test
    fun renombrarDesdeElMenuDelPanel() {
        val p = proyecto(PlantillaProyecto.PYTHON)
        val vm = modelo(p)
        montar(vm)
        compose.onNodeWithContentDescription("Opciones de main.py").performClick()
        compose.onNodeWithText("Renombrar").performClick()
        escribirYConfirmar("principal.py", "Renombrar")
        esperar { "principal.py" in rutas(vm) && "main.py" !in rutas(vm) }
        assertTrue(File(archivos.carpetaProyecto(p.carpeta), "principal.py").isFile)
        assertFalse(File(archivos.carpetaProyecto(p.carpeta), "main.py").exists())
    }

    @Test
    fun moverDesdeElMenuDelPanel() {
        val p = proyecto(PlantillaProyecto.PYTHON)
        runBlocking {
            proyectos.crearCarpeta(p, "", "src")
            proyectos.crearArchivo(p, "src", "util.py")
        }
        val vm = modelo(p)
        montar(vm)
        compose.onNodeWithContentDescription("Carpeta src").performClick()
        compose.onNodeWithContentDescription("Opciones de util.py").performClick()
        compose.onNodeWithText("Mover a…").performClick()
        compose.onNodeWithText("/ (raíz del proyecto)").performClick()
        esperar { "util.py" in rutas(vm) && "src/util.py" !in rutas(vm) }
        assertTrue(File(archivos.carpetaProyecto(p.carpeta), "util.py").isFile)
    }

    @Test
    fun eliminarDesdeElMenuDelPanelPideConfirmacion() {
        val p = proyecto(PlantillaProyecto.PYTHON)
        val vm = modelo(p)
        montar(vm)
        compose.onNodeWithContentDescription("Opciones de main.py").performClick()
        compose.onNodeWithText("Eliminar").performClick()
        compose.onNodeWithText("Se eliminará «main.py» de forma permanente. Esta acción no se puede deshacer.").assertIsDisplayed()
        assertTrue("main.py" in rutas(vm))
        confirmar("Eliminar")
        esperar { "main.py" !in rutas(vm) }
        assertFalse(File(archivos.carpetaProyecto(p.carpeta), "main.py").exists())
    }

    @Test
    fun eliminarDesdeElMenuDelPanelSinConfirmacionSiLaPreferenciaLoPermite() {
        runBlocking { preferencias.confirmarEliminar(false) }
        val p = proyecto(PlantillaProyecto.PYTHON)
        val vm = modelo(p)
        esperar { !vm.preferencias.value.confirmarEliminar }
        montar(vm)
        compose.onNodeWithContentDescription("Opciones de main.py").performClick()
        compose.onNodeWithText("Eliminar").performClick()
        esperar { "main.py" !in rutas(vm) }
        assertFalse(File(archivos.carpetaProyecto(p.carpeta), "main.py").exists())
    }

    @Test
    fun abrirUnArchivoYExpandirOColapsarUnaCarpetaDesdeElPanel() {
        val p = proyecto(PlantillaProyecto.PYTHON)
        runBlocking {
            proyectos.crearCarpeta(p, "", "src")
            proyectos.crearArchivo(p, "src", "util.py")
        }
        val vm = modelo(p)
        montar(vm)
        compose.onNodeWithContentDescription("Archivo main.py").performClick()
        assertEquals(listOf("main.py"), abiertos)
        compose.onNodeWithContentDescription("Archivo util.py").assertDoesNotExist()
        compose.onNodeWithContentDescription("Carpeta src").performClick()
        compose.onNodeWithContentDescription("Archivo util.py").assertIsDisplayed()
        compose.onNodeWithContentDescription("Archivo util.py").performClick()
        assertEquals(listOf("main.py", "src/util.py"), abiertos)
        compose.onNodeWithContentDescription("Carpeta src").performClick()
        compose.onNodeWithContentDescription("Archivo util.py").assertDoesNotExist()
    }

    @Test
    fun buscarPorNombreYPorContenidoDesdeElPanelEnUnProyectoWeb() {
        val p = proyecto(PlantillaProyecto.WEB)
        val vm = modelo(p)
        montar(vm)
        compose.onNodeWithContentDescription("Buscar en el proyecto").performClick()
        compose.onNode(hasSetTextAction()).performTextInput("estilos")
        compose.mainClock.advanceTimeBy(400)
        esperar { vm.estado.value.resultadosBusqueda?.any { it.enNombre && it.rutaRelativa == "estilos.css" } == true }
        compose.onNodeWithText("estilos.css").assertIsDisplayed()
        compose.onNode(hasSetTextAction()).performTextReplacement("getElementById")
        compose.mainClock.advanceTimeBy(400)
        esperar { vm.estado.value.resultadosBusqueda?.any { !it.enNombre && it.rutaRelativa == "app.js" } == true }
        compose.onNodeWithText("app.js · línea 1").assertIsDisplayed()
        compose.onNodeWithText("app.js · línea 1").performClick()
        assertEquals(listOf("app.js"), abiertos)
        compose.onNode(hasSetTextAction()).performTextReplacement("zzzqqq")
        compose.mainClock.advanceTimeBy(400)
        esperar { vm.estado.value.resultadosBusqueda?.isEmpty() == true }
        compose.onNodeWithText("Sin resultados").assertIsDisplayed()
        compose.onNodeWithContentDescription("Buscar en el proyecto").performClick()
        compose.mainClock.advanceTimeBy(400)
        esperar { vm.estado.value.resultadosBusqueda == null }
        compose.onNodeWithContentDescription("Archivo app.js").assertIsDisplayed()
    }

    @Test
    fun ordenarDesdeElPanelCambiaLaPreferenciaYElOrdenDelArbol() {
        val p = proyecto(PlantillaProyecto.WEB)
        val vm = modelo(p)
        montar(vm)
        assertEquals(listOf("app.js", "estilos.css", "index.html"), rutas(vm))
        compose.onNodeWithContentDescription("Ordenar").performClick()
        compose.onNodeWithText("Tipo").performClick()
        esperar { rutas(vm) == listOf("estilos.css", "index.html", "app.js") }
        assertEquals(OrdenArchivos.TIPO, runBlocking { preferencias.actuales().ordenArchivos })
    }

    @Test
    fun laPulsacionLargaSobreUnaFilaAbreElMismoMenuQueElBotonDeOpciones() {
        val p = proyecto(PlantillaProyecto.PYTHON)
        val vm = modelo(p)
        montar(vm)
        compose.onNodeWithContentDescription("Archivo main.py").performTouchInput { longClick() }
        compose.onNodeWithText("Renombrar").assertIsDisplayed()
        compose.onNodeWithText("Mover a…").assertIsDisplayed()
        compose.onNodeWithText("Eliminar").assertIsDisplayed()
    }

    @Test
    fun elPanelVacioOfreceCrearUnArchivo() {
        val p = proyecto(PlantillaProyecto.VACIO)
        runBlocking { proyectos.eliminar(p, "notas.txt") }
        val vm = modelo(p)
        compose.setContent {
            TemaRedact(oscuro = true, animaciones = false) {
                PanelExplorador(vm, "Prueba", null, alAbrir = { abiertos += it }, alCompararCon = {})
            }
        }
        montado = true
        esperar { !vm.estado.value.cargando }
        compose.onNodeWithText("Carpeta vacía").assertIsDisplayed()
        compose.onNodeWithText("Nuevo archivo").performClick()
        escribirYConfirmar("inicio.txt")
        esperar { "inicio.txt" in rutas(vm) }
        assertTrue(File(archivos.carpetaProyecto(p.carpeta), "inicio.txt").isFile)
    }

    @Test
    fun todasLasAccionesFuncionanDesdeElModeloDelPanelEnProyectosPythonYWeb() {
        listOf(PlantillaProyecto.PYTHON, PlantillaProyecto.WEB).forEach { plantilla ->
            val p = runBlocking { proyectos.obtener(proyectos.crear("Prueba ${plantilla.name}", "", plantilla))!! }
            val vm = modelo(p)
            esperar { !vm.estado.value.cargando && vm.estado.value.nodos.isNotEmpty() }
            val carpeta = archivos.carpetaProyecto(p.carpeta)
            vm.crear("", "src", true)
            esperar { "src" in rutas(vm) }
            vm.crear("src", "extra.txt", false)
            esperar { "src/extra.txt" in rutas(vm) }
            assertTrue(File(carpeta, "src/extra.txt").isFile)
            assertTrue("src" in vm.estado.value.expandidas)
            vm.renombrar("src/extra.txt", "otro.txt")
            esperar { "src/otro.txt" in rutas(vm) && "src/extra.txt" !in rutas(vm) }
            vm.mover("src/otro.txt", "")
            esperar { "otro.txt" in rutas(vm) && "src/otro.txt" !in rutas(vm) }
            assertTrue(File(carpeta, "otro.txt").isFile)
            vm.buscar("otro")
            esperar { vm.estado.value.resultadosBusqueda?.any { it.rutaRelativa == "otro.txt" && it.enNombre } == true }
            vm.buscar("")
            esperar { vm.estado.value.resultadosBusqueda == null }
            vm.ordenar(OrdenArchivos.TIPO)
            esperar { vm.preferencias.value.ordenArchivos == OrdenArchivos.TIPO }
            vm.ordenar(OrdenArchivos.NOMBRE)
            esperar { vm.preferencias.value.ordenArchivos == OrdenArchivos.NOMBRE }
            vm.alternar("src")
            esperar { "src" !in vm.estado.value.expandidas }
            vm.eliminar("otro.txt")
            esperar { "otro.txt" !in rutas(vm) }
            vm.eliminar("src")
            esperar { "src" !in rutas(vm) }
            assertFalse(File(carpeta, "otro.txt").exists())
            assertFalse(File(carpeta, "src").exists())
        }
    }

    @Test
    fun crearUnArchivoEmiteSuRutaParaAbrirloEnElEditor() {
        val p = proyecto(PlantillaProyecto.PYTHON)
        val vm = modelo(p)
        val recibidas = mutableListOf<String>()
        val alcance = CoroutineScope(Dispatchers.Unconfined)
        alcance.launch { vm.creados.collect { recibidas += it } }
        vm.crear("", "nuevo.py", false)
        esperar { recibidas.isNotEmpty() }
        assertEquals(listOf("nuevo.py"), recibidas)
        alcance.cancel()
    }

    @Test
    fun moverYEliminarAvisanYEmitenLasRutasAfectadas() {
        val p = proyecto(PlantillaProyecto.PYTHON)
        runBlocking {
            proyectos.crearCarpeta(p, "", "src")
            proyectos.crearArchivo(p, "src", "util.py")
        }
        val vm = modelo(p)
        val mensajes = mutableListOf<String>()
        val renombrados = mutableListOf<Pair<String, String>>()
        val eliminados = mutableListOf<String>()
        val alcance = CoroutineScope(Dispatchers.Unconfined)
        alcance.launch { vm.mensajes.collect { mensajes += it } }
        alcance.launch { vm.renombrados.collect { renombrados += it } }
        alcance.launch { vm.eliminados.collect { eliminados += it } }
        vm.mover("src/util.py", "")
        esperar { renombrados.isNotEmpty() }
        assertEquals(listOf("src/util.py" to "util.py"), renombrados)
        assertTrue("Elemento movido" in mensajes)
        vm.eliminar("util.py")
        esperar { eliminados.isNotEmpty() }
        assertEquals(listOf("util.py"), eliminados)
        assertTrue("Eliminado: util.py" in mensajes)
        alcance.cancel()
    }

    @Test
    fun laListaDeCarpetasParaMoverIncluyeLaRaizYLasSubcarpetas() {
        val p = proyecto(PlantillaProyecto.PYTHON)
        runBlocking {
            proyectos.crearCarpeta(p, "", "src")
            proyectos.crearCarpeta(p, "src", "datos")
        }
        val vm = modelo(p)
        esperar { vm.estado.value.nodos.any { it.nombre == "src" } }
        assertEquals(listOf("", "src", "src/datos"), vm.carpetas())
    }

    @Test
    fun cambiarElOrdenDesdeOtroLugarRefrescaElArbolDelPanel() {
        val p = proyecto(PlantillaProyecto.WEB)
        val vm = modelo(p)
        esperar { rutas(vm) == listOf("app.js", "estilos.css", "index.html") }
        runBlocking { preferencias.ordenArchivos(OrdenArchivos.TIPO) }
        esperar { rutas(vm) == listOf("estilos.css", "index.html", "app.js") }
    }

    @Test
    fun laPantallaDelExploradorSuViewModelYSuRutaYaNoExisten() {
        assertFalse(fuente("funcionalidades/proyectos/PantallaExplorador.kt").exists())
        assertFalse(fuente("funcionalidades/proyectos/ExploradorViewModel.kt").exists())
        val rutas = fuente("navegacion/Rutas.kt").readText()
        assertFalse(rutas.contains("Explorador"))
        val grafo = fuente("navegacion/GrafoNavegacion.kt").readText()
        assertFalse(Regex("\\bExplorador\\b").containsMatchIn(grafo))
        val fuentes = fuente("").walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()
        assertTrue(fuentes.isNotEmpty())
        val prohibido = Regex("\\b(PantallaExplorador|ExploradorViewModel|DialogoExplorador)\\b|navigate\\(Explorador")
        fuentes.forEach { assertFalse("${it.name} aún menciona la pantalla borrada", prohibido.containsMatchIn(it.readText())) }
    }

    @Test
    fun abrirUnProyectoEntraAlEspacioConElPanelDelExploradorAbierto() {
        val grafo = fuente("navegacion/GrafoNavegacion.kt").readText()
        assertTrue(grafo.contains("val abrirProyecto: (Long) -> Unit = { nav.navigate(Editor(it)) }"))
        assertEquals(3, Regex("alAbrirProyecto = abrirProyecto").findAll(grafo).count())
        assertTrue(grafo.contains("conExploradorAbierto = entrada.toRoute<Editor>().ruta == null"))
        val espacio = fuente("funcionalidades/espacio/PantallaEspacio.kt").readText()
        assertTrue(espacio.contains("conExploradorAbierto: Boolean = false"))
        assertTrue(espacio.contains("mutableStateOf(conExploradorAbierto)"))
        assertTrue(espacio.contains("Lateral.EXPLORADOR -> PanelExplorador("))
    }
}
