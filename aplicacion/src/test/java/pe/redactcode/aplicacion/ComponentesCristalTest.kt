package pe.redactcode.aplicacion

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import pe.redactcode.aplicacion.base.diseno.ColoresCristal
import pe.redactcode.aplicacion.base.diseno.PaletaCristal
import pe.redactcode.aplicacion.base.diseno.PaletaRedact
import pe.redactcode.aplicacion.base.diseno.TemaRedact
import pe.redactcode.aplicacion.base.diseno.componentes.Alerta
import pe.redactcode.aplicacion.base.diseno.componentes.AlertaRedact
import pe.redactcode.aplicacion.base.diseno.componentes.AndamioRedact
import pe.redactcode.aplicacion.base.diseno.componentes.AndamioRedactConstantes
import pe.redactcode.aplicacion.base.diseno.componentes.BarraNavegacion
import pe.redactcode.aplicacion.base.diseno.componentes.BarraPestanas
import pe.redactcode.aplicacion.base.diseno.componentes.BarraPestanasRedact
import pe.redactcode.aplicacion.base.diseno.componentes.Boton
import pe.redactcode.aplicacion.base.diseno.componentes.BotonAlerta
import pe.redactcode.aplicacion.base.diseno.componentes.CampoBusqueda
import pe.redactcode.aplicacion.base.diseno.componentes.Celda
import pe.redactcode.aplicacion.base.diseno.componentes.ContenidoMenuContextual
import pe.redactcode.aplicacion.base.diseno.componentes.ControlSegmentado
import pe.redactcode.aplicacion.base.diseno.componentes.ControlSegmentadoRedact
import pe.redactcode.aplicacion.base.diseno.componentes.EstiloBoton
import pe.redactcode.aplicacion.base.diseno.componentes.EstiloBotonAlerta
import pe.redactcode.aplicacion.base.diseno.componentes.GrupoLista
import pe.redactcode.aplicacion.base.diseno.componentes.HojaInferior
import pe.redactcode.aplicacion.base.diseno.componentes.HojaInferiorRedact
import pe.redactcode.aplicacion.base.diseno.componentes.MenuContextualRedact
import pe.redactcode.aplicacion.base.diseno.componentes.OpcionMenuContextual
import pe.redactcode.aplicacion.base.diseno.componentes.PestanaRedact
import pe.redactcode.aplicacion.base.diseno.componentes.Tarjeta
import pe.redactcode.aplicacion.base.diseno.componentes.TarjetaMarca
import pe.redactcode.aplicacion.base.diseno.componentes.rememberEstadoBarraNavegacion
import kotlin.math.abs
import kotlin.math.roundToInt

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ComponentesCristalTest {
    @get:Rule
    val compose = createComposeRule()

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

    private fun colorCercano(actual: Color, esperado: Color): Boolean =
        abs(actual.red - esperado.red) < 0.03f &&
            abs(actual.green - esperado.green) < 0.03f &&
            abs(actual.blue - esperado.blue) < 0.03f

    @Test
    fun barraPestanasReservaSuAlturaMasMargenesYNoTapaElContenido() {
        val pestanas = listOf(
            PestanaRedact("Inicio", Icons.Rounded.Home),
            PestanaRedact("Proyectos", Icons.Rounded.Folder),
            PestanaRedact("Mas", Icons.Rounded.Settings)
        )
        lateinit var estadoLista: androidx.compose.foundation.lazy.LazyListState
        lateinit var alcance: kotlinx.coroutines.CoroutineScope
        var margenLateralPx = 0f
        var margenInferiorPx = 0f
        var altoBarraPx = 0f
        compose.setContent {
            val densidad = LocalDensity.current
            margenLateralPx = with(densidad) { BarraPestanasRedact.margenLateral.toPx() }
            margenInferiorPx = with(densidad) { BarraPestanasRedact.margenInferior.toPx() }
            altoBarraPx = with(densidad) { BarraPestanasRedact.altoBarra.toPx() }
            estadoLista = rememberLazyListState()
            alcance = rememberCoroutineScope()
            TemaRedact(oscuro = true, animaciones = false) {
                Box(Modifier.width(360.dp).height(640.dp).testTag("raiz")) {
                    AndamioRedact(
                        barraInferior = {
                            BarraPestanas(pestanas, 0, {}, desenfoque = false)
                        },
                        desenfoque = false
                    ) { relleno ->
                        LazyColumn(
                            Modifier.fillMaxSize().testTag("lista"),
                            state = estadoLista,
                            contentPadding = relleno
                        ) {
                            items(30) { indice ->
                                BasicText("Elemento $indice", Modifier.padding(16.dp))
                            }
                        }
                    }
                }
            }
        }
        compose.runOnIdle {
            alcance.launch { estadoLista.scrollBy(100_000f) }
        }
        compose.waitForIdle()

        val raiz = compose.onNodeWithTag("raiz").fetchSemanticsNode().boundsInRoot
        val contenedor = compose.onNodeWithTag("contenedorBarraPestanas").fetchSemanticsNode().boundsInRoot
        val capsula = compose.onNodeWithTag("capsulaBarraPestanas").fetchSemanticsNode().boundsInRoot
        val ultimoElemento = compose.onNodeWithText("Elemento 29").fetchSemanticsNode().boundsInRoot

        assertTrue(contenedor.height >= altoBarraPx + margenInferiorPx - 1f)
        assertTrue(capsula.left - raiz.left >= margenLateralPx - 1f)
        assertTrue(raiz.right - capsula.right >= margenLateralPx - 1f)
        assertTrue(raiz.bottom - capsula.bottom >= margenInferiorPx - 1f)
        assertTrue(
            "el ultimo elemento debe quedar por encima de la barra flotante: ultimo=$ultimoElemento contenedor=$contenedor",
            ultimoElemento.bottom <= contenedor.top + 1f
        )
    }

    @Test
    fun conEfectoCristalApagadoLosComponentesUsanRellenoOpaco() {
        var cristalActivo by mutableStateOf(false)
        val pestanas = listOf(
            PestanaRedact("Inicio", Icons.Rounded.Home),
            PestanaRedact("Proyectos", Icons.Rounded.Folder),
            PestanaRedact("Mas", Icons.Rounded.Settings)
        )
        compose.setContent {
            TemaRedact(oscuro = true, animaciones = false, cristal = cristalActivo, luces = false) {
                Box(
                    Modifier
                        .width(360.dp)
                        .height(640.dp)
                        .background(Color(0xFF1E90FF))
                ) {
                    Column(Modifier.fillMaxWidth().padding(16.dp)) {
                        Tarjeta(Modifier.testTag("tarjeta")) {
                            Box(Modifier.fillMaxWidth().height(32.dp))
                        }
                        GrupoLista(Modifier.padding(top = 8.dp).testTag("grupo")) {
                            Box(Modifier.fillMaxWidth().height(32.dp))
                        }
                        Boton(
                            "Secundario",
                            {},
                            Modifier.padding(top = 8.dp).testTag("botonSecundario"),
                            estilo = EstiloBoton.Secundario
                        )
                        ControlSegmentado(
                            listOf("Uno", "Dos"),
                            0,
                            {},
                            Modifier.padding(top = 8.dp).testTag("segmentado")
                        )
                        CampoBusqueda(
                            "",
                            {},
                            Modifier.padding(top = 8.dp).testTag("busqueda")
                        )
                    }
                    BarraPestanas(
                        pestanas,
                        0,
                        {},
                        Modifier.padding(top = 420.dp),
                        desenfoque = false
                    )
                }
            }
        }

        val celdaOpaca = PaletaRedact.Oscuro.celda
        val controlOpaco = PaletaRedact.Oscuro.celdaAlta

        val pxTarjeta = compose.onNodeWithTag("tarjeta").captureToImage().toPixelMap()
        assertTrue(colorCercano(pxTarjeta[pxTarjeta.width / 2, pxTarjeta.height / 2], celdaOpaca))

        val pxGrupo = compose.onNodeWithTag("grupo").captureToImage().toPixelMap()
        assertTrue(colorCercano(pxGrupo[pxGrupo.width / 2, pxGrupo.height / 2], celdaOpaca))

        val pxCapsula = compose.onNodeWithTag("capsulaBarraPestanas").captureToImage().toPixelMap()
        assertTrue(colorCercano(pxCapsula[pxCapsula.width - 10, pxCapsula.height / 2], celdaOpaca))

        val pxBoton = compose.onNodeWithTag("botonSecundario").captureToImage().toPixelMap()
        assertTrue(colorCercano(pxBoton[pxBoton.width - 12, pxBoton.height / 2], controlOpaco))

        val pxSegmentado = compose.onNodeWithTag("segmentado").captureToImage().toPixelMap()
        assertTrue(colorCercano(pxSegmentado[pxSegmentado.width - 12, pxSegmentado.height / 2], controlOpaco))

        val pxBusqueda = compose.onNodeWithTag("busqueda").captureToImage().toPixelMap()
        assertTrue(colorCercano(pxBusqueda[pxBusqueda.width / 2, 10], controlOpaco))

        cristalActivo = true
        compose.waitForIdle()
        val pxTarjetaCristal = compose.onNodeWithTag("tarjeta").captureToImage().toPixelMap()
        assertTrue(!colorCercano(pxTarjetaCristal[pxTarjetaCristal.width / 2, pxTarjetaCristal.height / 2], celdaOpaca))
    }

    @Test
    fun contrasteAaEnBurbujaYComponentesConOpacidadFinal() {
        val modos = listOf(
            "claro" to (PaletaRedact.para(oscuro = false, altoContraste = false) to PaletaCristal.para(oscuro = false, altoContraste = false)),
            "oscuro" to (PaletaRedact.para(oscuro = true, altoContraste = false) to PaletaCristal.para(oscuro = true, altoContraste = false)),
            "claro alto contraste" to (PaletaRedact.para(oscuro = false, altoContraste = true) to PaletaCristal.para(oscuro = false, altoContraste = true)),
            "oscuro alto contraste" to (PaletaRedact.para(oscuro = true, altoContraste = true) to PaletaCristal.para(oscuro = true, altoContraste = true))
        )
        val fallos = ArrayList<String>()

        for ((nombre, par) in modos) {
            val (colores, cristal) = par
            for (pila in combinacionesDeLuces(cristal)) {
                var fondo = colores.fondo
                for (luz in pila) {
                    fondo = luz.compositeOver(fondo)
                }
                val panel = cristal.panel.compositeOver(fondo)
                val burbuja = cristal.control.compositeOver(panel)
                val cAcento = contraste(colores.acento, burbuja)
                if (cAcento < 4.5) {
                    fallos.add("$nombre · acento sobre burbuja = ${"%.2f".format(cAcento)}")
                }
                val barraRespaldo = cristal.panel.copy(alpha = maxOf(cristal.panel.alpha, BarraPestanasRedact.ALFA_RESPALDO)).compositeOver(fondo)
                val cSecBarra = contraste(colores.textoSecundario, barraRespaldo)
                if (cSecBarra < 4.5) {
                    fallos.add("$nombre · textoSecundario sobre barra92 = ${"%.2f".format(cSecBarra)}")
                }
                if (colores.esOscuro) {
                    val segActivo = ControlSegmentadoRedact.segmentoActivoOscuro.compositeOver(cristal.control.compositeOver(fondo))
                    val cSeg = contraste(colores.texto, segActivo)
                    if (cSeg < 4.5) {
                        fallos.add("$nombre · texto sobre segmentoActivoOscuro = ${"%.2f".format(cSeg)}")
                    }
                }
            }
            if (!colores.esOscuro) {
                val fondoOscurecido = colores.velo.compositeOver(Color.Black)
                val hojaClara = cristal.panel.copy(alpha = maxOf(cristal.panel.alpha, 0.88f)).compositeOver(fondoOscurecido)
                val cHoja = contraste(colores.textoSecundario, hojaClara)
                if (cHoja < 4.5) {
                    fallos.add("$nombre · textoSecundario sobre hojaClara88 = ${"%.2f".format(cHoja)}")
                }
            }
        }
        assertTrue(fallos.joinToString("\n"), fallos.isEmpty())
    }

    @Test
    fun laPestanaActivaLlevaBurbujaYLaInactivaNo() {
        var seleccionada by mutableIntStateOf(0)
        val pestanas = listOf(
            PestanaRedact("Inicio", Icons.Rounded.Home),
            PestanaRedact("Proyectos", Icons.Rounded.Folder),
            PestanaRedact("Mas", Icons.Rounded.Settings)
        )
        compose.setContent {
            TemaRedact(oscuro = true, animaciones = false) {
                BarraPestanas(pestanas, seleccionada, { seleccionada = it }, desenfoque = false)
            }
        }

        compose.onAllNodesWithTag("burbujaPestanaActiva", useUnmergedTree = true).assertCountEquals(1)
        val burbuja0 = compose.onNodeWithTag("burbujaPestanaActiva", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val inicio = compose.onNodeWithText("Inicio", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val proyectos = compose.onNodeWithText("Proyectos", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assertTrue(inicio.left >= burbuja0.left && inicio.right <= burbuja0.right)
        assertTrue(proyectos.left >= burbuja0.right || proyectos.right <= burbuja0.left)

        compose.onNodeWithText("Proyectos").performClick()
        compose.waitForIdle()
        compose.onAllNodesWithTag("burbujaPestanaActiva", useUnmergedTree = true).assertCountEquals(1)
        val burbuja1 = compose.onNodeWithTag("burbujaPestanaActiva", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val proyectosDespues = compose.onNodeWithText("Proyectos", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val inicioDespues = compose.onNodeWithText("Inicio", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assertTrue(proyectosDespues.left >= burbuja1.left && proyectosDespues.right <= burbuja1.right)
        assertTrue(inicioDespues.right <= burbuja1.left || inicioDespues.left >= burbuja1.right)
    }

    @Test
    fun superficiesFlotantesTienenAlfaMinima092SinDesenfoqueEnClaroYOscuro() {
        assertTrue(AndamioRedactConstantes.ALFA_RESPALDO_CRISTAL >= 0.92f)
        assertTrue(MenuContextualRedact.ALFA_RESPALDO >= 0.92f)
        assertTrue(HojaInferiorRedact.ALFA_RESPALDO >= 0.92f)
        assertTrue(AlertaRedact.ALFA_RESPALDO >= 0.92f)

        var oscuro by mutableStateOf(true)
        var mostrarMenu by mutableStateOf(false)
        var mostrarHoja by mutableStateOf(false)
        var mostrarAlerta by mutableStateOf(false)
        compose.setContent {
            TemaRedact(oscuro = oscuro, animaciones = false, cristal = true, luces = false) {
                val estadoNav = rememberEstadoBarraNavegacion()
                estadoNav.colapsar()
                val fondo = if (oscuro) Color(0xFF00FF00) else Color(0xFF0000FF)
                Box(Modifier.width(360.dp).height(640.dp).testTag("escenarioPrueba")) {
                    AndamioRedact(
                        desenfoque = false,
                        barraSuperior = {
                            BarraNavegacion(
                                "Titulo",
                                modifier = Modifier.testTag("barraSuperiorPrueba"),
                                estado = estadoNav,
                                tituloGrande = false,
                                desenfoque = false
                            )
                        }
                    ) {
                        Box(Modifier.fillMaxSize().background(fondo).padding(top = 120.dp)) {
                            if (mostrarMenu) {
                                ContenidoMenuContextual(
                                    opciones = listOf(
                                        OpcionMenuContextual("Accion") {}
                                    ),
                                    alCerrar = {}
                                )
                            }
                        }
                    }
                    HojaInferior(
                        visible = mostrarHoja,
                        alCerrar = { mostrarHoja = false }
                    ) {
                        Box(Modifier.fillMaxWidth().height(160.dp))
                    }
                    Alerta(
                        visible = mostrarAlerta,
                        titulo = "Confirmar",
                        alCerrar = { mostrarAlerta = false },
                        botones = listOf(BotonAlerta("Aceptar", {}))
                    )
                }
            }
        }

        for (modoOscuro in listOf(true, false)) {
            oscuro = modoOscuro
            mostrarMenu = false
            mostrarHoja = false
            mostrarAlerta = false
            compose.waitForIdle()

            val pxBarra = compose.onNodeWithTag("barraSuperiorPrueba").captureToImage().toPixelMap()
            val cBarra = pxBarra[pxBarra.width - 12, 12]
            if (modoOscuro) {
                assertTrue("Barra oscura debe tener alfa >= 0.92: $cBarra", cBarra.green <= 0.23f)
            } else {
                assertTrue("Barra clara debe tener alfa >= 0.92: $cBarra", cBarra.red >= 0.90f)
            }

            mostrarMenu = true
            compose.waitForIdle()
            val pxMenu = compose.onNodeWithTag("menuContextualPopup").captureToImage().toPixelMap()
            val cMenu = pxMenu[pxMenu.width / 2, 6]
            if (modoOscuro) {
                assertTrue("Menu oscuro debe tener alfa >= 0.92: $cMenu", cMenu.green <= 0.23f)
            } else {
                assertTrue("Menu claro debe tener alfa >= 0.92: $cMenu", cMenu.red >= 0.90f)
            }
            mostrarMenu = false
            compose.waitForIdle()

            mostrarHoja = true
            compose.waitForIdle()
            val limitesHoja = compose.onNodeWithTag("superficieHojaInferior").fetchSemanticsNode().boundsInRoot
            val pxEscenarioHoja = compose.onNodeWithTag("escenarioPrueba").captureToImage().toPixelMap()
            val cHoja = pxEscenarioHoja[limitesHoja.left.roundToInt() + 24, limitesHoja.top.roundToInt() + 40]
            if (modoOscuro) {
                assertTrue("Hoja oscura debe tener alfa >= 0.92: $cHoja", cHoja.green <= 0.175f)
            } else {
                assertTrue("Hoja clara debe tener alfa >= 0.92: $cHoja", cHoja.red >= 0.905f)
            }
            mostrarHoja = false
            compose.waitForIdle()

            mostrarAlerta = true
            compose.waitForIdle()
            val limitesAlerta = compose.onNodeWithTag("superficieAlerta").fetchSemanticsNode().boundsInRoot
            val pxEscenarioAlerta = compose.onNodeWithTag("escenarioPrueba").captureToImage().toPixelMap()
            val cAlerta = pxEscenarioAlerta[limitesAlerta.left.roundToInt() + 28, limitesAlerta.top.roundToInt() + 10]
            if (modoOscuro) {
                assertTrue("Alerta oscura debe tener alfa >= 0.92: $cAlerta", cAlerta.green <= 0.175f)
            } else {
                assertTrue("Alerta clara debe tener alfa >= 0.92: $cAlerta", cAlerta.red >= 0.905f)
            }
        }
    }

    @Test
    fun recorteHardwareNoDejaSalirResaltadoDeEsquinasEnGrupoListaYMenuContextual() {
        var cristalActivo by mutableStateOf(true)
        compose.setContent {
            TemaRedact(oscuro = true, animaciones = false, cristal = cristalActivo, luces = false) {
                Box(Modifier.width(320.dp).height(420.dp).background(Color(0xFFFF0000))) {
                    Column(Modifier.fillMaxSize().padding(top = 16.dp)) {
                        GrupoLista {
                            Celda("Primera fila", alPulsar = {})
                            Celda("Segunda fila", separador = false, alPulsar = {})
                        }
                        ContenidoMenuContextual(
                            opciones = listOf(
                                OpcionMenuContextual("Opcion uno", separadorAntes = true) {},
                                OpcionMenuContextual("Opcion dos") {}
                            ),
                            alCerrar = {},
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }
        }

        for (activo in listOf(true, false)) {
            cristalActivo = activo
            compose.waitForIdle()
            compose.onNodeWithText("Primera fila").performTouchInput { down(center) }
            compose.mainClock.advanceTimeBy(150)
            compose.waitForIdle()

            val pxGrupo = compose.onNodeWithTag("cuerpoGrupoLista").captureToImage().toPixelMap()
            val esquinaExterior = pxGrupo[1, 1]
            val interiorResaltado = pxGrupo[pxGrupo.width / 2, 10]
            assertTrue(
                "Esquina exterior (cristal=$activo) no debe tener resaltado: $esquinaExterior",
                esquinaExterior.red > 0.95f && esquinaExterior.green < 0.05f && esquinaExterior.blue < 0.05f
            )
            assertTrue(
                "Interior resaltado (cristal=$activo) debe mostrar fondo del grupo: $interiorResaltado",
                interiorResaltado.red < 0.5f
            )
            compose.onNodeWithText("Primera fila").performTouchInput { cancel() }
            compose.waitForIdle()

            val pxMenu = compose.onNodeWithTag("menuContextualPopup").captureToImage().toPixelMap()
            val esquinaMenu = pxMenu[1, 1]
            val interiorMenu = pxMenu[pxMenu.width / 2, 10]
            assertTrue(
                "Esquina exterior del menu (cristal=$activo) debe quedar recortada: $esquinaMenu",
                esquinaMenu.red > 0.95f && esquinaMenu.green < 0.05f && esquinaMenu.blue < 0.05f
            )
            assertTrue(
                "Interior del menu (cristal=$activo) debe mostrar superficie del menu: $interiorMenu",
                interiorMenu.red < 0.5f
            )
        }
    }

    @Test
    fun botonesDeAlertaTienenAreaTactilDeAlMenos48Dp() {
        var botones by mutableStateOf(listOf(BotonAlerta("Aceptar", {})))
        var minimoPx = 0f
        compose.setContent {
            minimoPx = with(LocalDensity.current) { 48.dp.toPx() }
            TemaRedact(oscuro = true, animaciones = false) {
                Alerta(
                    visible = true,
                    titulo = "Titulo",
                    alCerrar = {},
                    botones = botones
                )
            }
        }

        fun verificarBoton(texto: String) {
            val nodo = compose.onNodeWithText(texto)
            nodo.assertHeightIsAtLeast(48.dp)
            val altoTactil = nodo.fetchSemanticsNode().touchBoundsInRoot.height
            assertTrue("Area tactil de '$texto' menor a 48 dp: $altoTactil < $minimoPx", altoTactil >= minimoPx - 0.5f)
        }

        verificarBoton("Aceptar")

        botones = listOf(
            BotonAlerta("Cancelar", {}),
            BotonAlerta("Eliminar", {}, EstiloBotonAlerta.Destructivo)
        )
        compose.waitForIdle()
        verificarBoton("Cancelar")
        verificarBoton("Eliminar")

        botones = listOf(
            BotonAlerta("Guardar", {}, EstiloBotonAlerta.Principal),
            BotonAlerta("Descartar", {}, EstiloBotonAlerta.Destructivo),
            BotonAlerta("Cancelar", {})
        )
        compose.waitForIdle()
        verificarBoton("Guardar")
        verificarBoton("Descartar")
        verificarBoton("Cancelar")
    }

    @Test
    fun tarjetasYControlSegmentadoFuncionanSinSombraYConDrawRoundRect() {
        var seleccionada by mutableIntStateOf(0)
        var oscuro by mutableStateOf(true)
        var cristalActivo by mutableStateOf(true)
        compose.setContent {
            TemaRedact(oscuro = oscuro, animaciones = false, cristal = cristalActivo) {
                Column(Modifier.width(320.dp).padding(16.dp)) {
                    Tarjeta {
                        BasicText("Contenido tarjeta")
                    }
                    TarjetaMarca {
                        BasicText("Contenido marca")
                    }
                    ControlSegmentado(
                        opciones = listOf("Maxima", "60 Hz", "Ahorro"),
                        seleccionada = seleccionada,
                        alSeleccionar = { seleccionada = it }
                    )
                }
            }
        }

        for ((o, c) in listOf(true to true, false to true, true to false, false to false)) {
            oscuro = o
            cristalActivo = c
            compose.waitForIdle()
            compose.onNodeWithText("Contenido tarjeta").assertIsDisplayed()
            compose.onNodeWithText("Contenido marca").assertIsDisplayed()
            compose.onNodeWithText("60 Hz").performClick()
            compose.waitForIdle()
            assertEquals(1, seleccionada)
            compose.onNodeWithText("Maxima").performClick()
            compose.waitForIdle()
            assertEquals(0, seleccionada)
        }
    }
}
