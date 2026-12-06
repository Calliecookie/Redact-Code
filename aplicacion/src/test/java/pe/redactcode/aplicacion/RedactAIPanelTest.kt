package pe.redactcode.aplicacion

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.runBlocking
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
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import pe.redactcode.aplicacion.base.archivos.GestorArchivos
import pe.redactcode.aplicacion.base.base_datos.BaseDatosRedactCode
import pe.redactcode.aplicacion.base.base_datos.ProyectoEntidad
import pe.redactcode.aplicacion.base.diseno.ColoresCristal
import pe.redactcode.aplicacion.base.diseno.PaletaCristal
import pe.redactcode.aplicacion.base.diseno.PaletaRedact
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.TemaRedact
import pe.redactcode.aplicacion.base.ejecucion.MotorJavaScriptCompuesto
import pe.redactcode.aplicacion.base.ejecucion.MotorJavaScriptSandbox
import pe.redactcode.aplicacion.base.ejecucion.PuentePython
import pe.redactcode.aplicacion.base.preferencias.RepositorioPreferencias
import pe.redactcode.aplicacion.base.seguridad.AlmacenCredenciales
import pe.redactcode.aplicacion.base.seguridad.CifradorKeystore
import pe.redactcode.aplicacion.datos.PlantillaProyecto
import pe.redactcode.aplicacion.datos.RepositorioGitHub
import pe.redactcode.aplicacion.datos.RepositorioProyectos
import pe.redactcode.aplicacion.datos.ServicioCodigo
import pe.redactcode.aplicacion.datos.asistente.EstadoProveedorAsistente
import pe.redactcode.aplicacion.datos.asistente.FabricaAsistente
import pe.redactcode.aplicacion.datos.asistente.FabricaProveedoresAsistente
import pe.redactcode.aplicacion.datos.asistente.PreparadorContexto
import pe.redactcode.aplicacion.datos.asistente.ProveedorAsistente
import pe.redactcode.aplicacion.datos.asistente.ProveedorAsistenteAnthropic
import pe.redactcode.aplicacion.datos.asistente.RespuestaAsistente
import pe.redactcode.aplicacion.datos.asistente.SolicitudAsistente
import pe.redactcode.aplicacion.datos.asistente.local.AlmacenModeloLocal
import pe.redactcode.aplicacion.datos.asistente.local.ErrorProveedorLocal
import pe.redactcode.aplicacion.datos.asistente.local.EstadoMemoria
import pe.redactcode.aplicacion.datos.asistente.local.EstadoModeloLocal
import pe.redactcode.aplicacion.datos.asistente.local.FiltroAlcance
import pe.redactcode.aplicacion.datos.asistente.local.GestorModeloLocal
import pe.redactcode.aplicacion.datos.asistente.local.InfoModeloLocal
import pe.redactcode.aplicacion.datos.asistente.local.MedidorMemoria
import pe.redactcode.aplicacion.datos.asistente.local.MotorLocal
import pe.redactcode.aplicacion.datos.asistente.local.ParametrosGeneracion
import pe.redactcode.aplicacion.datos.asistente.local.ProveedorLocal
import pe.redactcode.aplicacion.funcionalidades.ajustes.RedactAIViewModel
import pe.redactcode.aplicacion.funcionalidades.ajustes.SeccionAjustes
import pe.redactcode.aplicacion.funcionalidades.ajustes.secciones.SeccionRedactAI
import pe.redactcode.aplicacion.funcionalidades.espacio.agente.AgenteViewModel
import pe.redactcode.aplicacion.funcionalidades.espacio.agente.PanelAgente
import pe.redactcode.aplicacion.funcionalidades.terminal.ServicioPuenteTerminal
import pe.redactcode.nucleo.agentes.PermisosAgente
import pe.redactcode.nucleo.github.ClienteGitHub
import pe.redactcode.nucleo.javascript.MotorRhino
import pe.redactcode.nucleo.javascript.ServicioJavaScript
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

private class MedidorMemoriaPrueba(
    private var estadoActual: EstadoMemoria = EstadoMemoria(2L * 1024L * 1024L * 1024L, 128L * 1024L * 1024L, false)
) : MedidorMemoria {
    override fun estado(): EstadoMemoria = estadoActual
}

private class MotorSinUso : MotorLocal {
    override val cargado: Boolean = false
    override suspend fun cargar(archivo: File, contextoTokens: Int, hilos: Int) = Unit
    override fun generar(prompt: String, parametros: ParametrosGeneracion): Flow<String> = flow {}
    override suspend fun detener() = Unit
    override fun liberar() = Unit
}

private class AlmacenModeloDoble(
    carpetaBase: File,
    contexto: Context
) : AlmacenModeloLocal(
    carpetaBase = carpetaBase,
    preferencias = contexto.getSharedPreferences("doble_${System.nanoTime()}", Context.MODE_PRIVATE),
    resolvedorContenido = contexto.contentResolver,
    espacioDisponible = { 4L * 1024L * 1024L * 1024L },
    relojMs = { 1_700_000_000_000L }
) {
    private var modeloActual: InfoModeloLocal? = null
    private var activoActual = false
    var esperaMitad: CountDownLatch? = null
    var errorProgramado: ErrorProveedorLocal? = null
    var infoProgramada: InfoModeloLocal? = null
    var elimino = false

    override fun activo(): Boolean = activoActual

    override fun cambiarActivo(activo: Boolean) {
        activoActual = activo
    }

    override fun modelo(): InfoModeloLocal? = modeloActual

    override fun importar(uri: Uri, progreso: (Float) -> Unit): InfoModeloLocal {
        progreso(0.45f)
        esperaMitad?.await(5, TimeUnit.SECONDS)
        errorProgramado?.let { throw it }
        val resultado = infoProgramada ?: InfoModeloLocal(
            nombre = "qwen2.5-coder-1.5b-instruct-q4_k_m.gguf",
            tamanoBytes = 1_181_116_006L,
            importadoEn = 1_700_000_000_000L,
            archivo = File(uri.path ?: "modelo.gguf")
        )
        modeloActual = resultado
        progreso(1f)
        return resultado
    }

    override fun eliminar() {
        elimino = true
        modeloActual = null
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "w420dp-h900dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class RedactAIPanelTest {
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
    private val carpetas = mutableListOf<File>()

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
        carpetas.forEach { it.deleteRecursively() }
        carpetas.clear()
    }

    private fun nuevaCarpeta(nombre: String): File {
        val dir = File(contexto.cacheDir, "redact_ai_ui_${nombre}_${System.nanoTime()}").apply { mkdirs() }
        carpetas.add(dir)
        return dir
    }

    private fun crearProyecto(): ProyectoEntidad = runBlocking {
        proyectos.obtener(proyectos.crear("ProyectoLocal", "", PlantillaProyecto.PYTHON))!!
    }

    private fun esperar(condicion: () -> Boolean) {
        val limite = System.currentTimeMillis() + 8_000
        while (System.currentTimeMillis() < limite) {
            shadowOf(android.os.Looper.getMainLooper()).idle()
            compose.waitForIdle()
            if (condicion()) return
            Thread.sleep(20)
        }
        assertTrue("Tiempo agotado esperando la condición", condicion())
    }

    private fun montarSeccion(contenido: @Composable () -> Unit) {
        compose.setContent {
            TemaRedact(oscuro = true, animaciones = false) {
                Box(Modifier.width(390.dp).height(780.dp)) {
                    Column(
                        Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(Redact.espacio.veinte)
                    ) {
                        contenido()
                    }
                }
            }
        }
    }

    private fun montarRedact(oscuro: Boolean = false, contenido: @Composable () -> Unit) {
        compose.setContent {
            TemaRedact(oscuro = oscuro, altoContraste = false, animaciones = false) {
                Box(Modifier.width(390.dp).height(780.dp)) {
                    contenido()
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
    fun seccionRedactAIApareceDespuesDeIAConTodasLasFilas() {
        val entradas = SeccionAjustes.entries
        val indiceIA = entradas.indexOf(SeccionAjustes.IA)
        val indiceRedactAI = entradas.indexOf(SeccionAjustes.REDACT_AI)
        assertEquals(indiceIA + 1, indiceRedactAI)
        assertEquals("Redact AI", SeccionAjustes.REDACT_AI.titulo)
        assertEquals("Asistente de código en el teléfono, sin internet", SeccionAjustes.REDACT_AI.descripcion)

        val almacen = AlmacenModeloDoble(nuevaCarpeta("ca1"), contexto)
        val vm = RedactAIViewModel.paraPruebas(
            almacen = almacen,
            medidorMemoria = MedidorMemoriaPrueba(EstadoMemoria(1_536L * 1024L * 1024L, 128L * 1024L * 1024L, false)),
            resumenDispositivo = "8 GB · arm64-v8a · páginas de 4 KB · Android 15"
        )

        montarSeccion {
            SeccionRedactAI(vm)
        }

        compose.onNodeWithText("Funciona sin internet: tu código no sale del teléfono. Solo ayuda con programación.")
            .assertIsDisplayed()
        compose.onNodeWithText("Estado del modelo").assertIsDisplayed()
        compose.onNodeWithText("Sin modelo").assertIsDisplayed()
        compose.onNodeWithText("Importar modelo").assertIsDisplayed().assertIsEnabled()
        compose.onNodeWithText("Recomendado: Qwen2.5-Coder 1,5 B Instruct Q4_K_M (≈1,1 GB). El de 0,5 B solo para completar código.")
            .performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Usar Redact AI en el asistente").performScrollTo().assertIsDisplayed()
        compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.ToggleableState))[0]
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, ToggleableState.Off))
            .assertIsNotEnabled()
        compose.onNodeWithText("MEMORIA DEL TELÉFONO").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("8 GB · arm64-v8a · páginas de 4 KB · Android 15").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("1.5 GB (1536 MB)").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Eliminar modelo").performScrollTo().assertIsDisplayed().assertIsNotEnabled()
        compose.onNodeWithText("Basado en Qwen2.5-Coder (Apache 2.0). Motor: llama.cpp (MIT).")
            .performScrollTo().assertIsDisplayed()
    }

    @Test
    fun importarMuestraProgresoYErrorConArchivoSinGguf() {
        val doble = AlmacenModeloDoble(nuevaCarpeta("ca2_doble"), contexto)
        val compuerta = CountDownLatch(1)
        doble.esperaMitad = compuerta
        val vmDoble = RedactAIViewModel.paraPruebas(doble, MedidorMemoriaPrueba())

        montarSeccion {
            SeccionRedactAI(vmDoble)
        }

        vmDoble.importar(Uri.parse("file:///tmp/qwen2.5-coder-1.5b-instruct-q4_k_m.gguf"))
        esperar { vmDoble.estado.value.importando && vmDoble.estado.value.progresoImportacion >= 0.4f }

        compose.onNodeWithText("Importando modelo").assertIsDisplayed()
        compose.onNodeWithText("45 %").assertIsDisplayed()
        compose.onNodeWithText("Cancelar").assertIsDisplayed()

        compuerta.countDown()
        esperar { !vmDoble.estado.value.importando && vmDoble.estado.value.modelo != null }

        compose.onNodeWithText("Importando modelo").assertDoesNotExist()
        compose.onNodeWithText("qwen2.5-coder-1.5b-instruct-q4_k_m.gguf · 1.1 GB").assertIsDisplayed()
        compose.onNodeWithText("Eliminar modelo").performScrollTo().assertIsEnabled().performClick()
        compose.onNodeWithText("Eliminar").performClick()
        esperar { vmDoble.estado.value.modelo == null }
        assertTrue(doble.elimino)
        compose.onNodeWithText("Sin modelo").assertIsDisplayed()

        val carpetaAlmacen = nuevaCarpeta("ca2_real")
        val carpetaOrigen = nuevaCarpeta("ca2_origen")
        val prefs = contexto.getSharedPreferences("ca2_prefs_${System.nanoTime()}", Context.MODE_PRIVATE)
        val almacenReal = AlmacenModeloLocal.paraPruebas(
            carpetaBase = carpetaAlmacen,
            preferencias = prefs,
            resolvedorContenido = contexto.contentResolver,
            espacioDisponible = { 4L * 1024L * 1024L * 1024L }
        )
        val invalido = File(carpetaOrigen, "falso.gguf").apply { writeBytes("NOESGGUF".toByteArray()) }
        val vmReal = RedactAIViewModel.paraPruebas(almacenReal, MedidorMemoriaPrueba())

        compose.runOnUiThread {
            vmReal.importar(Uri.fromFile(invalido))
        }
        esperar { !vmReal.estado.value.importando && vmReal.estado.value.errorImportacion != null }
        assertEquals("El archivo no tiene una firma GGUF válida", vmReal.estado.value.errorImportacion)
        assertNull(vmReal.estado.value.modelo)
    }

    @Test
    fun interruptorDeshabilitadoSinModeloYAlActivarloFabricaDevuelveProveedorLocal() = runBlocking {
        val carpetaAlmacen = nuevaCarpeta("ca3_almacen")
        val carpetaOrigen = nuevaCarpeta("ca3_origen")
        val prefs = contexto.getSharedPreferences("ca3_prefs_${System.nanoTime()}", Context.MODE_PRIVATE)
        val almacen = AlmacenModeloLocal.paraPruebas(
            carpetaBase = carpetaAlmacen,
            preferencias = prefs,
            resolvedorContenido = contexto.contentResolver,
            espacioDisponible = { 4L * 1024L * 1024L * 1024L }
        )
        val medidor = MedidorMemoriaPrueba()
        val vm = RedactAIViewModel.paraPruebas(almacen, medidor)

        val gestor = GestorModeloLocal.paraPruebas(
            motor = MotorSinUso(),
            almacen = almacen,
            medidorMemoria = medidor,
            alcance = this,
            despachadorMotor = Dispatchers.Unconfined
        )
        val proveedorLocal = ProveedorLocal(gestor, almacen)
        val fabrica = FabricaProveedoresAsistente(
            credenciales = credenciales,
            preferencias = preferencias,
            proveedorAnthropic = ProveedorAsistenteAnthropic(credenciales, preferencias),
            almacenModeloLocal = almacen,
            proveedorLocal = proveedorLocal
        )

        montarSeccion {
            SeccionRedactAI(vm)
        }

        val interruptor = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.ToggleableState))[0]
        interruptor.performScrollTo().assertIsNotEnabled()
        assertNull(fabrica.obtener().proveedor)

        val archivoGguf = File(carpetaOrigen, "qwen2.5-coder-1.5b-instruct-q4_k_m.gguf").apply {
            val cabecera = byteArrayOf('G'.code.toByte(), 'G'.code.toByte(), 'U'.code.toByte(), 'F'.code.toByte())
            writeBytes(cabecera + ByteArray(4096))
        }
        vm.importar(Uri.fromFile(archivoGguf))
        esperar { !vm.estado.value.importando && vm.estado.value.modelo != null }

        interruptor.performScrollTo().assertIsEnabled().performClick()
        esperar { vm.estado.value.activo }

        val estadoFabrica = fabrica.obtener()
        assertEquals(proveedorLocal, estadoFabrica.proveedor)
        assertFalse(estadoFabrica.proveedor!!.requiereRed)
        assertEquals("Redact AI · qwen2.5-coder-1.5b-instruct-q4_k_m", estadoFabrica.nombreVisible)
    }

    @Test
    fun modoConversacionFiltraAcumulaEnRespuestaParcialYMuestraAvisoSoloEnLocal() {
        val proyecto = crearProyecto()
        var llamadasProveedor = 0
        val solicitudes = mutableListOf<SolicitudAsistente>()
        val compuerta1 = CompletableDeferred<Unit>()
        val compuerta2 = CompletableDeferred<Unit>()

        val proveedorFalso = object : ProveedorAsistente {
            override val id = "local"
            override val nombre = "Redact AI"
            override val requiereRed = false
            override suspend fun disponible() = true
            override suspend fun enviar(solicitud: SolicitudAsistente): RespuestaAsistente {
                throw AssertionError("En modo conversación debe usarse enviarFlujo")
            }

            override fun enviarFlujo(solicitud: SolicitudAsistente): Flow<String> = flow {
                llamadasProveedor++
                solicitudes.add(solicitud)
                emit("Parte 1 ")
                compuerta1.await()
                emit("Parte 2")
                compuerta2.await()
            }
        }
        val fabrica = object : FabricaAsistente {
            override suspend fun obtener() = EstadoProveedorAsistente(proveedorFalso, null, "Redact AI · qwen-demo")
            override suspend fun permisos() = PermisosAgente()
        }
        val estadoModelo = MutableStateFlow<EstadoModeloLocal>(EstadoModeloLocal.SinCargar)
        val puente = ServicioPuenteTerminal(contexto, servicio, preferencias, clienteGitHub, repoGitHub)
        val vm = AgenteViewModel(
            estadoGuardado = SavedStateHandle(mapOf("proyectoId" to proyecto.id)),
            proyectos = proyectos,
            fabrica = fabrica,
            preparadorContexto = PreparadorContexto(),
            puente = puente,
            repositorioPreferencias = preferencias,
            estadoModeloLocal = estadoModelo
        )

        var archivoEnPanel by androidx.compose.runtime.mutableStateOf<String?>(null)
        montarRedact(oscuro = false) {
            PanelAgente(
                vm = vm,
                archivoActivo = archivoEnPanel,
                textosAbiertos = {
                    if (archivoEnPanel != null) {
                        mapOf("main.py" to "def suma(a, b):\n    return a + b\n")
                    } else {
                        emptyMap()
                    }
                },
                alAbrirAjustes = {},
                alGuardarTodo = {}
            )
        }

        esperar { vm.estado.value.proveedor == "Redact AI · qwen-demo" }
        compose.onNodeWithText("Redact AI · qwen-demo").assertIsDisplayed()

        compose.onNode(hasSetTextAction()).performTextInput("Cuéntame un chiste.")
        compose.onNodeWithText("Enviar al agente").performClick()
        esperar { vm.estado.value.conversacion.size == 2 }

        assertEquals(0, llamadasProveedor)
        assertNull(vm.estado.value.propuesta)
        assertEquals(FiltroAlcance.MENSAJE_RECHAZO, vm.estado.value.conversacion.last().texto)
        compose.onNodeWithText(FiltroAlcance.MENSAJE_RECHAZO).performScrollTo().assertIsDisplayed()

        archivoEnPanel = "main.py"
        compose.waitForIdle()

        compose.onNode(hasSetTextAction()).performTextInput("Explica qué hace def suma(a, b)")
        compose.onNodeWithText("Enviar al agente").performClick()
        esperar { vm.estado.value.respuestaParcial == "Parte 1 " }

        compose.onNodeWithText("Detener").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Parte 1 ").performScrollTo().assertIsDisplayed()

        compuerta1.complete(Unit)
        esperar { vm.estado.value.respuestaParcial == "Parte 1 Parte 2" }
        compose.onNodeWithText("Parte 1 Parte 2").performScrollTo().assertIsDisplayed()

        compuerta2.complete(Unit)
        esperar { !vm.estado.value.trabajando && vm.estado.value.conversacion.size == 4 }

        assertEquals(1, llamadasProveedor)
        assertEquals(1, solicitudes.single().mensajes.size)
        assertTrue(solicitudes.single().mensajes.single().texto.contains("Lenguaje: Python"))
        assertTrue(solicitudes.single().mensajes.single().texto.contains("Conversación reciente:"))
        assertEquals("", vm.estado.value.respuestaParcial)
        assertEquals("Parte 1 Parte 2", vm.estado.value.conversacion.last().texto)
        assertNull(vm.estado.value.propuesta)
        compose.onAllNodesWithText("Puede equivocarse; verifícalo").assertCountEquals(2)
    }

    @Test
    fun cancelarConservaTextoConDetenidoYMuestraCargandoYErrorDeMemoria() {
        val proyecto = crearProyecto()
        val compuerta = CompletableDeferred<Unit>()
        var forzarErrorMemoria = false

        val proveedorFalso = object : ProveedorAsistente {
            override val id = "local"
            override val nombre = "Redact AI"
            override val requiereRed = false
            override suspend fun disponible() = true
            override suspend fun enviar(solicitud: SolicitudAsistente): RespuestaAsistente {
                throw AssertionError("No debe llamarse")
            }

            override fun enviarFlujo(solicitud: SolicitudAsistente): Flow<String> = flow {
                if (forzarErrorMemoria) {
                    throw ErrorProveedorLocal.MemoriaInsuficiente(300L, 1600L)
                }
                emit("Inicio del código")
                compuerta.await()
                emit(" resto")
            }
        }
        val fabrica = object : FabricaAsistente {
            override suspend fun obtener() = EstadoProveedorAsistente(proveedorFalso, null, "Redact AI · qwen-demo")
            override suspend fun permisos() = PermisosAgente()
        }
        val estadoModelo = MutableStateFlow<EstadoModeloLocal>(EstadoModeloLocal.Cargando)
        val puente = ServicioPuenteTerminal(contexto, servicio, preferencias, clienteGitHub, repoGitHub)
        val vm = AgenteViewModel(
            estadoGuardado = SavedStateHandle(mapOf("proyectoId" to proyecto.id)),
            proyectos = proyectos,
            fabrica = fabrica,
            preparadorContexto = PreparadorContexto(),
            puente = puente,
            repositorioPreferencias = preferencias,
            estadoModeloLocal = estadoModelo
        )

        montarRedact(oscuro = true) {
            PanelAgente(
                vm = vm,
                archivoActivo = "main.py",
                textosAbiertos = { mapOf("main.py" to "print(1)\n") },
                alAbrirAjustes = {},
                alGuardarTodo = {}
            )
        }

        compose.onNode(hasSetTextAction()).performTextInput("Explica print(1)")
        compose.onNodeWithText("Enviar al agente").performClick()
        esperar { vm.estado.value.respuestaParcial == "Inicio del código" }

        compose.onNodeWithText("Cargando el modelo…").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Detener").performScrollTo().performClick()
        esperar { !vm.estado.value.trabajando }

        assertEquals("Inicio del código (detenido)", vm.estado.value.conversacion.last().texto)
        compose.onNodeWithText("Inicio del código (detenido)").performScrollTo().assertIsDisplayed()

        estadoModelo.value = EstadoModeloLocal.Error("Memoria insuficiente")
        forzarErrorMemoria = true
        compose.onNode(hasSetTextAction()).performTextInput("Explica otro código")
        compose.onNodeWithText("Enviar al agente").performClick()
        esperar { !vm.estado.value.trabajando && vm.estado.value.error != null }

        compose.onNodeWithText("No hay memoria libre suficiente (libre 300 MB, hace falta 1600 MB). Cierra otras apps e inténtalo de nuevo")
            .performScrollTo().assertIsDisplayed()
    }

    @Test
    fun avisoNoApareceEnProveedorDeNubeYCumpleContrasteAa() {
        val proyecto = crearProyecto()
        val proveedorNube = object : ProveedorAsistente {
            override val id = "nube"
            override val nombre = "Proveedor nube"
            override val requiereRed = true
            override suspend fun disponible() = true
            override suspend fun enviar(solicitud: SolicitudAsistente) = RespuestaAsistente(
                texto = """{"resumen":"Respuesta en la nube sin cambios.","cambios":[]}""",
                modelo = "nube"
            )
        }
        val fabrica = object : FabricaAsistente {
            override suspend fun obtener() = EstadoProveedorAsistente(proveedorNube, null, "Claude · demo")
            override suspend fun permisos() = PermisosAgente()
        }
        val puente = ServicioPuenteTerminal(contexto, servicio, preferencias, clienteGitHub, repoGitHub)
        val vm = AgenteViewModel(SavedStateHandle(mapOf("proyectoId" to proyecto.id)), proyectos, fabrica, PreparadorContexto(), puente, preferencias)

        montarRedact(oscuro = false) {
            PanelAgente(vm, "main.py", { mapOf("main.py" to "print(1)\n") }, {}, {})
        }

        compose.onNode(hasSetTextAction()).performTextInput("Revisa el archivo")
        compose.onNodeWithText("Enviar al agente").performClick()
        esperar { vm.estado.value.conversacion.size == 2 }

        compose.onNodeWithText("Respuesta en la nube sin cambios.").performScrollTo().assertIsDisplayed()
        compose.onAllNodesWithText("Puede equivocarse; verifícalo").assertCountEquals(0)

        val variantes = listOf(
            PaletaRedact.para(oscuro = false, altoContraste = false),
            PaletaRedact.para(oscuro = true, altoContraste = false),
            PaletaRedact.para(oscuro = false, altoContraste = true),
            PaletaRedact.para(oscuro = true, altoContraste = true)
        )
        variantes.forEach { c ->
            assertTrue(contraste(c.textoSecundario, c.celda) >= 4.5)
            assertTrue(contraste(c.textoSecundario, c.fondo) >= 4.5)
        }
    }

    @Test
    fun seccionRedactAICumpleContrasteAa48DpY200PorCientoEnLosTresTemas() {
        val variantes = listOf(
            "claro" to (PaletaRedact.para(oscuro = false, altoContraste = false) to PaletaCristal.para(oscuro = false, altoContraste = false)),
            "oscuro" to (PaletaRedact.para(oscuro = true, altoContraste = false) to PaletaCristal.para(oscuro = true, altoContraste = false)),
            "claro alto contraste" to (PaletaRedact.para(oscuro = false, altoContraste = true) to PaletaCristal.para(oscuro = false, altoContraste = true)),
            "oscuro alto contraste" to (PaletaRedact.para(oscuro = true, altoContraste = true) to PaletaCristal.para(oscuro = true, altoContraste = true))
        )
        variantes.forEach { (nombre, par) ->
            val (colores, cristal) = par
            assertTrue("$nombre texto/celda", contraste(colores.texto, colores.celda) >= 4.5)
            assertTrue("$nombre textoSecundario/celda", contraste(colores.textoSecundario, colores.celda) >= 4.5)
            assertTrue("$nombre sobreAcento/acento", contraste(colores.sobreAcento, colores.acento) >= 4.5)
            assertTrue("$nombre error/respaldo", contraste(colores.error, cristal.panel.copy(alpha = maxOf(cristal.panel.alpha, 0.92f)).compositeOver(colores.fondo)) >= 4.5)
        }

        val almacen = AlmacenModeloDoble(nuevaCarpeta("accesibilidad"), contexto)
        val vm = RedactAIViewModel.paraPruebas(
            almacen = almacen,
            medidorMemoria = MedidorMemoriaPrueba(EstadoMemoria(1_536L * 1024L * 1024L, 128L * 1024L * 1024L, false)),
            resumenDispositivo = "8 GB · arm64-v8a · páginas de 4 KB · Android 15"
        )
        val modos = listOf(
            false to false,
            true to false,
            false to true,
            true to true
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
                        Box(Modifier.width(360.dp).height(800.dp).testTag("raizRedactAI")) {
                            Column(
                                Modifier.verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(Redact.espacio.veinte)
                            ) {
                                SeccionRedactAI(vm)
                            }
                        }
                    }
                }
            }
        }

        fun sinCorteHorizontal(texto: String) {
            val limitesRaiz = compose.onNodeWithTag("raizRedactAI").fetchSemanticsNode().boundsInRoot
            val nodos = compose.onAllNodesWithText(texto, useUnmergedTree = true).fetchSemanticsNodes()
            assertTrue("No se encontró '$texto'", nodos.isNotEmpty())
            nodos.forEach { nodo ->
                val limites = nodo.boundsInRoot
                assertTrue("Texto '$texto' cortado a la izquierda", limites.left >= limitesRaiz.left - 1f)
                assertTrue("Texto '$texto' cortado a la derecha", limites.right <= limitesRaiz.right + 1f)
            }
        }

        for (indice in modos.indices) {
            indiceModo = indice
            compose.waitForIdle()

            compose.onNodeWithText("Importar modelo").performScrollTo().assertHeightIsAtLeast(48.dp)
            sinCorteHorizontal("Estado del modelo")
            sinCorteHorizontal("Importar modelo")

            compose.onNodeWithContentDescription("Usar Redact AI en el asistente").performScrollTo().assertHeightIsAtLeast(48.dp)
            compose.onNodeWithText("Usar Redact AI en el asistente").performScrollTo().assertHeightIsAtLeast(48.dp)
            sinCorteHorizontal("Usar Redact AI en el asistente")

            compose.onNodeWithContentDescription("Escribir el código directo en el archivo").performScrollTo().assertHeightIsAtLeast(48.dp)
            compose.onNodeWithText("Escribir el código directo en el archivo").performScrollTo().assertHeightIsAtLeast(48.dp)
            sinCorteHorizontal("Escribir el código directo en el archivo")

            compose.onNodeWithText("MEMORIA DEL TELÉFONO").performScrollTo().assertIsDisplayed()
            sinCorteHorizontal("Dispositivo")
            sinCorteHorizontal("Memoria libre ahora")

            compose.onNodeWithText("Eliminar modelo").performScrollTo().assertHeightIsAtLeast(48.dp)
            sinCorteHorizontal("Eliminar modelo")
        }
    }
}
