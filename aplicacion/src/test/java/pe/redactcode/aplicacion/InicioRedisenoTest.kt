package pe.redactcode.aplicacion

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.School
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollToKeyAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import pe.redactcode.aplicacion.base.archivos.GestorArchivos
import pe.redactcode.aplicacion.base.base_datos.ActividadDao
import pe.redactcode.aplicacion.base.base_datos.ActividadDiariaEntidad
import pe.redactcode.aplicacion.base.base_datos.ArchivoDao
import pe.redactcode.aplicacion.base.base_datos.ArchivoEntidad
import pe.redactcode.aplicacion.base.base_datos.ConteoLenguaje
import pe.redactcode.aplicacion.base.base_datos.FragmentoCodigoEntidad
import pe.redactcode.aplicacion.base.base_datos.FragmentoConRepaso
import pe.redactcode.aplicacion.base.base_datos.FragmentoDao
import pe.redactcode.aplicacion.base.base_datos.HistorialRepasoEntidad
import pe.redactcode.aplicacion.base.base_datos.IntentoRetoEntidad
import pe.redactcode.aplicacion.base.base_datos.PerfilAprendizajeDao
import pe.redactcode.aplicacion.base.base_datos.PerfilAprendizajeEntidad
import pe.redactcode.aplicacion.base.base_datos.PerfilDao
import pe.redactcode.aplicacion.base.base_datos.PerfilEntidad
import pe.redactcode.aplicacion.base.base_datos.ProyectoConArchivos
import pe.redactcode.aplicacion.base.base_datos.ProyectoDao
import pe.redactcode.aplicacion.base.base_datos.ProyectoEntidad
import pe.redactcode.aplicacion.base.base_datos.RegistroErrorDao
import pe.redactcode.aplicacion.base.base_datos.RegistroErrorEntidad
import pe.redactcode.aplicacion.base.base_datos.RepasoEntidad
import pe.redactcode.aplicacion.base.base_datos.RetoDao
import pe.redactcode.aplicacion.base.base_datos.RetoEntidad
import pe.redactcode.aplicacion.base.diseno.PaletaRedact
import pe.redactcode.aplicacion.base.diseno.TemaRedact
import pe.redactcode.aplicacion.base.diseno.componentes.AndamioRedact
import pe.redactcode.aplicacion.base.diseno.componentes.BarraPestanas
import pe.redactcode.aplicacion.base.diseno.componentes.PestanaRedact
import pe.redactcode.aplicacion.base.diseno.componentes.paletaTarjetaMarca
import pe.redactcode.aplicacion.datos.RepositorioActividad
import pe.redactcode.aplicacion.datos.RepositorioAprendizaje
import pe.redactcode.aplicacion.datos.RepositorioFragmentos
import pe.redactcode.aplicacion.datos.RepositorioPerfil
import pe.redactcode.aplicacion.datos.RepositorioProyectos
import pe.redactcode.aplicacion.datos.comoDia
import pe.redactcode.aplicacion.funcionalidades.inicio.InicioViewModel
import pe.redactcode.aplicacion.funcionalidades.inicio.PantallaInicio
import pe.redactcode.aplicacion.funcionalidades.inicio.colorLenguajeRedact
import pe.redactcode.aplicacion.funcionalidades.inicio.fondoInsigniaLenguaje
import pe.redactcode.aplicacion.navegacion.Aprender
import pe.redactcode.aplicacion.navegacion.Inicio
import pe.redactcode.aplicacion.navegacion.Mas
import pe.redactcode.aplicacion.navegacion.Practica
import pe.redactcode.aplicacion.navegacion.Proyectos
import pe.redactcode.nucleo.modelo.Lenguaje
import pe.redactcode.nucleo.retos.CatalogoRetos
import java.io.File
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class InicioRedisenoTest {
    @get:Rule
    val compose = createComposeRule()

    private fun contraste(a: Color, b: Color): Double {
        val la = a.luminance().toDouble()
        val lb = b.luminance().toDouble()
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }

    private fun crearVm(
        perfil: PerfilEntidad? = null,
        proyectos: List<ProyectoEntidad> = emptyList(),
        archivos: List<ArchivoEntidad> = emptyList(),
        actividades: List<ActividadDiariaEntidad> = emptyList(),
        repasos: List<FragmentoConRepaso> = emptyList(),
        retos: List<RetoEntidad> = emptyList()
    ): InicioViewModel {
        val contexto = ApplicationProvider.getApplicationContext<Application>()
        val repoPerfil = RepositorioPerfil(PerfilDaoFalso(perfil))
        val repoProyectos = RepositorioProyectos(
            ProyectoDaoFalso(proyectos),
            ArchivoDaoFalso(archivos),
            GestorArchivos(contexto)
        )
        val repoActividad = RepositorioActividad(ActividadDaoFalso(actividades))
        val repoFragmentos = RepositorioFragmentos(FragmentoDaoFalso(repasos), repoActividad)
        val repoAprendizaje = RepositorioAprendizaje(
            RegistroErrorDaoFalso(),
            RetoDaoFalso(retos),
            PerfilAprendizajeDaoFalso(),
            repoPerfil,
            repoProyectos
        )
        return InicioViewModel(repoPerfil, repoProyectos, repoActividad, repoFragmentos, repoAprendizaje)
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
            CompositionLocalProvider(LocalDensity provides Density(densidad.density, escalaFuente)) {
                TemaRedact(oscuro = oscuro, animaciones = false) {
                    Box(Modifier.width(ancho.dp).height(alto.dp).testTag("raizInicio")) {
                        contenido()
                    }
                }
            }
        }
    }

    private fun textoSinCortesHorizontales(texto: String) {
        val nodos = compose.onAllNodesWithText(texto, useUnmergedTree = true).fetchSemanticsNodes()
        assertTrue("No se encontro '$texto'", nodos.isNotEmpty())
        val limitesRaiz = compose.onNodeWithTag("raizInicio").fetchSemanticsNode().boundsInRoot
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
    fun accionesEnInicioVacioLlevanASuDestino() {
        var verProyectos = 0
        var abrirMentor = 0
        var verProgreso = 0
        val retosAbiertos = mutableListOf<String>()
        val vm = crearVm()

        montar {
            PantallaInicio(
                alAbrirArchivo = { _, _ -> },
                alAbrirProyecto = {},
                alVerProyectos = { verProyectos++ },
                alAbrirMentor = { abrirMentor++ },
                alAbrirReto = { retosAbiertos.add(it) },
                alVerPractica = {},
                alRepasar = {},
                alVerProgreso = { verProgreso++ },
                alAbrirGitHub = {},
                alAbrirFragmentos = {},
                alAbrirAjustes = {},
                vm = vm
            )
        }
        compose.waitForIdle()

        compose.onNodeWithText("Crea tu primer proyecto").assertIsDisplayed().performClick()
        assertEquals(1, verProyectos)

        compose.onNode(hasScrollToKeyAction()).performScrollToKey("accesos_rapidos")
        compose.onNodeWithText("Nuevo proyecto").performClick()
        assertEquals(2, verProyectos)

        compose.onNodeWithText("Reto del día").performClick()
        assertEquals(1, retosAbiertos.size)

        compose.onNodeWithText("Mentor").performClick()
        assertEquals(1, abrirMentor)

        compose.onNode(hasScrollToKeyAction()).performScrollToKey("tu_progreso")
        compose.onNodeWithText("Ver progreso").performClick()
        assertEquals(1, verProgreso)
    }

    @Test
    fun accionesEnInicioConDatosLlevanASuDestino() {
        val ahora = System.currentTimeMillis()
        val proyecto1 = ProyectoEntidad(
            id = 10L,
            nombre = "Calculadora Web",
            descripcion = "Operaciones básicas",
            carpeta = "calc_web",
            lenguajePrincipal = Lenguaje.PYTHON.name,
            proyectoGuiadoId = "calculadora_consola",
            pasoActual = 1,
            creadoEn = ahora,
            modificadoEn = ahora
        )
        val proyecto2 = ProyectoEntidad(
            id = 20L,
            nombre = "Pagina Demo",
            descripcion = "Sitio personal",
            carpeta = "pagina_demo",
            lenguajePrincipal = Lenguaje.HTML.name,
            creadoEn = ahora,
            modificadoEn = ahora - 1000
        )
        val archivoReciente = ArchivoEntidad(
            id = 1L,
            proyectoId = 10L,
            rutaRelativa = "main.py",
            lenguaje = Lenguaje.PYTHON.name,
            abiertoEn = ahora,
            modificadoEn = ahora
        )
        val fragmento = FragmentoConRepaso(
            fragmento = FragmentoCodigoEntidad(
                id = 5L,
                titulo = "Bucle for",
                codigo = "for i in range(3): pass",
                lenguaje = Lenguaje.PYTHON.name,
                creadoEn = ahora,
                modificadoEn = ahora
            ),
            repaso = RepasoEntidad(fragmentoId = 5L, proximaFecha = LocalDate.now().comoDia())
        )
        val retoCatalogo = CatalogoRetos.retos.first()
        val reto = RetoEntidad(
            id = retoCatalogo.id,
            titulo = retoCatalogo.titulo,
            categoria = retoCatalogo.categoria.name,
            dificultad = retoCatalogo.dificultad.name,
            lenguaje = retoCatalogo.lenguaje.name,
            definicionJson = "{}"
        )
        val vm = crearVm(
            perfil = PerfilEntidad(nombre = "Lucia", nivel = "PRINCIPIANTE", lenguajesInteres = "PYTHON", creadoEn = ahora),
            proyectos = listOf(proyecto1, proyecto2),
            archivos = listOf(archivoReciente),
            actividades = listOf(ActividadDiariaEntidad(fecha = LocalDate.now().comoDia(), segundosPractica = 600)),
            repasos = listOf(fragmento),
            retos = listOf(reto)
        )

        val archivosAbiertos = mutableListOf<Pair<Long, String>>()
        val proyectosAbiertos = mutableListOf<Long>()
        var verProyectos = 0
        var repasar = 0
        var verPractica = 0
        val retosAbiertos = mutableListOf<String>()

        montar(oscuro = false) {
            PantallaInicio(
                alAbrirArchivo = { id, ruta -> archivosAbiertos.add(id to ruta) },
                alAbrirProyecto = { proyectosAbiertos.add(it) },
                alVerProyectos = { verProyectos++ },
                alAbrirMentor = {},
                alAbrirReto = { retosAbiertos.add(it) },
                alVerPractica = { verPractica++ },
                alRepasar = { repasar++ },
                alVerProgreso = {},
                alAbrirGitHub = {},
                alAbrirFragmentos = {},
                alAbrirAjustes = {},
                vm = vm
            )
        }
        compose.waitForIdle()

        compose.onNodeWithText("Abrir proyecto").assertIsDisplayed().performClick()
        assertEquals(listOf(10L to "main.py"), archivosAbiertos)

        compose.onNode(hasScrollToKeyAction()).performScrollToKey("recientes")
        compose.onNodeWithText("Pagina Demo").performClick()
        assertEquals(listOf(20L), proyectosAbiertos)

        compose.onAllNodesWithText("Ver todos").onFirst().performClick()
        assertEquals(1, verProyectos)

        compose.onNode(hasScrollToKeyAction()).performScrollToKey("tu_progreso")
        compose.onNodeWithText("Repasar").performClick()
        assertEquals(1, repasar)

        compose.onNode(hasScrollToKeyAction()).performScrollToKey("practica_de_hoy")
        compose.onNodeWithText(retoCatalogo.titulo).performClick()
        assertEquals(listOf(retoCatalogo.id), retosAbiertos)

        val verTodosPractica = compose.onAllNodesWithText("Ver todos")
        verTodosPractica[verTodosPractica.fetchSemanticsNodes().lastIndex].performClick()
        assertEquals(1, verPractica)
    }

    @Test
    fun tarjetaContinuarSinArchivoRecienteAbreElProyecto() {
        val ahora = System.currentTimeMillis()
        val proyecto = ProyectoEntidad(
            id = 42L,
            nombre = "Mi Script",
            carpeta = "mi_script",
            lenguajePrincipal = Lenguaje.JAVASCRIPT.name,
            creadoEn = ahora,
            modificadoEn = ahora
        )
        val vm = crearVm(proyectos = listOf(proyecto))
        val proyectosAbiertos = mutableListOf<Long>()

        montar {
            PantallaInicio(
                alAbrirArchivo = { _, _ -> },
                alAbrirProyecto = { proyectosAbiertos.add(it) },
                alVerProyectos = {},
                alAbrirMentor = {},
                alAbrirReto = {},
                alVerPractica = {},
                alRepasar = {},
                alVerProgreso = {},
                alAbrirGitHub = {},
                alAbrirFragmentos = {},
                alAbrirAjustes = {},
                vm = vm
            )
        }
        compose.waitForIdle()
        compose.onNodeWithText("Abrir proyecto").performClick()
        assertEquals(listOf(42L), proyectosAbiertos)
    }

    @Test
    fun tarjetaContinuarNoAnidaOtroBotonPulsable() {
        val ahora = System.currentTimeMillis()
        val proyecto = ProyectoEntidad(
            id = 7L,
            nombre = "Proyecto Unico",
            carpeta = "unico",
            lenguajePrincipal = Lenguaje.PYTHON.name,
            creadoEn = ahora,
            modificadoEn = ahora
        )
        val vm = crearVm(proyectos = listOf(proyecto))

        montar {
            PantallaInicio(
                alAbrirArchivo = { _, _ -> },
                alAbrirProyecto = {},
                alVerProyectos = {},
                alAbrirMentor = {},
                alAbrirReto = {},
                alVerPractica = {},
                alRepasar = {},
                alVerProgreso = {},
                alAbrirGitHub = {},
                alAbrirFragmentos = {},
                alAbrirAjustes = {},
                vm = vm
            )
        }
        compose.waitForIdle()
        val nodosPulsablesConAbrir = compose.onAllNodes(hasClickAction()).fetchSemanticsNodes().filter { nodo ->
            nodo.config.getOrElseNullable(SemanticsProperties.Text) { null }
                ?.any { it.text == "Abrir proyecto" } == true
        }
        assertEquals(1, nodosPulsablesConAbrir.size)
    }

    @Test
    @Config(qualifiers = "w400dp-h900dp")
    fun inicioNoSeCortaA360DpConTextoAl200PorCiento() {
        val ahora = System.currentTimeMillis()
        val proyecto = ProyectoEntidad(
            id = 1L,
            nombre = "Proyecto Largo Python",
            descripcion = "Practica de estructuras de datos",
            carpeta = "largo_py",
            lenguajePrincipal = Lenguaje.PYTHON.name,
            creadoEn = ahora,
            modificadoEn = ahora
        )
        val vm = crearVm(
            perfil = PerfilEntidad(nombre = "Lucia", nivel = "PRINCIPIANTE", lenguajesInteres = "PYTHON", creadoEn = ahora),
            proyectos = listOf(proyecto)
        )

        montar(oscuro = true, escalaFuente = 2f, ancho = 360, alto = 800) {
            PantallaInicio(
                alAbrirArchivo = { _, _ -> },
                alAbrirProyecto = {},
                alVerProyectos = {},
                alAbrirMentor = {},
                alAbrirReto = {},
                alVerPractica = {},
                alRepasar = {},
                alVerProgreso = {},
                alAbrirGitHub = {},
                alAbrirFragmentos = {},
                alAbrirAjustes = {},
                vm = vm
            )
        }
        compose.waitForIdle()

        textoSinCortesHorizontales("¿Qué vamos a construir hoy?")
        compose.onNode(hasScrollToKeyAction()).performScrollToKey("tarjeta_continuar")
        textoSinCortesHorizontales("Proyecto Largo Python")
        textoSinCortesHorizontales("Abrir proyecto")
        compose.onNode(hasScrollToKeyAction()).performScrollToKey("accesos_rapidos")
        textoSinCortesHorizontales("Nuevo proyecto")
        textoSinCortesHorizontales("Reto del día")
        textoSinCortesHorizontales("Mentor")
        compose.onNode(hasScrollToKeyAction()).performScrollToKey("recientes")
        textoSinCortesHorizontales("Proyecto Largo Python")
        compose.onNode(hasScrollToKeyAction()).performScrollToKey("tu_progreso")
        textoSinCortesHorizontales("Nada pendiente por hoy")
    }

    @Test
    fun tarjetaMarcaEInsigniasCumplenContrasteAAEnLasCuatroVariantes() {
        val variantes = listOf(
            "claro" to PaletaRedact.para(oscuro = false, altoContraste = false),
            "oscuro" to PaletaRedact.para(oscuro = true, altoContraste = false),
            "claro alto contraste" to PaletaRedact.para(oscuro = false, altoContraste = true),
            "oscuro alto contraste" to PaletaRedact.para(oscuro = true, altoContraste = true)
        )
        for ((nombre, colores) in variantes) {
            val marca = paletaTarjetaMarca(colores)
            assertTrue(
                "TarjetaMarca inicio en $nombre",
                contraste(marca.contenido, marca.inicio) >= 4.5
            )
            assertTrue(
                "TarjetaMarca fin en $nombre",
                contraste(marca.contenido, marca.fin) >= 4.5
            )
            assertTrue(
                "Boton en TarjetaMarca en $nombre",
                contraste(colores.texto, colores.celda) >= 4.5
            )
            for (lenguaje in Lenguaje.entries) {
                val colorTexto = colorLenguajeRedact(lenguaje, colores)
                val fondoCelda = fondoInsigniaLenguaje(lenguaje, colores, sobreMarca = false).compositeOver(colores.celda)
                val ratioCelda = contraste(colorTexto, fondoCelda)
                assertTrue(
                    "Insignia $lenguaje en $nombre sobre celda: $ratioCelda",
                    ratioCelda >= 4.5
                )
                val fondoMarca = fondoInsigniaLenguaje(lenguaje, colores, sobreMarca = true)
                val ratioMarca = contraste(colorTexto, fondoMarca)
                assertTrue(
                    "Insignia $lenguaje en $nombre sobre marca: $ratioMarca",
                    ratioMarca >= 4.5
                )
            }
        }
    }

    @Test
    fun barraPestanasMuestraCincoDestinosYResponde() {
        var seleccionada by mutableIntStateOf(0)
        val pestanas = listOf(
            PestanaRedact("Inicio", Icons.Outlined.Home, Icons.Rounded.Home),
            PestanaRedact("Proyectos", Icons.Outlined.Folder, Icons.Rounded.Folder),
            PestanaRedact("Aprender", Icons.Outlined.School, Icons.Rounded.School),
            PestanaRedact("Práctica", Icons.Outlined.Bolt, Icons.Rounded.Bolt),
            PestanaRedact("Más", Icons.Outlined.MoreHoriz, Icons.Rounded.MoreHoriz)
        )
        montar {
            AndamioRedact(
                barraInferior = {
                    BarraPestanas(
                        pestanas = pestanas,
                        seleccionada = seleccionada,
                        alSeleccionar = { seleccionada = it },
                        desenfoque = false
                    )
                },
                desenfoque = false
            ) {
                Box(Modifier.fillMaxSize())
            }
        }
        pestanas.forEachIndexed { indice, pestana ->
            compose.onNodeWithText(pestana.etiqueta).performClick()
            assertEquals(indice, seleccionada)
            compose.onNodeWithText(pestana.etiqueta).assertIsSelected()
        }
    }

    @Test
    fun pulsarPestanaInicioSiempreRegresaAInicioTrasAbrirProyectosDesdeLaPantalla() {
        val destinos = listOf(
            Inicio to PestanaRedact("Inicio", Icons.Outlined.Home, Icons.Rounded.Home),
            Proyectos to PestanaRedact("Proyectos", Icons.Outlined.Folder, Icons.Rounded.Folder),
            Aprender to PestanaRedact("Aprender", Icons.Outlined.School, Icons.Rounded.School),
            Practica to PestanaRedact("Práctica", Icons.Outlined.Bolt, Icons.Rounded.Bolt),
            Mas to PestanaRedact("Más", Icons.Outlined.MoreHoriz, Icons.Rounded.MoreHoriz)
        )
        lateinit var abrirProyectosDesdeInicio: () -> Unit
        var destinoActualEsInicio = false

        montar {
            val nav = rememberNavController()
            val entrada by nav.currentBackStackEntryAsState()
            val actual = entrada?.destination
            val seleccionada = destinos.indexOfFirst { actual?.hasRoute(it.first::class) == true }.coerceAtLeast(0)
            destinoActualEsInicio = actual?.hasRoute(Inicio::class) == true
            abrirProyectosDesdeInicio = { nav.navigate(Proyectos) { launchSingleTop = true } }
            AndamioRedact(
                barraInferior = {
                    BarraPestanas(
                        pestanas = destinos.map { it.second },
                        seleccionada = seleccionada,
                        alSeleccionar = { indice ->
                            val destino = destinos[indice].first
                            nav.navigate(destino) {
                                popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = destino != Inicio
                            }
                        },
                        desenfoque = false
                    )
                },
                desenfoque = false
            ) {
                NavHost(nav, startDestination = Inicio) {
                    composable<Inicio> { androidx.compose.foundation.text.BasicText("contenido:Inicio") }
                    composable<Proyectos> { androidx.compose.foundation.text.BasicText("contenido:Proyectos") }
                    composable<Aprender> { androidx.compose.foundation.text.BasicText("contenido:Aprender") }
                    composable<Practica> { androidx.compose.foundation.text.BasicText("contenido:Practica") }
                    composable<Mas> { androidx.compose.foundation.text.BasicText("contenido:Mas") }
                }
            }
        }
        compose.waitForIdle()
        assertTrue(destinoActualEsInicio)

        compose.runOnIdle { abrirProyectosDesdeInicio() }
        compose.waitForIdle()
        compose.onNodeWithText("contenido:Proyectos").assertIsDisplayed()

        compose.onNodeWithText("Inicio").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("contenido:Inicio").assertIsDisplayed()
        assertTrue(destinoActualEsInicio)

        compose.runOnIdle { abrirProyectosDesdeInicio() }
        compose.waitForIdle()
        compose.onNodeWithText("Aprender").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("contenido:Aprender").assertIsDisplayed()

        compose.onNodeWithText("Inicio").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("contenido:Inicio").assertIsDisplayed()
        assertTrue(destinoActualEsInicio)
    }

    @Test
    fun archivosRedisenadosNoImportanDisenoClasicoNiMaterial3() {
        val rutas = listOf(
            "navegacion/AppRedactCode.kt",
            "navegacion/NavegacionPrincipal.kt",
            "funcionalidades/inicio/PantallaInicio.kt"
        )
        rutas.forEach { relativa ->
            val archivo = File("src/main/java/pe/redactcode/aplicacion/$relativa").takeIf { it.exists() }
                ?: File("aplicacion/src/main/java/pe/redactcode/aplicacion/$relativa")
            val contenido = archivo.readText()
            assertFalse("${archivo.name} importa clasico", contenido.contains("base.diseno.clasico"))
            assertFalse("${archivo.name} importa material3", contenido.contains("androidx.compose.material3"))
        }
    }

    private class PerfilDaoFalso(private val perfil: PerfilEntidad?) : PerfilDao {
        override fun observar(): Flow<PerfilEntidad?> = flowOf(perfil)
        override suspend fun obtener(): PerfilEntidad? = perfil
        override suspend fun guardar(perfil: PerfilEntidad) = Unit
        override suspend fun eliminar() = Unit
    }

    private class ProyectoDaoFalso(private val lista: List<ProyectoEntidad>) : ProyectoDao {
        override fun observarTodos(): Flow<List<ProyectoEntidad>> = flowOf(lista)
        override suspend fun todos(): List<ProyectoEntidad> = lista
        override fun observar(id: Long): Flow<ProyectoEntidad?> = flowOf(lista.firstOrNull { it.id == id })
        override suspend fun obtener(id: Long): ProyectoEntidad? = lista.firstOrNull { it.id == id }
        override suspend fun porProyectoGuiado(guiadoId: String): ProyectoEntidad? =
            lista.firstOrNull { it.proyectoGuiadoId == guiadoId }
        override fun observarGuiados(): Flow<List<ProyectoEntidad>> =
            flowOf(lista.filter { it.proyectoGuiadoId != null })
        override suspend fun contarCarpeta(carpeta: String): Int = lista.count { it.carpeta == carpeta }
        override suspend fun insertar(proyecto: ProyectoEntidad): Long = 1L
        override suspend fun actualizar(proyecto: ProyectoEntidad) = Unit
        override suspend fun tocar(id: Long, momento: Long) = Unit
        override suspend fun eliminar(proyecto: ProyectoEntidad) = Unit
        override suspend fun conArchivos(id: Long): ProyectoConArchivos? = null
    }

    private class ArchivoDaoFalso(private val lista: List<ArchivoEntidad>) : ArchivoDao {
        override suspend fun obtener(proyectoId: Long, ruta: String): ArchivoEntidad? =
            lista.firstOrNull { it.proyectoId == proyectoId && it.rutaRelativa == ruta }
        override fun observarRecientes(limite: Int): Flow<List<ArchivoEntidad>> = flowOf(lista.take(limite))
        override suspend fun guardar(archivo: ArchivoEntidad) = Unit
        override suspend fun eliminarRuta(proyectoId: Long, ruta: String, prefijo: String) = Unit
        override suspend fun delProyecto(proyectoId: Long): List<ArchivoEntidad> =
            lista.filter { it.proyectoId == proyectoId }
        override suspend fun conteoPorLenguaje(): List<ConteoLenguaje> = emptyList()
    }

    private class ActividadDaoFalso(private val lista: List<ActividadDiariaEntidad>) : ActividadDao {
        override fun observarDesde(desde: Long): Flow<List<ActividadDiariaEntidad>> = flowOf(lista)
        override fun observarTodas(): Flow<List<ActividadDiariaEntidad>> = flowOf(lista)
        override suspend fun obtener(fecha: Long): ActividadDiariaEntidad? = lista.firstOrNull { it.fecha == fecha }
        override suspend fun guardar(actividad: ActividadDiariaEntidad) = Unit
    }

    private class FragmentoDaoFalso(private val repasos: List<FragmentoConRepaso>) : FragmentoDao {
        override fun observarTodos(): Flow<List<FragmentoConRepaso>> = flowOf(repasos)
        override suspend fun obtener(id: Long): FragmentoConRepaso? = repasos.firstOrNull { it.fragmento.id == id }
        override fun observarPendientes(hoy: Long): Flow<List<FragmentoConRepaso>> = flowOf(repasos)
        override suspend fun contarPendientes(hoy: Long): Int = repasos.size
        override suspend fun todos(): List<FragmentoCodigoEntidad> = repasos.map { it.fragmento }
        override suspend fun insertar(fragmento: FragmentoCodigoEntidad): Long = 1L
        override suspend fun actualizar(fragmento: FragmentoCodigoEntidad) = Unit
        override suspend fun eliminar(id: Long) = Unit
        override suspend fun guardarRepaso(repaso: RepasoEntidad) = Unit
        override suspend fun repasoDe(fragmentoId: Long): RepasoEntidad? = null
        override suspend fun registrarHistorial(historial: HistorialRepasoEntidad) = Unit
        override suspend fun historial(fragmentoId: Long): List<HistorialRepasoEntidad> = emptyList()
    }

    private class RegistroErrorDaoFalso : RegistroErrorDao {
        override suspend fun insertar(registro: RegistroErrorEntidad) = Unit
        override suspend fun desde(desde: Long): List<RegistroErrorEntidad> = emptyList()
        override fun observarDesde(desde: Long): Flow<List<RegistroErrorEntidad>> = flowOf(emptyList())
        override suspend fun conteoPorLenguaje(): List<ConteoLenguaje> = emptyList()
    }

    private class RetoDaoFalso(private val lista: List<RetoEntidad>) : RetoDao {
        override fun observarTodos(): Flow<List<RetoEntidad>> = flowOf(lista)
        override suspend fun todos(): List<RetoEntidad> = lista
        override suspend fun obtenerPorId(id: String): RetoEntidad? = lista.firstOrNull { it.id == id }
        override fun observar(id: String): Flow<RetoEntidad?> = flowOf(lista.firstOrNull { it.id == id })
        override suspend fun insertarSiNoExiste(retos: List<RetoEntidad>) = Unit
        override suspend fun actualizarDefinicion(
            id: String,
            titulo: String,
            categoria: String,
            dificultad: String,
            lenguaje: String,
            definicion: String
        ) = Unit
        override suspend fun guardar(reto: RetoEntidad) = Unit
        override suspend fun guardarCodigo(id: String, codigo: String) = Unit
        override suspend fun registrarIntento(intento: IntentoRetoEntidad) = Unit
        override fun observarIntentos(): Flow<List<IntentoRetoEntidad>> = flowOf(emptyList())
        override suspend fun intentos(): List<IntentoRetoEntidad> = emptyList()
        override fun observarIntentosDe(retoId: String): Flow<List<IntentoRetoEntidad>> = flowOf(emptyList())
        override fun observarResueltos(): Flow<Int> = flowOf(0)
    }

    private class PerfilAprendizajeDaoFalso : PerfilAprendizajeDao {
        override fun observar(): Flow<List<PerfilAprendizajeEntidad>> = flowOf(emptyList())
        override suspend fun guardar(entradas: List<PerfilAprendizajeEntidad>) = Unit
    }
}
