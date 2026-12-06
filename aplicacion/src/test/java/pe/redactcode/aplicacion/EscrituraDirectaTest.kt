package pe.redactcode.aplicacion

import android.app.Application
import android.content.Context
import android.os.Looper
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.CompletableDeferred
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
import pe.redactcode.aplicacion.base.diseno.PaletaRedact
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.TemaRedact
import pe.redactcode.aplicacion.base.ejecucion.MotorJavaScriptCompuesto
import pe.redactcode.aplicacion.base.ejecucion.MotorJavaScriptSandbox
import pe.redactcode.aplicacion.base.ejecucion.PuentePython
import pe.redactcode.aplicacion.base.preferencias.PreferenciasUsuario
import pe.redactcode.aplicacion.base.preferencias.RepositorioPreferencias
import pe.redactcode.aplicacion.base.seguridad.AlmacenCredenciales
import pe.redactcode.aplicacion.base.seguridad.CifradorKeystore
import pe.redactcode.aplicacion.datos.PlantillaProyecto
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
import pe.redactcode.aplicacion.datos.asistente.local.AlmacenModeloLocal
import pe.redactcode.aplicacion.datos.asistente.local.EstadoMemoria
import pe.redactcode.aplicacion.datos.asistente.local.EstadoModeloLocal
import pe.redactcode.aplicacion.datos.asistente.local.ExtractorBloqueCodigo
import pe.redactcode.aplicacion.datos.asistente.local.MedidorMemoria
import pe.redactcode.aplicacion.funcionalidades.ajustes.RedactAIViewModel
import pe.redactcode.aplicacion.funcionalidades.ajustes.secciones.SeccionRedactAI
import pe.redactcode.aplicacion.funcionalidades.editor.ControladorEditores
import pe.redactcode.aplicacion.funcionalidades.editor.coloresEsquemaEditor
import pe.redactcode.aplicacion.funcionalidades.espacio.agente.AgenteViewModel
import pe.redactcode.aplicacion.funcionalidades.espacio.agente.PanelAgente
import pe.redactcode.aplicacion.funcionalidades.terminal.ServicioPuenteTerminal
import pe.redactcode.nucleo.agentes.PermisosAgente
import pe.redactcode.nucleo.github.ClienteGitHub
import pe.redactcode.nucleo.javascript.MotorRhino
import pe.redactcode.nucleo.javascript.ServicioJavaScript
import pe.redactcode.nucleo.modelo.Lenguaje
import java.io.File

private class MedidorMemoriaEscritura : MedidorMemoria {
    override fun estado(): EstadoMemoria = EstadoMemoria(2L * 1024L * 1024L * 1024L, 128L * 1024L * 1024L, false)
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "w420dp-h900dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class EscrituraDirectaTest {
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
        val dir = File(contexto.cacheDir, "escritura_directa_${nombre}_${System.nanoTime()}").apply { mkdirs() }
        carpetas.add(dir)
        return dir
    }

    private fun crearProyecto(): ProyectoEntidad = runBlocking {
        proyectos.obtener(proyectos.crear("ProyectoDirecto", "", PlantillaProyecto.PYTHON))!!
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

    private fun montarRedact(oscuro: Boolean = false, contenido: @Composable () -> Unit) {
        compose.setContent {
            TemaRedact(oscuro = oscuro, altoContraste = false, animaciones = false) {
                Box(Modifier.width(390.dp).height(780.dp)) {
                    contenido()
                }
            }
        }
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

    private fun crearAgenteLocal(
        proyecto: ProyectoEntidad,
        respuesta: suspend () -> Flow<String>,
        escribirDirecto: () -> Boolean = { true }
    ): AgenteViewModel {
        val proveedorFalso = object : ProveedorAsistente {
            override val id = "local"
            override val nombre = "Redact AI"
            override val requiereRed = false
            override suspend fun disponible() = true
            override suspend fun enviar(solicitud: SolicitudAsistente): RespuestaAsistente {
                throw AssertionError("No debe llamarse enviar en modo local")
            }

            override fun enviarFlujo(solicitud: SolicitudAsistente): Flow<String> = flow {
                respuesta().collect { emit(it) }
            }
        }
        val fabrica = object : FabricaAsistente {
            override suspend fun obtener() = EstadoProveedorAsistente(proveedorFalso, null, "Redact AI · qwen-demo")
            override suspend fun permisos() = PermisosAgente()
        }
        val puente = ServicioPuenteTerminal(contexto, servicio, preferencias, clienteGitHub, repoGitHub)
        return AgenteViewModel(
            estadoGuardado = SavedStateHandle(mapOf("proyectoId" to proyecto.id)),
            proyectos = proyectos,
            fabrica = fabrica,
            preparadorContexto = PreparadorContexto(),
            puente = puente,
            repositorioPreferencias = preferencias,
            estadoModeloLocal = MutableStateFlow(EstadoModeloLocal.SinCargar),
            leerEscribirDirecto = escribirDirecto
        )
    }

    @Test
    fun extractorDevuelvePrimerBloqueYNuloEnLosDemasCasos() {
        val conLenguaje = "Aquí tienes la función:\n```python\ndef suma(a, b):\n    return a + b\n```\nPuedes probarla."
        assertEquals("def suma(a, b):\n    return a + b", ExtractorBloqueCodigo.extraer(conLenguaje))

        val sinLenguaje = "```\n\nprint('hola')\n\n```"
        assertEquals("print('hola')", ExtractorBloqueCodigo.extraer(sinLenguaje))

        val conSangria = "```python\n\n    return True\n\n```"
        assertEquals("    return True", ExtractorBloqueCodigo.extraer(conSangria))

        val dosBloques = "```python\na = 1\n```\ny también\n```python\nb = 2\n```"
        assertEquals("a = 1", ExtractorBloqueCodigo.extraer(dosBloques))

        val sinCerrar = "```python\ndef suma(a, b):\n    return a + b"
        assertNull(ExtractorBloqueCodigo.extraer(sinCerrar))

        val sinBloque = "Usa la función `suma(a, b)` en Python."
        assertNull(ExtractorBloqueCodigo.extraer(sinBloque))

        val bloqueVacio = "```python\n\n```"
        assertNull(ExtractorBloqueCodigo.extraer(bloqueVacio))
    }

    @Test
    fun interruptorActivoEscribeBloqueYMuestraAvisoYDeshacer() {
        val proyecto = crearProyecto()
        val escritos = mutableListOf<String>()
        var deshechos = 0
        val respuestaCompleta = "Usa esta función:\n```python\ndef suma(a, b):\n    return a + b\n```\nDevuelve la suma."
        val vm = crearAgenteLocal(proyecto, respuesta = { flow { emit(respuestaCompleta) } }, escribirDirecto = { true })

        montarRedact(oscuro = false) {
            PanelAgente(
                vm = vm,
                archivoActivo = "src/main.py",
                textosAbiertos = { mapOf("src/main.py" to "") },
                alAbrirAjustes = {},
                alGuardarTodo = {},
                alEscribirEnEditor = { codigo ->
                    escritos.add(codigo)
                    true
                },
                alDeshacerEscritura = { deshechos++ }
            )
        }

        compose.onNode(hasSetTextAction()).performTextInput("Escribe una función suma en Python")
        compose.onNodeWithText("Enviar al agente").performClick()
        esperar { !vm.estado.value.trabajando && vm.estado.value.escrituraPendiente == null && escritos.isNotEmpty() }

        assertEquals(listOf("def suma(a, b):\n    return a + b"), escritos)
        compose.onNodeWithText("Código escrito en main.py").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Puede equivocarse; verifícalo").performScrollTo().assertIsDisplayed()

        val botonDeshacer = compose.onNodeWithText("Deshacer").performScrollTo().assertIsDisplayed()
        val limites = botonDeshacer.getUnclippedBoundsInRoot()
        assertTrue((limites.bottom - limites.top) >= 48.dp)

        botonDeshacer.performClick()
        compose.waitForIdle()

        assertEquals(1, deshechos)
        compose.onNodeWithText("Cambio deshecho").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Código escrito en main.py").assertDoesNotExist()
        compose.onNodeWithText("Puede equivocarse; verifícalo").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun interruptorApagadoNoEscribeEnEditor() {
        val proyecto = crearProyecto()
        val escritos = mutableListOf<String>()
        val vm = crearAgenteLocal(
            proyecto,
            respuesta = { flow { emit("```python\nprint(42)\n```") } },
            escribirDirecto = { false }
        )

        montarRedact {
            PanelAgente(
                vm = vm,
                archivoActivo = "main.py",
                textosAbiertos = { mapOf("main.py" to "") },
                alAbrirAjustes = {},
                alGuardarTodo = {},
                alEscribirEnEditor = { codigo ->
                    escritos.add(codigo)
                    true
                }
            )
        }

        compose.onNode(hasSetTextAction()).performTextInput("Escribe un print en Python")
        compose.onNodeWithText("Enviar al agente").performClick()
        esperar { !vm.estado.value.trabajando && vm.estado.value.conversacion.size == 2 }

        assertTrue(escritos.isEmpty())
        compose.onAllNodesWithText("Código escrito en main.py").assertCountEquals(0)
        compose.onNodeWithText("Puede equivocarse; verifícalo").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun sinArchivoAbiertoMuestraAvisoYNoFalla() {
        val proyecto = crearProyecto()
        val vm = crearAgenteLocal(
            proyecto,
            respuesta = { flow { emit("```python\nprint(1)\n```") } },
            escribirDirecto = { true }
        )

        montarRedact {
            PanelAgente(
                vm = vm,
                archivoActivo = null,
                textosAbiertos = { emptyMap() },
                alAbrirAjustes = {},
                alGuardarTodo = {},
                alEscribirEnEditor = { false }
            )
        }

        compose.onNode(hasSetTextAction()).performTextInput("Escribe un print en Python")
        compose.onNodeWithText("Enviar al agente").performClick()
        esperar { !vm.estado.value.trabajando && vm.estado.value.escrituraPendiente == null && vm.estado.value.conversacion.size == 2 }

        compose.onNodeWithText("No hay un archivo abierto: el código queda solo en el chat.")
            .performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Puede equivocarse; verifícalo").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun respuestaDetenidaOConErrorNoEscribeEnEditor() {
        val proyecto = crearProyecto()
        val escritos = mutableListOf<String>()
        val compuerta = CompletableDeferred<Unit>()
        var lanzarError = false
        val vm = crearAgenteLocal(
            proyecto,
            respuesta = {
                flow {
                    if (lanzarError) {
                        emit("```python\nx = 1\n```")
                        throw IllegalStateException("Fallo simulado")
                    }
                    emit("```python\ndef parcial():\n")
                    compuerta.await()
                    emit("    pass\n```")
                }
            },
            escribirDirecto = { true }
        )

        montarRedact {
            PanelAgente(
                vm = vm,
                archivoActivo = "main.py",
                textosAbiertos = { mapOf("main.py" to "") },
                alAbrirAjustes = {},
                alGuardarTodo = {},
                alEscribirEnEditor = { codigo ->
                    escritos.add(codigo)
                    true
                }
            )
        }

        compose.onNode(hasSetTextAction()).performTextInput("Escribe una función en Python")
        compose.onNodeWithText("Enviar al agente").performClick()
        esperar { vm.estado.value.respuestaParcial.contains("parcial") }

        compose.onNodeWithText("Detener").performScrollTo().performClick()
        esperar { !vm.estado.value.trabajando && vm.estado.value.conversacion.size == 2 }

        assertTrue(escritos.isEmpty())
        assertTrue(vm.estado.value.conversacion.last().texto.endsWith("(detenido)"))
        assertNull(vm.estado.value.escrituraPendiente)

        lanzarError = true
        compose.onNode(hasSetTextAction()).performTextInput("Intenta otra función en Python")
        compose.onNodeWithText("Enviar al agente").performClick()
        esperar { !vm.estado.value.trabajando && vm.estado.value.error != null }

        assertTrue(escritos.isEmpty())
        assertNull(vm.estado.value.escrituraPendiente)
    }

    @Test
    fun proveedorDeRedNoEscribeDirectoEnEditor() {
        val proyecto = crearProyecto()
        val escritos = mutableListOf<String>()
        val proveedorNube = object : ProveedorAsistente {
            override val id = "nube"
            override val nombre = "Proveedor nube"
            override val requiereRed = true
            override suspend fun disponible() = true
            override suspend fun enviar(solicitud: SolicitudAsistente) = RespuestaAsistente(
                texto = """{"resumen":"Propuesta lista.","cambios":[{"ruta":"main.py","accion":"modificar","contenido":"print('ok')\n","motivo":"Prueba"}]}""",
                modelo = "nube"
            )
        }
        val fabrica = object : FabricaAsistente {
            override suspend fun obtener() = EstadoProveedorAsistente(proveedorNube, null, "Claude · demo")
            override suspend fun permisos() = PermisosAgente()
        }
        val puente = ServicioPuenteTerminal(contexto, servicio, preferencias, clienteGitHub, repoGitHub)
        val vm = AgenteViewModel(
            estadoGuardado = SavedStateHandle(mapOf("proyectoId" to proyecto.id)),
            proyectos = proyectos,
            fabrica = fabrica,
            preparadorContexto = PreparadorContexto(),
            puente = puente,
            repositorioPreferencias = preferencias,
            leerEscribirDirecto = { true }
        )

        montarRedact {
            PanelAgente(
                vm = vm,
                archivoActivo = "main.py",
                textosAbiertos = { mapOf("main.py" to "print(1)\n") },
                alAbrirAjustes = {},
                alGuardarTodo = {},
                alEscribirEnEditor = { codigo ->
                    escritos.add(codigo)
                    true
                }
            )
        }

        compose.onNode(hasSetTextAction()).performTextInput("Actualiza main.py")
        compose.onNodeWithText("Enviar al agente").performClick()
        esperar { !vm.estado.value.trabajando && vm.estado.value.propuesta != null }

        assertTrue(escritos.isEmpty())
        assertNull(vm.estado.value.escrituraPendiente)
        compose.onNodeWithText("Propuesta lista.").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun controladorEditoresInsertaYDeshaceDeUnaSolaVezYRespetaSoloLectura() {
        compose.runOnUiThread {
            val controlador = ControladorEditores(contexto)
            val editor = controlador.obtener(
                clave = "main.py",
                texto = "x = 1\n",
                lenguaje = Lenguaje.PYTHON,
                preferencias = PreferenciasUsuario(),
                colores = coloresEsquemaEditor(PaletaRedact.Claro)
            )
            editor.setSelection(1, 0)
            controlador.insertar("y = 2\n")

            val escrito = controlador.insertarBloque("def suma(a, b):\n    return a + b")
            assertTrue(escrito)
            assertEquals("x = 1\ny = 2\ndef suma(a, b):\n    return a + b", controlador.texto("main.py"))

            controlador.deshacer()
            assertEquals("x = 1\ny = 2\n", controlador.texto("main.py"))

            editor.setSelectionRegion(1, 0, 1, 5)
            assertTrue(controlador.haySeleccion())
            assertTrue(controlador.insertarBloque("for i in range(3):\n    print(i)"))
            assertEquals("x = 1\nfor i in range(3):\n    print(i)\n", controlador.texto("main.py"))

            controlador.deshacer()
            assertEquals("x = 1\ny = 2\n", controlador.texto("main.py"))

            editor.isEditable = false
            assertFalse(controlador.insertarBloque("no_debe_escribirse"))
            assertEquals("x = 1\ny = 2\n", controlador.texto("main.py"))

            controlador.liberarTodo()
        }
    }

    @Test
    fun interruptorDeAjustesActivadoPorDefectoYPersiste() {
        val carpeta = nuevaCarpeta("prefs_persistencia")
        val prefs = contexto.getSharedPreferences("redact_ai_test_${System.nanoTime()}", Context.MODE_PRIVATE)
        val almacen = AlmacenModeloLocal.paraPruebas(
            carpetaBase = carpeta,
            preferencias = prefs,
            resolvedorContenido = contexto.contentResolver,
            espacioDisponible = { 4L * 1024L * 1024L * 1024L }
        )
        assertTrue(almacen.escribirDirecto())

        val vm = RedactAIViewModel.paraPruebas(almacen, MedidorMemoriaEscritura())
        montarSeccion {
            SeccionRedactAI(vm)
        }

        compose.onNodeWithText("Escribir el código directo en el archivo").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Cuando preguntes con un archivo abierto, el código de la respuesta se escribe en el editor. Puedes deshacerlo.")
            .performScrollTo().assertIsDisplayed()

        val interruptorDirecto = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.ToggleableState))[1]
        interruptorDirecto
            .performScrollTo()
            .assertIsEnabled()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, ToggleableState.On))
            .performClick()

        esperar { !vm.estado.value.escribirDirecto }
        assertFalse(almacen.escribirDirecto())

        val almacenRecargado = AlmacenModeloLocal.paraPruebas(
            carpetaBase = carpeta,
            preferencias = prefs,
            resolvedorContenido = contexto.contentResolver,
            espacioDisponible = { 4L * 1024L * 1024L * 1024L }
        )
        val vmRecargado = RedactAIViewModel.paraPruebas(almacenRecargado, MedidorMemoriaEscritura())
        assertFalse(almacenRecargado.escribirDirecto())
        assertFalse(vmRecargado.estado.value.escribirDirecto)
    }
}
