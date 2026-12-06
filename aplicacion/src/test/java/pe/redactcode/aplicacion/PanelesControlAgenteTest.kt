package pe.redactcode.aplicacion

import android.app.Application
import android.content.Context
import android.os.Looper
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.After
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
import pe.redactcode.aplicacion.datos.RepositorioExtensiones
import pe.redactcode.aplicacion.datos.RepositorioGitHub
import pe.redactcode.aplicacion.datos.RepositorioProyectos
import pe.redactcode.aplicacion.datos.ServicioCodigo
import pe.redactcode.aplicacion.datos.asistente.EstadoProveedorAsistente
import pe.redactcode.aplicacion.datos.asistente.FabricaAsistente
import pe.redactcode.aplicacion.datos.asistente.PreparadorContexto
import pe.redactcode.aplicacion.datos.asistente.ProveedorAsistente
import pe.redactcode.aplicacion.datos.asistente.ProveedorAsistenteAnthropic
import pe.redactcode.aplicacion.datos.asistente.RespuestaAsistente
import pe.redactcode.aplicacion.datos.asistente.SolicitudAsistente
import pe.redactcode.aplicacion.funcionalidades.espacio.VisorDiferencias
import pe.redactcode.aplicacion.funcionalidades.espacio.agente.AgenteViewModel
import pe.redactcode.aplicacion.funcionalidades.espacio.agente.PanelAgente
import pe.redactcode.aplicacion.funcionalidades.espacio.control.ControlCodigoViewModel
import pe.redactcode.aplicacion.funcionalidades.espacio.control.DialogoDiferenciaArchivo
import pe.redactcode.aplicacion.funcionalidades.espacio.control.PanelControl
import pe.redactcode.aplicacion.funcionalidades.espacio.extensiones.ExtensionesViewModel
import pe.redactcode.aplicacion.funcionalidades.espacio.extensiones.PanelExtensiones
import pe.redactcode.aplicacion.funcionalidades.espacio.paletaDiferencia
import pe.redactcode.aplicacion.funcionalidades.terminal.ServicioPuenteTerminal
import pe.redactcode.nucleo.agentes.PermisosAgente
import pe.redactcode.nucleo.control.ControlVersiones
import pe.redactcode.nucleo.control.DiferenciaArchivo
import pe.redactcode.nucleo.control.EstadoCambio
import pe.redactcode.nucleo.extensiones.ClienteOpenVsx
import pe.redactcode.nucleo.github.ClienteGitHub
import pe.redactcode.nucleo.ide.Diferencias
import pe.redactcode.nucleo.javascript.MotorRhino
import pe.redactcode.nucleo.javascript.ServicioJavaScript
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "w420dp-h900dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PanelesControlAgenteTest {
    @get:Rule
    val compose = createComposeRule()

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
        runBlocking { preferencias.restablecer() }
    }

    @After
    fun cerrar() {
        motor.cerrar()
        bd.close()
        archivos.raiz.deleteRecursively()
    }

    private fun crearProyecto(): ProyectoEntidad = runBlocking {
        proyectos.obtener(proyectos.crear("ProyectoPrueba", "", PlantillaProyecto.PYTHON))!!
    }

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
        altoDp: Int = 780,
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

    private fun contraste(a: Color, b: Color): Double {
        val la = a.luminance().toDouble()
        val lb = b.luminance().toDouble()
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }

    @Test
    fun panelControlInicializaAgrupaCambiosMuestraRamasEnMenuContextualYConfirma() {
        val proyecto = crearProyecto()
        val carpeta = archivos.carpetaProyecto(proyecto.carpeta)
        File(carpeta, "viejo.py").writeText("print('viejo')\n")

        val vm = ControlCodigoViewModel(SavedStateHandle(mapOf("proyectoId" to proyecto.id)), proyectos, preferencias, clienteGitHub, repoGitHub)
        esperar { vm.estado.value.ocupado == null }

        montar(oscuro = true) {
            PanelControl(
                vm = vm,
                publicarConfirmado = false,
                alAbrirArchivo = {},
                alConectarGitHub = {},
                alGuardarTodo = {}
            )
        }

        compose.onNodeWithText("Sin control de versiones").assertIsDisplayed()
        compose.onNodeWithText("Inicializar").performClick()
        esperar { vm.estado.value.inicializado && vm.estado.value.cambios.isNotEmpty() }

        compose.onNodeWithText("NUEVOS (2)").assertIsDisplayed()
        compose.onNode(hasSetTextAction()).performTextInput("Commit inicial")
        compose.onNodeWithText("Confirmar todo").performScrollTo().performClick()
        esperar { vm.estado.value.historial.size == 1 && vm.estado.value.cambios.isEmpty() }

        File(carpeta, "main.py").writeText("print('modificado')\n")
        File(carpeta, "nuevo.py").writeText("print('nuevo')\n")
        File(carpeta, "viejo.py").delete()
        vm.refrescar()
        esperar { vm.estado.value.cambios.size == 3 }

        compose.onNodeWithText("MODIFICADOS (1)").assertIsDisplayed()
        compose.onNodeWithText("Modificado").assertIsDisplayed()
        compose.onNodeWithText("NUEVOS (1)").assertIsDisplayed()
        compose.onNodeWithText("Agregado").assertIsDisplayed()
        compose.onNodeWithText("ELIMINADOS (1)").assertIsDisplayed()
        compose.onNodeWithText("Eliminado").assertIsDisplayed()

        compose.onNodeWithText("main").performScrollTo().performClick()
        compose.onNodeWithText("Nueva rama").assertIsDisplayed().performClick()
        compose.onAllNodesWithText("Nueva rama").onFirst().assertIsDisplayed()
        val campos = compose.onAllNodes(hasSetTextAction())
        campos[campos.fetchSemanticsNodes().lastIndex].performTextInput("desarrollo")
        compose.onNodeWithText("Crear").performClick()
        esperar { vm.estado.value.rama == "desarrollo" }

        compose.onNodeWithContentDescription("Descartar cambios de nuevo.py").performScrollTo().performClick()
        compose.onNodeWithText("Descartar cambios").assertIsDisplayed()
        compose.onNodeWithText("Cancelar").performClick()
        compose.onNodeWithText("Descartar cambios").assertDoesNotExist()
    }

    @Test
    fun visorDiferenciasYDialogoDiferenciaArchivoMuestranMarcasExplicitasYBloques() {
        val diff = Diferencias.comparar("linea 1\nlinea 2\n", "linea 1\nlinea editada\nlinea 3\n")
        var bloques by mutableStateOf(setOf(0))
        var mostrarDialogo by mutableStateOf(false)
        var cerrado = false
        val archivoDiff = DiferenciaArchivo("main.py", EstadoCambio.MODIFICADO, diff, esBinario = false)

        montar(oscuro = false) {
            if (!mostrarDialogo) {
                VisorDiferencias(
                    resultado = diff,
                    bloquesAceptados = bloques,
                    alAlternarBloque = { i -> bloques = if (i in bloques) bloques - i else bloques + i }
                )
            } else {
                DialogoDiferenciaArchivo(
                    titulo = "Diferencia de archivo",
                    lista = listOf(archivoDiff),
                    alCerrar = { cerrado = true }
                )
            }
        }

        compose.onNodeWithContentDescription("Línea eliminada: linea 2").assertIsDisplayed()
        compose.onNodeWithContentDescription("Línea agregada: linea editada").assertIsDisplayed()
        compose.onNodeWithContentDescription("Aceptar bloque 1")
            .assertIsDisplayed()
            .assertIsOn()
            .performClick()
        assertTrue(bloques.isEmpty())

        compose.runOnUiThread { mostrarDialogo = true }
        compose.waitForIdle()

        compose.onNodeWithText("Diferencia de archivo").assertIsDisplayed()
        compose.onNodeWithText("main.py").assertIsDisplayed()
        compose.onNodeWithText("Modificado").assertIsDisplayed()
        compose.onNodeWithText("+2").assertIsDisplayed()
        compose.onNodeWithText("−1").assertIsDisplayed()
        compose.onNodeWithContentDescription("Cerrar").performClick()
        assertTrue(cerrado)
    }

    @Test
    fun panelAgenteMuestraBurbujasPropuestaYAvisoPermisosConAlerta() {
        val proyecto = crearProyecto()
        val fabricaFalsa = object : FabricaAsistente {
            override suspend fun obtener(): EstadoProveedorAsistente {
                val proveedor = object : ProveedorAsistente {
                    override val id = "prueba"
                    override val nombre = "Proveedor prueba"
                    override val requiereRed = true
                    override suspend fun disponible() = true
                    override suspend fun enviar(solicitud: SolicitudAsistente) = RespuestaAsistente(
                        texto = """{"resumen":"Agregué un saludo en Python.","cambios":[{"ruta":"main.py","accion":"modificar","contenido":"print('hola')\n","motivo":"Saludo inicial"}]}""",
                        modelo = "prueba"
                    )
                }
                return EstadoProveedorAsistente(proveedor, null, "Proveedor prueba")
            }

            override suspend fun permisos() = PermisosAgente()
        }
        val puente = ServicioPuenteTerminal(contexto, servicio, preferencias, clienteGitHub, repoGitHub)
        val vm = AgenteViewModel(SavedStateHandle(mapOf("proyectoId" to proyecto.id)), proyectos, fabricaFalsa, PreparadorContexto(), puente, preferencias)
        var ajustesAbiertos = false

        montar(oscuro = false) {
            PanelAgente(
                vm = vm,
                archivoActivo = "main.py",
                textosAbiertos = { mapOf("main.py" to "print('antes')\n") },
                alAbrirAjustes = { ajustesAbiertos = true },
                alGuardarTodo = {}
            )
        }

        compose.onNode(hasSetTextAction()).performTextInput("Agrega un saludo")
        compose.onNodeWithText("Enviar al agente").performClick()
        esperar { vm.estado.value.conversacion.size == 2 && vm.estado.value.propuesta != null }

        compose.onNodeWithText("Tú").assertIsDisplayed()
        compose.onNodeWithText("Agrega un saludo").assertIsDisplayed()
        compose.onNodeWithText("Agente").assertIsDisplayed()
        compose.onNodeWithText("Agregué un saludo en Python.").assertIsDisplayed()
        compose.onNodeWithText("main.py").assertIsDisplayed()

        compose.onNodeWithText("Revisar diferencias").performScrollTo().performClick()
        compose.onNodeWithText("Aceptado").assertIsDisplayed()
        compose.onNodeWithContentDescription("Cerrar").performClick()

        compose.onNodeWithText("Permisos").performScrollTo().performClick()
        compose.onNodeWithText("Permisos del agente").assertIsDisplayed()
        compose.onNodeWithText("Abrir ajustes").performClick()
        assertTrue(ajustesAbiertos)
    }

    @Test
    fun panelExtensionesMuestraListaAgrupadaConInterruptorYDialogos() {
        val repo = RepositorioExtensiones(contexto, preferencias)
        val salida = ByteArrayOutputStream()
        ZipOutputStream(salida).use { z ->
            z.putNextEntry(ZipEntry("extension/package.json"))
            z.write("""{"name":"tema-demo","publisher":"equipo","version":"1.2.0","contributes":{"themes":[{"label":"Alba","uiTheme":"vs","path":"./alba.json"}]}}""".toByteArray())
            z.closeEntry()
            z.putNextEntry(ZipEntry("extension/alba.json"))
            z.write("""{"name":"Alba","type":"light","colors":{"editor.background":"#ffffff"}}""".toByteArray())
            z.closeEntry()
        }
        runBlocking { repo.instalarBytes(salida.toByteArray()) }

        val vm = ExtensionesViewModel(repo, preferencias, ClienteOpenVsx())
        esperar { vm.extensiones.value.any { it.manifiesto.id == "equipo.tema-demo" } }

        montar(oscuro = true) {
            PanelExtensiones(vm)
        }

        compose.onNodeWithText("INSTALADAS (2)").assertIsDisplayed()
        compose.onNodeWithText("tema-demo").assertIsDisplayed()
        compose.onNodeWithContentDescription("tema-demo")
            .assertIsDisplayed()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, ToggleableState.On))
            .performClick()
        esperar { "equipo.tema-demo" in vm.preferencias.value.extensionesDesactivadas }
        compose.onNodeWithContentDescription("tema-demo")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, ToggleableState.Off))
            .performClick()
        esperar { "equipo.tema-demo" !in vm.preferencias.value.extensionesDesactivadas }

        compose.onNodeWithText("tema-demo").performClick()
        compose.onNodeWithText("Desinstalar").assertIsDisplayed().performClick()
        compose.onNodeWithText("Desinstalar extensión").assertIsDisplayed()
        compose.onNodeWithText("Cancelar").performClick()
        compose.onNodeWithText("Desinstalar extensión").assertDoesNotExist()
        compose.onNodeWithText("CATÁLOGO OPEN VSX").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("TEMA DEL EDITOR").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Predeterminado").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w420dp-h1200dp")
    fun panelesCabenSinRecortesA360DpY200PorCiento() {
        val proyecto = crearProyecto()
        val vmControl = ControlCodigoViewModel(SavedStateHandle(mapOf("proyectoId" to proyecto.id)), proyectos, preferencias, clienteGitHub, repoGitHub)
        esperar { vmControl.estado.value.ocupado == null }

        montar(oscuro = false, escalaFuente = 2f, anchoDp = 360, altoDp = 760) {
            PanelControl(vmControl, false, {}, {}, {})
        }
        compose.onNodeWithText("CONTROL DE CÓDIGO").assertIsDisplayed()
        compose.onNodeWithText("Inicializar").assertIsDisplayed()
    }

    @Test
    fun contrasteAaEnPaletaDiferenciaYEstadosDeLosCuatroPaneles() {
        val variantes = listOf(
            "claro" to PaletaRedact.para(oscuro = false, altoContraste = false),
            "oscuro" to PaletaRedact.para(oscuro = true, altoContraste = false),
            "claro alto contraste" to PaletaRedact.para(oscuro = false, altoContraste = true),
            "oscuro alto contraste" to PaletaRedact.para(oscuro = true, altoContraste = true)
        )
        val fallos = mutableListOf<String>()
        for ((nombre, c) in variantes) {
            val d = paletaDiferencia(c)
            val colorAviso = if (c.esOscuro) c.aviso else lerp(c.aviso, c.texto, 0.25f)
            val pares = listOf(
                "textoAgregado/fondoAgregado" to (d.textoAgregado to d.fondoAgregado),
                "textoEliminado/fondoEliminado" to (d.textoEliminado to d.fondoEliminado),
                "textoAgregado/celda" to (d.textoAgregado to c.celda),
                "textoEliminado/celda" to (d.textoEliminado to c.celda),
                "aviso/celda" to (colorAviso to c.celda),
                "texto/acentoSuave" to (c.texto to c.acentoSuave),
                "textoTintado/acentoSuave" to (c.textoTintado to c.acentoSuave),
                "texto/celda" to (c.texto to c.celda),
                "textoSecundario/celda" to (c.textoSecundario to c.celda)
            )
            for ((etiqueta, par) in pares) {
                val ratio = contraste(par.first, par.second)
                if (ratio < 4.5) fallos.add("$nombre $etiqueta = ${"%.2f".format(ratio)}")
            }
        }
        assertTrue(fallos.joinToString("\n"), fallos.isEmpty())
    }
}
