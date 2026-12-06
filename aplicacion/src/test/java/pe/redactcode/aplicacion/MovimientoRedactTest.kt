package pe.redactcode.aplicacion

import android.app.Application
import android.provider.Settings
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.SnapSpec
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import pe.redactcode.aplicacion.base.diseno.MovimientoRedact
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.TemaRedact
import pe.redactcode.aplicacion.base.diseno.TipoHaptica
import pe.redactcode.aplicacion.base.diseno.TransicionesRedact
import pe.redactcode.aplicacion.base.diseno.aparicion
import pe.redactcode.aplicacion.base.diseno.componentes.Alerta
import pe.redactcode.aplicacion.base.diseno.componentes.BarraPestanas
import pe.redactcode.aplicacion.base.diseno.componentes.BotonAlerta
import pe.redactcode.aplicacion.base.diseno.componentes.Celda
import pe.redactcode.aplicacion.base.diseno.componentes.HojaInferior
import pe.redactcode.aplicacion.base.diseno.componentes.Interruptor
import pe.redactcode.aplicacion.base.diseno.componentes.PestanaRedact
import pe.redactcode.aplicacion.base.diseno.pulsable

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class MovimientoRedactTest {
    @get:Rule
    val compose = createComposeRule()

    private fun leerMovimiento(
        animaciones: Boolean,
        reducirMovimiento: Boolean = false
    ): MovimientoRedact {
        var movimiento: MovimientoRedact? = null
        compose.setContent {
            TemaRedact(
                oscuro = true,
                animaciones = animaciones,
                reducirMovimiento = reducirMovimiento
            ) {
                movimiento = Redact.movimiento
            }
        }
        compose.waitForIdle()
        return movimiento!!
    }

    @Test
    fun sinAnimacionesCadaResorteEsSnap() {
        val movimiento = leerMovimiento(animaciones = false)
        assertTrue(movimiento.estandar<Float>() is SnapSpec)
        assertTrue(movimiento.suave<Float>() is SnapSpec)
        assertTrue(movimiento.rebote<Float>() is SnapSpec)
        assertTrue(movimiento.rapido<Float>() is SnapSpec)
    }

    @Test
    fun conAnimacionesCadaResorteUsaLosParametrosDeLaTabla() {
        val movimiento = leerMovimiento(animaciones = true)
        assertEquals(spring<Float>(1f, 380f), movimiento.estandar<Float>())
        assertEquals(spring<Float>(0.86f, 260f), movimiento.suave<Float>())
        assertEquals(spring<Float>(0.7f, 400f), movimiento.rebote<Float>())
        assertEquals(spring<Float>(1f, 1400f), movimiento.rapido<Float>())
        assertTrue(movimiento.estandar<Float>() is SpringSpec)
    }

    @Test
    fun conReducirMovimientoCadaEspecificacionEsFundidoCortoYConSinAnimacionesEsInstantaneo() {
        val animar = androidx.compose.runtime.mutableStateOf(true)
        var movimientoActual: MovimientoRedact? = null
        compose.setContent {
            TemaRedact(
                oscuro = true,
                animaciones = animar.value,
                reducirMovimiento = true
            ) {
                movimientoActual = Redact.movimiento
            }
        }
        compose.waitForIdle()
        val reducido = movimientoActual!!
        listOf(
            reducido.estandar<Float>(),
            reducido.suave<Float>(),
            reducido.rebote<Float>(),
            reducido.rapido<Float>(),
            reducido.duracion<Float>(duracionMs = 600)
        ).forEach { spec ->
            assertTrue(spec is TweenSpec)
            assertEquals(MovimientoRedact.DURACION_REDUCIDA_MS, (spec as TweenSpec).durationMillis)
        }

        val transicionesReducidas = TransicionesRedact(reducido)
        val fundidoEntra = fadeIn(reducido.duracion())
        val fundidoSale = fadeOut(reducido.duracion())
        assertEquals(fundidoEntra, transicionesReducidas.empujar.entra)
        assertEquals(fundidoSale, transicionesReducidas.empujar.sale)
        assertEquals(fundidoEntra, transicionesReducidas.volver.entra)
        assertEquals(fundidoSale, transicionesReducidas.volver.sale)
        assertEquals(fundidoEntra, transicionesReducidas.hojaEntrar)
        assertEquals(fundidoSale, transicionesReducidas.hojaSalir)
        assertEquals(fundidoEntra, transicionesReducidas.aparecer)
        assertEquals(fundidoSale, transicionesReducidas.desaparecer)

        animar.value = false
        compose.waitForIdle()
        val sinAnimaciones = checkNotNull(movimientoActual)
        assertTrue(sinAnimaciones.estandar<Float>() is SnapSpec)
        assertTrue(sinAnimaciones.suave<Float>() is SnapSpec)
        assertTrue(sinAnimaciones.rebote<Float>() is SnapSpec)
        assertTrue(sinAnimaciones.rapido<Float>() is SnapSpec)
        assertTrue(sinAnimaciones.duracion<Float>(duracionMs = 600) is SnapSpec)
    }

    @Test
    fun laEscalaCeroDelSistemaDesactivaLosResortes() {
        val contexto = ApplicationProvider.getApplicationContext<Application>()
        Settings.Global.putFloat(contexto.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        val movimiento = leerMovimiento(animaciones = true)
        assertTrue(movimiento.estandar<Float>() is SnapSpec)
        assertTrue(movimiento.rapido<Float>() is SnapSpec)
    }

    @Test
    fun conEscalaNormalDelSistemaLosResortesSiAnimar() {
        val contexto = ApplicationProvider.getApplicationContext<Application>()
        Settings.Global.putFloat(contexto.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        val movimiento = leerMovimiento(animaciones = true)
        assertTrue(movimiento.rebote<Float>() is SpringSpec)
    }

    @Test
    fun lasTransicionesSonInstantaneasSinAnimaciones() {
        val transiciones = TransicionesRedact(MovimientoRedact(animaciones = false))
        assertSame(EnterTransition.None, transiciones.empujar.entra)
        assertSame(ExitTransition.None, transiciones.empujar.sale)
        assertSame(EnterTransition.None, transiciones.volver.entra)
        assertSame(ExitTransition.None, transiciones.volver.sale)
        assertSame(EnterTransition.None, transiciones.hojaEntrar)
        assertSame(ExitTransition.None, transiciones.hojaSalir)
        assertSame(EnterTransition.None, transiciones.aparecer)
        assertSame(ExitTransition.None, transiciones.desaparecer)
    }

    @Test
    fun lasTransicionesAnimanConAnimaciones() {
        val transiciones = TransicionesRedact(MovimientoRedact(animaciones = true))
        assertNotSame(EnterTransition.None, transiciones.empujar.entra)
        assertNotSame(ExitTransition.None, transiciones.empujar.sale)
        assertNotSame(EnterTransition.None, transiciones.volver.entra)
        assertNotSame(ExitTransition.None, transiciones.volver.sale)
        assertNotSame(EnterTransition.None, transiciones.hojaEntrar)
        assertNotSame(ExitTransition.None, transiciones.hojaSalir)
        assertNotSame(EnterTransition.None, transiciones.aparecer)
        assertNotSame(ExitTransition.None, transiciones.desaparecer)
    }

    @Test
    fun pulsableLlamaAAlPulsarYExponeRolYEtiqueta() {
        var pulsaciones = 0
        compose.setContent {
            TemaRedact(oscuro = true) {
                Box(
                    Modifier
                        .testTag("boton")
                        .pulsable(alPulsar = { pulsaciones++ }, etiqueta = "Guardar")
                        .size(20.dp)
                )
            }
        }
        compose.onNodeWithTag("boton")
            .assertHasClickAction()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .assert(hasContentDescription("Guardar"))
            .performClick()
        assertEquals(1, pulsaciones)
    }

    @Test
    fun pulsableAceptaOtroRol() {
        compose.setContent {
            TemaRedact(oscuro = true) {
                Box(Modifier.testTag("pestana").pulsable(alPulsar = {}, rol = Role.Tab).size(20.dp))
            }
        }
        compose.onNodeWithTag("pestana")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab))
    }

    @Test
    fun pulsableDeshabilitadoNoActuaYSeAnuncia() {
        var pulsaciones = 0
        compose.setContent {
            TemaRedact(oscuro = true) {
                Box(
                    Modifier
                        .testTag("boton")
                        .pulsable(alPulsar = { pulsaciones++ }, habilitado = false, etiqueta = "Guardar")
                        .size(20.dp)
                )
            }
        }
        compose.onNodeWithTag("boton")
            .assertIsNotEnabled()
            .performClick()
        assertEquals(0, pulsaciones)
    }

    @Test
    fun pulsableTieneAreaTactilDeAlMenos48dp() {
        compose.setContent {
            TemaRedact(oscuro = true) {
                Box(Modifier.testTag("boton").pulsable(alPulsar = {}).size(20.dp))
            }
        }
        compose.onNodeWithTag("boton")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun pulsableConObjetivosGrandesTieneAlMenos56dp() {
        compose.setContent {
            TemaRedact(oscuro = true, objetivosGrandes = true) {
                Box(Modifier.testTag("boton").pulsable(alPulsar = {}).size(20.dp))
            }
        }
        compose.onNodeWithTag("boton")
            .assertWidthIsAtLeast(56.dp)
            .assertHeightIsAtLeast(56.dp)
    }

    @Test
    fun pulsableConMantenerLlamaALaAccionLarga() {
        var cortas = 0
        var largas = 0
        compose.setContent {
            TemaRedact(oscuro = true) {
                Box(
                    Modifier
                        .testTag("boton")
                        .pulsable(alPulsar = { cortas++ }, alMantener = { largas++ })
                        .size(20.dp)
                )
            }
        }
        compose.onNodeWithTag("boton").performTouchInput { longClick() }
        assertEquals(1, largas)
        assertEquals(0, cortas)
        compose.onNodeWithTag("boton").performClick()
        assertEquals(1, cortas)
    }

    @Test
    fun pulsableDaLaHapticaSegunElTipo() {
        val recibidas = ArrayList<HapticFeedbackType>()
        val falsa = object : HapticFeedback {
            override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
                recibidas.add(hapticFeedbackType)
            }
        }
        compose.setContent {
            CompositionLocalProvider(LocalHapticFeedback provides falsa) {
                TemaRedact(oscuro = true) {
                    Column {
                        Box(Modifier.testTag("confirmar").pulsable(alPulsar = {}, haptica = TipoHaptica.Confirmar).size(20.dp))
                        Box(Modifier.testTag("rechazar").pulsable(alPulsar = {}, haptica = TipoHaptica.Rechazar).size(20.dp))
                        Box(Modifier.testTag("seleccion").pulsable(alPulsar = {}, haptica = TipoHaptica.Seleccion).size(20.dp))
                        Box(Modifier.testTag("suave").pulsable(alPulsar = {}).size(20.dp))
                        Box(Modifier.testTag("ninguna").pulsable(alPulsar = {}, haptica = TipoHaptica.Ninguna).size(20.dp))
                    }
                }
            }
        }
        compose.onNodeWithTag("confirmar").performClick()
        compose.onNodeWithTag("rechazar").performClick()
        compose.onNodeWithTag("seleccion").performClick()
        compose.onNodeWithTag("suave").performClick()
        compose.onNodeWithTag("ninguna").performClick()
        assertEquals(
            listOf(
                HapticFeedbackType.Confirm,
                HapticFeedbackType.Reject,
                HapticFeedbackType.SegmentTick,
                HapticFeedbackType.ContextClick
            ),
            recibidas
        )
    }

    @Test
    fun aparicionNoVuelveAAnimarTrasRecrearElContenido() {
        val restauracion = StateRestorationTester(compose)
        compose.mainClock.autoAdvance = false
        restauracion.setContent {
            TemaRedact(oscuro = true) {
                Box(Modifier.aparicion(0).testTag("contenido").size(40.dp))
            }
        }
        val arriba = { compose.onNodeWithTag("contenido").fetchSemanticsNode().boundsInRoot.top }
        val inicial = arriba()
        compose.mainClock.advanceTimeBy(2000)
        val final = arriba()
        assertTrue("debia animar: inicial=$inicial final=$final", inicial > final)

        restauracion.emulateSavedInstanceStateRestore()
        compose.mainClock.advanceTimeByFrame()
        assertEquals(final, arriba(), 0.001f)
        compose.mainClock.advanceTimeBy(2000)
        assertEquals(final, arriba(), 0.001f)
    }

    @Test
    fun aparicionEsInmediataSinAnimaciones() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            TemaRedact(oscuro = true, animaciones = false) {
                Box(Modifier.aparicion(0).testTag("contenido").size(40.dp))
            }
        }
        assertEquals(0f, compose.onNodeWithTag("contenido").fetchSemanticsNode().boundsInRoot.top, 0.001f)
        compose.mainClock.advanceTimeBy(2000)
        assertEquals(0f, compose.onNodeWithTag("contenido").fetchSemanticsNode().boundsInRoot.top, 0.001f)
    }

    @Test
    fun aparicionConReducirMovimientoNoDesplazaVerticalmente() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            TemaRedact(oscuro = true, reducirMovimiento = true) {
                Box(Modifier.aparicion(3).testTag("contenido").size(40.dp))
            }
        }
        assertEquals(0f, compose.onNodeWithTag("contenido").fetchSemanticsNode().boundsInRoot.top, 0.001f)
        compose.mainClock.advanceTimeBy(200)
        assertEquals(0f, compose.onNodeWithTag("contenido").fetchSemanticsNode().boundsInRoot.top, 0.001f)
    }

    @Test
    fun conVibracionDesactivadaNoSeEmiteNingunTipoHaptica() {
        val recibidas = ArrayList<HapticFeedbackType>()
        val falsa = object : HapticFeedback {
            override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
                recibidas.add(hapticFeedbackType)
            }
        }
        val pestanas = listOf(
            PestanaRedact("Inicio", Icons.Rounded.Home),
            PestanaRedact("Proyectos", Icons.Rounded.Folder),
            PestanaRedact("Mas", Icons.Rounded.Settings)
        )
        compose.setContent {
            CompositionLocalProvider(LocalHapticFeedback provides falsa) {
                TemaRedact(oscuro = true, vibracion = false) {
                    Column {
                        Box(Modifier.testTag("confirmar").pulsable(alPulsar = {}, haptica = TipoHaptica.Confirmar).size(20.dp))
                        Box(Modifier.testTag("rechazar").pulsable(alPulsar = {}, haptica = TipoHaptica.Rechazar).size(20.dp))
                        Box(Modifier.testTag("seleccion").pulsable(alPulsar = {}, haptica = TipoHaptica.Seleccion).size(20.dp))
                        Box(Modifier.testTag("suave").pulsable(alPulsar = {}).size(20.dp))
                        Celda("Fila", alPulsar = {})
                        Interruptor(false, {}, Modifier.testTag("interruptor"))
                        BarraPestanas(pestanas, 0, {}, desenfoque = false)
                    }
                }
            }
        }
        compose.onNodeWithTag("confirmar").performClick()
        compose.onNodeWithTag("rechazar").performClick()
        compose.onNodeWithTag("seleccion").performClick()
        compose.onNodeWithTag("suave").performClick()
        compose.onNodeWithText("Fila").performClick()
        compose.onNodeWithTag("interruptor").performClick()
        compose.onNodeWithText("Proyectos").performClick()
        compose.waitForIdle()
        assertTrue("No debia emitirse haptica, recibidas: $recibidas", recibidas.isEmpty())
    }

    @Test
    fun pulsableSeHundeAlPresionarYRebotaAlSoltarSinRecomposicion() {
        compose.mainClock.autoAdvance = false
        var composiciones = 0
        compose.setContent {
            TemaRedact(oscuro = true) {
                composiciones++
                Box(
                    Modifier
                        .size(100.dp)
                        .pulsable(alPulsar = {})
                        .testTag("objetivo")
                )
            }
        }
        compose.waitForIdle()
        val anchoInicial = compose.onNodeWithTag("objetivo").fetchSemanticsNode().boundsInRoot.width
        val composicionesIniciales = composiciones

        compose.onNodeWithTag("objetivo").performTouchInput { down(center) }
        compose.mainClock.advanceTimeBy(120)
        val anchoPresionado = compose.onNodeWithTag("objetivo").fetchSemanticsNode().boundsInRoot.width
        assertTrue("Al presionar debe encogerse: inicial=$anchoInicial presionado=$anchoPresionado", anchoPresionado < anchoInicial * 0.98f)
        assertTrue("Debe acercarse a 0.96: $anchoPresionado / $anchoInicial", anchoPresionado >= anchoInicial * 0.95f)

        compose.onNodeWithTag("objetivo").performTouchInput { up() }
        compose.mainClock.advanceTimeBy(500)
        val anchoFinal = compose.onNodeWithTag("objetivo").fetchSemanticsNode().boundsInRoot.width
        assertEquals(anchoInicial, anchoFinal, 0.5f)
        assertEquals(composicionesIniciales, composiciones)
    }

    @Test
    fun pulsableConReducirMovimientoNoEscalaAlPresionar() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            TemaRedact(oscuro = true, reducirMovimiento = true) {
                Box(
                    Modifier
                        .size(100.dp)
                        .pulsable(alPulsar = {})
                        .testTag("objetivo")
                )
            }
        }
        compose.waitForIdle()
        val anchoInicial = compose.onNodeWithTag("objetivo").fetchSemanticsNode().boundsInRoot.width
        compose.onNodeWithTag("objetivo").performTouchInput { down(center) }
        compose.mainClock.advanceTimeBy(120)
        val anchoPresionado = compose.onNodeWithTag("objetivo").fetchSemanticsNode().boundsInRoot.width
        assertEquals(anchoInicial, anchoPresionado, 0.01f)
        compose.onNodeWithTag("objetivo").performTouchInput { up() }
    }

    @Test
    fun laBurbujaDeLaBarraSeDesplazaAlCambiarDePestanaYLlegaADestino() {
        compose.mainClock.autoAdvance = false
        val seleccionada = androidx.compose.runtime.mutableStateOf(0)
        val pestanas = listOf(
            PestanaRedact("Inicio", Icons.Rounded.Home),
            PestanaRedact("Proyectos", Icons.Rounded.Folder),
            PestanaRedact("Mas", Icons.Rounded.Settings)
        )
        compose.setContent {
            TemaRedact(oscuro = true) {
                BarraPestanas(pestanas, seleccionada.value, { seleccionada.value = it }, desenfoque = false)
            }
        }
        compose.waitForIdle()
        val burbujaInicial = compose.onNodeWithTag("burbujaPestanaActiva", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val inicio = compose.onNodeWithText("Inicio", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val mas = compose.onNodeWithText("Mas", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assertTrue(inicio.left >= burbujaInicial.left && inicio.right <= burbujaInicial.right)

        compose.onNodeWithText("Mas").performClick()
        compose.mainClock.advanceTimeBy(48)
        val burbujaEnCurso = compose.onNodeWithTag("burbujaPestanaActiva", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assertTrue(
            "La burbuja debe deslizarse suavemente: inicial=${burbujaInicial.left} curso=${burbujaEnCurso.left} destino=${mas.left}",
            burbujaEnCurso.left > burbujaInicial.left + 1f && burbujaEnCurso.right < mas.right
        )

        compose.mainClock.advanceTimeBy(1200)
        val burbujaFinal = compose.onNodeWithTag("burbujaPestanaActiva", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assertTrue(mas.left >= burbujaFinal.left - 1f && mas.right <= burbujaFinal.right + 1f)
    }

    @Test
    fun laBurbujaDeLaBarraSaltaSinDeslizarConReducirMovimiento() {
        compose.mainClock.autoAdvance = false
        val seleccionada = androidx.compose.runtime.mutableStateOf(0)
        val pestanas = listOf(
            PestanaRedact("Inicio", Icons.Rounded.Home),
            PestanaRedact("Proyectos", Icons.Rounded.Folder),
            PestanaRedact("Mas", Icons.Rounded.Settings)
        )
        compose.setContent {
            TemaRedact(oscuro = true, reducirMovimiento = true) {
                BarraPestanas(pestanas, seleccionada.value, { seleccionada.value = it }, desenfoque = false)
            }
        }
        compose.waitForIdle()
        val mas = compose.onNodeWithText("Mas", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        compose.onNodeWithText("Mas").performClick()
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeByFrame()
        val burbuja = compose.onNodeWithTag("burbujaPestanaActiva", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assertTrue(mas.left >= burbuja.left - 1f && mas.right <= burbuja.right + 1f)
    }

    @Test
    fun laCascadaSoloAnimaLasPrimerasOchoFilasYNoAlDesplazar() {
        compose.mainClock.autoAdvance = false
        val densidad = androidx.compose.ui.unit.Density(1f)
        lateinit var estadoLista: androidx.compose.foundation.lazy.LazyListState
        lateinit var alcance: kotlinx.coroutines.CoroutineScope
        compose.setContent {
            CompositionLocalProvider(androidx.compose.ui.platform.LocalDensity provides densidad) {
                TemaRedact(oscuro = true) {
                    estadoLista = androidx.compose.foundation.lazy.rememberLazyListState()
                    alcance = androidx.compose.runtime.rememberCoroutineScope()
                    val cascada = pe.redactcode.aplicacion.base.diseno.rememberEstadoCascada(estadoLista)
                    androidx.compose.foundation.lazy.LazyColumn(
                        Modifier.size(200.dp, 180.dp).testTag("lista"),
                        state = estadoLista
                    ) {
                        items(20, key = { it }) { indice ->
                            Box(
                                Modifier
                                    .aparicion(indice, cascada.activa)
                                    .size(200.dp, 40.dp)
                                    .testTag("fila_$indice")
                            )
                        }
                    }
                }
            }
        }
        compose.mainClock.advanceTimeByFrame()
        val top0Inicial = compose.onNodeWithTag("fila_0").fetchSemanticsNode().boundsInRoot.top
        val top2Inicial = compose.onNodeWithTag("fila_2").fetchSemanticsNode().boundsInRoot.top
        assertTrue("fila_0 debia iniciar desplazada 8dp: $top0Inicial", top0Inicial >= 7.5f)
        assertTrue("fila_2 debia iniciar desplazada 8dp: $top2Inicial", top2Inicial >= 87.5f)

        compose.mainClock.advanceTimeBy(48)
        val top0Parcial = compose.onNodeWithTag("fila_0").fetchSemanticsNode().boundsInRoot.top
        val top2Parcial = compose.onNodeWithTag("fila_2").fetchSemanticsNode().boundsInRoot.top
        assertTrue("fila_0 debia avanzar antes que fila_2: top0=$top0Parcial", top0Parcial < top0Inicial - 1f)
        assertEquals(88f, top2Parcial, 0.5f)

        compose.mainClock.advanceTimeBy(1500)
        assertEquals(0f, compose.onNodeWithTag("fila_0").fetchSemanticsNode().boundsInRoot.top, 0.2f)
        assertEquals(80f, compose.onNodeWithTag("fila_2").fetchSemanticsNode().boundsInRoot.top, 0.2f)

        compose.runOnUiThread {
            kotlinx.coroutines.runBlocking {
                estadoLista.scrollToItem(10)
            }
        }
        compose.mainClock.advanceTimeByFrame()
        val top10 = compose.onNodeWithTag("fila_10").fetchSemanticsNode().boundsInRoot.top
        val top11 = compose.onNodeWithTag("fila_11").fetchSemanticsNode().boundsInRoot.top
        assertEquals("fila_10 no debe animar al desplazar", 0f, top10, 0.2f)
        assertEquals("fila_11 no debe animar al desplazar", 40f, top11, 0.2f)
        alcance.toString()
    }

    @Test
    fun aparicionDesdeElIndiceOchoNoAnima() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            TemaRedact(oscuro = true) {
                Box(Modifier.aparicion(8, activa = true).testTag("noveno").size(40.dp))
            }
        }
        assertEquals(0f, compose.onNodeWithTag("noveno").fetchSemanticsNode().boundsInRoot.top, 0.001f)
    }

    @Test
    fun listaReacomodaElementosConAnimateItemAlEliminar() {
        compose.mainClock.autoAdvance = false
        val elementos = androidx.compose.runtime.mutableStateListOf("Uno", "Dos", "Tres")
        compose.setContent {
            TemaRedact(oscuro = true) {
                val movimiento = Redact.movimiento
                androidx.compose.foundation.lazy.LazyColumn(Modifier.size(200.dp, 200.dp)) {
                    items(elementos.size, key = { elementos[it] }) { indice ->
                        Box(
                            Modifier
                                .animateItem(
                                    fadeInSpec = movimiento.estandar(),
                                    placementSpec = movimiento.suave(),
                                    fadeOutSpec = movimiento.estandar()
                                )
                                .size(200.dp, 40.dp)
                                .testTag("item_${elementos[indice]}")
                        )
                    }
                }
            }
        }
        compose.waitForIdle()
        val topTresAntes = compose.onNodeWithTag("item_Tres").fetchSemanticsNode().boundsInRoot.top
        compose.runOnUiThread {
            androidx.compose.runtime.snapshots.Snapshot.withMutableSnapshot {
                elementos.removeAt(0)
            }
        }
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeBy(150)
        val topTresDurante = compose.onNodeWithTag("item_Tres").fetchSemanticsNode().boundsInRoot.top
        compose.mainClock.advanceTimeBy(1500)
        val topTresFinal = compose.onNodeWithTag("item_Tres").fetchSemanticsNode().boundsInRoot.top
        assertTrue(
            "Tres debia deslizarse interrumpiblemente hacia arriba: antes=$topTresAntes durante=$topTresDurante final=$topTresFinal",
            topTresDurante < topTresAntes - 1f && topTresDurante > 40f
        )
        assertEquals(40f, topTresFinal, 0.5f)
    }

    @Test
    fun alertaEntraConEscalaDesde094ConReboteYRespetaReducirMovimiento() {
        compose.mainClock.autoAdvance = false
        var composiciones = 0
        compose.setContent {
            TemaRedact(oscuro = true) {
                composiciones++
                Alerta(
                    visible = true,
                    titulo = "Confirmar",
                    alCerrar = {},
                    botones = listOf(BotonAlerta("Aceptar", {}))
                )
            }
        }
        compose.mainClock.advanceTimeByFrame()
        val anchoInicial = compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.IsDialog))
            .fetchSemanticsNode().boundsInRoot.width
        val composicionesIniciales = composiciones
        compose.mainClock.advanceTimeBy(1500)
        val anchoFinal = compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.IsDialog))
            .fetchSemanticsNode().boundsInRoot.width
        assertTrue(
            "Alerta debia escalar desde 0.94: inicial=$anchoInicial final=$anchoFinal",
            anchoInicial < anchoFinal * 0.97f && anchoInicial >= anchoFinal * 0.92f
        )
        assertEquals(composicionesIniciales, composiciones)
    }

    @Test
    fun alertaConReducirMovimientoNoEscalaAlEntrar() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            TemaRedact(oscuro = true, reducirMovimiento = true) {
                Alerta(
                    visible = true,
                    titulo = "Reducida",
                    alCerrar = {},
                    botones = listOf(BotonAlerta("Aceptar", {}))
                )
            }
        }
        compose.mainClock.advanceTimeByFrame()
        val anchoReducidoInicial = compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.IsDialog))
            .fetchSemanticsNode().boundsInRoot.width
        compose.mainClock.advanceTimeBy(300)
        val anchoReducidoFinal = compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.IsDialog))
            .fetchSemanticsNode().boundsInRoot.width
        assertEquals(anchoReducidoFinal, anchoReducidoInicial, 0.5f)
    }

    @Test
    fun hojaInferiorEntraConSuaveYSigueAlDedoSinRecomposicion() {
        compose.mainClock.autoAdvance = false
        var composiciones = 0
        var cierres = 0
        compose.setContent {
            TemaRedact(oscuro = true) {
                composiciones++
                HojaInferior(visible = true, alCerrar = { cierres++ }) {
                    BasicText("Contenido hoja", Modifier.testTag("contenidoHoja"))
                }
            }
        }
        compose.mainClock.advanceTimeByFrame()
        val topeInicial = compose.onNodeWithTag("contenidoHoja", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot.top
        compose.mainClock.advanceTimeBy(1500)
        val topeAsentado = compose.onNodeWithTag("contenidoHoja", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot.top
        assertTrue("La hoja debia subir desde abajo: inicial=$topeInicial asentado=$topeAsentado", topeInicial > topeAsentado + 50f)
        val composicionesBase = composiciones

        compose.onNodeWithTag("contenidoHoja", useUnmergedTree = true).performTouchInput {
            down(center)
            moveBy(Offset(0f, 60f))
        }
        compose.mainClock.advanceTimeByFrame()
        val topeArrastrado = compose.onNodeWithTag("contenidoHoja", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot.top
        assertTrue(
            "La hoja debia seguir al dedo: asentado=$topeAsentado arrastrado=$topeArrastrado",
            topeArrastrado > topeAsentado + 40f
        )
        assertEquals(composicionesBase, composiciones)

        compose.onNodeWithTag("contenidoHoja", useUnmergedTree = true).performTouchInput {
            up()
        }
        compose.mainClock.advanceTimeBy(1500)
        val topeTrasSoltar = compose.onNodeWithTag("contenidoHoja", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot.top
        assertEquals(topeAsentado, topeTrasSoltar, 1f)
        assertEquals(0, cierres)

        compose.onNodeWithTag("contenidoHoja", useUnmergedTree = true).performTouchInput {
            swipeDown(startY = 0f, endY = 400f, durationMillis = 80)
        }
        compose.mainClock.advanceTimeBy(1500)
        assertEquals(1, cierres)
    }

    @Test
    fun progresoYConteoAnimanEn600Y500MsSoloLaPrimeraVez() {
        val restauracion = StateRestorationTester(compose)
        compose.mainClock.autoAdvance = false
        lateinit var avance: androidx.compose.runtime.State<Float>
        lateinit var conteo: androidx.compose.runtime.State<Int>
        restauracion.setContent {
            TemaRedact(oscuro = true) {
                avance = pe.redactcode.aplicacion.base.diseno.componentes.rememberProgresoAnimado(0.8f, animarAlMostrar = true)
                conteo = pe.redactcode.aplicacion.base.diseno.componentes.rememberConteoAnimado(100, animarAlMostrar = true)
                pe.redactcode.aplicacion.base.diseno.componentes.TextoConteo(100, animarAlMostrar = true) { "$it%" }
            }
        }
        compose.mainClock.advanceTimeByFrame()
        assertEquals(0f, avance.value, 0.05f)
        assertEquals(0, conteo.value)

        compose.mainClock.advanceTimeBy(250)
        assertTrue("Barra debe estar llenandose: ${avance.value}", avance.value > 0.1f && avance.value < 0.8f)
        assertTrue("Conteo debe estar subiendo: ${conteo.value}", conteo.value in 10..99)

        compose.mainClock.advanceTimeBy(450)
        assertEquals(0.8f, avance.value, 0.01f)
        assertEquals(100, conteo.value)
        compose.onNodeWithText("100%").assertExists()

        restauracion.emulateSavedInstanceStateRestore()
        compose.mainClock.advanceTimeByFrame()
        assertEquals(0.8f, avance.value, 0.001f)
        assertEquals(100, conteo.value)
    }

    @Test
    fun progresoEnListaNoAnimaAlDesplazar() {
        compose.mainClock.autoAdvance = false
        lateinit var estadoLista: androidx.compose.foundation.lazy.LazyListState
        var progresoOculto = -1f
        var conteoOculto = -1
        compose.setContent {
            TemaRedact(oscuro = true) {
                estadoLista = androidx.compose.foundation.lazy.rememberLazyListState()
                val cascada = pe.redactcode.aplicacion.base.diseno.rememberEstadoCascada(estadoLista)
                androidx.compose.foundation.lazy.LazyColumn(
                    Modifier.size(200.dp, 120.dp),
                    state = estadoLista
                ) {
                    items(6, key = { it }) { indice ->
                        if (indice < 5) {
                            Box(Modifier.size(200.dp, 60.dp))
                        } else {
                            val animar = androidx.compose.runtime.remember { cascada.puedeAnimarInicialmente() }
                            progresoOculto = pe.redactcode.aplicacion.base.diseno.componentes
                                .rememberProgresoAnimado(0.75f, animar).value
                            conteoOculto = pe.redactcode.aplicacion.base.diseno.componentes
                                .rememberConteoAnimado(42, animar).value
                            Box(Modifier.size(200.dp, 60.dp).testTag("oculto"))
                        }
                    }
                }
            }
        }
        compose.mainClock.advanceTimeByFrame()
        compose.runOnUiThread {
            kotlinx.coroutines.runBlocking {
                estadoLista.scrollToItem(5)
            }
        }
        compose.mainClock.advanceTimeByFrame()
        assertEquals(0.75f, progresoOculto, 0.001f)
        assertEquals(42, conteoOculto)
    }

    @Test
    fun progresoYConteoSonInstantaneosSinAnimaciones() {
        compose.mainClock.autoAdvance = false
        var progreso = 0f
        var conteo = 0
        compose.setContent {
            TemaRedact(oscuro = true, animaciones = false) {
                progreso = pe.redactcode.aplicacion.base.diseno.componentes
                    .rememberProgresoAnimado(0.75f, animarAlMostrar = true).value
                conteo = pe.redactcode.aplicacion.base.diseno.componentes
                    .rememberConteoAnimado(42, animarAlMostrar = true).value
            }
        }
        compose.mainClock.advanceTimeByFrame()
        assertEquals(0.75f, progreso, 0.001f)
        assertEquals(42, conteo)
    }
}
