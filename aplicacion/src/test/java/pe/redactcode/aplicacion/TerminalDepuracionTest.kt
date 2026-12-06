package pe.redactcode.aplicacion

import android.app.Application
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import pe.redactcode.aplicacion.base.diseno.PaletaRedact
import pe.redactcode.aplicacion.base.diseno.TemaRedact
import pe.redactcode.aplicacion.funcionalidades.depuracion.PanelDepuracionContenido
import pe.redactcode.aplicacion.funcionalidades.terminal.ModificadoresTeclas
import pe.redactcode.aplicacion.funcionalidades.terminal.PaletaAnsi
import pe.redactcode.aplicacion.funcionalidades.terminal.TeclasEspeciales
import pe.redactcode.aplicacion.funcionalidades.terminal.TeclasExtra
import pe.redactcode.nucleo.depuracion.EstadoDepuracion
import pe.redactcode.nucleo.depuracion.FaseSesion
import pe.redactcode.nucleo.depuracion.MarcoPila
import pe.redactcode.nucleo.depuracion.SegmentoSalida
import pe.redactcode.nucleo.depuracion.VariableDepuracion
import pe.redactcode.nucleo.modelo.Lenguaje

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "w420dp-h900dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TerminalDepuracionTest {
    @get:Rule
    val compose = createComposeRule()

    private fun montar(
        oscuro: Boolean = true,
        altoContraste: Boolean = false,
        escalaFuente: Float = 1f,
        anchoDp: Int = 390,
        altoDp: Int = 640,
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
    fun teclasEspecialesCumplen48DpYEnvianSecuencias() {
        val modificadores = ModificadoresTeclas()
        val enviadas = mutableListOf<String>()
        montar {
            TeclasExtra(
                modificadores = modificadores,
                habilitado = true,
                alEnviar = { enviadas.add(it) }
            )
        }

        listOf("Esc", "Tab", "Ctrl", "Alt").forEach { texto ->
            compose.onNodeWithText(texto)
                .assertWidthIsAtLeast(48.dp)
                .assertHeightIsAtLeast(48.dp)
        }
        listOf("Flecha izquierda", "Flecha arriba", "Flecha abajo", "Flecha derecha").forEach { desc ->
            compose.onNodeWithContentDescription(desc)
                .assertWidthIsAtLeast(48.dp)
                .assertHeightIsAtLeast(48.dp)
        }

        compose.onNodeWithText("Esc").performClick()
        compose.onNodeWithText("Tab").performClick()
        compose.onNodeWithText("Ctrl").performClick()
        assertTrue(modificadores.control)
        compose.onNodeWithText("Alt").performClick()
        assertTrue(modificadores.alternativa)
        compose.onNodeWithContentDescription("Flecha arriba").performClick()
        assertEquals(listOf(TeclasEspeciales.ESCAPE, TeclasEspeciales.TABULADOR, TeclasEspeciales.ARRIBA), enviadas)
    }

    @Test
    fun botonesDelDepuradorCumplen48DpYSinIndicadoresLaterales() {
        montar(anchoDp = 360) {
            PanelDepuracionContenido(
                estado = EstadoDepuracion(fase = FaseSesion.PAUSADA, depurando = true, lineaActual = 4),
                puntos = mapOf("main.py" to listOf(4)),
                archivoSesion = "main.py",
                rutaActiva = "main.py",
                lenguajeActivo = Lenguaje.PYTHON,
                alIniciar = {},
                alComando = {},
                alDetener = {},
                alLimpiar = {},
                alAlternarPunto = { _, _ -> },
                alIrALinea = {},
                alEnviarEntrada = {},
                alEvaluar = {},
                lineaCursor = { 4 }
            )
        }

        compose.onNodeWithContentDescription("Botones anteriores del depurador").assertDoesNotExist()
        compose.onNodeWithContentDescription("Más botones del depurador").assertDoesNotExist()

        listOf("Ejecutar", "Depurar", "Continuar", "Paso", "Entrar", "Salir", "Detener", "Limpiar").forEach { desc ->
            compose.onNodeWithContentDescription(desc)
                .performScrollTo()
                .assertWidthIsAtLeast(48.dp)
                .assertHeightIsAtLeast(48.dp)
        }
        compose.onNodeWithText("Punto en la línea del cursor")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
        compose.onNodeWithContentDescription("Quitar punto 4")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun paletaAnsiCumpleContrasteAaEnLasCuatroVariantes() {
        val fallos = mutableListOf<String>()
        for (oscuro in listOf(true, false)) {
            for (alto in listOf(false, true)) {
                val paleta = PaletaAnsi.crear(PaletaRedact.para(oscuro, alto))
                if (contraste(paleta.frente, paleta.fondo) < 4.5) {
                    fallos += "frente oscuro=$oscuro alto=$alto"
                }
                if (contraste(paleta.cursor, paleta.fondo) < 3.0) {
                    fallos += "cursor oscuro=$oscuro alto=$alto"
                }
                paleta.ansi.forEachIndexed { i, c ->
                    val minimo = if (i == 0) 3.0 else 4.5
                    val valor = contraste(c, paleta.fondo)
                    if (valor < minimo) {
                        fallos += "ansi$i oscuro=$oscuro alto=$alto ${"%.2f".format(valor)}"
                    }
                }
            }
        }
        assertTrue(fallos.joinToString("\n"), fallos.isEmpty())
    }

    @Test
    fun campoInputApareceSoloCuandoEsperaEntradaYNuncaDeshabilitado() {
        var estadoActual by mutableStateOf(EstadoDepuracion(fase = FaseSesion.INACTIVA))
        val entradas = mutableListOf<String>()

        montar {
            PanelDepuracionContenido(
                estado = estadoActual,
                puntos = emptyMap(),
                archivoSesion = "main.py",
                rutaActiva = "main.py",
                lenguajeActivo = Lenguaje.PYTHON,
                alIniciar = {},
                alComando = {},
                alDetener = {},
                alLimpiar = {},
                alAlternarPunto = { _, _ -> },
                alIrALinea = {},
                alEnviarEntrada = { entradas.add(it) },
                alEvaluar = {},
                lineaCursor = { 1 }
            )
        }

        listOf(FaseSesion.INACTIVA, FaseSesion.EJECUTANDO, FaseSesion.PAUSADA, FaseSesion.TERMINADA).forEach { fase ->
            estadoActual = EstadoDepuracion(fase = fase)
            compose.waitForIdle()
            compose.onNodeWithContentDescription("Entrada del programa").assertDoesNotExist()
            compose.onNodeWithText("input>").assertDoesNotExist()
        }

        estadoActual = EstadoDepuracion(
            fase = FaseSesion.ESPERANDO_ENTRADA,
            salida = listOf(SegmentoSalida("Nombre: ", error = false))
        )
        compose.waitForIdle()
        compose.onNodeWithText("input>").assertIsDisplayed()
        compose.onNodeWithContentDescription("Entrada del programa")
            .assertIsDisplayed()
            .assertIsEnabled()
            .performTextInput("Ana")
        compose.onNodeWithContentDescription("Enviar").performClick()
        assertEquals(listOf("Ana"), entradas)
    }

    @Test
    fun pilaDeLlamadasYVariablesSeMuestranComoListasAgrupadasAlPausar() {
        var lineaSaltada = -1
        montar(oscuro = false) {
            PanelDepuracionContenido(
                estado = EstadoDepuracion(
                    fase = FaseSesion.PAUSADA,
                    depurando = true,
                    lineaActual = 7,
                    pila = listOf(MarcoPila("saludar", 7), MarcoPila("<module>", 10)),
                    variables = listOf(VariableDepuracion("nombre", "'Ana'", "str"))
                ),
                puntos = emptyMap(),
                archivoSesion = "main.py",
                rutaActiva = "main.py",
                lenguajeActivo = Lenguaje.PYTHON,
                alIniciar = {},
                alComando = {},
                alDetener = {},
                alLimpiar = {},
                alAlternarPunto = { _, _ -> },
                alIrALinea = { lineaSaltada = it },
                alEnviarEntrada = {},
                alEvaluar = {},
                lineaCursor = { 7 }
            )
        }

        compose.onNodeWithText("PILA DE LLAMADAS").assertIsDisplayed()
        compose.onNodeWithText("saludar").performScrollTo().assertIsDisplayed().performClick()
        assertEquals(7, lineaSaltada)

        compose.onNodeWithText("VARIABLES").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("nombre").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("str").assertIsDisplayed()
        compose.onNodeWithText("'Ana'").assertIsDisplayed()
        compose.onNodeWithContentDescription("Evaluar expresión").assertIsDisplayed().assertIsEnabled()
    }

    @Test
    fun depuradorYTeclasTolera360DpAl200PorCientoEnClaroYOscuro() {
        var oscuroActual by mutableStateOf(true)
        compose.setContent {
            val densidad = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(densidad.density, 2f)) {
                TemaRedact(oscuro = oscuroActual, animaciones = false) {
                    Box(Modifier.width(360.dp).height(700.dp)) {
                        PanelDepuracionContenido(
                            estado = EstadoDepuracion(fase = FaseSesion.ESPERANDO_ENTRADA),
                            puntos = emptyMap(),
                            archivoSesion = "main.py",
                            rutaActiva = "main.py",
                            lenguajeActivo = Lenguaje.PYTHON,
                            alIniciar = {},
                            alComando = {},
                            alDetener = {},
                            alLimpiar = {},
                            alAlternarPunto = { _, _ -> },
                            alIrALinea = {},
                            alEnviarEntrada = {},
                            alEvaluar = {},
                            lineaCursor = { 1 }
                        )
                    }
                }
            }
        }
        compose.onNodeWithContentDescription("Ejecutar").assertIsDisplayed()
        compose.onNodeWithText("input>").assertIsDisplayed()
        compose.onNodeWithContentDescription("Entrada del programa").assertIsDisplayed()

        oscuroActual = false
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Ejecutar").assertIsDisplayed()
        compose.onNodeWithText("input>").assertIsDisplayed()
        compose.onNodeWithContentDescription("Entrada del programa").assertIsDisplayed()
    }
}
