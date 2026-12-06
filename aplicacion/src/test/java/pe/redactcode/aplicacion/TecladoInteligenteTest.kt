package pe.redactcode.aplicacion

import android.app.Application
import android.content.res.Configuration
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import pe.redactcode.aplicacion.base.diseno.TemaRedact
import pe.redactcode.aplicacion.base.preferencias.PreferenciasUsuario
import pe.redactcode.aplicacion.funcionalidades.ajustes.secciones.ControlesTecladoGestos
import pe.redactcode.aplicacion.funcionalidades.editor.gestos.PildoraSeguirEscribiendo
import pe.redactcode.aplicacion.funcionalidades.editor.gestos.TecladoInteligente
import pe.redactcode.aplicacion.funcionalidades.editor.gestos.hayTecladoFisico

class TecladoInteligenteLogicaTest {
    private var ahora = 0L

    private fun crear(esperaSegundos: Int = 8): TecladoInteligente =
        TecladoInteligente { ahora }.apply {
            this.esperaSegundos = esperaSegundos
            tecladoVisible = true
            evaluar()
        }

    private fun avanzar(segundos: Int) {
        ahora += segundos * 1000L
    }

    @Test
    fun noOcultaAntesDeLaEsperaYOcultaAlCumplirla() {
        val teclado = crear()
        avanzar(7)
        assertFalse(teclado.evaluar())
        avanzar(1)
        assertTrue(teclado.evaluar())
    }

    @Test
    fun cadaCambioDeTextoOMovimientoDelCursorReiniciaLaCuenta() {
        val teclado = crear()
        avanzar(6)
        teclado.alCambiarTexto()
        avanzar(6)
        assertFalse(teclado.evaluar())
        teclado.alMoverCursor()
        avanzar(7)
        assertFalse(teclado.evaluar())
        avanzar(1)
        assertTrue(teclado.evaluar())
    }

    @Test
    fun laEscrituraDeRedactAINiReiniciaLaCuentaNiAbreElTeclado() {
        val teclado = crear()
        avanzar(5)
        teclado.sinContar {
            teclado.alCambiarTexto()
            teclado.alMoverCursor()
        }
        avanzar(3)
        assertTrue(teclado.evaluar())
        assertFalse(teclado.ocultoPorInactividad)
    }

    @Test
    fun deshacerYRehacerPorBotonNoReiniciaLaCuentaPeroEscribirDespuesSi() {
        val teclado = crear()
        avanzar(5)
        teclado.sinContar { teclado.alCambiarTexto() }
        teclado.alCambiarTexto()
        avanzar(5)
        assertFalse(teclado.evaluar())
    }

    @Test
    fun sinContarRestauraElContadorAunqueFalleElBloque() {
        val teclado = crear()
        runCatching { teclado.sinContar { error("fallo") } }
        teclado.alCambiarTexto()
        avanzar(7)
        assertFalse(teclado.evaluar())
        avanzar(1)
        assertTrue(teclado.evaluar())
    }

    @Test
    fun noOcultaConLaListaDeAutocompletadoAbierta() {
        val teclado = crear()
        teclado.autocompletadoAbierto = true
        avanzar(30)
        assertFalse(teclado.evaluar())
    }

    @Test
    fun noOcultaConTextoEnComposicion() {
        val teclado = crear()
        teclado.textoEnComposicion = true
        avanzar(30)
        assertFalse(teclado.evaluar())
    }

    @Test
    fun noOcultaMientrasUnDedoTocaElEditor() {
        val teclado = crear()
        teclado.dedoTocando = true
        avanzar(30)
        assertFalse(teclado.evaluar())
    }

    @Test
    fun noOcultaConLaBusquedaDelArchivoConFoco() {
        val teclado = crear()
        teclado.busquedaConFoco = true
        avanzar(30)
        assertFalse(teclado.evaluar())
    }

    @Test
    fun noOcultaMientrasSeArrastraTexto() {
        val teclado = crear()
        teclado.arrastrandoTexto = true
        avanzar(30)
        assertFalse(teclado.evaluar())
    }

    @Test
    fun alLiberarseUnaCondicionLaCuentaEmpiezaDeNuevo() {
        val teclado = crear()
        teclado.autocompletadoAbierto = true
        avanzar(20)
        assertFalse(teclado.evaluar())
        teclado.autocompletadoAbierto = false
        assertFalse(teclado.evaluar())
        avanzar(7)
        assertFalse(teclado.evaluar())
        avanzar(1)
        assertTrue(teclado.evaluar())
    }

    @Test
    fun conTecladoFisicoNoSeOcultaNada() {
        val teclado = crear()
        teclado.tecladoFisico = true
        avanzar(60)
        assertFalse(teclado.evaluar())
    }

    @Test
    fun detectaElTecladoFisicoSegunLaConfiguracion() {
        assertFalse(hayTecladoFisico(Configuration.KEYBOARD_NOKEYS, Configuration.HARDKEYBOARDHIDDEN_NO))
        assertFalse(hayTecladoFisico(Configuration.KEYBOARD_QWERTY, Configuration.HARDKEYBOARDHIDDEN_YES))
        assertTrue(hayTecladoFisico(Configuration.KEYBOARD_QWERTY, Configuration.HARDKEYBOARDHIDDEN_NO))
        assertTrue(hayTecladoFisico(Configuration.KEYBOARD_12KEY, Configuration.HARDKEYBOARDHIDDEN_UNDEFINED))
    }

    @Test
    fun noHaceNadaSiElTecladoNoEstaVisibleOSiEstaApagado() {
        val teclado = crear()
        avanzar(30)
        teclado.tecladoVisible = false
        assertFalse(teclado.evaluar())
        teclado.tecladoVisible = true
        teclado.evaluar()
        teclado.activo = false
        avanzar(30)
        assertFalse(teclado.evaluar())
    }

    @Test
    fun laEsperaSeLimitaDeTresASesentaSegundos() {
        val teclado = crear()
        teclado.esperaSegundos = 1
        assertEquals(3, teclado.esperaSegundos)
        teclado.esperaSegundos = 600
        assertEquals(60, teclado.esperaSegundos)
        teclado.esperaSegundos = 20
        assertEquals(20000L, teclado.esperaMs)
    }

    @Test
    fun alOcultarApareceLaPildoraConLaLineaYSeQuitaAlVolverElTeclado() {
        val teclado = crear()
        avanzar(8)
        assertTrue(teclado.evaluar())
        teclado.alOcultarPorInactividad(42)
        assertTrue(teclado.ocultoPorInactividad)
        assertEquals(42, teclado.lineaOculta)
        teclado.tecladoVisible = false
        assertFalse(teclado.evaluar())
        assertTrue(teclado.ocultoPorInactividad)
        teclado.tecladoVisible = true
        teclado.evaluar()
        assertFalse(teclado.ocultoPorInactividad)
    }

    @Test
    fun seguirEscribiendoQuitaLaPildoraYReiniciaLaCuenta() {
        val teclado = crear()
        avanzar(8)
        teclado.evaluar()
        teclado.alOcultarPorInactividad(5)
        avanzar(20)
        teclado.alSeguirEscribiendo()
        assertFalse(teclado.ocultoPorInactividad)
        teclado.tecladoVisible = true
        teclado.evaluar()
        avanzar(7)
        assertFalse(teclado.evaluar())
    }

    @Test
    fun alAparecerElTecladoSinActividadPreviaLaCuentaEmpiezaEnEseMomento() {
        val teclado = TecladoInteligente { ahora }
        avanzar(100)
        teclado.tecladoVisible = true
        assertFalse(teclado.evaluar())
        avanzar(7)
        assertFalse(teclado.evaluar())
        avanzar(1)
        assertTrue(teclado.evaluar())
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "w390dp-h844dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TecladoInteligenteInterfazTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun laPildoraMuestraLaLineaTieneAlMenos48DpYAvisaAlPulsar() {
        var pulsaciones = 0
        compose.setContent {
            TemaRedact(oscuro = true, animaciones = false) {
                PildoraSeguirEscribiendo(visible = true, linea = 12, alPulsar = { pulsaciones++ })
            }
        }
        compose.waitForIdle()
        compose.onNodeWithText("Seguir escribiendo · L12").assertIsDisplayed().assertHeightIsAtLeast(48.dp)
        compose.onNodeWithContentDescription("Seguir escribiendo en la línea 12").performClick()
        compose.waitForIdle()
        assertEquals(1, pulsaciones)
    }

    @Test
    fun laPildoraNoExisteSiNoEstaVisible() {
        compose.setContent {
            TemaRedact(oscuro = true, animaciones = false) {
                PildoraSeguirEscribiendo(visible = false, linea = 3, alPulsar = {})
            }
        }
        compose.waitForIdle()
        compose.onNodeWithText("Seguir escribiendo · L3").assertDoesNotExist()
    }

    @Test
    fun laPildoraAparecePorEstadoTambienConAnimaciones() {
        var visible by mutableStateOf(false)
        compose.setContent {
            TemaRedact(oscuro = true, animaciones = true) {
                PildoraSeguirEscribiendo(visible = visible, linea = 7, alPulsar = {})
            }
        }
        compose.waitForIdle()
        compose.onNodeWithText("Seguir escribiendo · L7").assertDoesNotExist()
        visible = true
        compose.mainClock.advanceTimeBy(500)
        compose.waitForIdle()
        compose.onNodeWithText("Seguir escribiendo · L7").assertIsDisplayed()
    }

    @Test
    fun laSeccionMuestraLasCuatroOpcionesYReportaLosCambios() {
        var preferencias by mutableStateOf(PreferenciasUsuario())
        var espera = -1
        compose.setContent {
            TemaRedact(oscuro = true, animaciones = false) {
                ControlesTecladoGestos(
                    p = preferencias,
                    alCambiarOcultar = { preferencias = preferencias.copy(ocultarTecladoInactivo = it) },
                    alCambiarEspera = { espera = it },
                    alCambiarBoton = { preferencias = preferencias.copy(botonSeguirEscribiendo = it) },
                    alCambiarVibracion = { preferencias = preferencias.copy(vibracionGestos = it) }
                )
            }
        }
        compose.waitForIdle()
        compose.onNodeWithText("Ocultar al dejar de escribir").assertIsDisplayed()
        compose.onNodeWithText("8 s").assertIsDisplayed()
        compose.onNodeWithText("Botón «Seguir escribiendo»").assertIsDisplayed()
        compose.onNodeWithText("Vibración en gestos").assertIsDisplayed()

        compose.onNodeWithContentDescription("Esperar")
            .assert(SemanticsMatcher.keyIsDefined(SemanticsActions.SetProgress))
            .performSemanticsAction(SemanticsActions.SetProgress) { it(20f) }
        compose.waitForIdle()
        assertEquals(20, espera)

        compose.onNodeWithText("Vibración en gestos").performClick()
        compose.waitForIdle()
        assertFalse(preferencias.vibracionGestos)
    }

    @Test
    fun apagarOcultarDesactivaLaEsperaYElBoton() {
        var preferencias by mutableStateOf(PreferenciasUsuario())
        compose.setContent {
            TemaRedact(oscuro = true, animaciones = false) {
                ControlesTecladoGestos(
                    p = preferencias,
                    alCambiarOcultar = { preferencias = preferencias.copy(ocultarTecladoInactivo = it) },
                    alCambiarEspera = {},
                    alCambiarBoton = { preferencias = preferencias.copy(botonSeguirEscribiendo = it) },
                    alCambiarVibracion = {}
                )
            }
        }
        compose.waitForIdle()
        compose.onNodeWithText("Ocultar al dejar de escribir").performClick()
        compose.waitForIdle()
        assertFalse(preferencias.ocultarTecladoInactivo)
        compose.onNodeWithContentDescription("Esperar")
            .assert(SemanticsMatcher.keyNotDefined(SemanticsActions.SetProgress))
        compose.onNodeWithText("Botón «Seguir escribiendo»").assertIsNotEnabled()
        compose.onNodeWithText("Botón «Seguir escribiendo»").performClick()
        compose.waitForIdle()
        assertTrue(preferencias.botonSeguirEscribiendo)
    }
}
