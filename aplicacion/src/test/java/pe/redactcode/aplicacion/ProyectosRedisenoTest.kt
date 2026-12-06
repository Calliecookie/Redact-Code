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
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityOptionsCompat
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import pe.redactcode.aplicacion.base.archivos.GestorArchivos
import pe.redactcode.aplicacion.base.base_datos.ArchivoDao
import pe.redactcode.aplicacion.base.base_datos.ArchivoEntidad
import pe.redactcode.aplicacion.base.base_datos.ConteoLenguaje
import pe.redactcode.aplicacion.base.base_datos.ProyectoConArchivos
import pe.redactcode.aplicacion.base.base_datos.ProyectoDao
import pe.redactcode.aplicacion.base.base_datos.ProyectoEntidad
import pe.redactcode.aplicacion.base.diseno.PaletaRedact
import pe.redactcode.aplicacion.base.diseno.TemaRedact
import pe.redactcode.aplicacion.datos.PlantillaProyecto
import pe.redactcode.aplicacion.datos.RepositorioProyectos
import pe.redactcode.aplicacion.funcionalidades.proyectos.PantallaProyectos
import pe.redactcode.aplicacion.funcionalidades.proyectos.ProyectosViewModel
import pe.redactcode.aplicacion.funcionalidades.proyectos.colorLenguaje
import pe.redactcode.aplicacion.funcionalidades.proyectos.fondoInsigniaLenguaje
import pe.redactcode.nucleo.modelo.Lenguaje
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ProyectosRedisenoTest {
    @get:Rule
    val compose = createComposeRule()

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

    private fun crearEntorno(iniciales: List<ProyectoEntidad> = emptyList()): EntornoProyectos {
        val contexto = ApplicationProvider.getApplicationContext<Application>()
        val gestor = GestorArchivos(contexto)
        gestor.raiz.deleteRecursively()
        gestor.raiz.mkdirs()
        val daoProyecto = ProyectoDaoEnMemoria(iniciales)
        val daoArchivo = ArchivoDaoEnMemoria()
        val repositorio = RepositorioProyectos(daoProyecto, daoArchivo, gestor)
        val vm = ProyectosViewModel(contexto, repositorio)
        return EntornoProyectos(contexto, gestor, daoProyecto, repositorio, vm)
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
                CompositionLocalProvider(LocalDensity provides Density(densidad.density, escalaFuente)) {
                    TemaRedact(oscuro = oscuro, animaciones = false) {
                        Box(Modifier.width(ancho.dp).height(alto.dp).testTag("raizProyectos")) {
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
        val limitesRaiz = compose.onNodeWithTag("raizProyectos").fetchSemanticsNode().boundsInRoot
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
    fun estadoVacioYCrearProyectoConPlantillaEnHojaInferior() {
        val entorno = crearEntorno()
        val abiertos = mutableListOf<Long>()

        montar {
            PantallaProyectos(alAbrirProyecto = { abiertos.add(it) }, vm = entorno.vm)
        }
        compose.waitForIdle()

        compose.onNodeWithText("Sin proyectos").assertIsDisplayed()
        compose.onNodeWithText("Crear proyecto").assertIsDisplayed().performClick()
        compose.waitForIdle()

        compose.onNodeWithText("Nuevo proyecto").assertIsDisplayed()
        compose.onNodeWithText("Crear").assertIsNotEnabled()

        compose.onNodeWithContentDescription("Nombre").performTextInput("Sitio Demo")
        compose.onNodeWithContentDescription("Descripción (opcional)").performTextInput("Portafolio personal")
        compose.onNodeWithText("Web").performClick()
        compose.onNodeWithText(PlantillaProyecto.WEB.nombreVisible).assertIsDisplayed()

        compose.onNodeWithText("Crear").assertIsEnabled().performClick()
        esperarHasta { abiertos.isNotEmpty() }

        assertEquals(1, abiertos.size)
        val creado = entorno.dao.actuales().first { it.id == abiertos.first() }
        assertEquals("Sitio Demo", creado.nombre)
        assertEquals("Portafolio personal", creado.descripcion)
        assertEquals(Lenguaje.HTML.name, creado.lenguajePrincipal)
        compose.onNodeWithText("Sitio Demo").assertIsDisplayed()
        compose.onNodeWithContentDescription(Lenguaje.HTML.nombreVisible).assertIsDisplayed()
        esperarHasta {
            compose.onAllNodesWithText("3 archivos", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun importarProyectoDesdeZipEnMenuSuperior() {
        val entorno = crearEntorno()
        val zipTemporal = File(entorno.contexto.cacheDir, "demo_zip.zip").apply {
            ZipOutputStream(outputStream()).use { zos ->
                zos.putNextEntry(ZipEntry("demo_zip/main.py"))
                zos.write("print('hola')\n".toByteArray())
                zos.closeEntry()
            }
        }
        var mimeRecibidos: Array<String>? = null
        val registro = object : ActivityResultRegistry() {
            override fun <I, O> onLaunch(
                requestCode: Int,
                contract: ActivityResultContract<I, O>,
                input: I,
                options: ActivityOptionsCompat?
            ) {
                @Suppress("UNCHECKED_CAST")
                mimeRecibidos = input as? Array<String>
                dispatchResult(requestCode, Uri.fromFile(zipTemporal))
            }
        }
        val abiertos = mutableListOf<Long>()

        montar(registroResultados = registro) {
            PantallaProyectos(alAbrirProyecto = { abiertos.add(it) }, vm = entorno.vm)
        }
        compose.waitForIdle()

        compose.onNodeWithContentDescription("Más opciones").assertIsDisplayed().performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Importar proyecto desde ZIP").assertIsDisplayed().performClick()
        esperarHasta { abiertos.isNotEmpty() }

        assertTrue(mimeRecibidos?.contains("application/zip") == true)
        assertEquals(1, abiertos.size)
        assertTrue(entorno.dao.actuales().any { it.id == abiertos.first() && it.lenguajePrincipal == Lenguaje.PYTHON.name })
        zipTemporal.delete()
    }

    @Test
    fun listaMuestraInsigniaFechaArchivosEtiquetasYAbreAlPulsar() {
        val entorno = crearEntorno()
        val ahora = System.currentTimeMillis()
        val guiado = ProyectoEntidad(
            id = 1L,
            nombre = "Calculadora Python",
            descripcion = "Practica guiada",
            carpeta = "calc_py",
            lenguajePrincipal = Lenguaje.PYTHON.name,
            origen = ProyectoEntidad.ORIGEN_GUIADO,
            proyectoGuiadoId = "calc",
            creadoEn = ahora,
            modificadoEn = ahora
        )
        val github = ProyectoEntidad(
            id = 2L,
            nombre = "Cliente JS",
            carpeta = "cliente_js",
            lenguajePrincipal = Lenguaje.JAVASCRIPT.name,
            origen = ProyectoEntidad.ORIGEN_GITHUB,
            githubRepositorio = "usuario/cliente",
            creadoEn = ahora,
            modificadoEn = ahora - 10_000
        )
        entorno.gestor.carpetaProyecto("calc_py").mkdirs()
        File(entorno.gestor.carpetaProyecto("calc_py"), "main.py").writeText("print(1)")
        entorno.gestor.carpetaProyecto("cliente_js").mkdirs()
        File(entorno.gestor.carpetaProyecto("cliente_js"), "app.js").writeText("console.log(1)")
        File(entorno.gestor.carpetaProyecto("cliente_js"), "util.js").writeText("export default 1")
        entorno.dao.reemplazar(listOf(guiado, github))

        val abiertos = mutableListOf<Long>()
        montar {
            PantallaProyectos(alAbrirProyecto = { abiertos.add(it) }, vm = entorno.vm)
        }
        compose.waitForIdle()

        compose.onNodeWithText("2 EN ESTE DISPOSITIVO").assertIsDisplayed()
        compose.onNodeWithText("Calculadora Python").assertIsDisplayed()
        compose.onNodeWithContentDescription(Lenguaje.PYTHON.nombreVisible).assertIsDisplayed()
        compose.onNodeWithText("Guiado").assertIsDisplayed()
        compose.onNodeWithText("Cliente JS").assertIsDisplayed()
        compose.onNodeWithContentDescription(Lenguaje.JAVASCRIPT.nombreVisible).assertIsDisplayed()
        compose.onNodeWithText("GitHub").assertIsDisplayed()
        esperarHasta {
            compose.onAllNodesWithText("1 archivo", substring = true).fetchSemanticsNodes().isNotEmpty() &&
                compose.onAllNodesWithText("2 archivos", substring = true).fetchSemanticsNodes().isNotEmpty()
        }

        compose.onNodeWithText("Cliente JS").performClick()
        assertEquals(listOf(2L), abiertos)
    }

    @Test
    fun busquedaFiltraYMuestraEstadoVacioSinCoincidencias() {
        val ahora = System.currentTimeMillis()
        val p1 = ProyectoEntidad(
            id = 1L,
            nombre = "Notas Python",
            descripcion = "Agenda simple",
            carpeta = "notas_py",
            lenguajePrincipal = Lenguaje.PYTHON.name,
            creadoEn = ahora,
            modificadoEn = ahora
        )
        val p2 = ProyectoEntidad(
            id = 2L,
            nombre = "Landing HTML",
            descripcion = "Pagina de inicio",
            carpeta = "landing",
            lenguajePrincipal = Lenguaje.HTML.name,
            creadoEn = ahora,
            modificadoEn = ahora - 1000
        )
        val entorno = crearEntorno(listOf(p1, p2))

        montar {
            PantallaProyectos(alAbrirProyecto = {}, vm = entorno.vm)
        }
        compose.waitForIdle()

        val campoBusqueda = compose.onNode(hasSetTextAction())
        campoBusqueda.performTextInput("Landing")
        compose.waitForIdle()

        compose.onNodeWithText("Landing HTML").assertIsDisplayed()
        assertTrue(compose.onAllNodesWithText("Notas Python").fetchSemanticsNodes().isEmpty())

        campoBusqueda.performTextReplacement("zzzz")
        compose.waitForIdle()

        compose.onNodeWithText("Sin coincidencias").assertIsDisplayed()
        compose.onNodeWithText("Limpiar búsqueda").assertIsDisplayed().performClick()
        compose.waitForIdle()

        compose.onNodeWithText("Notas Python").assertIsDisplayed()
        compose.onNodeWithText("Landing HTML").assertIsDisplayed()
    }

    @Test
    fun renombrarDesdeMenuYMaximo60Caracteres() {
        val ahora = System.currentTimeMillis()
        val proyecto = ProyectoEntidad(
            id = 7L,
            nombre = "Proyecto Uno",
            carpeta = "proyecto_uno",
            lenguajePrincipal = Lenguaje.PYTHON.name,
            creadoEn = ahora,
            modificadoEn = ahora
        )
        val entorno = crearEntorno(listOf(proyecto))

        montar {
            PantallaProyectos(alAbrirProyecto = {}, vm = entorno.vm)
        }
        compose.waitForIdle()

        compose.onNodeWithContentDescription("Opciones de Proyecto Uno").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Renombrar").performClick()
        compose.waitForIdle()

        compose.onNodeWithText("Renombrar proyecto").assertIsDisplayed()
        val campoNombre = compose.onNodeWithContentDescription("Nombre")
        val texto65 = "A".repeat(65)
        campoNombre.performTextReplacement(texto65)
        compose.waitForIdle()

        compose.onNodeWithText("12/60").assertIsDisplayed()
        campoNombre.performTextReplacement("Proyecto Editado")
        compose.waitForIdle()
        compose.onNodeWithText("16/60").assertIsDisplayed()

        compose.onNodeWithText("Renombrar").performClick()
        compose.waitUntil(5_000) {
            entorno.dao.actuales().first().nombre == "Proyecto Editado"
        }
        compose.onNodeWithText("Proyecto Editado").assertIsDisplayed()
    }

    @Test
    fun eliminarConPulsacionLargaYAlertaDestructiva() {
        val ahora = System.currentTimeMillis()
        val proyecto = ProyectoEntidad(
            id = 9L,
            nombre = "Proyecto Temporal",
            carpeta = "proyecto_temp",
            lenguajePrincipal = Lenguaje.JAVASCRIPT.name,
            creadoEn = ahora,
            modificadoEn = ahora
        )
        val entorno = crearEntorno(listOf(proyecto))

        montar {
            PantallaProyectos(alAbrirProyecto = {}, vm = entorno.vm)
        }
        compose.waitForIdle()

        compose.onNodeWithText("Proyecto Temporal").performTouchInput { longClick() }
        compose.waitForIdle()
        compose.onNodeWithText("Eliminar").performClick()
        compose.waitForIdle()

        compose.onNodeWithText("Eliminar proyecto").assertIsDisplayed()
        compose.onNodeWithText("Eliminar").assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Disabled))
        compose.onNodeWithText("Eliminar").performClick()

        esperarHasta { entorno.dao.actuales().isEmpty() }
        compose.onNodeWithText("Sin proyectos").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w400dp-h900dp")
    fun proyectosNoSeCortaA360DpConTextoAl200PorCiento() {
        val ahora = System.currentTimeMillis()
        val p1 = ProyectoEntidad(
            id = 1L,
            nombre = "Proyecto Python Completo",
            descripcion = "Aplicacion de consola para practicar algoritmos",
            carpeta = "py_completo",
            lenguajePrincipal = Lenguaje.PYTHON.name,
            origen = ProyectoEntidad.ORIGEN_GUIADO,
            proyectoGuiadoId = "algo",
            creadoEn = ahora,
            modificadoEn = ahora
        )
        val p2 = ProyectoEntidad(
            id = 2L,
            nombre = "Sitio Personal",
            carpeta = "sitio_personal",
            lenguajePrincipal = Lenguaje.HTML.name,
            origen = ProyectoEntidad.ORIGEN_GITHUB,
            creadoEn = ahora,
            modificadoEn = ahora - 1000
        )
        val entorno = crearEntorno(listOf(p1, p2))

        montar(oscuro = true, escalaFuente = 2f, ancho = 360, alto = 800) {
            PantallaProyectos(alAbrirProyecto = {}, vm = entorno.vm)
        }
        compose.waitForIdle()

        textoSinCortesHorizontales("Proyectos")
        textoSinCortesHorizontales("Proyecto Python Completo")
        textoSinCortesHorizontales("Guiado")
        textoSinCortesHorizontales("Sitio Personal")
        textoSinCortesHorizontales("GitHub")
    }

    @Test
    fun insigniasDeLenguajeCumplenContrasteAAEnLasCuatroVariantes() {
        val variantes = listOf(
            "claro" to PaletaRedact.para(oscuro = false, altoContraste = false),
            "oscuro" to PaletaRedact.para(oscuro = true, altoContraste = false),
            "claro alto contraste" to PaletaRedact.para(oscuro = false, altoContraste = true),
            "oscuro alto contraste" to PaletaRedact.para(oscuro = true, altoContraste = true)
        )
        for ((nombre, colores) in variantes) {
            for (lenguaje in Lenguaje.entries) {
                val colorTexto = colorLenguaje(lenguaje, colores)
                val fondo = fondoInsigniaLenguaje(lenguaje, colores).compositeOver(colores.celda)
                val ratio = contraste(colorTexto, fondo)
                assertTrue("Insignia $lenguaje en $nombre: $ratio", ratio >= 4.5)
            }
        }
    }

    @Test
    fun archivosRedisenadosDeProyectosNoImportanDisenoClasicoNiMaterial3() {
        val rutas = listOf(
            "funcionalidades/proyectos/PantallaProyectos.kt",
            "funcionalidades/proyectos/ColorLenguaje.kt",
            "funcionalidades/proyectos/ProyectosViewModel.kt"
        )
        rutas.forEach { relativa ->
            val archivo = File("src/main/java/pe/redactcode/aplicacion/$relativa").takeIf { it.exists() }
                ?: File("aplicacion/src/main/java/pe/redactcode/aplicacion/$relativa")
            val contenido = archivo.readText()
            assertFalse("${archivo.name} importa clasico", contenido.contains("base.diseno.clasico"))
            assertFalse("${archivo.name} importa material3", contenido.contains("androidx.compose.material3"))
        }
    }

    private data class EntornoProyectos(
        val contexto: Application,
        val gestor: GestorArchivos,
        val dao: ProyectoDaoEnMemoria,
        val repositorio: RepositorioProyectos,
        val vm: ProyectosViewModel
    )

    private class ProyectoDaoEnMemoria(iniciales: List<ProyectoEntidad>) : ProyectoDao {
        private val estado = MutableStateFlow(iniciales)
        private var siguienteId = (iniciales.maxOfOrNull { it.id } ?: 0L) + 1L

        fun actuales(): List<ProyectoEntidad> = estado.value

        fun reemplazar(lista: List<ProyectoEntidad>) {
            estado.value = lista
        }

        override fun observarTodos(): Flow<List<ProyectoEntidad>> = estado
        override suspend fun todos(): List<ProyectoEntidad> = estado.value
        override fun observar(id: Long): Flow<ProyectoEntidad?> = estado.map { l -> l.firstOrNull { it.id == id } }
        override suspend fun obtener(id: Long): ProyectoEntidad? = estado.value.firstOrNull { it.id == id }
        override suspend fun porProyectoGuiado(guiadoId: String): ProyectoEntidad? =
            estado.value.firstOrNull { it.proyectoGuiadoId == guiadoId }
        override fun observarGuiados(): Flow<List<ProyectoEntidad>> =
            estado.map { l -> l.filter { it.proyectoGuiadoId != null } }
        override suspend fun contarCarpeta(carpeta: String): Int = estado.value.count { it.carpeta == carpeta }
        override suspend fun insertar(proyecto: ProyectoEntidad): Long {
            val id = if (proyecto.id > 0) proyecto.id else siguienteId++
            estado.value = listOf(proyecto.copy(id = id)) + estado.value
            return id
        }
        override suspend fun actualizar(proyecto: ProyectoEntidad) {
            estado.value = estado.value.map { if (it.id == proyecto.id) proyecto else it }
        }
        override suspend fun tocar(id: Long, momento: Long) {
            estado.value = estado.value.map { if (it.id == id) it.copy(modificadoEn = momento) else it }
        }
        override suspend fun eliminar(proyecto: ProyectoEntidad) {
            estado.value = estado.value.filterNot { it.id == proyecto.id }
        }
        override suspend fun conArchivos(id: Long): ProyectoConArchivos? = null
    }

    private class ArchivoDaoEnMemoria : ArchivoDao {
        private val lista = mutableListOf<ArchivoEntidad>()
        override suspend fun obtener(proyectoId: Long, ruta: String): ArchivoEntidad? =
            lista.firstOrNull { it.proyectoId == proyectoId && it.rutaRelativa == ruta }
        override fun observarRecientes(limite: Int): Flow<List<ArchivoEntidad>> = MutableStateFlow(emptyList())
        override suspend fun guardar(archivo: ArchivoEntidad) {
            lista.removeAll { it.proyectoId == archivo.proyectoId && it.rutaRelativa == archivo.rutaRelativa }
            lista.add(archivo)
        }
        override suspend fun eliminarRuta(proyectoId: Long, ruta: String, prefijo: String) {
            lista.removeAll { it.proyectoId == proyectoId && (it.rutaRelativa == ruta || it.rutaRelativa.startsWith(prefijo.removeSuffix("%"))) }
        }
        override suspend fun delProyecto(proyectoId: Long): List<ArchivoEntidad> =
            lista.filter { it.proyectoId == proyectoId }
        override suspend fun conteoPorLenguaje(): List<ConteoLenguaje> = emptyList()
    }
}
