package pe.redactcode.aplicacion

import android.app.Application
import android.content.Context
import android.os.Build
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import pe.redactcode.aplicacion.base.PerfilDispositivo
import pe.redactcode.aplicacion.base.diseno.ColoresCristal
import pe.redactcode.aplicacion.base.diseno.FondoLuces
import pe.redactcode.aplicacion.base.diseno.FormasRedact
import pe.redactcode.aplicacion.base.diseno.NivelCristal
import pe.redactcode.aplicacion.base.diseno.PaletaCristal
import pe.redactcode.aplicacion.base.diseno.PaletaRedact
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.TemaRedact
import pe.redactcode.aplicacion.base.diseno.componentes.AndamioRedact
import pe.redactcode.aplicacion.base.diseno.componentes.BarraNavegacion
import pe.redactcode.aplicacion.base.diseno.componentes.rememberEstadoBarraNavegacion
import pe.redactcode.aplicacion.base.diseno.cristal
import pe.redactcode.aplicacion.base.diseno.perfilSoportaCristal
import pe.redactcode.aplicacion.base.diseno.resolverRellenoCristal
import pe.redactcode.aplicacion.base.preferencias.RepositorioPreferencias
import java.io.File
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MaterialCristalTest {
    @get:Rule
    val compose = createComposeRule()

    private lateinit var contexto: Context
    private lateinit var repositorio: RepositorioPreferencias

    @Before
    fun preparar() {
        contexto = ApplicationProvider.getApplicationContext()
        repositorio = RepositorioPreferencias(contexto)
        runBlocking { repositorio.restablecer() }
    }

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

    @Test
    fun contrasteAaCumpleSobrePanelYControlEnElPeorFondoEnLosCuatroModos() {
        val modos = listOf(
            "claro" to (PaletaRedact.para(oscuro = false, altoContraste = false) to PaletaCristal.para(oscuro = false, altoContraste = false)),
            "oscuro" to (PaletaRedact.para(oscuro = true, altoContraste = false) to PaletaCristal.para(oscuro = true, altoContraste = false)),
            "claro alto contraste" to (PaletaRedact.para(oscuro = false, altoContraste = true) to PaletaCristal.para(oscuro = false, altoContraste = true)),
            "oscuro alto contraste" to (PaletaRedact.para(oscuro = true, altoContraste = true) to PaletaCristal.para(oscuro = true, altoContraste = true)),
        )
        val fallos = ArrayList<String>()
        var minimo = Double.MAX_VALUE
        var detalleMinimo = ""

        for ((nombre, par) in modos) {
            val (colores, cristal) = par
            val textos = listOf("texto" to colores.texto, "textoSecundario" to colores.textoSecundario)
            val superficies = listOf(
                "panel" to cristal.panel,
                "control" to cristal.control,
                "panelRespaldo85" to cristal.panel.copy(alpha = maxOf(cristal.panel.alpha, 0.85f)),
            )
            for (pila in combinacionesDeLuces(cristal)) {
                var fondo = colores.fondo
                for (luz in pila) {
                    fondo = luz.compositeOver(fondo)
                }
                for ((nombreSup, sup) in superficies) {
                    val efectivo = sup.compositeOver(fondo)
                    for ((nombreTxt, txt) in textos) {
                        val valor = contraste(txt, efectivo)
                        if (valor < minimo) {
                            minimo = valor
                            detalleMinimo = "$nombre · $nombreTxt sobre $nombreSup"
                        }
                        if (valor < 4.5) {
                            fallos.add("$nombre · $nombreTxt sobre $nombreSup = ${"%.2f".format(valor)}")
                        }
                    }
                }
            }
        }
        println("Contraste minimo cristal: ${"%.2f".format(minimo)}:1 ($detalleMinimo)")
        assertTrue(fallos.joinToString("\n"), fallos.isEmpty())
    }

    @Test
    fun opacidadOscuraDePanelEsLaMinimaQueCumpleAaSobreElPeorFondo() {
        val colores = PaletaRedact.Oscuro
        val cristal = PaletaCristal.Oscuro
        assertTrue(cristal.panel.alpha <= 0.60f)

        fun peorContrasteSecundario(superficie: Color): Double {
            var minimo = Double.MAX_VALUE
            for (pila in combinacionesDeLuces(cristal)) {
                var fondo = colores.fondo
                for (luz in pila) {
                    fondo = luz.compositeOver(fondo)
                }
                val efectivo = superficie.compositeOver(fondo)
                val valor = contraste(colores.textoSecundario, efectivo)
                if (valor < minimo) minimo = valor
            }
            return minimo
        }

        val contrastePanel = peorContrasteSecundario(cristal.panel)
        val contrastePanelUnPuntoMenos = peorContrasteSecundario(cristal.panel.copy(alpha = cristal.panel.alpha - 0.01f))
        assertTrue("panel=${cristal.panel.alpha} contraste=$contrastePanel", contrastePanel >= 4.5)
        assertTrue("panel un punto menos debe quedar bajo 4.5: $contrastePanelUnPuntoMenos", contrastePanelUnPuntoMenos < 4.5)

        val contrasteControl = peorContrasteSecundario(cristal.control)
        val contrasteControlUnPuntoMenos = peorContrasteSecundario(cristal.control.copy(alpha = cristal.control.alpha - 0.01f))
        assertTrue("control=${cristal.control.alpha} contraste=$contrasteControl", contrasteControl >= 4.5)
        assertTrue("control un punto menos debe quedar bajo 4.5: $contrasteControlUnPuntoMenos", contrasteControlUnPuntoMenos < 4.5)
    }

    @Test
    fun conEfectoCristalApagadoORamInsuficienteUsaRellenoOpaco() {
        val colores = PaletaRedact.Oscuro
        val cristal = PaletaCristal.Oscuro
        assertEquals(
            colores.celda,
            resolverRellenoCristal(NivelCristal.Panel, cristalActivo = false, altoContraste = false, perfilSoportado = true, colores, cristal)
        )
        assertEquals(
            colores.celdaAlta,
            resolverRellenoCristal(NivelCristal.Control, cristalActivo = false, altoContraste = false, perfilSoportado = true, colores, cristal)
        )
        assertEquals(
            colores.celda,
            resolverRellenoCristal(NivelCristal.Panel, cristalActivo = true, altoContraste = false, perfilSoportado = false, colores, cristal)
        )
        assertEquals(
            colores.celda,
            resolverRellenoCristal(NivelCristal.Panel, cristalActivo = true, altoContraste = true, perfilSoportado = true, colores, cristal)
        )
        assertFalse(perfilSoportaCristal(PerfilDispositivo(1_000_000_000L, "arm64-v8a", 4096L, "12", Build.VERSION_CODES.S)))
        assertTrue(perfilSoportaCristal(PerfilDispositivo(4_000_000_000L, "arm64-v8a", 4096L, "12", Build.VERSION_CODES.S)))
    }

    @Test
    fun formasRedactAplicaRadiosDeCristal() {
        val formas = FormasRedact()
        assertEquals(26.dp, formas.celda.radio)
        assertEquals(26.dp, formas.tarjeta.radio)
        assertEquals(38.dp, formas.hoja.radio)
        assertEquals(30.dp, formas.tarjetaGrande.radio)
        assertEquals(32.dp, formas.alerta.radio)
    }

    @Test
    fun modifierCristalRenderizaOpacoCuandoEstaApagadoYTranslucidoCuandoEstaActivo() {
        var cristalActivo by mutableStateOf(false)
        compose.setContent {
            TemaRedact(oscuro = true, animaciones = false, cristal = cristalActivo, luces = true) {
                Box(Modifier.size(120.dp)) {
                    FondoLuces(Modifier.fillMaxSize())
                    Box(
                        Modifier
                            .size(80.dp)
                            .cristal(Redact.formas.tarjeta, NivelCristal.Panel)
                            .testTag("panelCristal")
                    )
                }
            }
        }

        val mapaApagado = compose.onNodeWithTag("panelCristal").captureToImage().toPixelMap()
        val pixelApagado = mapaApagado[mapaApagado.width / 2, mapaApagado.height / 2]
        val esperadoOpaco = PaletaRedact.Oscuro.celda
        assertTrue(
            "Con cristal apagado debe ser celda opaca: obtenido=$pixelApagado esperado=$esperadoOpaco",
            (abs(pixelApagado.red - esperadoOpaco.red) < 0.03f) &&
                (abs(pixelApagado.green - esperadoOpaco.green) < 0.03f) &&
                (abs(pixelApagado.blue - esperadoOpaco.blue) < 0.03f)
        )

        cristalActivo = true
        compose.waitForIdle()
        val mapaActivo = compose.onNodeWithTag("panelCristal").captureToImage().toPixelMap()
        val pixelActivo = mapaActivo[mapaActivo.width / 2, mapaActivo.height / 2]
        assertTrue(
            "Con cristal activo sobre luces debe diferir del relleno opaco: activo=$pixelActivo opaco=$esperadoOpaco",
            (abs(pixelActivo.blue - esperadoOpaco.blue) > 0.03f) ||
                (abs(pixelActivo.red - esperadoOpaco.red) > 0.03f) ||
                (abs(pixelActivo.green - esperadoOpaco.green) > 0.03f)
        )

        val archivo = File("src/main/java/pe/redactcode/aplicacion/base/diseno/MaterialCristal.kt")
            .takeIf { it.exists() }
            ?: File("aplicacion/src/main/java/pe/redactcode/aplicacion/base/diseno/MaterialCristal.kt")
        assertFalse(archivo.readText().contains("base.diseno.clasico"))
    }

    @Test
    fun preferenciasCristalYLucesValenTruePorDefectoYSeGuardanPorNombre() = runBlocking {
        val defecto = repositorio.actuales()
        assertTrue(defecto.efectoCristal)
        assertTrue(defecto.lucesFondo)

        repositorio.efectoCristal(false)
        repositorio.lucesFondo(false)
        val leido = RepositorioPreferencias(contexto).actuales()
        assertFalse(leido.efectoCristal)
        assertFalse(leido.lucesFondo)

        val repoSource = File("src/main/java/pe/redactcode/aplicacion/base/preferencias/RepositorioPreferencias.kt")
            .takeIf { it.exists() }
            ?: File("aplicacion/src/main/java/pe/redactcode/aplicacion/base/preferencias/RepositorioPreferencias.kt")
        val texto = repoSource.readText()
        assertTrue(texto.contains("\"efecto_cristal\""))
        assertTrue(texto.contains("\"luces_fondo\""))
    }

    @Test
    fun andamioConFondoLucesYCristalSeDibujaYDesplazaEnClaroYOscuro() {
        var oscuro by mutableStateOf(true)
        var cristal by mutableStateOf(true)
        var luces by mutableStateOf(true)

        compose.setContent {
            TemaRedact(oscuro = oscuro, animaciones = false, cristal = cristal, luces = luces) {
                val nav = rememberEstadoBarraNavegacion()
                AndamioRedact(
                    barraSuperior = { BarraNavegacion("Inicio", estado = nav) }
                ) { relleno ->
                    LazyColumn(
                        Modifier.fillMaxSize().testTag("listaCristal"),
                        contentPadding = relleno
                    ) {
                        items(20) { i -> BasicText("Fila $i", Modifier.padding(16.dp)) }
                    }
                }
            }
        }

        val casos = listOf(
            Triple(true, true, true),
            Triple(false, true, true),
            Triple(true, false, false),
            Triple(false, false, false),
        )
        for ((o, c, l) in casos) {
            oscuro = o
            cristal = c
            luces = l
            compose.waitForIdle()
            compose.onNodeWithTag("listaCristal").performTouchInput { swipeUp(startY = 400f, endY = 50f) }
            compose.waitForIdle()
            compose.onNodeWithText("Inicio").assertIsDisplayed()
        }
    }

    @Test
    fun fondoLucesEnOscuroNoPresentaBandasAnchas() {
        compose.setContent {
            TemaRedact(oscuro = true, animaciones = false, cristal = true, luces = true) {
                FondoLuces(Modifier.size(360.dp, 640.dp).testTag("fondoOscuroBandas"))
            }
        }
        compose.waitForIdle()
        val mapa = compose.onNodeWithTag("fondoOscuroBandas").captureToImage().toPixelMap()
        val x = mapa.width / 6
        var bandaActual = 1
        var bandaMaxima = 1
        var anterior = mapa[x, 0]
        for (y in 1 until mapa.height) {
            val actual = mapa[x, y]
            if (actual == anterior) {
                bandaActual++
                if (bandaActual > bandaMaxima) bandaMaxima = bandaActual
            } else {
                anterior = actual
                bandaActual = 1
            }
        }
        assertTrue("Banda vertical maxima esperada <= 12 px con tramado, fue $bandaMaxima", bandaMaxima <= 12)
    }
}
