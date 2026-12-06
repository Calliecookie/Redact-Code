package pe.redactcode.aplicacion

import android.app.Application
import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import pe.redactcode.aplicacion.base.base_datos.ProyectoEntidad
import pe.redactcode.aplicacion.base.diseno.TemaRedact
import pe.redactcode.aplicacion.funcionalidades.editor.EstadoEditor
import pe.redactcode.aplicacion.funcionalidades.editor.PanelEditor
import pe.redactcode.aplicacion.funcionalidades.editor.Pestana
import pe.redactcode.aplicacion.funcionalidades.espacio.AlturaPanelInferior
import pe.redactcode.aplicacion.funcionalidades.espacio.PanelInferiorContenido
import pe.redactcode.aplicacion.funcionalidades.espacio.calcularAlturaObjetivoPanel
import pe.redactcode.aplicacion.funcionalidades.espacio.inferior.PanelEjecucion
import pe.redactcode.aplicacion.funcionalidades.espacio.inferior.PanelProblemas
import pe.redactcode.aplicacion.funcionalidades.espacio.inferior.PanelRevision
import pe.redactcode.nucleo.modelo.CategoriaConcepto
import pe.redactcode.nucleo.modelo.Diagnostico
import pe.redactcode.nucleo.modelo.EstadoEjecucion
import pe.redactcode.nucleo.modelo.Lenguaje
import pe.redactcode.nucleo.modelo.ResultadoEjecucion
import pe.redactcode.nucleo.modelo.Severidad
import pe.redactcode.nucleo.revision.Hallazgo
import pe.redactcode.nucleo.revision.InformeRevision
import pe.redactcode.nucleo.revision.TipoHallazgo

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "w420dp-h900dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PanelInferiorTest {
    @get:Rule
    val compose = createComposeRule()

    private lateinit var contexto: Context

    @Before
    fun preparar() {
        contexto = ApplicationProvider.getApplicationContext()
    }

    private fun estadoBase(
        lenguajePrincipal: Lenguaje = Lenguaje.PYTHON,
        archivos: List<String> = listOf("main.py"),
        panel: PanelEditor = PanelEditor.EJECUCION,
        diagnosticos: List<Diagnostico> = emptyList()
    ): EstadoEditor {
        val ruta = archivos.first()
        return EstadoEditor(
            proyecto = ProyectoEntidad(
                id = 1L,
                nombre = "ProyectoPrueba",
                carpeta = "proyecto_prueba",
                lenguajePrincipal = lenguajePrincipal.name,
                creadoEn = 0L,
                modificadoEn = 0L
            ),
            pestanas = listOf(Pestana(ruta, "")),
            activa = ruta,
            diagnosticos = mapOf(ruta to diagnosticos),
            panel = panel,
            archivosProyecto = archivos,
            cargando = false
        )
    }

    private fun montar(
        oscuro: Boolean = true,
        altoContraste: Boolean = false,
        escalaFuente: Float = 1f,
        animaciones: Boolean = false,
        anchoDp: Int = 390,
        altoDp: Int = 640,
        contenido: @Composable () -> Unit
    ) {
        compose.setContent {
            val densidad = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(densidad.density, escalaFuente)) {
                TemaRedact(oscuro = oscuro, altoContraste = altoContraste, animaciones = animaciones) {
                    Box(Modifier.width(anchoDp.dp).height(altoDp.dp)) {
                        contenido()
                    }
                }
            }
        }
    }

    private fun textoDentroDe(texto: String) {
        val limitesTexto = compose.onNodeWithText(texto, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val contenedor = compose.onNodeWithTag("raiz360").fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Texto '$texto' ($limitesTexto) fuera de 'raiz360' ($contenedor)",
            limitesTexto.top >= contenedor.top - 0.5f &&
                limitesTexto.bottom <= contenedor.bottom + 0.5f &&
                limitesTexto.left >= contenedor.left - 0.5f &&
                limitesTexto.right <= contenedor.right + 0.5f
        )
    }

    @Test
    fun losSietePanelesSePuedenAbrirDesdeElControlSegmentadoYMenuMas() {
        var panelActual by mutableStateOf(PanelEditor.EJECUCION)
        val errores = listOf(
            Diagnostico(Lenguaje.PYTHON, 1, 1, Severidad.ERROR, "E1", "Error de sintaxis")
        )
        montar {
            PanelInferiorContenido(
                estado = estadoBase(panel = panelActual, diagnosticos = errores),
                altura = AlturaPanelInferior.MEDIA,
                altoActualDp = 340.dp,
                alCambiarAltura = {},
                alArrastrar = {},
                alTerminarArrastre = {},
                alAbrirPanel = { panelActual = it },
                alEjecutar = {},
                alDetener = {},
                alRecargarVistaPrevia = {},
                alCerrarPanel = {}
            ) {
                Box(Modifier.fillMaxSize())
            }
        }

        compose.onNodeWithText("Salida").assertIsDisplayed()
        compose.onNodeWithText("Problemas (1)").performClick()
        assertEquals(PanelEditor.PROBLEMAS, panelActual)

        compose.onNodeWithText("Terminal").performClick()
        assertEquals(PanelEditor.TERMINAL, panelActual)

        compose.onNodeWithText("Salida").performClick()
        assertEquals(PanelEditor.EJECUCION, panelActual)

        val secundarios = listOf(
            PanelEditor.DEPURACION,
            PanelEditor.CONSOLA,
            PanelEditor.REVISION,
            PanelEditor.VISTA_PREVIA
        )
        secundarios.forEach { destino ->
            val etiquetaActual = if (panelActual in secundarios) panelActual.titulo else "Más"
            compose.onNodeWithText(etiquetaActual).performClick()
            compose.onNodeWithText(destino.titulo).assertIsDisplayed().performClick()
            assertEquals(destino, panelActual)
            compose.onNodeWithText(destino.titulo).assertIsDisplayed()
        }
    }

    @Test
    fun proyectoWebCambiaSalidaPorVistaPreviaYConservaSalidaEnMas() {
        var panelActual by mutableStateOf(PanelEditor.VISTA_PREVIA)
        montar {
            PanelInferiorContenido(
                estado = estadoBase(
                    lenguajePrincipal = Lenguaje.HTML,
                    archivos = listOf("index.html", "app.js"),
                    panel = panelActual
                ),
                altura = AlturaPanelInferior.MEDIA,
                altoActualDp = 340.dp,
                alCambiarAltura = {},
                alArrastrar = {},
                alTerminarArrastre = {},
                alAbrirPanel = { panelActual = it },
                alEjecutar = {},
                alDetener = {},
                alRecargarVistaPrevia = {},
                alCerrarPanel = {}
            ) {
                Box(Modifier.fillMaxSize())
            }
        }

        compose.onNodeWithText("Vista previa").assertIsDisplayed()
        compose.onNodeWithText("Más").performClick()
        compose.onNodeWithText("Salida").assertIsDisplayed().performClick()
        assertEquals(PanelEditor.EJECUCION, panelActual)
    }

    @Test
    fun controlSegmentadoCabeA360DpYAl200PorCientoSinCortes() {
        var panelActual by mutableStateOf(PanelEditor.PROBLEMAS)
        val errores = listOf(
            Diagnostico(Lenguaje.PYTHON, 1, 1, Severidad.ERROR, "E1", "Error 1"),
            Diagnostico(Lenguaje.PYTHON, 2, 1, Severidad.ERROR, "E2", "Error 2")
        )
        montar(oscuro = false, escalaFuente = 2f, anchoDp = 360, altoDp = 700) {
            Box(Modifier.fillMaxSize().testTag("raiz360")) {
                PanelInferiorContenido(
                    estado = estadoBase(panel = panelActual, diagnosticos = errores),
                    altura = AlturaPanelInferior.MEDIA,
                    altoActualDp = 420.dp,
                    alCambiarAltura = {},
                    alArrastrar = {},
                    alTerminarArrastre = {},
                    alAbrirPanel = { panelActual = it },
                    alEjecutar = {},
                    alDetener = {},
                    alRecargarVistaPrevia = {},
                    alCerrarPanel = {},
                    modifier = Modifier.align(Alignment.BottomCenter)
                ) {
                    Box(Modifier.fillMaxSize())
                }
            }
        }

        listOf("Salida", "Problemas (2)", "Terminal", "Más").forEach { texto ->
            compose.onNodeWithText(texto).assertIsDisplayed()
            textoDentroDe(texto)
        }

        panelActual = PanelEditor.DEPURACION
        compose.waitForIdle()
        compose.onNodeWithText("Depuración").assertIsDisplayed()
        textoDentroDe("Depuración")
    }

    @Test
    fun lasTresAlturasFuncionanAlTocarArrastrarYMenuCerrar() {
        var alturaActual by mutableStateOf(AlturaPanelInferior.MEDIA)
        var cerrado by mutableStateOf(false)
        val altoDisponible = 600.dp
        val altoMediaDp = calcularAlturaObjetivoPanel(AlturaPanelInferior.MEDIA, altoDisponible)
        val altoAltaDp = calcularAlturaObjetivoPanel(AlturaPanelInferior.ALTA, altoDisponible)
        var altoActualDp by mutableStateOf(altoMediaDp)
        val densidadActual = compose.density.density

        fun seleccionar(nueva: AlturaPanelInferior) {
            alturaActual = nueva
            altoActualDp = calcularAlturaObjetivoPanel(nueva, altoDisponible)
            cerrado = nueva == AlturaPanelInferior.CERRADA
        }

        montar(animaciones = false, altoDp = 600) {
            Box(Modifier.fillMaxSize()) {
                if (!cerrado && altoActualDp > 0.dp) {
                    PanelInferiorContenido(
                        estado = estadoBase(panel = PanelEditor.EJECUCION),
                        altura = alturaActual,
                        altoActualDp = altoActualDp,
                        alCambiarAltura = ::seleccionar,
                        alArrastrar = { deltaPx ->
                            val deltaDp = (deltaPx / densidadActual).dp
                            altoActualDp = (altoActualDp - deltaDp).coerceIn(0.dp, altoAltaDp)
                        },
                        alTerminarArrastre = { velocidad ->
                            val mediaPx = altoMediaDp.value * densidadActual
                            val altaPx = altoAltaDp.value * densidadActual
                            val actualPx = altoActualDp.value * densidadActual
                            val destino = when {
                                velocidad < -600f -> AlturaPanelInferior.ALTA
                                velocidad > 600f -> AlturaPanelInferior.CERRADA
                                actualPx < mediaPx * 0.5f -> AlturaPanelInferior.CERRADA
                                actualPx < (mediaPx + altaPx) * 0.5f -> AlturaPanelInferior.MEDIA
                                else -> AlturaPanelInferior.ALTA
                            }
                            seleccionar(destino)
                        },
                        alAbrirPanel = {},
                        alEjecutar = {},
                        alDetener = {},
                        alRecargarVistaPrevia = {},
                        alCerrarPanel = { seleccionar(AlturaPanelInferior.CERRADA) },
                        modifier = Modifier.align(Alignment.BottomCenter).testTag("hoja")
                    ) {
                        Box(Modifier.fillMaxSize())
                    }
                }
            }
        }

        val altoMedia = compose.onNodeWithTag("hoja").fetchSemanticsNode().boundsInRoot.height
        compose.onNodeWithContentDescription(
            "Asa del panel, altura media. Toca para ampliar o arrastra para ajustar"
        ).assertHeightIsAtLeast(48.dp).performClick()
        assertEquals(AlturaPanelInferior.ALTA, alturaActual)
        val altoAlta = compose.onNodeWithTag("hoja").fetchSemanticsNode().boundsInRoot.height
        assertTrue("Alto alta ($altoAlta) debe superar media ($altoMedia)", altoAlta > altoMedia)

        compose.onNodeWithContentDescription(
            "Asa del panel, altura alta. Toca para altura media o arrastra para ajustar"
        ).performClick()
        assertEquals(AlturaPanelInferior.MEDIA, alturaActual)

        compose.onNodeWithContentDescription(
            "Asa del panel, altura media. Toca para ampliar o arrastra para ajustar"
        ).performTouchInput {
            swipeUp(startY = centerY, endY = centerY - 220f, durationMillis = 60L)
        }
        assertEquals(AlturaPanelInferior.ALTA, alturaActual)

        compose.onNodeWithContentDescription(
            "Asa del panel, altura alta. Toca para altura media o arrastra para ajustar"
        ).performTouchInput {
            swipeDown(startY = centerY, endY = centerY + 320f, durationMillis = 60L)
        }
        assertEquals(AlturaPanelInferior.CERRADA, alturaActual)
        assertTrue(cerrado)

        seleccionar(AlturaPanelInferior.MEDIA)
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Opciones del panel").performClick()
        compose.onNodeWithText("Cerrar panel").assertIsDisplayed().performClick()
        assertEquals(AlturaPanelInferior.CERRADA, alturaActual)
        assertTrue(cerrado)
    }

    @Test
    fun accionesCabeceraYMenuHojaDisponibles() {
        var ejecuciones = 0
        var recargas = 0
        var cierres = 0
        var panelActual by mutableStateOf(PanelEditor.EJECUCION)

        montar {
            PanelInferiorContenido(
                estado = estadoBase(panel = panelActual),
                altura = AlturaPanelInferior.MEDIA,
                altoActualDp = 340.dp,
                alCambiarAltura = {},
                alArrastrar = {},
                alTerminarArrastre = {},
                alAbrirPanel = { panelActual = it },
                alEjecutar = { ejecuciones++ },
                alDetener = {},
                alRecargarVistaPrevia = { recargas++ },
                alCerrarPanel = { cierres++ }
            ) {
                Box(Modifier.fillMaxSize())
            }
        }

        compose.onNodeWithContentDescription("Volver a ejecutar")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertEquals(1, ejecuciones)

        panelActual = PanelEditor.VISTA_PREVIA
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Recargar vista previa")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertEquals(1, recargas)

        compose.onNodeWithContentDescription("Opciones del panel")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        compose.onNodeWithText("Cerrar panel").assertIsDisplayed().performClick()
        assertEquals(1, cierres)
    }

    @Test
    fun panelEjecucionMuestraEstadoConDuracionYSalida() {
        montar(oscuro = true) {
            PanelEjecucion(
                resultado = ResultadoEjecucion(
                    estado = EstadoEjecucion.EXITO,
                    salida = "HOLA:Ana",
                    duracionMs = 210L
                ),
                ejecutando = false,
                entrada = "Ana",
                mostrarEntrada = true,
                alCambiarEntrada = {},
                alIrALinea = {}
            )
        }
        compose.onNodeWithText("Finalizado correctamente").assertIsDisplayed()
        compose.onNodeWithText("· 0,21 s").assertIsDisplayed()
        compose.onNodeWithText("HOLA:Ana").assertIsDisplayed()
    }

    @Test
    fun panelProblemasAgrupaPorSeveridadConIconoYTexto() {
        val diagnosticos = listOf(
            Diagnostico(Lenguaje.PYTHON, 2, 1, Severidad.ERROR, "E001", "Sintaxis no válida"),
            Diagnostico(Lenguaje.PYTHON, 5, 3, Severidad.ADVERTENCIA, "W001", "Variable sin usar")
        )
        montar(oscuro = false, altoContraste = true) {
            PanelProblemas(
                diagnosticos = diagnosticos,
                motor = "CPython",
                duracionMs = 4,
                propuestaPara = { null },
                alIrALinea = {},
                alCorregir = {},
                alPreguntarMentor = {}
            )
        }
        compose.onNodeWithText("ERRORES (1)").assertIsDisplayed()
        compose.onNodeWithText("ADVERTENCIAS (1)").assertIsDisplayed()
        compose.onNodeWithContentDescription("Error").assertIsDisplayed()
        compose.onNodeWithContentDescription("Advertencia").assertIsDisplayed()
    }

    @Test
    fun panelRevisionMuestraHallazgosConIconoYTexto() {
        val informe = InformeRevision(
            lenguaje = Lenguaje.PYTHON,
            hallazgos = listOf(
                Hallazgo(
                    regla = "R001",
                    tipo = TipoHallazgo.ADVERTENCIA,
                    linea = 4,
                    columna = 1,
                    titulo = "Uso de eval",
                    detalle = "Evita eval",
                    recomendacion = "Usa ast.literal_eval",
                    ejemploAntes = "eval(x)",
                    ejemploDespues = "ast.literal_eval(x)",
                    categoria = CategoriaConcepto.FUNDAMENTOS
                )
            ),
            erroresSintaxis = 0,
            herramientas = listOf("Reglas estáticas")
        )
        montar(oscuro = true) {
            PanelRevision(informe = informe, revisando = false, alIrALinea = {})
        }
        compose.onNodeWithText("Uso de eval").assertIsDisplayed()
        compose.onNodeWithContentDescription("Advertencia").assertIsDisplayed()
    }

    @Test
    fun pantallaAnchaLimitaLaHojaAlAnchoDelEditor() {
        montar(anchoDp = 720, altoDp = 700) {
            androidx.compose.foundation.layout.Row(Modifier.fillMaxSize()) {
                Box(Modifier.width(240.dp).fillMaxSize().testTag("lateral"))
                Box(Modifier.weight(1f).fillMaxSize().testTag("editorAncho")) {
                    PanelInferiorContenido(
                        estado = estadoBase(panel = PanelEditor.EJECUCION),
                        altura = AlturaPanelInferior.MEDIA,
                        altoActualDp = 360.dp,
                        alCambiarAltura = {},
                        alArrastrar = {},
                        alTerminarArrastre = {},
                        alAbrirPanel = {},
                        alEjecutar = {},
                        alDetener = {},
                        alRecargarVistaPrevia = {},
                        alCerrarPanel = {},
                        modifier = Modifier.align(Alignment.BottomCenter).testTag("hojaAncha")
                    ) {
                        Box(Modifier.fillMaxSize())
                    }
                }
            }
        }
        val anchoEditor = compose.onNodeWithTag("editorAncho").fetchSemanticsNode().boundsInRoot.width
        val anchoHoja = compose.onNodeWithTag("hojaAncha").fetchSemanticsNode().boundsInRoot.width
        assertEquals(anchoEditor, anchoHoja, 1f)
    }

    @Test
    fun hojaToleraAlturasInicialesMinimasSinError() {
        var altoActualDp by mutableStateOf(0.dp)
        montar(animaciones = true) {
            PanelInferiorContenido(
                estado = estadoBase(panel = PanelEditor.EJECUCION),
                altura = AlturaPanelInferior.MEDIA,
                altoActualDp = altoActualDp,
                alCambiarAltura = {},
                alArrastrar = {},
                alTerminarArrastre = {},
                alAbrirPanel = {},
                alEjecutar = {},
                alDetener = {},
                alRecargarVistaPrevia = {},
                alCerrarPanel = {}
            ) {
                Box(Modifier.fillMaxSize())
            }
        }
        compose.waitForIdle()
        listOf(1.dp, 2.dp, 4.dp, 320.dp).forEach { alturaPrueba ->
            altoActualDp = alturaPrueba
            compose.waitForIdle()
        }
        compose.onNodeWithText("Salida").assertIsDisplayed()
    }
}
