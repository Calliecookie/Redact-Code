package pe.redactcode.aplicacion

import android.app.Application
import android.content.Context
import android.os.Looper
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import pe.redactcode.aplicacion.base.archivos.GestorArchivos
import pe.redactcode.aplicacion.base.base_datos.BaseDatosRedactCode
import pe.redactcode.aplicacion.base.base_datos.ProyectoEntidad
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
import pe.redactcode.aplicacion.datos.RepositorioPerfil
import pe.redactcode.aplicacion.datos.RepositorioProyectos
import pe.redactcode.aplicacion.datos.ServicioCodigo
import pe.redactcode.aplicacion.datos.asistente.ProveedorAsistenteAnthropic
import pe.redactcode.aplicacion.funcionalidades.editor.ControladorEditores
import pe.redactcode.aplicacion.funcionalidades.editor.EditorViewModel
import pe.redactcode.aplicacion.funcionalidades.espacio.BarraActividad
import pe.redactcode.aplicacion.funcionalidades.espacio.BarraSuperior
import pe.redactcode.aplicacion.funcionalidades.espacio.Lateral
import pe.redactcode.aplicacion.funcionalidades.espacio.PanelLateralMovil
import pe.redactcode.aplicacion.funcionalidades.espacio.busqueda.BusquedaEspacioViewModel
import pe.redactcode.aplicacion.funcionalidades.espacio.busqueda.PanelBusqueda
import pe.redactcode.aplicacion.funcionalidades.espacio.explorador.ExploradorEspacioViewModel
import pe.redactcode.aplicacion.funcionalidades.espacio.explorador.PanelExplorador
import pe.redactcode.aplicacion.funcionalidades.espacio.paleta.ComandoIde
import pe.redactcode.aplicacion.funcionalidades.espacio.paleta.ModoPaleta
import pe.redactcode.aplicacion.funcionalidades.espacio.paleta.PaletaComandos
import pe.redactcode.nucleo.ide.SimboloCodigo
import pe.redactcode.nucleo.ide.TipoSimbolo
import pe.redactcode.nucleo.javascript.MotorRhino
import pe.redactcode.nucleo.javascript.ServicioJavaScript
import pe.redactcode.nucleo.modelo.Lenguaje
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "w420dp-h900dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PanelesLateralesTest {
    @get:Rule
    val compose = createComposeRule()

    private lateinit var contexto: Context
    private lateinit var bd: BaseDatosRedactCode
    private lateinit var archivos: GestorArchivos
    private lateinit var proyectos: RepositorioProyectos
    private lateinit var preferencias: RepositorioPreferencias
    private lateinit var motor: MotorJavaScriptCompuesto
    private lateinit var servicio: ServicioCodigo

    @Before
    fun preparar() {
        contexto = ApplicationProvider.getApplicationContext()
        bd = Room.inMemoryDatabaseBuilder(contexto, BaseDatosRedactCode::class.java).allowMainThreadQueries().build()
        archivos = GestorArchivos(contexto).apply { raiz.deleteRecursively(); raiz.mkdirs() }
        proyectos = RepositorioProyectos(bd.proyectoDao(), bd.archivoDao(), archivos)
        preferencias = RepositorioPreferencias(contexto)
        motor = MotorJavaScriptCompuesto(MotorJavaScriptSandbox(contexto), MotorRhino())
        val credenciales = AlmacenCredenciales(contexto, CifradorKeystore())
        servicio = ServicioCodigo(PuentePython(contexto), ServicioJavaScript(motor, motor), ProveedorAsistenteAnthropic(credenciales, preferencias))
        runBlocking {
            preferencias.restablecer()
            preferencias.validacionEnVivo(false)
            preferencias.validacionLenguaje(Lenguaje.PYTHON.name, false)
        }
    }

    @After
    fun cerrar() {
        motor.cerrar()
        bd.close()
        archivos.raiz.deleteRecursively()
    }

    private fun crearProyecto(plantilla: PlantillaProyecto = PlantillaProyecto.PYTHON): ProyectoEntidad = runBlocking {
        proyectos.obtener(proyectos.crear("MiProyecto", "", plantilla))!!
    }

    private fun crearEditorVm(proyectoId: Long): EditorViewModel {
        val actividad = RepositorioActividad(bd.actividadDao())
        val perfil = RepositorioPerfil(bd.perfilDao())
        val aprendizaje = RepositorioAprendizaje(bd.registroErrorDao(), bd.retoDao(), bd.perfilAprendizajeDao(), perfil, proyectos)
        val fragmentos = RepositorioFragmentos(bd.fragmentoDao(), actividad)
        return EditorViewModel(
            SavedStateHandle(mapOf("proyectoId" to proyectoId)),
            proyectos,
            servicio,
            actividad,
            aprendizaje,
            fragmentos,
            preferencias
        )
    }

    private fun crearExploradorVm(proyectoId: Long): ExploradorEspacioViewModel =
        ExploradorEspacioViewModel(SavedStateHandle(mapOf("proyectoId" to proyectoId)), proyectos, preferencias)

    private fun crearBusquedaVm(proyectoId: Long): BusquedaEspacioViewModel =
        BusquedaEspacioViewModel(SavedStateHandle(mapOf("proyectoId" to proyectoId)), proyectos, preferencias)

    private fun esperar(condicion: () -> Boolean) {
        val limite = System.currentTimeMillis() + 8_000
        while (System.currentTimeMillis() < limite) {
            shadowOf(Looper.getMainLooper()).idle()
            compose.waitForIdle()
            if (condicion()) return
            Thread.sleep(25)
        }
        assertTrue("Tiempo agotado esperando la condición", condicion())
    }

    private fun montar(
        oscuro: Boolean = true,
        altoContraste: Boolean = false,
        escalaFuente: Float = 1f,
        anchoDp: Int = 390,
        altoDp: Int = 720,
        contenido: @Composable () -> Unit
    ) {
        compose.setContent {
            val densidad = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(densidad.density, escalaFuente)) {
                TemaRedact(oscuro = oscuro, altoContraste = altoContraste, animaciones = false) {
                    Box(Modifier.width(anchoDp.dp).height(altoDp.dp)) {
                        contenido()
                    }
                }
            }
        }
    }

    private fun textoDentroDe(texto: String, marcaContenedor: String) {
        val limitesTexto = compose.onNodeWithText(texto, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val contenedor = compose.onNodeWithTag(marcaContenedor).fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Texto '$texto' ($limitesTexto) fuera de '$marcaContenedor' ($contenedor)",
            limitesTexto.top >= contenedor.top - 0.5f &&
                limitesTexto.bottom <= contenedor.bottom + 0.5f &&
                limitesTexto.left >= contenedor.left - 0.5f &&
                limitesTexto.right <= contenedor.right + 0.5f
        )
    }

    private fun descripcionDentroDe(descripcion: String, marcaContenedor: String) {
        val limitesNodo = compose.onNodeWithContentDescription(descripcion).fetchSemanticsNode().boundsInRoot
        val contenedor = compose.onNodeWithTag(marcaContenedor).fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Nodo '$descripcion' ($limitesNodo) fuera de '$marcaContenedor' ($contenedor)",
            limitesNodo.top >= contenedor.top - 0.5f &&
                limitesNodo.bottom <= contenedor.bottom + 0.5f &&
                limitesNodo.left >= contenedor.left - 0.5f &&
                limitesNodo.right <= contenedor.right + 0.5f
        )
    }

    private fun contraste(a: Color, b: Color): Double {
        val la = a.luminance().toDouble()
        val lb = b.luminance().toDouble()
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }

    @Test
    fun botonCarpetaBarraSuperiorCumple48DpAbreYCierraPanelYSeOcultaEnPantallaAncha() {
        val proyecto = crearProyecto()
        val editorVm = crearEditorVm(proyecto.id)
        val exploradorVm = crearExploradorVm(proyecto.id)
        val controlador = ControladorEditores(contexto)
        esperar { !editorVm.estado.value.cargando && !exploradorVm.estado.value.cargando }

        var lateralVisible by mutableStateOf(false)
        var mostrarBoton by mutableStateOf(true)

        montar(anchoDp = 360) {
            Box(Modifier.fillMaxSize()) {
                Column(Modifier.fillMaxSize()) {
                    BarraSuperior(
                        activa = "main.py",
                        nombreArchivo = "main.py",
                        nombreProyecto = proyecto.nombre,
                        lenguajeActivo = Lenguaje.PYTHON,
                        ejecutando = false,
                        vm = editorVm,
                        controlador = controlador,
                        alVolver = {},
                        alAlternarLateral = { lateralVisible = !lateralVisible },
                        alPaleta = {},
                        comandos = emptyList(),
                        mostrarBotonLateral = mostrarBoton
                    )
                }
                PanelLateralMovil(
                    visible = lateralVisible,
                    lateral = Lateral.EXPLORADOR,
                    anim = false,
                    alElegir = {},
                    alCerrar = { lateralVisible = false },
                    alAbrirAjustes = {}
                ) { mod ->
                    Box(mod) {
                        PanelExplorador(exploradorVm, proyecto.nombre, "main.py", alAbrir = {}, alCompararCon = {})
                    }
                }
            }
        }

        compose.onNodeWithContentDescription("Abrir panel de archivos")
            .assertIsDisplayed()
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        assertTrue(lateralVisible)
        compose.onNodeWithContentDescription("Archivo main.py").assertIsDisplayed()

        compose.onNodeWithContentDescription("Cerrar panel lateral").performClick()
        assertFalse(lateralVisible)

        compose.onNodeWithContentDescription("Abrir panel de archivos").performClick()
        assertTrue(lateralVisible)

        compose.runOnUiThread {
            lateralVisible = false
            mostrarBoton = false
        }
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Abrir panel de archivos").assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w420dp-h1200dp")
    fun barraSuperiorConBotonCarpetaCabeSinRecortesA360DpY200PorCiento() {
        val proyecto = crearProyecto()
        val editorVm = crearEditorVm(proyecto.id)
        val controlador = ControladorEditores(contexto)
        esperar { !editorVm.estado.value.cargando }

        montar(oscuro = false, escalaFuente = 2f, anchoDp = 360, altoDp = 640) {
            Box(Modifier.testTag("barraSup360")) {
                BarraSuperior(
                    activa = "main.py",
                    nombreArchivo = "main.py",
                    nombreProyecto = "Proyecto",
                    lenguajeActivo = Lenguaje.PYTHON,
                    ejecutando = false,
                    vm = editorVm,
                    controlador = controlador,
                    alVolver = {},
                    alAlternarLateral = {},
                    alPaleta = {},
                    comandos = emptyList(),
                    mostrarBotonLateral = true
                )
            }
        }

        compose.onNodeWithContentDescription("Abrir panel de archivos")
            .assertIsDisplayed()
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
        descripcionDentroDe("Abrir panel de archivos", "barraSup360")
        descripcionDentroDe("Más opciones", "barraSup360")
        listOf("Proyectos", "Proyecto", "Python", "Ejecutar").forEach { texto ->
            compose.onNodeWithText(texto).assertIsDisplayed()
            textoDentroDe(texto, "barraSup360")
        }
    }

    @Test
    fun exploradorMuestraInformacionDeArchivoConTamanoYFecha() {
        val proyecto = crearProyecto()
        val archivo = File(archivos.carpetaProyecto(proyecto.carpeta), "main.py")
        archivo.writeText("print('hola mundo')\n")
        val exploradorVm = crearExploradorVm(proyecto.id)
        esperar { !exploradorVm.estado.value.cargando && exploradorVm.estado.value.nodos.isNotEmpty() }

        montar(oscuro = true, anchoDp = 360) {
            PanelExplorador(
                vm = exploradorVm,
                nombreProyecto = proyecto.nombre,
                rutaActiva = "main.py",
                alAbrir = {},
                alCompararCon = {}
            )
        }

        compose.onNodeWithContentDescription("Opciones de main.py").performClick()
        compose.onNodeWithText("Información").assertIsDisplayed().performClick()

        compose.onNodeWithText("Información del archivo").assertIsDisplayed()
        compose.onNodeWithText("Nombre").assertIsDisplayed()
        compose.onNodeWithText("Tamaño").assertIsDisplayed()
        compose.onNodeWithText("Modificado").assertIsDisplayed()
        compose.onNodeWithText("${archivo.length()} B").assertIsDisplayed()
        compose.onNodeWithText("Cerrar").performClick()
        compose.onNodeWithText("Información del archivo").assertDoesNotExist()
    }

    @Test
    fun actualizarExploradorRefrescaListaDelEditorEIrAArchivoVeArchivosCreadosPorFuera() {
        val proyecto = crearProyecto()
        val editorVm = crearEditorVm(proyecto.id)
        val exploradorVm = crearExploradorVm(proyecto.id)
        esperar { !editorVm.estado.value.cargando && !exploradorVm.estado.value.cargando }

        assertFalse("externo.py" in editorVm.estado.value.archivosProyecto)
        File(archivos.carpetaProyecto(proyecto.carpeta), "externo.py").writeText("print('externo')\n")

        var abrirPaleta by mutableStateOf(false)
        montar(oscuro = true, anchoDp = 390, altoDp = 760) {
            val estadoEditor by editorVm.estado.collectAsStateWithLifecycle()
            LaunchedEffect(exploradorVm, editorVm) {
                exploradorVm.refrescados.collect { editorVm.refrescarArchivos() }
            }
            Box(Modifier.fillMaxSize()) {
                if (abrirPaleta) {
                    PaletaComandos(
                        modoInicial = ModoPaleta.ARCHIVOS,
                        archivos = estadoEditor.archivosProyecto,
                        comandos = emptyList(),
                        simbolos = { emptyList() },
                        alAbrirArchivo = editorVm::abrir,
                        alIrALinea = {},
                        alIrASimbolo = {},
                        alCerrar = { abrirPaleta = false }
                    )
                } else {
                    PanelExplorador(
                        vm = exploradorVm,
                        nombreProyecto = proyecto.nombre,
                        rutaActiva = estadoEditor.activa,
                        alAbrir = editorVm::abrir,
                        alCompararCon = {}
                    )
                }
            }
        }

        compose.onNodeWithContentDescription("Actualizar").performClick()
        esperar { "externo.py" in editorVm.estado.value.archivosProyecto }

        compose.runOnUiThread { abrirPaleta = true }
        compose.waitForIdle()
        compose.onNodeWithText("externo.py").assertIsDisplayed()
    }

    @Test
    fun hojaLateralMovilMuestraLosCincoPanelesYSusBotonesCumplen48Dp() {
        var lateral by mutableStateOf(Lateral.EXPLORADOR)
        var visible by mutableStateOf(true)

        montar(oscuro = false, anchoDp = 360, altoDp = 720) {
            PanelLateralMovil(
                visible = visible,
                lateral = lateral,
                anim = false,
                alElegir = { lateral = it },
                alCerrar = { visible = false },
                alAbrirAjustes = {}
            ) { mod -> Box(mod) }
        }

        Lateral.entries.forEach { panel ->
            compose.onNodeWithContentDescription(panel.titulo)
                .assertIsDisplayed()
                .assertWidthIsAtLeast(48.dp)
                .assertHeightIsAtLeast(48.dp)
        }
        compose.onNodeWithContentDescription("Buscar").performClick()
        assertEquals(Lateral.BUSQUEDA, lateral)
        compose.onNodeWithContentDescription("Cerrar panel lateral")
            .assertIsDisplayed()
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertFalse(visible)
    }

    @Test
    @Config(qualifiers = "w640dp-h900dp")
    fun barraActividadEn600DpMuestraColumnaFijaConLosCincoPaneles() {
        var lateral by mutableStateOf(Lateral.EXPLORADOR)
        montar(oscuro = true, anchoDp = 640, altoDp = 720) {
            Row(Modifier.fillMaxSize()) {
                BarraActividad(
                    seleccionado = lateral,
                    visible = true,
                    alElegir = { lateral = it },
                    alSalir = {},
                    alAjustes = {},
                    alPaleta = {}
                )
            }
        }

        compose.onNodeWithContentDescription("Volver a proyectos").assertIsDisplayed().assertWidthIsAtLeast(48.dp)
        Lateral.entries.forEach { panel ->
            compose.onNodeWithContentDescription(panel.titulo).assertIsDisplayed().assertWidthIsAtLeast(48.dp)
        }
        compose.onNodeWithContentDescription("Paleta de comandos").assertIsDisplayed().assertWidthIsAtLeast(48.dp)
        compose.onNodeWithContentDescription("Ajustes").assertIsDisplayed().assertWidthIsAtLeast(48.dp)
    }

    @Test
    fun busquedaEnElProyectoAgrupaResultadosPorArchivo() {
        val proyecto = crearProyecto(PlantillaProyecto.WEB)
        val busquedaVm = crearBusquedaVm(proyecto.id)
        val abiertas = mutableListOf<Triple<String, Int, Int>>()

        montar(oscuro = true, anchoDp = 360, altoDp = 760) {
            PanelBusqueda(
                vm = busquedaVm,
                alAbrir = { ruta, linea, col -> abiertas.add(Triple(ruta, linea, col)) }
            )
        }

        compose.onNodeWithText("Buscar").assertIsDisplayed()
        compose.onNodeWithText("Busca en todo el proyecto").assertIsDisplayed()

        busquedaVm.opciones(busquedaVm.estado.value.opciones.copy(consulta = "html"))
        esperar { (busquedaVm.estado.value.resultado?.total ?: 0) > 0 }

        compose.onNodeWithText("index.html").assertIsDisplayed()
        compose.onNodeWithText("Reemplazar").assertIsDisplayed()
        compose.onNodeWithText("Reemplazar todo").assertIsDisplayed()
    }

    @Test
    fun paletaDeComandosEnHojaInferiorAgrupaPorCategoriaYSoportaPrefijos() {
        val abiertas = mutableListOf<String>()
        val ejecutados = mutableListOf<String>()
        var lineaElegida: Int? = null
        val comandos = listOf(
            ComandoIde("guardar", "Guardar", "Archivo") { ejecutados.add("guardar") },
            ComandoIde("formatear", "Formatear documento", "Editar") { ejecutados.add("formatear") }
        )
        val simbolos = listOf(
            SimboloCodigo("principal", TipoSimbolo.FUNCION, 12, 1, 0)
        )

        montar(oscuro = false, anchoDp = 390, altoDp = 760) {
            PaletaComandos(
                modoInicial = ModoPaleta.COMANDOS,
                archivos = listOf("main.py", "src/util.py"),
                comandos = comandos,
                simbolos = { simbolos },
                alAbrirArchivo = { abiertas.add(it) },
                alIrALinea = { lineaElegida = it },
                alIrASimbolo = {},
                alCerrar = {}
            )
        }

        compose.onNodeWithText("Paleta de comandos").assertIsDisplayed()
        compose.onNodeWithContentDescription("Agarradera de hoja").assertIsDisplayed()
        compose.onNodeWithText("ARCHIVO").assertIsDisplayed()
        compose.onNodeWithText("EDITAR").assertIsDisplayed()
        compose.onNodeWithText("Guardar").assertIsDisplayed()
        compose.onNodeWithText("Formatear documento").performClick()
        assertEquals(listOf("formatear"), ejecutados)

        compose.onNodeWithText("Archivos").performClick()
        compose.onNodeWithText("RAÍZ DEL PROYECTO").assertIsDisplayed()
        compose.onNodeWithText("SRC").assertIsDisplayed()
        compose.onNodeWithText("util.py").performClick()
        assertEquals(listOf("src/util.py"), abiertas)

        compose.onNode(hasSetTextAction()).performTextInput(":42")
        compose.onNodeWithText("Ir a la línea 42").performClick()
        assertEquals(42, lineaElegida)

        compose.onNode(hasSetTextAction()).performTextReplacement("@principal")
        compose.onNodeWithText("FUNCIÓN").assertIsDisplayed()
        compose.onNode(hasText("principal") and hasText("Línea 12")).assertIsDisplayed()
    }

    @Test
    fun contrasteAaEnPaletasDePanelesLaterales() {
        val variantes = listOf(
            "claro" to PaletaRedact.para(oscuro = false, altoContraste = false),
            "oscuro" to PaletaRedact.para(oscuro = true, altoContraste = false),
            "claro alto contraste" to PaletaRedact.para(oscuro = false, altoContraste = true),
            "oscuro alto contraste" to PaletaRedact.para(oscuro = true, altoContraste = true)
        )
        val fallos = mutableListOf<String>()
        for ((nombre, c) in variantes) {
            val pares = listOf(
                "texto/fondo" to (c.texto to c.fondo),
                "texto/celda" to (c.texto to c.celda),
                "textoSecundario/fondo" to (c.textoSecundario to c.fondo),
                "textoSecundario/celda" to (c.textoSecundario to c.celda),
                "textoTintado/acentoSuave" to (c.textoTintado to c.acentoSuave),
                "editor.funcion/celda" to (c.editor.funcion to c.celda),
                "editor.numero/celda" to (c.editor.numero to c.celda),
                "editor.palabraClave/celda" to (c.editor.palabraClave to c.celda),
                "editor.tipo/celda" to (c.editor.tipo to c.celda),
                "editor.cadena/celda" to (c.editor.cadena to c.celda)
            )
            for ((etiqueta, par) in pares) {
                val ratio = contraste(par.first, par.second)
                if (ratio < 4.5) fallos.add("$nombre $etiqueta = ${"%.2f".format(ratio)}")
            }
        }
        assertTrue(fallos.joinToString("\n"), fallos.isEmpty())
    }
}
