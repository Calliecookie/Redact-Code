package pe.redactcode.aplicacion

import android.app.Application
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.Density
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
import pe.redactcode.aplicacion.base.diseno.ColoresRedact
import pe.redactcode.aplicacion.base.diseno.PaletaRedact
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.TemaRedact
import pe.redactcode.aplicacion.base.diseno.componentes.Alerta
import pe.redactcode.aplicacion.base.diseno.componentes.AndamioRedact
import pe.redactcode.aplicacion.base.diseno.componentes.BarraNavegacion
import pe.redactcode.aplicacion.base.diseno.componentes.BarraPestanas
import pe.redactcode.aplicacion.base.diseno.componentes.BotonAlerta
import pe.redactcode.aplicacion.base.diseno.componentes.BotonIcono
import pe.redactcode.aplicacion.base.diseno.componentes.CampoBusqueda
import pe.redactcode.aplicacion.base.diseno.componentes.Celda
import pe.redactcode.aplicacion.base.diseno.componentes.ContenedorAvisos
import pe.redactcode.aplicacion.base.diseno.componentes.EstadoAvisos
import pe.redactcode.aplicacion.base.diseno.componentes.EstadoBarraNavegacion
import pe.redactcode.aplicacion.base.diseno.componentes.EstadoVacio
import pe.redactcode.aplicacion.base.diseno.componentes.EstiloBotonAlerta
import pe.redactcode.aplicacion.base.diseno.componentes.FinalCelda
import pe.redactcode.aplicacion.base.diseno.componentes.GrupoLista
import pe.redactcode.aplicacion.base.diseno.componentes.HojaInferior
import pe.redactcode.aplicacion.base.diseno.componentes.IconoEnCuadro
import pe.redactcode.aplicacion.base.diseno.componentes.MenuContextual
import pe.redactcode.aplicacion.base.diseno.componentes.OpcionMenuContextual
import pe.redactcode.aplicacion.base.diseno.componentes.PestanaRedact
import pe.redactcode.aplicacion.base.diseno.componentes.Tarjeta
import pe.redactcode.aplicacion.base.diseno.componentes.TarjetaMarca
import pe.redactcode.aplicacion.base.diseno.componentes.TipoAviso
import pe.redactcode.aplicacion.base.diseno.componentes.paletaTarjetaMarca
import pe.redactcode.aplicacion.base.diseno.componentes.rememberEstadoAvisos
import pe.redactcode.aplicacion.base.diseno.componentes.rememberEstadoBarraNavegacion
import kotlin.math.pow

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class EstructuraRedactTest {
    @get:Rule
    val compose = createComposeRule()

    private fun montar(
        oscuro: Boolean = true,
        altoContraste: Boolean = false,
        escalaFuente: Float = 1f,
        animaciones: Boolean = false,
        ancho: Int = 360,
        alto: Int = 640,
        haptica: HapticFeedback? = null,
        contenido: @Composable () -> Unit,
    ) {
        compose.setContent {
            val densidad = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(densidad.density, escalaFuente)) {
                val envuelto: @Composable () -> Unit = {
                    TemaRedact(
                        oscuro = oscuro,
                        altoContraste = altoContraste,
                        animaciones = animaciones
                    ) {
                        Box(Modifier.width(ancho.dp).height(alto.dp)) { contenido() }
                    }
                }
                if (haptica != null) {
                    CompositionLocalProvider(LocalHapticFeedback provides haptica) { envuelto() }
                } else {
                    envuelto()
                }
            }
        }
    }

    private fun rol(rol: Role) = SemanticsMatcher.expectValue(SemanticsProperties.Role, rol)

    private fun luminancia(c: Color): Double {
        fun canal(v: Float): Double {
            val x = v.toDouble()
            return if (x <= 0.03928) x / 12.92 else ((x + 0.055) / 1.055).pow(2.4)
        }
        return (0.2126 * canal(c.red)) + (0.7152 * canal(c.green)) + (0.0722 * canal(c.blue))
    }

    private fun contraste(a: Color, b: Color): Double {
        val la = luminancia(a)
        val lb = luminancia(b)
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }

    private fun textoDentroDe(texto: String, marcaContenedor: String) {
        val limitesTexto = compose.onNodeWithText(texto, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val limitesContenedor = compose.onNodeWithTag(marcaContenedor).fetchSemanticsNode().boundsInRoot
        assertTrue(
            "texto cortado verticalmente: $limitesTexto fuera de $limitesContenedor",
            limitesTexto.top >= limitesContenedor.top - 1f && limitesTexto.bottom <= limitesContenedor.bottom + 1f
        )
        assertTrue(
            "texto cortado horizontalmente: $limitesTexto fuera de $limitesContenedor",
            limitesTexto.left >= limitesContenedor.left - 1f && limitesTexto.right <= limitesContenedor.right + 1f
        )
    }

    @Test
    fun elTituloGrandeSeContraeAlDesplazarYOcultaLaBusqueda() {
        lateinit var estado: EstadoBarraNavegacion
        var consulta by mutableStateOf("")
        montar {
            val nav = rememberEstadoBarraNavegacion()
            estado = nav
            AndamioRedact(
                barraSuperior = {
                    BarraNavegacion(
                        titulo = "Proyectos",
                        estado = nav,
                        busqueda = { CampoBusqueda(consulta, { consulta = it }) }
                    )
                },
                desenfoque = false
            ) { relleno ->
                LazyColumn(
                    Modifier
                        .fillMaxSize()
                        .nestedScroll(nav.conexionDesplazamiento)
                        .testTag("lista"),
                    contentPadding = relleno
                ) {
                    items(40) { indice ->
                        BasicText("Elemento $indice", Modifier.padding(16.dp))
                    }
                }
            }
        }
        compose.waitForIdle()
        val limitesIniciales = compose.onNodeWithText("Proyectos").fetchSemanticsNode().boundsInRoot
        compose.onNodeWithText("Buscar").assertIsDisplayed()
        assertEquals(0f, estado.progresoColapso, 0.01f)
        assertFalse(estado.contenidoDetras)

        compose.onNodeWithTag("lista").performTouchInput { swipeUp(startY = 500f, endY = 50f) }
        compose.waitForIdle()

        assertTrue("progreso=${estado.progresoColapso}", estado.progresoColapso >= 0.9f)
        assertTrue(estado.contenidoDetras)
        val limitesColapsados = compose.onNodeWithText("Proyectos").fetchSemanticsNode().boundsInRoot
        assertTrue(
            "titulo debe contraerse y centrarse: inicial=$limitesIniciales colapsado=$limitesColapsados",
            limitesColapsados.height < limitesIniciales.height && limitesColapsados.left > limitesIniciales.left
        )
        compose.onNodeWithText("Buscar").assertDoesNotExist()
    }

    @Test
    fun barraDetalleMuestraVolverYAcciones() {
        var volvio = 0
        var accion = 0
        montar {
            BarraNavegacion(
                titulo = "Editor",
                tituloAnterior = "Proyectos",
                alVolver = { volvio++ },
                tituloGrande = false,
                acciones = {
                    BotonIcono(Icons.Rounded.Settings, "Ajustes", { accion++ })
                }
            )
        }
        compose.onNodeWithText("Editor").assertIsDisplayed()
        compose.onNodeWithContentDescription("Volver a Proyectos").performClick()
        compose.onNodeWithContentDescription("Ajustes").performClick()
        assertEquals(1, volvio)
        assertEquals(1, accion)
    }

    @Test
    fun laPestanaElegidaQuedaSeleccionadaYAnunciadaConHaptica() {
        val recibidas = ArrayList<HapticFeedbackType>()
        val falsa = object : HapticFeedback {
            override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
                recibidas.add(hapticFeedbackType)
            }
        }
        var elegida by mutableIntStateOf(0)
        val pestanas = listOf(
            PestanaRedact("Inicio", Icons.Rounded.Home),
            PestanaRedact("Proyectos", Icons.Rounded.Folder, insignia = 3),
            PestanaRedact("Ajustes", Icons.Rounded.Settings, puntoInsignia = true)
        )
        montar(haptica = falsa) {
            BarraPestanas(pestanas, elegida, { elegida = it }, Modifier.testTag("barra"))
        }
        compose.onNodeWithText("Inicio").assert(rol(Role.Tab)).assertIsSelected()
        compose.onNodeWithContentDescription("3").assertIsDisplayed()
        compose.onNodeWithText("Proyectos").performClick()
        assertEquals(1, elegida)
        compose.onNodeWithText("Proyectos").assertIsSelected()
        compose.onNodeWithText("Inicio").assert(SemanticsMatcher.expectValue(SemanticsProperties.Selected, expectedValue = false))
        assertEquals(listOf(HapticFeedbackType.SegmentTick), recibidas)
    }

    @Test
    @Config(qualifiers = "w700dp-h500dp")
    fun barraPestanasSeConvierteEnLateralDesde600Dp() {
        var elegida by mutableIntStateOf(0)
        val pestanas = listOf(
            PestanaRedact("Inicio", Icons.Rounded.Home),
            PestanaRedact("Proyectos", Icons.Rounded.Folder),
            PestanaRedact("Ajustes", Icons.Rounded.Settings)
        )
        montar(ancho = 700, alto = 500) {
            AndamioRedact(
                barraInferior = { BarraPestanas(pestanas, elegida, { elegida = it }, Modifier.testTag("pestanas")) },
                desenfoque = false
            ) { relleno ->
                Box(Modifier.padding(relleno).testTag("contenido")) {
                    BasicText("Cuerpo")
                }
            }
        }
        compose.onNodeWithTag("pestanas").assertWidthIsEqualTo(72.dp)
        compose.onNodeWithContentDescription("Proyectos")
            .assert(rol(Role.Tab))
            .performClick()
        assertEquals(1, elegida)
        compose.onNodeWithContentDescription("Proyectos").assertIsSelected()
        val inicioContenido = compose.onNodeWithTag("contenido").fetchSemanticsNode().boundsInRoot.left
        val anchoBarra = compose.onNodeWithTag("pestanas").fetchSemanticsNode().boundsInRoot.right
        assertTrue("contenido debe iniciar despues de la barra lateral", inicioContenido >= anchoBarra - 1f)
    }

    @Test
    fun laHojaSeCierraConElVelo() {
        var visible by mutableStateOf(true)
        var cierres = 0
        montar {
            HojaInferior(visible = visible, alCerrar = { cierres++; visible = false }) {
                BasicText("Contenido de hoja")
            }
        }
        compose.onNodeWithText("Contenido de hoja").assertIsDisplayed()
        compose.onNodeWithContentDescription("Agarradera de hoja").assertIsDisplayed()
        compose.onNodeWithContentDescription("Cerrar hoja").performTouchInput {
            click(Offset(centerX, 20f))
        }
        compose.waitForIdle()
        assertEquals(1, cierres)
        compose.onNodeWithText("Contenido de hoja").assertDoesNotExist()
    }

    @Test
    fun laHojaSeCierraConAtrasYAlArrastrarHaciaAbajo() {
        var cierres = 0
        var controladorAtras: androidx.activity.OnBackPressedDispatcher? = null
        montar {
            controladorAtras = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
            HojaInferior(visible = true, alCerrar = { cierres++ }) {
                BasicText("Hoja interactiva", Modifier.testTag("hojaTexto"))
            }
        }
        compose.runOnUiThread { controladorAtras?.onBackPressed() }
        compose.waitForIdle()
        assertEquals(1, cierres)

        compose.onNodeWithTag("hojaTexto").performTouchInput {
            swipeDown(startY = 0f, endY = 350f, durationMillis = 100)
        }
        compose.waitForIdle()
        assertTrue("arrastre hacia abajo debe cerrar la hoja", cierres >= 2)
    }

    @Test
    fun laAlertaLlamaAlBotonCorrectoYRecibeElFoco() {
        var cancelado = 0
        var eliminado = 0
        montar {
            Alerta(
                visible = true,
                titulo = "Eliminar proyecto",
                mensaje = "Esta acción no se puede deshacer",
                alCerrar = { cancelado++ },
                botones = listOf(
                    BotonAlerta("Cancelar", { cancelado++ }),
                    BotonAlerta("Eliminar", { eliminado++ }, EstiloBotonAlerta.Destructivo)
                )
            )
        }
        compose.onNodeWithText("Eliminar proyecto").assertIsDisplayed()
        compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.IsDialog)).assertIsFocused()
        val (_, topCancelar, _, _) = compose.onNodeWithText("Cancelar").fetchSemanticsNode().boundsInRoot
        val (_, topEliminar, _, _) = compose.onNodeWithText("Eliminar").fetchSemanticsNode().boundsInRoot
        assertEquals(topCancelar, topEliminar, 2f)

        compose.onNodeWithText("Eliminar").performClick()
        assertEquals(1, eliminado)
        assertEquals(0, cancelado)
    }

    @Test
    fun laAlertaApilaTresBotonesEnColumna() {
        montar {
            Alerta(
                visible = true,
                titulo = "Guardar cambios",
                alCerrar = {},
                botones = listOf(
                    BotonAlerta("Guardar", {}, EstiloBotonAlerta.Principal),
                    BotonAlerta("Descartar", {}, EstiloBotonAlerta.Destructivo),
                    BotonAlerta("Cancelar", {})
                )
            )
        }
        val b1 = compose.onNodeWithText("Guardar").fetchSemanticsNode().boundsInRoot
        val b2 = compose.onNodeWithText("Descartar").fetchSemanticsNode().boundsInRoot
        val b3 = compose.onNodeWithText("Cancelar").fetchSemanticsNode().boundsInRoot
        assertTrue(b2.top > b1.top && b3.top > b2.top)
    }

    @Test
    fun elAvisoDesapareceSoloYALDeslizarArribaYRespetaCola() {
        compose.mainClock.autoAdvance = false
        lateinit var estado: EstadoAvisos
        montar(animaciones = false) {
            val e = rememberEstadoAvisos()
            estado = e
            ContenedorAvisos(e, Modifier.testTag("avisos"))
        }
        compose.waitForIdle()
        compose.runOnIdle {
            estado.mostrar("Primer aviso", TipoAviso.Exito)
            estado.mostrar("Segundo aviso", TipoAviso.Error)
        }
        compose.mainClock.advanceTimeByFrame()
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(100)
        compose.onNodeWithText("Primer aviso").assertIsDisplayed()
        compose.onNode(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)).assertExists()

        compose.mainClock.advanceTimeBy(2_550)
        compose.mainClock.advanceTimeByFrame()
        compose.waitForIdle()
        compose.onNodeWithText("Primer aviso").assertDoesNotExist()
        compose.onNodeWithText("Segundo aviso").assertIsDisplayed()
        compose.onNode(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Assertive)).assertExists()

        compose.onNodeWithText("Segundo aviso").performTouchInput {
            swipeUp(startY = centerY, endY = centerY - 250f, durationMillis = 80)
        }
        compose.mainClock.advanceTimeByFrame()
        compose.waitForIdle()
        compose.onNodeWithText("Segundo aviso").assertDoesNotExist()
    }

    @Test
    fun lasCeldasAnuncianSuValorYEstado() {
        var pulsada = 0
        var marcado by mutableStateOf(false)
        montar {
            GrupoLista(encabezado = "General", pie = "Pie de seccion") {
                Celda(
                    titulo = "Tema",
                    subtitulo = "Apariencia visual",
                    icono = { IconoEnCuadro(Icons.Rounded.Palette, Redact.colores.acento) },
                    valor = "Oscuro",
                    final = FinalCelda.Chevron,
                    alPulsar = { pulsada++ },
                )
                Celda(
                    titulo = "Seleccionable",
                    final = FinalCelda.Marca(true),
                    alPulsar = {}
                )
                Celda(
                    titulo = "Animaciones",
                    final = FinalCelda.Interruptor(marcado, { marcado = it }),
                    separador = false
                )
                Celda(
                    titulo = "Deshabilitada",
                    habilitado = false,
                    alPulsar = { pulsada++ },
                    separador = false
                )
            }
        }
        compose.onNodeWithText("GENERAL").assertIsDisplayed()
        compose.onNodeWithText("Pie de seccion").assertIsDisplayed()
        compose.onNodeWithText("Tema")
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertEquals(1, pulsada)
        compose.onNodeWithText("Oscuro").assertIsDisplayed()
        compose.onNodeWithText("Seleccionable")
            .assertIsSelected()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Seleccionado"))
        compose.onNode(SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, ToggleableState.Off))
            .assertIsOff()
            .performClick()
        assertTrue(marcado)
        compose.onNode(SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, ToggleableState.On))
            .assertIsOn()
        compose.onNodeWithText("Deshabilitada").assertIsNotEnabled().performClick()
        assertEquals(1, pulsada)
    }

    @Test
    fun tarjetaMarcaCumpleContrasteAAEnLosCuatroModos() {
        val modos: List<Pair<String, ColoresRedact>> = listOf(
            "oscuro" to PaletaRedact.para(true, false),
            "claro" to PaletaRedact.para(false, false),
            "oscuro alto contraste" to PaletaRedact.para(true, true),
            "claro alto contraste" to PaletaRedact.para(false, true)
        )
        for ((nombre, colores) in modos) {
            val paleta = paletaTarjetaMarca(colores)
            val cInicio = contraste(paleta.contenido, paleta.inicio)
            val cFin = contraste(paleta.contenido, paleta.fin)
            assertTrue("TarjetaMarca inicio en $nombre: $cInicio", cInicio >= 4.5)
            assertTrue("TarjetaMarca fin en $nombre: $cFin", cFin >= 4.5)
        }
        var pulsadas = 0
        montar {
            Column {
                Tarjeta(Modifier.testTag("t"), alPulsar = { pulsadas++ }) {
                    BasicText("Tarjeta normal")
                }
                TarjetaMarca(Modifier.testTag("tm"), alPulsar = { pulsadas++ }) { color ->
                    BasicText("Continuar", style = Redact.tipos.destacado.copy(color = color))
                }
            }
        }
        compose.onNodeWithTag("t").performClick()
        compose.onNodeWithTag("tm").performClick()
        assertEquals(2, pulsadas)
    }

    @Test
    fun menuContextualAbreAlMantenerPulsadoConHapticaYEjecutaOpcion() {
        val recibidas = ArrayList<HapticFeedbackType>()
        val falsa = object : HapticFeedback {
            override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
                recibidas.add(hapticFeedbackType)
            }
        }
        var renombres = 0
        var eliminados = 0
        montar(haptica = falsa) {
            MenuContextual(
                opciones = listOf(
                    OpcionMenuContextual("Renombrar", Icons.Rounded.Edit) { renombres++ },
                    OpcionMenuContextual("Eliminar", Icons.Rounded.Delete, destructiva = true, separadorAntes = true) { eliminados++ }
                )
            ) {
                BasicText("Archivo.py", Modifier.padding(16.dp))
            }
        }
        compose.onNodeWithText("Archivo.py").performTouchInput { longClick() }
        compose.waitForIdle()
        assertTrue(recibidas.contains(HapticFeedbackType.ContextClick))
        compose.onNodeWithText("Renombrar").assertIsDisplayed()
        compose.onNodeWithText("Eliminar").assertIsDisplayed().performClick()
        compose.waitForIdle()
        assertEquals(1, eliminados)
        assertEquals(0, renombres)
        compose.onNodeWithText("Renombrar").assertDoesNotExist()
    }

    @Test
    fun estadoVacioMuestraIconoTextosYBotonOpcional() {
        var creado = 0
        montar {
            EstadoVacio(
                icono = Icons.Rounded.Folder,
                titulo = "Sin proyectos",
                descripcion = "Crea tu primer proyecto para empezar",
                textoAccion = "Crear proyecto",
                alPulsarAccion = { creado++ }
            )
        }
        compose.onNodeWithText("Sin proyectos").assertIsDisplayed()
        compose.onNodeWithText("Crea tu primer proyecto para empezar").assertIsDisplayed()
        compose.onNodeWithText("Crear proyecto").performClick()
        assertEquals(1, creado)
    }

    @Test
    @Config(qualifiers = "w400dp-h1200dp")
    fun nadaSeCortaConEscala200PorCiento() {
        val avisos = EstadoAvisos()
        avisos.mostrar("Cambios guardados correctamente", TipoAviso.Exito)
        montar(escalaFuente = 2f, ancho = 360, alto = 1100) {
            Column {
                Box(Modifier.testTag("nav")) {
                    BarraNavegacion("Configuracion del proyecto", tituloAnterior = "Inicio", alVolver = {})
                }
                Box(Modifier.testTag("grupo")) {
                    GrupoLista(encabezado = "Preferencias", pie = "Se aplica en toda la aplicacion") {
                        Celda(
                            titulo = "Tamano de texto",
                            subtitulo = "Escala general de la interfaz",
                            valor = "200 %",
                            final = FinalCelda.Chevron,
                            alPulsar = {}
                        )
                    }
                }
                Box(Modifier.testTag("vacio")) {
                    EstadoVacio(
                        icono = Icons.Rounded.Folder,
                        titulo = "Lista vacia",
                        descripcion = "Aun no hay elementos disponibles",
                        textoAccion = "Actualizar",
                        alPulsarAccion = {}
                    )
                }
                Box(Modifier.height(140.dp).testTag("avisoBox")) {
                    ContenedorAvisos(avisos)
                }
            }
        }
        textoDentroDe("Configuracion del proyecto", "nav")
        textoDentroDe("Tamano de texto", "grupo")
        textoDentroDe("200 %", "grupo")
        textoDentroDe("Lista vacia", "vacio")
        textoDentroDe("Actualizar", "vacio")
        textoDentroDe("Cambios guardados correctamente", "avisoBox")
    }

    @Test
    @Config(qualifiers = "w400dp-h700dp")
    fun alertaNoSeCortaYApilaBotonesConEscala200PorCiento() {
        montar(escalaFuente = 2f, ancho = 360, alto = 600) {
            Box(Modifier.fillMaxSize().testTag("alertaBox")) {
                Alerta(
                    visible = true,
                    titulo = "Confirmar accion",
                    mensaje = "Deseas continuar con esta operacion",
                    alCerrar = {},
                    botones = listOf(
                        BotonAlerta("Cancelar", {}),
                        BotonAlerta("Continuar", {}, EstiloBotonAlerta.Principal)
                    )
                )
            }
        }
        textoDentroDe("Confirmar accion", "alertaBox")
        textoDentroDe("Deseas continuar con esta operacion", "alertaBox")
        textoDentroDe("Cancelar", "alertaBox")
        textoDentroDe("Continuar", "alertaBox")
        val b1 = compose.onNodeWithText("Cancelar").fetchSemanticsNode().boundsInRoot
        val b2 = compose.onNodeWithText("Continuar").fetchSemanticsNode().boundsInRoot
        assertTrue("a 200% los botones largos deben apilarse en columna: b1=$b1 b2=$b2", b2.top > b1.top)
    }

    @Test
    fun hojaSeExpandeACompletaYNoCierraAlTocarDentro() {
        var cierres = 0
        montar {
            HojaInferior(visible = true, alCerrar = { cierres++ }) {
                BasicText("Contenido interno", Modifier.testTag("contenidoHoja"))
            }
        }
        val topeInicial = compose.onNodeWithContentDescription("Agarradera de hoja").fetchSemanticsNode().boundsInRoot.top
        compose.onNodeWithTag("contenidoHoja", useUnmergedTree = true).performClick()
        compose.waitForIdle()
        assertEquals(0, cierres)

        compose.onNodeWithTag("contenidoHoja", useUnmergedTree = true).performTouchInput {
            swipeUp(startY = 0f, endY = -250f, durationMillis = 100)
        }
        compose.waitForIdle()
        val topeExpandido = compose.onNodeWithContentDescription("Agarradera de hoja").fetchSemanticsNode().boundsInRoot.top
        assertTrue("hoja debe subir a posicion completa: inicial=$topeInicial expandido=$topeExpandido", topeExpandido < topeInicial)
    }

    @Test
    fun alertaSeCierraConAtras() {
        var cierres = 0
        var controladorAtras: androidx.activity.OnBackPressedDispatcher? = null
        montar {
            controladorAtras = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
            Alerta(
                visible = true,
                titulo = "Aviso",
                alCerrar = { cierres++ },
                botones = listOf(BotonAlerta("Aceptar", { cierres++ }))
            )
        }
        compose.runOnUiThread { controladorAtras?.onBackPressed() }
        compose.waitForIdle()
        assertEquals(1, cierres)
    }

    @Test
    fun andamioConDesenfoqueActivoSeDibujaYDesplazaSinFallar() {
        montar {
            val nav = rememberEstadoBarraNavegacion()
            AndamioRedact(
                barraSuperior = { BarraNavegacion("Resumen", estado = nav) },
                barraInferior = {
                    BarraPestanas(
                        listOf(
                            PestanaRedact("Inicio", Icons.Rounded.Home),
                            PestanaRedact("Proyectos", Icons.Rounded.Folder),
                            PestanaRedact("Ajustes", Icons.Rounded.Settings)
                        ),
                        0,
                        {}
                    )
                },
                desenfoque = true
            ) { relleno ->
                LazyColumn(
                    Modifier.fillMaxSize().nestedScroll(nav.conexionDesplazamiento).testTag("listaDesenfoque"),
                    contentPadding = relleno
                ) {
                    items(30) { i -> BasicText("Fila $i", Modifier.padding(16.dp)) }
                }
            }
        }
        compose.onNodeWithTag("listaDesenfoque").performTouchInput { swipeUp(startY = 400f, endY = 50f) }
        compose.waitForIdle()
        compose.onNodeWithText("Resumen").assertIsDisplayed()
        compose.onNodeWithText("Inicio").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [28])
    fun andamioEnApiMenorA31UsaRespaldoOpacoSinFallar() {
        montar {
            val nav = rememberEstadoBarraNavegacion()
            AndamioRedact(
                barraSuperior = { BarraNavegacion("Inicio", estado = nav) },
                desenfoque = true
            ) { relleno ->
                LazyColumn(
                    Modifier.fillMaxSize().nestedScroll(nav.conexionDesplazamiento).testTag("listaApi28"),
                    contentPadding = relleno
                ) {
                    items(30) { i -> BasicText("Fila $i", Modifier.padding(16.dp)) }
                }
            }
        }
        compose.onNodeWithTag("listaApi28").performTouchInput { swipeUp(startY = 400f, endY = 50f) }
        compose.waitForIdle()
        compose.onNodeWithText("Inicio").assertIsDisplayed()
    }
}
