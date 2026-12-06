package pe.redactcode.aplicacion

import android.app.Application
import android.content.Context
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.rosemoe.sora.widget.CodeEditor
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
import pe.redactcode.aplicacion.base.diseno.ColoresCristal
import pe.redactcode.aplicacion.base.diseno.PaletaCristal
import pe.redactcode.aplicacion.base.diseno.PaletaRedact
import pe.redactcode.aplicacion.base.diseno.TemaRedact
import pe.redactcode.aplicacion.base.diseno.componentes.AlertaRedact
import pe.redactcode.aplicacion.base.ejecucion.MotorJavaScriptCompuesto
import pe.redactcode.aplicacion.base.ejecucion.MotorJavaScriptSandbox
import pe.redactcode.aplicacion.base.ejecucion.PuentePython
import pe.redactcode.aplicacion.base.preferencias.GuardadoAutomatico
import pe.redactcode.aplicacion.base.preferencias.RepositorioPreferencias
import pe.redactcode.aplicacion.base.seguridad.AlmacenCredenciales
import pe.redactcode.aplicacion.base.seguridad.CifradorKeystore
import pe.redactcode.aplicacion.datos.PlantillaProyecto
import pe.redactcode.aplicacion.datos.RepositorioActividad
import pe.redactcode.aplicacion.datos.RepositorioAprendizaje
import pe.redactcode.aplicacion.datos.RepositorioExtensiones
import pe.redactcode.aplicacion.datos.RepositorioFragmentos
import pe.redactcode.aplicacion.datos.RepositorioGitHub
import pe.redactcode.aplicacion.datos.RepositorioPerfil
import pe.redactcode.aplicacion.datos.RepositorioProyectos
import pe.redactcode.aplicacion.datos.ServicioCodigo
import pe.redactcode.aplicacion.datos.asistente.EstadoProveedorAsistente
import pe.redactcode.aplicacion.datos.asistente.FabricaAsistente
import pe.redactcode.aplicacion.datos.asistente.PreparadorContexto
import pe.redactcode.aplicacion.datos.asistente.ProveedorAsistenteAnthropic
import pe.redactcode.aplicacion.funcionalidades.depuracion.DepuradorViewModel
import pe.redactcode.aplicacion.funcionalidades.editor.EditorViewModel
import pe.redactcode.aplicacion.funcionalidades.espacio.AlertasSalidaEspacio
import pe.redactcode.aplicacion.funcionalidades.espacio.PantallaEspacio
import pe.redactcode.aplicacion.funcionalidades.espacio.agente.AgenteViewModel
import pe.redactcode.aplicacion.funcionalidades.espacio.busqueda.BusquedaEspacioViewModel
import pe.redactcode.aplicacion.funcionalidades.espacio.control.ControlCodigoViewModel
import pe.redactcode.aplicacion.funcionalidades.espacio.explorador.ExploradorEspacioViewModel
import pe.redactcode.aplicacion.funcionalidades.espacio.extensiones.ExtensionesViewModel
import pe.redactcode.aplicacion.funcionalidades.terminal.GestorSesionesTerminal
import pe.redactcode.aplicacion.funcionalidades.terminal.ServicioPuenteTerminal
import pe.redactcode.aplicacion.funcionalidades.terminal.TerminalViewModel
import pe.redactcode.nucleo.agentes.PermisosAgente
import pe.redactcode.nucleo.extensiones.ClienteOpenVsx
import pe.redactcode.nucleo.github.ClienteGitHub
import pe.redactcode.nucleo.javascript.MotorRhino
import pe.redactcode.nucleo.javascript.ServicioJavaScript
import pe.redactcode.nucleo.modelo.Lenguaje

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "w420dp-h900dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SalirSinGuardarTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private lateinit var contexto: Context
    private lateinit var bd: BaseDatosRedactCode
    private lateinit var archivos: GestorArchivos
    private lateinit var proyectos: RepositorioProyectos
    private lateinit var preferencias: RepositorioPreferencias
    private lateinit var credenciales: AlmacenCredenciales
    private lateinit var motor: MotorJavaScriptCompuesto
    private lateinit var servicio: ServicioCodigo
    private lateinit var clienteGitHub: ClienteGitHub
    private lateinit var repoGitHub: RepositorioGitHub
    private lateinit var actividad: RepositorioActividad
    private lateinit var aprendizaje: RepositorioAprendizaje
    private lateinit var fragmentos: RepositorioFragmentos

    @Before
    fun preparar() {
        contexto = ApplicationProvider.getApplicationContext()
        bd = Room.inMemoryDatabaseBuilder(contexto, BaseDatosRedactCode::class.java).allowMainThreadQueries().build()
        archivos = GestorArchivos(contexto).apply { raiz.deleteRecursively(); raiz.mkdirs() }
        proyectos = RepositorioProyectos(bd.proyectoDao(), bd.archivoDao(), archivos)
        preferencias = RepositorioPreferencias(contexto)
        credenciales = AlmacenCredenciales(contexto, CifradorKeystore())
        motor = MotorJavaScriptCompuesto(MotorJavaScriptSandbox(contexto), MotorRhino())
        servicio = ServicioCodigo(PuentePython(contexto), ServicioJavaScript(motor, motor), ProveedorAsistenteAnthropic(credenciales, preferencias))
        clienteGitHub = ClienteGitHub(proveedorToken = { null })
        repoGitHub = RepositorioGitHub(clienteGitHub, credenciales, proyectos)
        actividad = RepositorioActividad(bd.actividadDao())
        val perfil = RepositorioPerfil(bd.perfilDao())
        aprendizaje = RepositorioAprendizaje(bd.registroErrorDao(), bd.retoDao(), bd.perfilAprendizajeDao(), perfil, proyectos)
        fragmentos = RepositorioFragmentos(bd.fragmentoDao(), actividad)
        runBlocking {
            preferencias.restablecer()
            preferencias.animaciones(false)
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

    private fun crearProyectoConDosArchivos(): ProyectoEntidad = runBlocking {
        val id = proyectos.crear(
            nombre = "ProyectoSalida",
            descripcion = "",
            plantilla = PlantillaProyecto.PYTHON,
            archivosIniciales = mapOf(
                "main.py" to "print('original')\n",
                "util.py" to "VALOR = 1\n"
            )
        )
        proyectos.obtener(id)!!
    }

    private fun crearEditorViewModel(proyectoId: Long): EditorViewModel {
        val vm = EditorViewModel(
            SavedStateHandle(mapOf("proyectoId" to proyectoId)),
            proyectos,
            servicio,
            actividad,
            aprendizaje,
            fragmentos,
            preferencias
        )
        esperar { !vm.estado.value.cargando && vm.estado.value.pestanas.isNotEmpty() }
        return vm
    }

    private fun esperar(condicion: () -> Boolean) {
        val limite = System.currentTimeMillis() + 8_000
        while (System.currentTimeMillis() < limite) {
            shadowOf(Looper.getMainLooper()).idle()
            compose.waitForIdle()
            if (condicion()) return
            Thread.sleep(20)
        }
        assertTrue("Tiempo agotado esperando la condición", condicion())
    }

    private fun montarEspacio(
        proyectoId: Long,
        vm: EditorViewModel,
        alVolver: () -> Unit
    ) {
        val estadoGuardado = SavedStateHandle(mapOf("proyectoId" to proyectoId))
        val explorador = ExploradorEspacioViewModel(estadoGuardado, proyectos, preferencias)
        val busqueda = BusquedaEspacioViewModel(estadoGuardado, proyectos, preferencias)
        val control = ControlCodigoViewModel(estadoGuardado, proyectos, preferencias, clienteGitHub, repoGitHub)
        val puente = ServicioPuenteTerminal(contexto, servicio, preferencias, clienteGitHub, repoGitHub)
        val gestorTerminal = GestorSesionesTerminal(contexto, puente)
        val terminal = TerminalViewModel(estadoGuardado, proyectos, servicio, preferencias, gestorTerminal)
        val depurador = DepuradorViewModel(estadoGuardado, proyectos, servicio, preferencias)
        val fabricaFalsa = object : FabricaAsistente {
            override suspend fun obtener() = EstadoProveedorAsistente(null, "Sin proveedor", "Prueba")
            override suspend fun permisos() = PermisosAgente()
        }
        val agente = AgenteViewModel(estadoGuardado, proyectos, fabricaFalsa, PreparadorContexto(), puente, preferencias)
        val extVm = ExtensionesViewModel(RepositorioExtensiones(contexto, preferencias), preferencias, ClienteOpenVsx())

        compose.setContent {
            TemaRedact(oscuro = true, animaciones = false) {
                CompositionLocalProvider(LocalOnBackPressedDispatcherOwner provides compose.activity) {
                    PantallaEspacio(
                        alVolver = alVolver,
                        alAbrirMentor = {},
                        alPublicarGitHub = { _, _ -> },
                        alAbrirAjustes = {},
                        alAbrirGitHub = {},
                        vm = vm,
                        explorador = explorador,
                        busqueda = busqueda,
                        control = control,
                        terminal = terminal,
                        depurador = depurador,
                        agente = agente,
                        extVm = extVm
                    )
                }
            }
        }
        compose.waitForIdle()
    }

    private fun buscarEditorVisible(vista: View): CodeEditor? {
        if (vista is CodeEditor && vista.isAttachedToWindow) return vista
        if (vista is ViewGroup) {
            for (i in 0 until vista.childCount) {
                buscarEditorVisible(vista.getChildAt(i))?.let { return it }
            }
        }
        return null
    }

    private fun editarCodigoEnEditor(nuevoTexto: String) {
        var editor: CodeEditor? = null
        esperar {
            compose.runOnUiThread {
                editor = buscarEditorVisible(compose.activity.window.decorView)
            }
            editor != null
        }
        compose.runOnUiThread {
            val e = editor!!
            val contenido = e.text
            val ultima = (contenido.lineCount - 1).coerceAtLeast(0)
            contenido.replace(0, 0, ultima, contenido.getColumnCount(ultima), nuevoTexto)
        }
        compose.waitForIdle()
    }

    private fun textoDentroDeAlerta(texto: String) {
        val limitesTexto = compose.onNodeWithText(texto, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val contenedor = compose.onNodeWithTag("superficieAlerta").fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Texto '$texto' ($limitesTexto) fuera de 'superficieAlerta' ($contenedor)",
            limitesTexto.top >= contenedor.top - 0.5f &&
                limitesTexto.bottom <= contenedor.bottom + 0.5f &&
                limitesTexto.left >= contenedor.left - 0.5f &&
                limitesTexto.right <= contenedor.right + 0.5f
        )
    }

    private fun noSeSolapan(primero: String, segundo: String) {
        val a = compose.onNodeWithText(primero, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val b = compose.onNodeWithText(segundo, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val solapan = a.left < b.right && a.right > b.left && a.top < b.bottom && a.bottom > b.top
        assertTrue("'$primero' ($a) y '$segundo' ($b) se solapan", !solapan)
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

    @Test
    fun conCambiosSalirSinGuardarPideConfirmacionYDejaDiscoIntacto() {
        runBlocking { preferencias.guardadoAutomatico(GuardadoAutomatico.DESACTIVADO) }
        val proyecto = crearProyectoConDosArchivos()
        val vm = crearEditorViewModel(proyecto.id)
        vm.abrir("util.py")
        esperar { vm.estado.value.pestanas.size == 2 && vm.estado.value.activa == "util.py" }

        var volvio = 0
        montarEspacio(proyecto.id, vm) { volvio++ }

        editarCodigoEnEditor("VALOR = 999\n")
        vm.activar("main.py")
        compose.waitForIdle()
        editarCodigoEnEditor("print('sin guardar')\n")
        esperar { vm.modificadas.value.size == 2 }

        compose.onNodeWithContentDescription("Volver a proyectos").performClick()
        compose.waitForIdle()

        compose.onNodeWithText("Cambios sin guardar").assertIsDisplayed()
        compose.onNodeWithText("Guardar y salir").assertIsDisplayed()
        compose.onNodeWithText("Salir sin guardar").assertIsDisplayed()
        compose.onNodeWithText("Cancelar").assertIsDisplayed()
        assertEquals(0, volvio)

        compose.onNodeWithText("Salir sin guardar").performClick()
        compose.waitForIdle()

        compose.onNodeWithText("¿Salir sin guardar?").assertIsDisplayed()
        compose.onNodeWithText("Se perderán los cambios de 2 archivo(s).").assertIsDisplayed()
        compose.onNodeWithText("Cancelar").assertIsDisplayed()
        compose.onNodeWithText("Salir sin guardar").assertIsDisplayed()
        assertEquals(0, volvio)

        compose.onNodeWithText("Salir sin guardar").performClick()
        compose.waitForIdle()

        assertEquals(1, volvio)
        assertFalse(vm.hayCambiosSinGuardar())
        assertTrue(vm.modificadas.value.isEmpty())
        assertEquals("print('original')\n", runBlocking { proyectos.leer(proyecto, "main.py") })
        assertEquals("VALOR = 1\n", runBlocking { proyectos.leer(proyecto, "util.py") })

        val vmReabierto = crearEditorViewModel(proyecto.id)
        vmReabierto.abrir("util.py")
        esperar { vmReabierto.estado.value.pestanas.size == 2 }
        assertFalse(vmReabierto.hayCambiosSinGuardar())
        assertEquals("print('original')\n", vmReabierto.textoActual("main.py"))
        assertEquals("VALOR = 1\n", vmReabierto.textoActual("util.py"))
    }

    @Test
    fun conCambiosCancelarEnSegundaConfirmacionMantieneCambiosYNoSale() {
        val proyecto = crearProyectoConDosArchivos()
        val vm = crearEditorViewModel(proyecto.id)
        var volvio = 0
        montarEspacio(proyecto.id, vm) { volvio++ }

        editarCodigoEnEditor("print('editado')\n")
        esperar { vm.hayCambiosSinGuardar() }

        compose.onNodeWithContentDescription("Volver a proyectos").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Salir sin guardar").performClick()
        compose.waitForIdle()

        compose.onNodeWithText("Se perderán los cambios de 1 archivo(s).").assertIsDisplayed()
        compose.onNodeWithText("Cancelar").performClick()
        compose.waitForIdle()

        assertEquals(0, volvio)
        assertTrue(vm.hayCambiosSinGuardar())
        compose.onNodeWithText("¿Salir sin guardar?").assertDoesNotExist()
        assertEquals("print('original')\n", runBlocking { proyectos.leer(proyecto, "main.py") })
    }

    @Test
    fun conCambiosGuardarYSalirGuardaEnDiscoYSale() {
        val proyecto = crearProyectoConDosArchivos()
        val vm = crearEditorViewModel(proyecto.id)
        var volvio = 0
        montarEspacio(proyecto.id, vm) { volvio++ }

        editarCodigoEnEditor("print('guardado nuevo')\n")
        esperar { vm.hayCambiosSinGuardar() }

        compose.onNodeWithContentDescription("Volver a proyectos").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Guardar y salir").performClick()
        esperar { volvio == 1 }

        assertEquals("print('guardado nuevo')\n", runBlocking { proyectos.leer(proyecto, "main.py") })
    }

    @Test
    fun conCambiosCancelarNoSaleYConservaCambios() {
        val proyecto = crearProyectoConDosArchivos()
        val vm = crearEditorViewModel(proyecto.id)
        var volvio = 0
        montarEspacio(proyecto.id, vm) { volvio++ }

        editarCodigoEnEditor("print('temporal')\n")
        esperar { vm.hayCambiosSinGuardar() }

        compose.onNodeWithContentDescription("Volver a proyectos").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Cancelar").performClick()
        compose.waitForIdle()

        assertEquals(0, volvio)
        assertTrue(vm.hayCambiosSinGuardar())
        compose.onNodeWithText("Cambios sin guardar").assertDoesNotExist()
        assertEquals("print('original')\n", runBlocking { proyectos.leer(proyecto, "main.py") })
    }

    @Test
    fun sinCambiosSaleDirectoSinAlertas() {
        val proyecto = crearProyectoConDosArchivos()
        val vm = crearEditorViewModel(proyecto.id)
        var volvio = 0
        montarEspacio(proyecto.id, vm) { volvio++ }

        compose.onNodeWithContentDescription("Volver a proyectos").performClick()
        compose.waitForIdle()

        assertEquals(1, volvio)
        compose.onNodeWithText("Cambios sin guardar").assertDoesNotExist()
    }

    @Test
    fun gestoAtrasDelSistemaUsaElMismoFlujoDeSalida() {
        val proyecto = crearProyectoConDosArchivos()
        val vm = crearEditorViewModel(proyecto.id)
        var volvio = 0
        montarEspacio(proyecto.id, vm) { volvio++ }

        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
        assertEquals(1, volvio)

        editarCodigoEnEditor("print('atras')\n")
        esperar { vm.hayCambiosSinGuardar() }

        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
        compose.onNodeWithText("Cambios sin guardar").assertIsDisplayed()
        assertEquals(1, volvio)

        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
        compose.onNodeWithText("Cambios sin guardar").assertDoesNotExist()
        assertEquals(1, volvio)

        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
        compose.onNodeWithText("Salir sin guardar").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("¿Salir sin guardar?").assertIsDisplayed()

        compose.onNodeWithText("Salir sin guardar").performClick()
        compose.waitForIdle()
        assertEquals(2, volvio)
        assertEquals("print('original')\n", runBlocking { proyectos.leer(proyecto, "main.py") })
    }

    @Test
    fun descartarCambiosCancelaGuardadoConRetrasoYNoDejaBorradores() {
        runBlocking { preferencias.guardadoAutomatico(GuardadoAutomatico.CON_RETRASO) }
        val proyecto = crearProyectoConDosArchivos()
        val vm = crearEditorViewModel(proyecto.id)

        vm.alCambiarTexto("main.py", "print('borrador con retraso')\n")
        assertTrue(vm.hayCambiosSinGuardar())

        vm.descartarCambios()
        assertFalse(vm.hayCambiosSinGuardar())
        assertEquals("print('original')\n", vm.textoActual("main.py"))
        assertEquals("print('original')\n", vm.textoParaVista("main.py"))

        Thread.sleep(1_700)
        shadowOf(Looper.getMainLooper()).idle()

        assertFalse(vm.hayCambiosSinGuardar())
        assertEquals("print('original')\n", runBlocking { proyectos.leer(proyecto, "main.py") })
    }

    @Test
    fun alertasDeSalidaCumplen48DpYTextoAl200PorCientoSinCortes() {
        var oscuro by mutableStateOf(true)
        var confirmarSalida by mutableStateOf(true)
        var confirmarSalirSinGuardar by mutableStateOf(false)
        var modificados by mutableIntStateOf(2)
        var minimoPx = 0f

        compose.setContent {
            val densidad = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(densidad.density, 2f)) {
                minimoPx = with(LocalDensity.current) { 48.dp.toPx() }
                TemaRedact(oscuro = oscuro, animaciones = false) {
                    Box(Modifier.width(390.dp).height(844.dp)) {
                        AlertasSalidaEspacio(
                            confirmarSalida = confirmarSalida,
                            confirmarSalirSinGuardar = confirmarSalirSinGuardar,
                            archivosModificados = modificados,
                            alCerrarConfirmarSalida = {},
                            alGuardarYSalir = {},
                            alSolicitarSalirSinGuardar = {},
                            alCerrarConfirmarSalirSinGuardar = {},
                            alSalirSinGuardar = {}
                        )
                    }
                }
            }
        }
        compose.waitForIdle()

        val textosPrimera = listOf(
            "Cambios sin guardar",
            "Hay archivos con cambios sin guardar. ¿Quieres guardarlos antes de salir?",
            "Guardar y salir",
            "Salir sin guardar",
            "Cancelar"
        )
        textosPrimera.forEach { texto ->
            compose.onNodeWithText(texto).assertIsDisplayed()
            textoDentroDeAlerta(texto)
        }
        noSeSolapan("Guardar y salir", "Salir sin guardar")
        noSeSolapan("Salir sin guardar", "Cancelar")
        listOf("Guardar y salir", "Salir sin guardar", "Cancelar").forEach { boton ->
            val nodo = compose.onNodeWithText(boton)
            nodo.assertHeightIsAtLeast(48.dp)
            assertTrue(nodo.fetchSemanticsNode().touchBoundsInRoot.height >= minimoPx - 0.5f)
        }

        oscuro = false
        confirmarSalida = false
        confirmarSalirSinGuardar = true
        modificados = 3
        compose.waitForIdle()

        val textosSegunda = listOf(
            "¿Salir sin guardar?",
            "Se perderán los cambios de 3 archivo(s).",
            "Cancelar",
            "Salir sin guardar"
        )
        textosSegunda.forEach { texto ->
            compose.onNodeWithText(texto).assertIsDisplayed()
            textoDentroDeAlerta(texto)
        }
        noSeSolapan("Cancelar", "Salir sin guardar")
        listOf("Cancelar", "Salir sin guardar").forEach { boton ->
            val nodo = compose.onNodeWithText(boton)
            nodo.assertHeightIsAtLeast(48.dp)
            assertTrue(nodo.fetchSemanticsNode().touchBoundsInRoot.height >= minimoPx - 0.5f)
        }
    }

    @Test
    fun alertasDeSalidaCumplenContrasteAaEnLasCuatroVariantes() {
        val modos = listOf(
            "claro" to (PaletaRedact.para(oscuro = false, altoContraste = false) to PaletaCristal.para(oscuro = false, altoContraste = false)),
            "oscuro" to (PaletaRedact.para(oscuro = true, altoContraste = false) to PaletaCristal.para(oscuro = true, altoContraste = false)),
            "claro alto contraste" to (PaletaRedact.para(oscuro = false, altoContraste = true) to PaletaCristal.para(oscuro = false, altoContraste = true)),
            "oscuro alto contraste" to (PaletaRedact.para(oscuro = true, altoContraste = true) to PaletaCristal.para(oscuro = true, altoContraste = true))
        )
        val fallos = ArrayList<String>()

        for ((nombre, par) in modos) {
            val (colores, cristal) = par
            val cPrincipal = contraste(colores.sobreAcento, colores.acento)
            if (cPrincipal < 4.5) fallos.add("$nombre · sobreAcento/acento = ${"%.2f".format(cPrincipal)}")
            val cDestructivo = contraste(colores.sobreAcento, colores.error)
            if (cDestructivo < 4.5) fallos.add("$nombre · sobreAcento/error = ${"%.2f".format(cDestructivo)}")

            for (pila in combinacionesDeLuces(cristal)) {
                var fondo = colores.fondo
                for (luz in pila) fondo = luz.compositeOver(fondo)
                fondo = colores.velo.compositeOver(fondo)
                val superficieAlerta = cristal.panel.copy(alpha = maxOf(cristal.panel.alpha, AlertaRedact.ALFA_RESPALDO)).compositeOver(fondo)
                val botonNormal = cristal.control.compositeOver(superficieAlerta)

                val cTitulo = contraste(colores.texto, superficieAlerta)
                if (cTitulo < 4.5) fallos.add("$nombre · titulo/alerta = ${"%.2f".format(cTitulo)}")
                val cMensaje = contraste(colores.textoSecundario, superficieAlerta)
                if (cMensaje < 4.5) fallos.add("$nombre · mensaje/alerta = ${"%.2f".format(cMensaje)}")
                val cBotonNormal = contraste(colores.texto, botonNormal)
                if (cBotonNormal < 4.5) fallos.add("$nombre · texto/botonNormal = ${"%.2f".format(cBotonNormal)}")
            }
        }
        assertTrue(fallos.joinToString("\n"), fallos.isEmpty())
    }
}
