package pe.redactcode.aplicacion

import android.app.Application
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import pe.redactcode.aplicacion.base.diseno.PaletaRedact
import pe.redactcode.aplicacion.base.diseno.RadiosRedact
import pe.redactcode.aplicacion.base.diseno.TemaRedact
import pe.redactcode.aplicacion.base.diseno.componentes.AndamioRedact
import pe.redactcode.aplicacion.base.diseno.componentes.BarraPestanas
import pe.redactcode.aplicacion.base.diseno.componentes.CampoTexto
import pe.redactcode.aplicacion.base.diseno.componentes.CamposRedact
import pe.redactcode.aplicacion.base.diseno.componentes.ContenidoMenuContextual
import pe.redactcode.aplicacion.base.diseno.componentes.OpcionMenuContextual
import pe.redactcode.aplicacion.base.diseno.componentes.PestanaRedact
import pe.redactcode.aplicacion.base.preferencias.RepositorioPreferencias
import pe.redactcode.aplicacion.datos.RepositorioExtensiones
import pe.redactcode.aplicacion.funcionalidades.ajustes.secciones.SeccionExtensiones
import pe.redactcode.aplicacion.funcionalidades.espacio.extensiones.ExtensionesViewModel
import pe.redactcode.aplicacion.funcionalidades.espacio.extensiones.PanelExtensiones
import pe.redactcode.nucleo.extensiones.ClienteOpenVsx
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sqrt

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "w390dp-h844dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DetallesVisualesTest {
    @get:Rule
    val compose = createComposeRule()

    private fun colorCercano(actual: Color, esperado: Color, tolerancia: Float = 0.04f): Boolean =
        abs(actual.red - esperado.red) < tolerancia &&
            abs(actual.green - esperado.green) < tolerancia &&
            abs(actual.blue - esperado.blue) < tolerancia

    private fun crearExtensionesVm(): ExtensionesViewModel {
        val contexto = ApplicationProvider.getApplicationContext<Context>()
        val preferencias = RepositorioPreferencias(contexto)
        runBlocking { preferencias.restablecer() }
        val repositorio = RepositorioExtensiones(contexto, preferencias)
        return ExtensionesViewModel(repositorio, preferencias, ClienteOpenVsx())
    }

    private fun verificarEsquinasFuera(
        etiqueta: String,
        mapa: PixelMap,
        fondo: Color,
        radioPx: Float,
        xIni: Int = 0,
        yIni: Int = 0,
        ancho: Int = mapa.width,
        alto: Int = mapa.height
    ) {
        val radioEfectivo = radioPx.coerceIn(2f, minOf(ancho, alto) / 2f)
        val desfaseCurva = (radioEfectivo * 0.21f).roundToInt().coerceAtLeast(2)
        val puntos = listOf(
            "sup-izq-borde" to (xIni + 1 to yIni + 1),
            "sup-der-borde" to (xIni + ancho - 2 to yIni + 1),
            "inf-izq-borde" to (xIni + 1 to yIni + alto - 2),
            "inf-der-borde" to (xIni + ancho - 2 to yIni + alto - 2),
            "sup-izq-curva" to (xIni + desfaseCurva to yIni + desfaseCurva),
            "sup-der-curva" to (xIni + ancho - 1 - desfaseCurva to yIni + desfaseCurva),
            "inf-izq-curva" to (xIni + desfaseCurva to yIni + alto - 1 - desfaseCurva),
            "inf-der-curva" to (xIni + ancho - 1 - desfaseCurva to yIni + alto - 1 - desfaseCurva)
        )
        for ((nombre, pt) in puntos) {
            val px = mapa[pt.first, pt.second]
            assertTrue(
                "$etiqueta ($nombre=${pt.first},${pt.second}): esperado fondo $fondo, obtenido $px",
                colorCercano(px, fondo)
            )
        }
    }

    private fun verificarBordeEnCurva45Grados(
        etiqueta: String,
        mapa: PixelMap,
        colorBorde: Color,
        radioPx: Float,
        grosorBordePx: Float,
        xIni: Int = 0,
        yIni: Int = 0,
        ancho: Int = mapa.width,
        alto: Int = mapa.height
    ) {
        val radioEfectivo = radioPx.coerceIn(2f, minOf(ancho, alto) / 2f)
        val radioCentro = (radioEfectivo - grosorBordePx / 2f).coerceAtLeast(1f)
        val desfase = (radioEfectivo - radioCentro / sqrt(2f)).roundToInt()
        val puntos = listOf(
            "curva-sup-izq" to (xIni + desfase to yIni + desfase),
            "curva-sup-der" to (xIni + ancho - 1 - desfase to yIni + desfase),
            "curva-inf-izq" to (xIni + desfase to yIni + alto - 1 - desfase),
            "curva-inf-der" to (xIni + ancho - 1 - desfase to yIni + alto - 1 - desfase)
        )
        for ((nombre, pt) in puntos) {
            var encontrado = false
            var mejorPixel = mapa[pt.first, pt.second]
            for (dx in -1..1) {
                for (dy in -1..1) {
                    val x = (pt.first + dx).coerceIn(xIni, xIni + ancho - 1)
                    val y = (pt.second + dy).coerceIn(yIni, yIni + alto - 1)
                    val px = mapa[x, y]
                    if (colorCercano(px, colorBorde, tolerancia = 0.13f)) {
                        encontrado = true
                        mejorPixel = px
                    }
                }
            }
            assertTrue(
                "$etiqueta ($nombre=${pt.first},${pt.second}): esperado borde $colorBorde, obtenido $mejorPixel",
                encontrado
            )
        }
    }

    @Test
    fun seccionExtensionesNoPintaFondoOpacoYPanalPorDefectoSiLoPinta() {
        val vm = crearExtensionesVm()
        val colorTestigo = Color(0xFFFF00FF)
        var usarSeccion by mutableStateOf(true)

        compose.setContent {
            TemaRedact(oscuro = true, animaciones = false, luces = false) {
                Box(
                    Modifier
                        .width(360.dp)
                        .height(640.dp)
                        .background(colorTestigo)
                        .testTag("escenarioExtensiones")
                ) {
                    if (usarSeccion) {
                        SeccionExtensiones(relleno = PaddingValues(), vm = vm)
                    } else {
                        PanelExtensiones(vm = vm)
                    }
                }
            }
        }

        compose.waitForIdle()
        val mapaSeccion = compose.onNodeWithTag("escenarioExtensiones").captureToImage().toPixelMap()
        val pxEsquinaSup = mapaSeccion[4, 4]
        val pxEsquinaInf = mapaSeccion[mapaSeccion.width - 4, mapaSeccion.height - 4]
        assertTrue("SeccionExtensiones debe dejar ver el fondo superior: $pxEsquinaSup", colorCercano(pxEsquinaSup, colorTestigo))
        assertTrue("SeccionExtensiones debe dejar ver el fondo inferior: $pxEsquinaInf", colorCercano(pxEsquinaInf, colorTestigo))

        usarSeccion = false
        compose.waitForIdle()
        val fondoTema = PaletaRedact.Oscuro.fondo
        val mapaPanel = compose.onNodeWithTag("escenarioExtensiones").captureToImage().toPixelMap()
        val pxPanelSup = mapaPanel[4, 4]
        val pxPanelInf = mapaPanel[mapaPanel.width - 4, mapaPanel.height - 4]
        assertFalse("PanelExtensiones por defecto no debe dejar ver el testigo superior", colorCercano(pxPanelSup, colorTestigo))
        assertTrue("PanelExtensiones por defecto debe pintar fondo del tema: $pxPanelSup", colorCercano(pxPanelSup, fondoTema))
        assertTrue("PanelExtensiones por defecto debe pintar fondo del tema abajo: $pxPanelInf", colorCercano(pxPanelInf, fondoTema))
    }

    @Test
    fun seccionExtensionesEnAndamioDejaVerElFondoDeLuces() {
        val vm = crearExtensionesVm()

        compose.setContent {
            TemaRedact(oscuro = true, animaciones = false, luces = true) {
                Box(
                    Modifier
                        .width(360.dp)
                        .height(640.dp)
                        .testTag("andamioExtensiones")
                ) {
                    AndamioRedact(desenfoque = false) { relleno ->
                        SeccionExtensiones(relleno = relleno, vm = vm)
                    }
                }
            }
        }

        compose.waitForIdle()
        val mapa = compose.onNodeWithTag("andamioExtensiones").captureToImage().toPixelMap()
        val pxLuz = mapa[4, 4]
        val fondoOscuro = PaletaRedact.Oscuro.fondo
        assertTrue(
            "SeccionExtensiones en AndamioRedact debe mostrar luz azul del fondo: $pxLuz frente a $fondoOscuro",
            pxLuz.blue > fondoOscuro.blue + 0.05f
        )
    }

    @Test
    fun campoConErrorBarraPestanasYMenuContextualCoincidenContornoYRellenoSinCristal() {
        var oscuro by mutableStateOf(true)
        var multilinea by mutableStateOf(false)
        var radioMultilineaPx = 60f
        var radioMenuPx = 66f
        var grosorErrorPx = 3f
        var grosorSeparadorPx = 3f

        val pestanas = listOf(
            PestanaRedact("Inicio", Icons.Rounded.Home),
            PestanaRedact("Proyectos", Icons.Rounded.Folder),
            PestanaRedact("Mas", Icons.Rounded.Settings)
        )

        compose.setContent {
            val densidad = LocalDensity.current
            radioMultilineaPx = with(densidad) { CamposRedact.radioMultilinea.toPx() }
            radioMenuPx = with(densidad) { RadiosRedact.tarjeta.toPx() }
            grosorErrorPx = with(densidad) { CamposRedact.grosorError.toPx() }
            grosorSeparadorPx = with(densidad) { 1.dp.toPx() }

            val colores = PaletaRedact.para(oscuro = oscuro, altoContraste = false)
            TemaRedact(oscuro = oscuro, animaciones = false, cristal = false, luces = false) {
                Column(
                    Modifier
                        .width(360.dp)
                        .testTag("escenarioBordes")
                        .background(colores.fondo)
                        .padding(16.dp)
                ) {
                    CampoTexto(
                        valor = "texto",
                        alCambiar = {},
                        error = "Campo obligatorio",
                        multilinea = multilinea
                    )
                    ContenidoMenuContextual(
                        opciones = listOf(
                            OpcionMenuContextual("Abrir") {},
                            OpcionMenuContextual("Renombrar") {}
                        ),
                        alCerrar = {},
                        modifier = Modifier.padding(top = 12.dp)
                    )
                    BarraPestanas(
                        pestanas = pestanas,
                        seleccionada = 1,
                        alSeleccionar = {},
                        modifier = Modifier.padding(top = 12.dp),
                        desenfoque = false
                    )
                }
            }
        }

        for (modoOscuro in listOf(true, false)) {
            oscuro = modoOscuro
            val colores = PaletaRedact.para(oscuro = modoOscuro, altoContraste = false)
            val etiquetaModo = if (modoOscuro) "oscuro" else "claro"

            for (esMultilinea in listOf(false, true)) {
                multilinea = esMultilinea
                compose.waitForIdle()

                val limitesCampo = compose.onNode(hasSetTextAction()).fetchSemanticsNode().boundsInRoot
                val xIni = limitesCampo.left.roundToInt()
                val yIni = limitesCampo.top.roundToInt()
                val ancho = limitesCampo.width.roundToInt()
                val alto = limitesCampo.height.roundToInt()
                val radioCampo = if (esMultilinea) radioMultilineaPx else alto / 2f
                val mapa = compose.onNodeWithTag("escenarioBordes").captureToImage().toPixelMap()
                val etiqueta = "CampoTexto(multilinea=$esMultilinea) $etiquetaModo"

                verificarEsquinasFuera(etiqueta, mapa, colores.fondo, radioCampo, xIni, yIni, ancho, alto)
                verificarBordeEnCurva45Grados(etiqueta, mapa, colores.error, radioCampo, grosorErrorPx, xIni, yIni, ancho, alto)

                val interior = mapa[xIni + ancho - (grosorErrorPx.roundToInt() + 4), yIni + alto / 2]
                assertTrue("$etiqueta interior: esperado ${colores.celdaAlta}, obtenido $interior", colorCercano(interior, colores.celdaAlta))
            }

            val mapaMenu = compose.onNodeWithTag("menuContextualPopup").captureToImage().toPixelMap()
            val etiquetaMenu = "MenuContextual $etiquetaModo"
            verificarEsquinasFuera(etiquetaMenu, mapaMenu, colores.fondo, radioMenuPx)
            verificarBordeEnCurva45Grados(etiquetaMenu, mapaMenu, colores.separador, radioMenuPx, grosorSeparadorPx)

            val mapaCapsula = compose.onNodeWithTag("capsulaBarraPestanas").captureToImage().toPixelMap()
            val radioCapsula = mapaCapsula.height / 2f
            val etiquetaBarra = "BarraPestanas $etiquetaModo"
            verificarEsquinasFuera(etiquetaBarra, mapaCapsula, colores.fondo, radioCapsula)
            verificarBordeEnCurva45Grados(etiquetaBarra, mapaCapsula, colores.separador, radioCapsula, grosorSeparadorPx)

            val limitesBurbuja = compose.onNodeWithTag("burbujaPestanaActiva", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
            val limitesCapsula = compose.onNodeWithTag("capsulaBarraPestanas").fetchSemanticsNode().boundsInRoot
            val bxIni = (limitesBurbuja.left - limitesCapsula.left).roundToInt()
            val byIni = (limitesBurbuja.top - limitesCapsula.top).roundToInt()
            val bancho = limitesBurbuja.width.roundToInt()
            val balto = limitesBurbuja.height.roundToInt()
            verificarEsquinasFuera(
                "BurbujaPestanaActiva $etiquetaModo",
                mapaCapsula,
                colores.celda,
                balto / 2f,
                bxIni,
                byIni,
                bancho,
                balto
            )
            val interiorBurbuja = mapaCapsula[bxIni + bancho - 8, byIni + balto / 2]
            assertTrue(
                "BurbujaPestanaActiva $etiquetaModo interior: esperado ${colores.celdaAlta}, obtenido $interiorBurbuja",
                colorCercano(interiorBurbuja, colores.celdaAlta)
            )
        }
    }
}
