package pe.redactcode.aplicacion

import android.app.Application
import android.content.Context
import android.os.Looper
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.rosemoe.sora.widget.CodeEditor
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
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
import pe.redactcode.aplicacion.base.diseno.PaletaCristal
import pe.redactcode.aplicacion.base.diseno.PaletaRedact
import pe.redactcode.aplicacion.base.diseno.TemaRedact
import pe.redactcode.aplicacion.base.ejecucion.MotorJavaScriptCompuesto
import pe.redactcode.aplicacion.base.ejecucion.MotorJavaScriptSandbox
import pe.redactcode.aplicacion.base.ejecucion.PuentePython
import pe.redactcode.aplicacion.base.preferencias.PreferenciasUsuario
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
import pe.redactcode.aplicacion.funcionalidades.editor.BarraSimbolos
import pe.redactcode.aplicacion.funcionalidades.editor.ControladorEditores
import pe.redactcode.aplicacion.funcionalidades.editor.EditorViewModel
import pe.redactcode.aplicacion.funcionalidades.editor.coloresEsquemaEditor
import pe.redactcode.aplicacion.funcionalidades.editor.gestos.BarraSeleccionConstantes
import pe.redactcode.aplicacion.funcionalidades.editor.gestos.BarraSeleccionInteligente
import pe.redactcode.aplicacion.funcionalidades.editor.gestos.BarraSeleccionInteligenteVisual
import pe.redactcode.aplicacion.funcionalidades.editor.gestos.CapaArrastreTextoVisual
import pe.redactcode.aplicacion.funcionalidades.editor.gestos.ESPERA_PANEL_TACTIL_MS
import pe.redactcode.aplicacion.funcionalidades.editor.gestos.EstadoArrastreTexto
import pe.redactcode.aplicacion.funcionalidades.editor.gestos.GestorSeleccionInteligente
import pe.redactcode.aplicacion.funcionalidades.editor.gestos.MenuPreguntarArrastre
import pe.redactcode.aplicacion.funcionalidades.editor.gestos.PildoraSeguirEscribiendo
import pe.redactcode.aplicacion.funcionalidades.espacio.BarraSuperior
import pe.redactcode.nucleo.edicion.ModoArrastreTexto
import pe.redactcode.nucleo.edicion.nivelesSeleccion
import pe.redactcode.nucleo.javascript.MotorRhino
import pe.redactcode.nucleo.javascript.ServicioJavaScript
import pe.redactcode.nucleo.modelo.Lenguaje
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "w390dp-h844dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AccesibilidadGestosTest {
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
        servicio = ServicioCodigo(
            PuentePython(contexto),
            ServicioJavaScript(motor, motor),
            ProveedorAsistenteAnthropic(credenciales, preferencias)
        )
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

    private fun crearViewModel(): EditorViewModel {
        val proyectoId = runBlocking { proyectos.crear("ProyectoPrueba", "", PlantillaProyecto.PYTHON) }
        val actividad = RepositorioActividad(bd.actividadDao())
        val perfil = RepositorioPerfil(bd.perfilDao())
        val aprendizaje = RepositorioAprendizaje(
            bd.registroErrorDao(),
            bd.retoDao(),
            bd.perfilAprendizajeDao(),
            perfil,
            proyectos
        )
        val fragmentos = RepositorioFragmentos(bd.fragmentoDao(), actividad)
        val vm = EditorViewModel(
            SavedStateHandle(mapOf("proyectoId" to proyectoId)),
            proyectos,
            servicio,
            actividad,
            aprendizaje,
            fragmentos,
            preferencias
        )
        val limite = System.currentTimeMillis() + 5_000
        while (System.currentTimeMillis() < limite) {
            shadowOf(Looper.getMainLooper()).idle()
            if (!vm.estado.value.cargando && vm.estado.value.pestanas.isNotEmpty()) break
            Thread.sleep(20)
        }
        return vm
    }

    private fun crearEditor(
        texto: String,
        lenguaje: Lenguaje = Lenguaje.PYTHON,
        prefs: PreferenciasUsuario = PreferenciasUsuario()
    ): Pair<ControladorEditores, CodeEditor> {
        val controlador = ControladorEditores(contexto)
        val editor = controlador.obtener(
            clave = "prueba.py",
            texto = texto,
            lenguaje = lenguaje,
            preferencias = prefs,
            colores = coloresEsquemaEditor(PaletaRedact.Oscuro)
        )
        editor.layout(0, 0, 1080, 1800)
        return controlador to editor
    }

    private fun contraste(frente: Color, fondo: Color): Double {
        val l1 = frente.luminance().toDouble()
        val l2 = fondo.luminance().toDouble()
        val mayor = maxOf(l1, l2)
        val menor = minOf(l1, l2)
        return (mayor + 0.05) / (menor + 0.05)
    }

    @Test
    fun veinteCambiosDeSeleccionSeguidosProvocanUnSoloCalculoFueraDelHiloPrincipal() {
        val codigo = "def calcular(valor):\n    mensaje = \"hola mundo\"\n    return valor + 1"
        val (controlador, _) = crearEditor(codigo, Lenguaje.PYTHON)
        val calculos = AtomicInteger(0)
        val hiloCalculo = AtomicReference<Thread?>(null)
        val gestor = GestorSeleccionInteligente(
            controladorEditores = controlador,
            calculadorNiveles = { texto, rango, lenguaje ->
                calculos.incrementAndGet()
                hiloCalculo.set(Thread.currentThread())
                nivelesSeleccion(texto, rango, lenguaje)
            }
        )

        compose.mainClock.autoAdvance = false
        compose.setContent {
            TemaRedact(oscuro = true, animaciones = false) {
                Box(Modifier.size(390.dp, 640.dp)) {
                    BarraSeleccionInteligente(
                        activa = true,
                        controlador = controlador,
                        lenguaje = Lenguaje.PYTHON,
                        vibracionGestos = true,
                        gestor = gestor
                    )
                }
            }
        }

        compose.mainClock.advanceTimeByFrame()
        compose.waitForIdle()

        val inicio = codigo.indexOf("hola")
        for (i in 1..20) {
            compose.runOnUiThread {
                controlador.seleccionarRango(inicio, inicio + i)
            }
            compose.mainClock.advanceTimeByFrame()
            compose.waitForIdle()
            compose.mainClock.advanceTimeBy(30L)
        }

        assertEquals(0, calculos.get())

        compose.mainClock.autoAdvance = true
        compose.mainClock.advanceTimeBy(BarraSeleccionConstantes.ESPERA_CALCULO_MS + 50L)
        compose.waitUntil(3_000L) { calculos.get() >= 1 && gestor.estado.visible }
        compose.waitForIdle()

        assertEquals(1, calculos.get())
        val hilo = hiloCalculo.get()
        assertTrue(hilo != null)
        assertNotEquals(Looper.getMainLooper().thread, hilo)
        compose.onNodeWithText(gestor.estado.etiquetaNivel).assertIsDisplayed()
        controlador.liberarTodo()
    }

    @Test
    fun mientrasCalculaConservaEtiquetaAnteriorYDescartaSiCambiaLaSeleccion() = runBlocking {
        val codigo = "def saludar():\n    print(\"hola mundo\")"
        val (controlador, _) = crearEditor(codigo, Lenguaje.PYTHON)
        val inicioHola = codigo.indexOf("hola")
        controlador.seleccionarRango(inicioHola, inicioHola + 4)

        val primerGestor = GestorSeleccionInteligente(controlador, despachador = Dispatchers.Default)
        primerGestor.lenguaje = Lenguaje.PYTHON
        primerGestor.sincronizarAsincrono(controlador.estadoSeleccion)
        assertEquals("Palabra", primerGestor.estado.etiquetaNivel)
        assertTrue(primerGestor.estado.puedeAmpliar)

        val inicioBloqueo = CompletableDeferred<Unit>()
        val liberarCalculo = CompletableDeferred<Unit>()
        val gestorConBloqueo = GestorSeleccionInteligente(
            controladorEditores = controlador,
            calculadorNiveles = { texto, rango, lenguaje ->
                if (rango.longitud > 4) {
                    inicioBloqueo.complete(Unit)
                    runBlocking { liberarCalculo.await() }
                }
                nivelesSeleccion(texto, rango, lenguaje)
            },
            despachador = Dispatchers.Default
        )
        gestorConBloqueo.lenguaje = Lenguaje.PYTHON
        gestorConBloqueo.sincronizarAsincrono(controlador.estadoSeleccion)
        assertEquals("Palabra", gestorConBloqueo.estado.etiquetaNivel)

        val inicioLinea = codigo.indexOf("print")
        controlador.seleccionarRango(inicioLinea, codigo.length)
        val seleccionCapturada = controlador.estadoSeleccion
        val tarea = launch {
            gestorConBloqueo.sincronizarAsincrono(seleccionCapturada)
        }
        inicioBloqueo.await()

        assertEquals("Palabra", gestorConBloqueo.estado.etiquetaNivel)
        assertTrue(gestorConBloqueo.estado.puedeAmpliar)

        controlador.seleccionarRango(inicioHola, inicioHola + 4)
        liberarCalculo.complete(Unit)
        tarea.join()

        assertEquals("Palabra", gestorConBloqueo.estado.etiquetaNivel)
        controlador.liberarTodo()
    }

    @Test
    fun menuEditorSinSeleccionSoloMuestraOcultarTecladoYLoEjecuta() {
        val vm = crearViewModel()
        val (controlador, editor) = crearEditor("print(1)\nprint(2)")
        editor.requestFocus()

        compose.setContent {
            TemaRedact(oscuro = true, animaciones = false) {
                BarraSuperior(
                    activa = "main.py",
                    nombreArchivo = "main.py",
                    nombreProyecto = "Proyecto",
                    lenguajeActivo = Lenguaje.PYTHON,
                    ejecutando = false,
                    vm = vm,
                    controlador = controlador,
                    alVolver = {},
                    alAlternarLateral = {},
                    alPaleta = {},
                    comandos = emptyList()
                )
            }
        }
        compose.waitForIdle()

        compose.onNodeWithContentDescription("Más opciones").performClick()
        compose.waitForIdle()

        compose.onNodeWithText("Ampliar selección").assertDoesNotExist()
        compose.onNodeWithText("Reducir selección").assertDoesNotExist()
        compose.onNodeWithText("Mover selección a la línea…").assertDoesNotExist()
        compose.onNodeWithText("Ocultar teclado").assertIsDisplayed().performClick()
        compose.waitForIdle()

        assertFalse(editor.hasFocus())
        controlador.liberarTodo()
    }

    @Test
    fun menuEditorConSeleccionEjecutaLasCuatroOpcionesYDialogoMoverALinea() {
        val vm = crearViewModel()
        val codigo = "def saludar():\n    print(\"hola mundo\")\n    return 1"
        val (controlador, editor) = crearEditor(codigo, Lenguaje.PYTHON)
        val inicioHola = codigo.indexOf("hola")
        controlador.seleccionarRango(inicioHola, inicioHola + 4)

        compose.setContent {
            TemaRedact(oscuro = true, animaciones = false) {
                BarraSuperior(
                    activa = "main.py",
                    nombreArchivo = "main.py",
                    nombreProyecto = "Proyecto",
                    lenguajeActivo = Lenguaje.PYTHON,
                    ejecutando = false,
                    vm = vm,
                    controlador = controlador,
                    alVolver = {},
                    alAlternarLateral = {},
                    alPaleta = {},
                    comandos = emptyList()
                )
            }
        }
        compose.waitForIdle()

        compose.onNodeWithContentDescription("Más opciones").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Ampliar selección").assertIsDisplayed()
        compose.onNodeWithText("Reducir selección").assertIsDisplayed()
        compose.onNodeWithText("Mover selección a la línea…").assertIsDisplayed()
        compose.onNodeWithText("Ocultar teclado").assertIsDisplayed()

        compose.onNodeWithText("Ampliar selección").performClick()
        compose.waitForIdle()
        assertEquals("hola mundo", controlador.seleccionActiva())

        compose.onNodeWithContentDescription("Más opciones").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Reducir selección").performClick()
        compose.waitForIdle()
        assertEquals("hola", controlador.seleccionActiva())

        compose.onNodeWithContentDescription("Más opciones").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Mover selección a la línea…").performClick()
        compose.waitForIdle()

        compose.onNodeWithText("Mover selección a la línea").assertIsDisplayed()
        compose.onNode(hasSetTextAction()).performTextInput("99")
        compose.waitForIdle()
        compose.onNodeWithText("Mover").assertIsNotEnabled()

        compose.onNode(hasSetTextAction()).performTextReplacement("1")
        compose.waitForIdle()
        compose.onNodeWithText("Mover").assertIsEnabled().performClick()
        compose.waitForIdle()

        assertTrue(editor.text.toString().startsWith("holadef saludar():"))
        assertEquals("hola", controlador.seleccionActiva())

        controlador.deshacer()
        assertEquals(codigo, editor.text.toString())

        editor.requestFocus()
        compose.onNodeWithContentDescription("Más opciones").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Ocultar teclado").performScrollTo().performClick()
        compose.waitForIdle()
        assertFalse(editor.hasFocus())

        controlador.liberarTodo()
    }

    @Test
    fun elementosNuevosExponenSemanticaYLiveRegionYCumplen48Dp() {
        val (controlador, _) = crearEditor("def f():\n    return 1\n", Lenguaje.PYTHON)
        val estadoArrastre = EstadoArrastreTexto(
            activo = true,
            textoTomado = "return 1",
            vistaPrevia = "return 1",
            modo = ModoArrastreTexto.MOVER,
            dedoX = 200f,
            dedoY = 300f,
            destinoValido = true,
            destinoX = 120f,
            destinoArriba = 240f,
            destinoAltoFila = 40f,
            menuPreguntar = MenuPreguntarArrastre(
                x = 180f,
                y = 400f,
                destinoIndice = 0,
                destinoLinea = 0,
                destinoColumna = 0
            )
        )

        compose.setContent {
            TemaRedact(oscuro = true, animaciones = false) {
                Column(Modifier.size(390.dp, 800.dp)) {
                    PildoraSeguirEscribiendo(
                        visible = true,
                        linea = 14,
                        alPulsar = {}
                    )
                    BarraSeleccionInteligenteVisual(
                        visible = true,
                        etiquetaNivel = "Función",
                        puedeReducir = true,
                        puedeAmpliar = true,
                        vibracionGestos = true,
                        alReducir = {},
                        alAmpliar = {},
                        alCopiar = {}
                    )
                    BarraSimbolos(
                        controlador = controlador,
                        lenguaje = Lenguaje.PYTHON,
                        modifier = Modifier.testTag("barraJoystick"),
                        panelTactilActivo = true
                    )
                    Box(Modifier.size(360.dp, 460.dp)) {
                        CapaArrastreTextoVisual(
                            estado = estadoArrastre,
                            fondoEditor = PaletaRedact.Oscuro.fondo,
                            alElegirMover = {},
                            alElegirCopiar = {},
                            alCancelarMenu = {},
                            alTerminarCancelacion = {}
                        )
                    }
                }
            }
        }
        compose.waitForIdle()

        val pildora = compose.onNodeWithContentDescription("Seguir escribiendo en la línea 14")
        pildora.assertIsDisplayed()
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))

        compose.onNodeWithContentDescription("Nivel de selección: Función")
            .assertIsDisplayed()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
        listOf("Reducir selección", "Ampliar selección", "Copiar selección").forEach { desc ->
            compose.onNodeWithContentDescription(desc)
                .assertIsDisplayed()
                .assertWidthIsAtLeast(48.dp)
                .assertHeightIsAtLeast(48.dp)
        }

        compose.onNodeWithContentDescription("Arrastrando texto en modo Mover")
            .assertIsDisplayed()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
        listOf("Mover", "Copiar", "Cancelar").forEach { desc ->
            compose.onNodeWithContentDescription(desc)
                .assertIsDisplayed()
                .assertWidthIsAtLeast(48.dp)
                .assertHeightIsAtLeast(48.dp)
        }

        compose.onNodeWithTag("barraJoystick").performTouchInput {
            down(0, center)
            advanceEventTime(ESPERA_PANEL_TACTIL_MS + 100L)
            moveBy(0, Offset(2f, 0f), delayMillis = 20L)
        }
        compose.waitForIdle()

        compose.onNodeWithContentDescription("Panel de cursor. Desliza para mover", substring = true)
            .assertIsDisplayed()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))

        compose.onNodeWithTag("barraJoystick").performTouchInput { up(0) }
        compose.waitForIdle()
        controlador.liberarTodo()
    }

    @Test
    fun contrasteAAEnOscuroYClaroParaTodosLosElementosNuevos() {
        listOf(false to false, true to false, false to true, true to true).forEach { (oscuro, altoContraste) ->
            val colores = PaletaRedact.para(oscuro = oscuro, altoContraste = altoContraste)
            val cristal = if (altoContraste) {
                PaletaCristal.altoContraste(oscuro)
            } else if (oscuro) {
                PaletaCristal.Oscuro
            } else {
                PaletaCristal.Claro
            }
            val fondosControl = listOf(
                cristal.control.compositeOver(colores.fondo),
                cristal.control.compositeOver(colores.celda),
                cristal.control.compositeOver(colores.celdaAlta)
            )
            fondosControl.forEach { fondoControl ->
                assertTrue(
                    "texto/control oscuro=$oscuro ac=$altoContraste",
                    contraste(colores.texto, fondoControl) >= 4.5
                )
                assertTrue(
                    "acento/control oscuro=$oscuro ac=$altoContraste",
                    contraste(colores.acento, fondoControl) >= 4.5
                )
                assertTrue(
                    "secundario/control oscuro=$oscuro ac=$altoContraste",
                    contraste(colores.textoSecundario, fondoControl) >= 4.5
                )
                val fondoJoystick = colores.acentoSuave.copy(alpha = 0.35f).compositeOver(fondoControl)
                assertTrue(
                    "texto/joystick oscuro=$oscuro ac=$altoContraste",
                    contraste(colores.texto, fondoJoystick) >= 4.5
                )
            }
            assertTrue(
                "sobreAcento/acento oscuro=$oscuro ac=$altoContraste",
                contraste(colores.sobreAcento, colores.acento) >= 4.5
            )
            assertTrue(
                "sobreAcento/exito oscuro=$oscuro ac=$altoContraste",
                contraste(colores.sobreAcento, colores.exito) >= 4.5
            )
        }
    }
}
