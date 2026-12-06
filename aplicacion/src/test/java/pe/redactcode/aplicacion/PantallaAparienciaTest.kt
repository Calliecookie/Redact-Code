package pe.redactcode.aplicacion

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.os.Looper
import android.util.Base64
import androidx.compose.animation.core.SnapSpec
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasScrollToKeyAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import pe.redactcode.aplicacion.base.archivos.GestorArchivos
import pe.redactcode.aplicacion.base.base_datos.BaseDatosRedactCode
import pe.redactcode.aplicacion.base.diseno.ColoresCristal
import pe.redactcode.aplicacion.base.diseno.ColoresRedact
import pe.redactcode.aplicacion.base.diseno.FondoLuces
import pe.redactcode.aplicacion.base.diseno.MovimientoRedact
import pe.redactcode.aplicacion.base.diseno.PaletaCristal
import pe.redactcode.aplicacion.base.diseno.PaletaRedact
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.TemaRedact
import pe.redactcode.aplicacion.base.diseno.componentes.Tarjeta
import pe.redactcode.aplicacion.base.diseno.pulsable
import pe.redactcode.aplicacion.base.ejecucion.MotorJavaScriptCompuesto
import pe.redactcode.aplicacion.base.ejecucion.MotorJavaScriptSandbox
import pe.redactcode.aplicacion.base.ejecucion.PuentePython
import pe.redactcode.aplicacion.base.preferencias.FrecuenciaPantalla
import pe.redactcode.aplicacion.base.preferencias.ModoTema
import pe.redactcode.aplicacion.base.preferencias.PreferenciasUsuario
import pe.redactcode.aplicacion.base.preferencias.RepositorioPreferencias
import pe.redactcode.aplicacion.base.seguridad.AlmacenCredenciales
import pe.redactcode.aplicacion.base.seguridad.AutenticadorBiometrico
import pe.redactcode.aplicacion.base.seguridad.CifradorKeystore
import pe.redactcode.aplicacion.base.seguridad.GestorPin
import pe.redactcode.aplicacion.datos.GestorCopiasSeguridad
import pe.redactcode.aplicacion.datos.RepositorioActividad
import pe.redactcode.aplicacion.datos.RepositorioExtensiones
import pe.redactcode.aplicacion.datos.RepositorioFragmentos
import pe.redactcode.aplicacion.datos.RepositorioGitHub
import pe.redactcode.aplicacion.datos.RepositorioPerfil
import pe.redactcode.aplicacion.datos.RepositorioProyectos
import pe.redactcode.aplicacion.datos.ServicioCodigo
import pe.redactcode.aplicacion.datos.asistente.ProveedorAsistenteAnthropic
import pe.redactcode.aplicacion.funcionalidades.ajustes.AjustesViewModel
import pe.redactcode.aplicacion.funcionalidades.ajustes.PantallaAjustes
import pe.redactcode.aplicacion.funcionalidades.ajustes.apariencia.PantallaApariencia
import pe.redactcode.aplicacion.funcionalidades.terminal.ServicioPuenteTerminal
import pe.redactcode.nucleo.github.ClienteGitHub
import pe.redactcode.nucleo.javascript.MotorRhino
import pe.redactcode.nucleo.javascript.ServicioJavaScript
import java.io.File
import java.io.FileOutputStream
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

private class CifradorPruebaApariencia : CifradorKeystore() {
    private val clave = SecretKeySpec(ByteArray(32) { (it + 11).toByte() }, "AES")
    private val transformacion = "AES/GCM/NoPadding"

    override fun cifrar(texto: String): String {
        val cifrador = Cipher.getInstance(transformacion)
        cifrador.init(Cipher.ENCRYPT_MODE, clave)
        val datos = cifrador.doFinal(texto.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(cifrador.iv + datos, Base64.NO_WRAP)
    }

    override fun descifrar(cifrado: String): String {
        val bytes = Base64.decode(cifrado, Base64.NO_WRAP)
        val vector = bytes.copyOfRange(0, 12)
        val datos = bytes.copyOfRange(12, bytes.size)
        val cifrador = Cipher.getInstance(transformacion)
        cifrador.init(Cipher.DECRYPT_MODE, clave, GCMParameterSpec(128, vector))
        return String(cifrador.doFinal(datos), Charsets.UTF_8)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "w400dp-h900dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PantallaAparienciaTest {
    @get:Rule
    val compose = createComposeRule()

    private lateinit var contexto: Context
    private lateinit var bd: BaseDatosRedactCode
    private lateinit var archivos: GestorArchivos
    private lateinit var preferencias: RepositorioPreferencias
    private lateinit var almacen: AlmacenCredenciales
    private lateinit var motor: MotorJavaScriptCompuesto

    @Before
    fun preparar() {
        contexto = ApplicationProvider.getApplicationContext()
        bd = Room.inMemoryDatabaseBuilder(contexto, BaseDatosRedactCode::class.java).allowMainThreadQueries().build()
        archivos = GestorArchivos(contexto).apply { raiz.deleteRecursively(); raiz.mkdirs() }
        preferencias = RepositorioPreferencias(contexto)
        almacen = AlmacenCredenciales(contexto, CifradorPruebaApariencia())
        motor = MotorJavaScriptCompuesto(MotorJavaScriptSandbox(contexto), MotorRhino())
        runBlocking {
            preferencias.restablecer()
            almacen.eliminarTodo()
        }
    }

    @After
    fun cerrar() {
        motor.cerrar()
        bd.close()
        archivos.raiz.deleteRecursively()
    }

    private fun crearAjustesViewModel(): AjustesViewModel {
        val proyectos = RepositorioProyectos(bd.proyectoDao(), bd.archivoDao(), archivos)
        val actividad = RepositorioActividad(bd.actividadDao())
        val fragmentos = RepositorioFragmentos(bd.fragmentoDao(), actividad)
        val perfiles = RepositorioPerfil(bd.perfilDao())
        val copias = GestorCopiasSeguridad(contexto, bd.proyectoDao(), bd.fragmentoDao(), archivos, proyectos, fragmentos)
        val servicio = ServicioCodigo(PuentePython(contexto), ServicioJavaScript(motor, motor), ProveedorAsistenteAnthropic(almacen, preferencias))
        val extensiones = RepositorioExtensiones(contexto, preferencias)
        val clienteGitHub = ClienteGitHub({ null })
        val repoGitHub = RepositorioGitHub(clienteGitHub, almacen, proyectos)
        val puenteTerminal = ServicioPuenteTerminal(contexto, servicio, preferencias, clienteGitHub, repoGitHub)
        return AjustesViewModel(
            contexto, preferencias, perfiles, GestorPin(almacen), AutenticadorBiometrico(contexto),
            almacen, copias, bd, archivos, servicio, extensiones, puenteTerminal
        )
    }

    private fun esperarHasta(tiempoMs: Long = 5_000, condicion: () -> Boolean) {
        compose.waitUntil(tiempoMs) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            condicion()
        }
        compose.waitForIdle()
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

    private fun archivoFuente(rutaRelativa: String): File =
        File("src/main/java/pe/redactcode/aplicacion/$rutaRelativa").takeIf { it.exists() }
            ?: File("aplicacion/src/main/java/pe/redactcode/aplicacion/$rutaRelativa")

    private fun carpetaCapturas(): File {
        val raizModulo = if (File("src/main").exists()) File(".") else File("aplicacion")
        return File(raizModulo, "build/capturas-t52").apply { mkdirs() }
    }

    private fun guardarPng(etiquetaNodo: String, nombreArchivo: String) {
        val mapa = compose.onNodeWithTag(etiquetaNodo).captureToImage().asAndroidBitmap()
        val destino = File(carpetaCapturas(), nombreArchivo)
        FileOutputStream(destino).use { salida ->
            assertTrue(mapa.compress(Bitmap.CompressFormat.PNG, 100, salida))
        }
        assertTrue(destino.exists() && destino.length() > 0L)
    }

    private fun textoSinCortesHorizontales(texto: String, etiquetaRaiz: String = "raizApariencia") {
        val nodos = compose.onAllNodesWithText(texto, useUnmergedTree = true).fetchSemanticsNodes()
        assertTrue("No se encontro '$texto'", nodos.isNotEmpty())
        val limitesRaiz = compose.onNodeWithTag(etiquetaRaiz).fetchSemanticsNode().boundsInRoot
        nodos.forEach { nodo ->
            val limitesTexto = nodo.boundsInRoot
            assertTrue(
                "Texto '$texto' cortado a la izquierda: $limitesTexto fuera de $limitesRaiz",
                limitesTexto.left >= limitesRaiz.left - 1f
            )
            assertTrue(
                "Texto '$texto' cortado a la derecha: $limitesTexto fuera de $limitesRaiz",
                limitesTexto.right <= limitesRaiz.right + 1f
            )
        }
    }

    @Test
    fun cadaInterruptorYOpcionGuardaSuPreferencia() {
        compose.setContent {
            val prefs by preferencias.preferencias.collectAsStateWithLifecycle(initialValue = PreferenciasUsuario())
            val alcance = rememberCoroutineScope()
            TemaRedact(oscuro = true, animaciones = false) {
                PantallaApariencia(
                    preferencias = prefs,
                    alCambiar = { bloque -> alcance.launch { preferencias.bloque() } },
                    alVolver = {}
                )
            }
        }
        compose.waitForIdle()

        compose.onNodeWithContentDescription("Tema Claro").performClick()
        esperarHasta { runBlocking { preferencias.actuales().modoTema == ModoTema.CLARO } }
        compose.onNodeWithContentDescription("Tema Automático").performClick()
        esperarHasta { runBlocking { preferencias.actuales().modoTema == ModoTema.SISTEMA } }
        compose.onNodeWithContentDescription("Tema Oscuro").performClick()
        esperarHasta { runBlocking { preferencias.actuales().modoTema == ModoTema.OSCURO } }

        compose.onNodeWithContentDescription("Efecto cristal").performScrollTo().performClick()
        esperarHasta { runBlocking { !preferencias.actuales().efectoCristal } }

        compose.onNodeWithContentDescription("Luces de fondo").performScrollTo().performClick()
        esperarHasta { runBlocking { !preferencias.actuales().lucesFondo } }

        compose.onNodeWithContentDescription("Animaciones").performScrollTo().performClick()
        esperarHasta { runBlocking { !preferencias.actuales().animaciones } }

        compose.onNodeWithContentDescription("Reducir movimiento").performScrollTo().performClick()
        esperarHasta { runBlocking { preferencias.actuales().reducirMovimiento } }

        compose.onNodeWithContentDescription("Vibración en la interfaz").performScrollTo().performClick()
        esperarHasta { runBlocking { !preferencias.actuales().vibracionInterfaz } }

        compose.onNodeWithText("60 Hz").performScrollTo().performClick()
        esperarHasta { runBlocking { preferencias.actuales().frecuenciaPantalla == FrecuenciaPantalla.SESENTA } }
        compose.onNodeWithText("Ahorro").performScrollTo().performClick()
        esperarHasta { runBlocking { preferencias.actuales().frecuenciaPantalla == FrecuenciaPantalla.AHORRO } }
        compose.onNodeWithText("Máxima").performScrollTo().performClick()
        esperarHasta { runBlocking { preferencias.actuales().frecuenciaPantalla == FrecuenciaPantalla.MAXIMA } }

        compose.onNodeWithContentDescription("Mostrar ruta de navegación").performScrollTo().performClick()
        esperarHasta { runBlocking { !preferencias.actuales().mostrarMigas } }

        compose.onNodeWithContentDescription("Mostrar barra de estado").performScrollTo().performClick()
        esperarHasta { runBlocking { !preferencias.actuales().mostrarBarraEstado } }

        compose.onNodeWithContentDescription("Barra de símbolos").performScrollTo().performClick()
        esperarHasta { runBlocking { !preferencias.actuales().barraSimbolos } }

        compose.onNodeWithContentDescription("Alto contraste").performScrollTo().performClick()
        esperarHasta { runBlocking { preferencias.actuales().altoContraste } }

        val final = runBlocking { RepositorioPreferencias(contexto).actuales() }
        assertEquals(ModoTema.OSCURO, final.modoTema)
        assertFalse(final.efectoCristal)
        assertFalse(final.lucesFondo)
        assertFalse(final.animaciones)
        assertTrue(final.reducirMovimiento)
        assertFalse(final.vibracionInterfaz)
        assertEquals(FrecuenciaPantalla.MAXIMA, final.frecuenciaPantalla)
        assertFalse(final.mostrarMigas)
        assertFalse(final.mostrarBarraEstado)
        assertFalse(final.barraSimbolos)
        assertTrue(final.altoContraste)
    }

    @Test
    fun titulosYDescripcionesSeMuestranEnOscuroYCumplenContrasteAA() {
        val variantes = listOf(
            "claro" to (PaletaRedact.para(oscuro = false, altoContraste = false) to PaletaCristal.para(oscuro = false, altoContraste = false)),
            "oscuro" to (PaletaRedact.para(oscuro = true, altoContraste = false) to PaletaCristal.para(oscuro = true, altoContraste = false)),
            "claro alto contraste" to (PaletaRedact.para(oscuro = false, altoContraste = true) to PaletaCristal.para(oscuro = false, altoContraste = true)),
            "oscuro alto contraste" to (PaletaRedact.para(oscuro = true, altoContraste = true) to PaletaCristal.para(oscuro = true, altoContraste = true))
        )
        for ((nombre, par) in variantes) {
            val (colores, cristal) = par
            listOf(colores.fondo, colores.celda).forEach { base ->
                assertTrue("texto sobre base en $nombre", contraste(colores.texto, base) >= 4.5)
                assertTrue("textoSecundario sobre base en $nombre", contraste(colores.textoSecundario, base) >= 4.5)
                assertTrue("acento sobre base en $nombre", contraste(colores.acento, base) >= 4.5)
            }
            for (pila in combinacionesDeLuces(cristal)) {
                var fondo = colores.fondo
                for (luz in pila) fondo = luz.compositeOver(fondo)
                val panel = cristal.panel.compositeOver(fondo)
                val control = cristal.control.compositeOver(fondo)
                listOf(panel, control).forEach { superficie ->
                    assertTrue("texto en $nombre", contraste(colores.texto, superficie) >= 4.5)
                    assertTrue("textoSecundario en $nombre", contraste(colores.textoSecundario, superficie) >= 4.5)
                }
            }
        }

        compose.setContent {
            TemaRedact(oscuro = true, animaciones = false) {
                PantallaApariencia(
                    preferencias = PreferenciasUsuario(),
                    alCambiar = {},
                    alVolver = {}
                )
            }
        }
        compose.waitForIdle()
        compose.onNodeWithText("Apariencia").assertIsDisplayed()
        compose.onNodeWithText("Ajustes").assertIsDisplayed()
        listOf(
            "TEMA",
            "Claro",
            "Oscuro",
            "Automático"
        ).forEach { compose.onNodeWithText(it).performScrollTo().assertIsDisplayed() }

        compose.onNode(hasScrollToKeyAction()).performScrollToKey("efectos_apariencia")
        compose.waitForIdle()
        listOf(
            "EFECTOS",
            "Efecto cristal",
            "Superficies translúcidas con borde de luz",
            "Luces de fondo"
        ).forEach { compose.onNodeWithText(it).performScrollTo().assertIsDisplayed() }

        compose.onNode(hasScrollToKeyAction()).performScrollToKey("movimiento_apariencia")
        compose.waitForIdle()
        listOf(
            "MOVIMIENTO",
            "Animaciones",
            "Reducir movimiento",
            "Vibración en la interfaz"
        ).forEach { compose.onNodeWithText(it).performScrollTo().assertIsDisplayed() }

        compose.onNode(hasScrollToKeyAction()).performScrollToKey("frecuencia_apariencia")
        compose.waitForIdle()
        listOf(
            "FRECUENCIA DE PANTALLA",
            "Máxima",
            "60 Hz",
            "Ahorro"
        ).forEach { compose.onNodeWithText(it).performScrollTo().assertIsDisplayed() }

        compose.onNode(hasScrollToKeyAction()).performScrollToKey("interfaz_apariencia")
        compose.waitForIdle()
        listOf(
            "INTERFAZ",
            "Mostrar ruta de navegación",
            "Mostrar barra de estado",
            "Barra de símbolos",
            "Alto contraste",
            "Temas del editor adicionales se instalan en Extensiones (se leen temas de paquetes de VS Code)."
        ).forEach { compose.onNodeWithText(it).performScrollTo().assertIsDisplayed() }
    }

    @Test
    @Config(qualifiers = "w390dp-h844dp")
    fun enTelefonoPantallaAjustesAbreAparienciaComoPantallaCompletaConCabecera() {
        val vm = crearAjustesViewModel()
        compose.setContent {
            TemaRedact(oscuro = true, animaciones = false) {
                PantallaAjustes(alAbrirGitHub = {}, alReiniciar = {}, vm = vm)
            }
        }
        compose.waitForIdle()
        compose.onNodeWithText("Apariencia").performScrollTo().performClick()
        compose.waitForIdle()

        compose.onNodeWithContentDescription("Volver a Ajustes").assertIsDisplayed()
        compose.onNodeWithText("Apariencia").assertIsDisplayed()
        compose.onNodeWithText("Efecto cristal").performScrollTo().assertIsDisplayed()
        assertTrue(compose.onAllNodesWithText("Privacidad y seguridad").fetchSemanticsNodes().isEmpty())

        compose.onNodeWithContentDescription("Volver a Ajustes").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Privacidad y seguridad").performScrollTo().assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w900dp-h844dp")
    fun enAnchoPantallaAparienciaSeMuestraDentroDelPanelDerecho() {
        val vm = crearAjustesViewModel()
        compose.setContent {
            TemaRedact(oscuro = true, animaciones = false) {
                PantallaAjustes(alAbrirGitHub = {}, alReiniciar = {}, vm = vm)
            }
        }
        compose.waitForIdle()
        compose.onNodeWithText("Apariencia").performScrollTo().performClick()
        compose.waitForIdle()

        assertTrue(compose.onAllNodesWithContentDescription("Volver a Ajustes").fetchSemanticsNodes().isEmpty())
        val limiteIzquierdoPanel = compose.onNodeWithText("Privacidad y seguridad").fetchSemanticsNode().boundsInRoot.right
        val limitesEfectoCristal = compose.onNodeWithText("Efecto cristal").performScrollTo().fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Efecto cristal debe quedar en el panel derecho: $limitesEfectoCristal, fin izquierdo=$limiteIzquierdoPanel",
            limitesEfectoCristal.left > limiteIzquierdoPanel
        )
        compose.onNodeWithText("Reducir movimiento").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Vibración en la interfaz").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun pantallaAparienciaNoImportaDisenoClasicoNiMaterial3() {
        listOf(
            "funcionalidades/ajustes/apariencia/PantallaApariencia.kt",
            "funcionalidades/ajustes/secciones/SeccionApariencia.kt"
        ).forEach { ruta ->
            val texto = archivoFuente(ruta).readText()
            assertFalse("$ruta importa clasico", texto.contains("base.diseno.clasico"))
            assertFalse("$ruta importa material3", texto.contains("androidx.compose.material3"))
        }
    }

    @Test
    fun textoAl200PorCientoNoSeCortaYObjetivosCumplen48Dp() {
        compose.setContent {
            val densidad = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(densidad.density, 2f)) {
                TemaRedact(oscuro = true, animaciones = false) {
                    Box(Modifier.width(360.dp).height(800.dp).testTag("raizApariencia")) {
                        PantallaApariencia(
                            preferencias = PreferenciasUsuario(),
                            alCambiar = {},
                            alVolver = {}
                        )
                    }
                }
            }
        }
        compose.waitForIdle()

        compose.onNodeWithContentDescription("Volver a Ajustes").assertHeightIsAtLeast(48.dp)
        compose.onNodeWithContentDescription("Tema Claro").assertHeightIsAtLeast(48.dp)
        listOf("Claro", "Oscuro", "Automático").forEach {
            compose.onNodeWithText(it).performScrollTo()
            textoSinCortesHorizontales(it)
        }

        compose.onNode(hasScrollToKeyAction()).performScrollToKey("efectos_apariencia")
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Efecto cristal").performScrollTo().assertHeightIsAtLeast(48.dp)
        listOf("Efecto cristal", "Luces de fondo").forEach {
            compose.onNodeWithText(it).performScrollTo()
            textoSinCortesHorizontales(it)
        }

        compose.onNode(hasScrollToKeyAction()).performScrollToKey("movimiento_apariencia")
        compose.waitForIdle()
        listOf("Animaciones", "Reducir movimiento", "Vibración en la interfaz").forEach {
            compose.onNodeWithText(it).performScrollTo()
            textoSinCortesHorizontales(it)
        }

        compose.onNode(hasScrollToKeyAction()).performScrollToKey("frecuencia_apariencia")
        compose.waitForIdle()
        compose.onNodeWithText("60 Hz").performScrollTo().assertHeightIsAtLeast(48.dp)
        listOf("Máxima", "60 Hz", "Ahorro").forEach {
            compose.onNodeWithText(it).performScrollTo()
            textoSinCortesHorizontales(it)
        }

        compose.onNode(hasScrollToKeyAction()).performScrollToKey("interfaz_apariencia")
        compose.waitForIdle()
        listOf(
            "Mostrar ruta de navegación",
            "Mostrar barra de estado",
            "Barra de símbolos",
            "Alto contraste"
        ).forEach {
            compose.onNodeWithText(it).performScrollTo()
            textoSinCortesHorizontales(it)
        }
    }

    @Test
    @Config(qualifiers = "w390dp-h844dp")
    fun generaCapturasTelefonoOscuroYClaro() {
        var oscuroActual by mutableStateOf(true)
        compose.setContent {
            TemaRedact(oscuro = oscuroActual, animaciones = false) {
                Box(Modifier.width(390.dp).height(844.dp).testTag("capturaApariencia")) {
                    PantallaApariencia(
                        preferencias = PreferenciasUsuario(
                            modoTema = if (oscuroActual) ModoTema.OSCURO else ModoTema.CLARO
                        ),
                        alCambiar = {},
                        alVolver = {}
                    )
                }
            }
        }
        compose.waitForIdle()
        guardarPng("capturaApariencia", "apariencia_oscuro_390dp.png")

        oscuroActual = false
        compose.waitForIdle()
        guardarPng("capturaApariencia", "apariencia_claro_390dp.png")
    }

    @Test
    @Config(qualifiers = "w900dp-h844dp")
    fun generaCapturasAnchoOscuroYClaro() {
        val vm = crearAjustesViewModel()
        var oscuroActual by mutableStateOf(true)
        compose.setContent {
            TemaRedact(oscuro = oscuroActual, animaciones = false) {
                Box(Modifier.width(900.dp).height(844.dp).testTag("capturaAparienciaAncho")) {
                    PantallaAjustes(alAbrirGitHub = {}, alReiniciar = {}, vm = vm)
                }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithText("Apariencia").performScrollTo().performClick()
        compose.waitForIdle()
        guardarPng("capturaAparienciaAncho", "apariencia_oscuro_900dp.png")

        oscuroActual = false
        runBlocking { preferencias.modoTema(ModoTema.CLARO) }
        esperarHasta { runBlocking { preferencias.actuales().modoTema == ModoTema.CLARO } }
        compose.waitForIdle()
        guardarPng("capturaAparienciaAncho", "apariencia_claro_900dp.png")
    }

    @Test
    fun cambiarCadaPreferenciaDeAparienciaActualizaTemaYComponentes() {
        val fuenteActividad = archivoFuente("ActividadPrincipal.kt").readText()
        assertTrue(fuenteActividad.contains("cristal = preferencias.efectoCristal"))
        assertTrue(fuenteActividad.contains("luces = preferencias.lucesFondo"))
        assertTrue(fuenteActividad.contains("animaciones = preferencias.animaciones"))
        assertTrue(fuenteActividad.contains("reducirMovimiento = preferencias.reducirMovimiento"))
        assertTrue(fuenteActividad.contains("vibracion = preferencias.vibracionInterfaz"))

        val hapticas = ArrayList<HapticFeedbackType>()
        val hapticaFalsa = object : HapticFeedback {
            override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
                hapticas.add(hapticFeedbackType)
            }
        }
        var coloresActuales: ColoresRedact? = null
        var cristalActual: Boolean? = null
        var lucesActuales: Boolean? = null
        var animacionesActuales: Boolean? = null
        var movimientoActual: MovimientoRedact? = null
        var vibracionActual: Boolean? = null

        compose.setContent {
            val prefs by preferencias.preferencias.collectAsStateWithLifecycle(initialValue = PreferenciasUsuario())
            val oscuro = prefs.modoTema != ModoTema.CLARO
            CompositionLocalProvider(LocalHapticFeedback provides hapticaFalsa) {
                TemaRedact(
                    oscuro = oscuro,
                    escalaTexto = prefs.escalaTexto,
                    altoContraste = prefs.altoContraste,
                    animaciones = prefs.animaciones,
                    objetivosGrandes = prefs.objetivosGrandes,
                    cristal = prefs.efectoCristal,
                    luces = prefs.lucesFondo,
                    reducirMovimiento = prefs.reducirMovimiento,
                    vibracion = prefs.vibracionInterfaz
                ) {
                    coloresActuales = Redact.colores
                    cristalActual = Redact.cristalActivo
                    lucesActuales = Redact.lucesActivas
                    animacionesActuales = Redact.animaciones
                    movimientoActual = Redact.movimiento
                    vibracionActual = Redact.vibracion
                    Box(Modifier.size(160.dp)) {
                        FondoLuces(Modifier.fillMaxSize().testTag("fondoPreferencia"))
                        Column {
                            Tarjeta(Modifier.size(80.dp).testTag("tarjetaPreferencia")) {
                                val colorTexto = Redact.colores.texto
                                BasicText("Muestra", color = { colorTexto })
                            }
                            Box(
                                Modifier
                                    .size(56.dp)
                                    .pulsable(alPulsar = {})
                                    .testTag("botonPreferencia")
                            )
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
        assertEquals(PaletaRedact.Oscuro, coloresActuales)
        assertEquals(true, cristalActual)
        assertEquals(true, lucesActuales)
        assertEquals(true, animacionesActuales)
        assertEquals(false, movimientoActual!!.reducirMovimiento)
        assertEquals(true, vibracionActual)

        compose.onNodeWithTag("botonPreferencia").performClick()
        assertEquals(1, hapticas.size)

        runBlocking { preferencias.modoTema(ModoTema.CLARO) }
        esperarHasta { coloresActuales == PaletaRedact.Claro }

        runBlocking { preferencias.altoContraste(true) }
        esperarHasta { coloresActuales == PaletaRedact.para(oscuro = false, altoContraste = true) }

        runBlocking {
            preferencias.altoContraste(false)
            preferencias.modoTema(ModoTema.OSCURO)
        }
        esperarHasta { coloresActuales == PaletaRedact.Oscuro }

        runBlocking { preferencias.efectoCristal(false) }
        esperarHasta { cristalActual == false }
        val mapaTarjetaSinCristal = compose.onNodeWithTag("tarjetaPreferencia").captureToImage().toPixelMap()
        val pixelSinCristal = mapaTarjetaSinCristal[mapaTarjetaSinCristal.width / 2, mapaTarjetaSinCristal.height / 2]
        assertTrue(
            abs(pixelSinCristal.red - PaletaRedact.Oscuro.celda.red) < 0.03f &&
                abs(pixelSinCristal.green - PaletaRedact.Oscuro.celda.green) < 0.03f &&
                abs(pixelSinCristal.blue - PaletaRedact.Oscuro.celda.blue) < 0.03f
        )

        runBlocking { preferencias.lucesFondo(false) }
        esperarHasta { lucesActuales == false }
        val mapaFondoSinLuces = compose.onNodeWithTag("fondoPreferencia").captureToImage().toPixelMap()
        val pixelFondo = mapaFondoSinLuces[mapaFondoSinLuces.width - 10, mapaFondoSinLuces.height - 10]
        assertTrue(
            abs(pixelFondo.red - PaletaRedact.Oscuro.fondo.red) < 0.02f &&
                abs(pixelFondo.green - PaletaRedact.Oscuro.fondo.green) < 0.02f &&
                abs(pixelFondo.blue - PaletaRedact.Oscuro.fondo.blue) < 0.02f
        )

        runBlocking { preferencias.animaciones(false) }
        esperarHasta { animacionesActuales == false && movimientoActual.estandar<Float>() is SnapSpec }

        runBlocking {
            preferencias.animaciones(true)
            preferencias.reducirMovimiento(true)
        }
        esperarHasta {
            animacionesActuales == true &&
                movimientoActual.reducirMovimiento &&
                movimientoActual.estandar<Float>() is TweenSpec
        }

        runBlocking { preferencias.reducirMovimiento(false) }
        esperarHasta {
            !movimientoActual.reducirMovimiento &&
                movimientoActual.estandar<Float>() is SpringSpec
        }

        hapticas.clear()
        runBlocking { preferencias.vibracionInterfaz(false) }
        esperarHasta { vibracionActual == false }
        compose.onNodeWithTag("botonPreferencia").performClick()
        assertTrue("Con vibracion desactivada no debe emitir haptica", hapticas.isEmpty())
    }

    @Test
    fun tarjetasDeTemaMantienenLaMismaAlturaAl200PorCiento() {
        compose.setContent {
            val densidad = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(densidad.density, 2f)) {
                TemaRedact(oscuro = true, animaciones = false) {
                    Box(Modifier.width(360.dp).height(800.dp)) {
                        PantallaApariencia(
                            preferencias = PreferenciasUsuario(),
                            alCambiar = {},
                            alVolver = {}
                        )
                    }
                }
            }
        }
        compose.waitForIdle()
        val altoClaro = compose.onNodeWithContentDescription("Tema Claro").fetchSemanticsNode().boundsInRoot.height
        val altoOscuro = compose.onNodeWithContentDescription("Tema Oscuro").fetchSemanticsNode().boundsInRoot.height
        val altoAuto = compose.onNodeWithContentDescription("Tema Automático").fetchSemanticsNode().boundsInRoot.height
        assertEquals(altoClaro, altoOscuro, 1f)
        assertEquals(altoClaro, altoAuto, 1f)
    }
}
