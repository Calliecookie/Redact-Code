package pe.redactcode.aplicacion

import android.app.Application
import android.content.Context
import android.hardware.biometrics.BiometricManager
import android.os.Looper
import android.util.Base64
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.WorkManager
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadow.api.Shadow
import org.robolectric.shadows.ShadowBiometricManager
import pe.redactcode.aplicacion.base.base_datos.BaseDatosRedactCode
import pe.redactcode.aplicacion.base.diseno.ColoresCristal
import pe.redactcode.aplicacion.base.diseno.PaletaCristal
import pe.redactcode.aplicacion.base.diseno.PaletaRedact
import pe.redactcode.aplicacion.base.diseno.TemaRedact
import pe.redactcode.aplicacion.base.preferencias.ModoTema
import pe.redactcode.aplicacion.base.preferencias.RepositorioPreferencias
import pe.redactcode.aplicacion.base.seguridad.AlmacenCredenciales
import pe.redactcode.aplicacion.base.seguridad.AutenticadorBiometrico
import pe.redactcode.aplicacion.base.seguridad.CifradorKeystore
import pe.redactcode.aplicacion.base.seguridad.GestorPin
import pe.redactcode.aplicacion.datos.RepositorioPerfil
import pe.redactcode.aplicacion.funcionalidades.bienvenida.BienvenidaViewModel
import pe.redactcode.aplicacion.funcionalidades.bienvenida.PantallaBienvenida
import pe.redactcode.aplicacion.navegacion.acceso.BloqueoViewModel
import pe.redactcode.aplicacion.navegacion.acceso.PantallaBloqueo
import pe.redactcode.nucleo.modelo.Lenguaje
import pe.redactcode.nucleo.modelo.NivelExperiencia
import java.io.File
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

private class CifradorPruebaBienvenida : CifradorKeystore() {
    private val clave = SecretKeySpec(ByteArray(32) { (it + 19).toByte() }, "AES")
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

private fun configurarBiometriaDisponible(contexto: Context, disponible: Boolean) {
    val gestor = contexto.getSystemService(BiometricManager::class.java)
    Shadow.extract<ShadowBiometricManager>(gestor).setCanAuthenticate(disponible)
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "w400dp-h900dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BienvenidaYBloqueoTest {
    @get:Rule
    val compose = createComposeRule()

    private lateinit var contexto: Context
    private lateinit var bd: BaseDatosRedactCode
    private lateinit var preferencias: RepositorioPreferencias
    private lateinit var almacen: AlmacenCredenciales

    @Before
    fun preparar() {
        contexto = ApplicationProvider.getApplicationContext()
        if (!WorkManager.isInitialized()) {
            WorkManager.initialize(contexto, Configuration.Builder().build())
        }
        bd = Room.inMemoryDatabaseBuilder(contexto, BaseDatosRedactCode::class.java).allowMainThreadQueries().build()
        preferencias = RepositorioPreferencias(contexto)
        almacen = AlmacenCredenciales(contexto, CifradorPruebaBienvenida())
        runBlocking {
            preferencias.restablecer()
            almacen.eliminarTodo()
        }
    }

    @After
    fun cerrar() {
        bd.close()
    }

    private fun montar(
        oscuro: Boolean = true,
        altoContraste: Boolean = false,
        cristal: Boolean = true,
        luces: Boolean = true,
        escalaFuente: Float = 1f,
        ancho: Int = 390,
        alto: Int = 844,
        contenido: @androidx.compose.runtime.Composable () -> Unit
    ) {
        compose.setContent {
            val densidad = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(densidad.density, escalaFuente)) {
                TemaRedact(
                    oscuro = oscuro,
                    escalaTexto = 1f,
                    altoContraste = altoContraste,
                    animaciones = false,
                    cristal = cristal,
                    luces = luces
                ) {
                    Box(Modifier.width(ancho.dp).height(alto.dp).testTag("raizPantalla")) {
                        contenido()
                    }
                }
            }
        }
    }

    private fun textoSinCortesHorizontales(texto: String) {
        val nodos = compose.onAllNodesWithText(texto, useUnmergedTree = true).fetchSemanticsNodes()
        assertTrue("No se encontro '$texto'", nodos.isNotEmpty())
        val limitesRaiz = compose.onNodeWithTag("raizPantalla").fetchSemanticsNode().boundsInRoot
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
    fun bloqueoDesbloqueaConPinCorrectoYRechazaIncorrectoLimpiandoPuntos() {
        val gestor = GestorPin(almacen)
        runBlocking { gestor.establecer("2580") }
        val vm = BloqueoViewModel(gestor, AutenticadorBiometrico(contexto), preferencias)
        var desbloqueado = false

        montar {
            PantallaBloqueo(usarBiometria = false, alDesbloquear = { desbloqueado = true }, vm = vm)
        }

        compose.onNodeWithText("Desbloquear").assertDoesNotExist()
        listOf("1", "2", "3").forEach { compose.onNodeWithText(it).performClick() }
        compose.onNodeWithText("Desbloquear").assertDoesNotExist()

        compose.onNodeWithText("4").performClick()
        compose.onNodeWithText("Desbloquear").assertIsDisplayed().assertIsEnabled().performClick()
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText("PIN incorrecto").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("PIN incorrecto").assertIsDisplayed()
        compose.onNodeWithText("Desbloquear").assertDoesNotExist()
        for (i in 0 until 4) {
            compose.onNodeWithTag("puntoPin_$i").assertIsNotSelected()
        }
        assertFalse(desbloqueado)

        listOf("2", "5", "8", "0").forEach { compose.onNodeWithText(it).performClick() }
        compose.onNodeWithText("Desbloquear").assertIsDisplayed().performClick()
        compose.waitUntil(5_000) { desbloqueado }
        assertTrue(desbloqueado)
    }

    @Test
    fun bloqueoPuntosCrecenDeCuatroAOchoYBorrarFunciona() {
        val gestor = GestorPin(almacen)
        runBlocking { gestor.establecer("123456") }
        val vm = BloqueoViewModel(gestor, AutenticadorBiometrico(contexto), preferencias)

        montar {
            PantallaBloqueo(usarBiometria = false, alDesbloquear = {}, vm = vm)
        }

        compose.onNodeWithTag("puntoPin_3").assertExists()
        compose.onNodeWithTag("puntoPin_4").assertDoesNotExist()

        listOf("1", "2", "3", "4").forEach { compose.onNodeWithText(it).performClick() }
        for (i in 0 until 4) compose.onNodeWithTag("puntoPin_$i").assertIsSelected()
        compose.onNodeWithTag("puntoPin_4").assertDoesNotExist()
        compose.onNodeWithText("Desbloquear").assertIsDisplayed()

        listOf("5", "6", "7", "8").forEachIndexed { paso, digito ->
            compose.onNodeWithText(digito).performClick()
            compose.onNodeWithTag("puntoPin_${4 + paso}").assertExists().assertIsSelected()
        }
        compose.onNodeWithTag("puntoPin_8").assertDoesNotExist()

        compose.onNodeWithContentDescription("Borrar").performClick()
        compose.onNodeWithTag("puntoPin_7").assertDoesNotExist()
        compose.onNodeWithTag("puntoPin_6").assertIsSelected()

        repeat(4) { compose.onNodeWithContentDescription("Borrar").performClick() }
        compose.onNodeWithText("Desbloquear").assertDoesNotExist()
        compose.onNodeWithTag("puntoPin_2").assertIsSelected()
        compose.onNodeWithTag("puntoPin_3").assertIsNotSelected()
    }

    @Test
    fun bloqueoMuestraBiometriaSoloSiEstaDisponible() {
        val gestor = GestorPin(almacen)
        runBlocking { gestor.establecer("1234") }
        val vm = BloqueoViewModel(gestor, AutenticadorBiometrico(contexto), preferencias)
        var usarBiometria by mutableStateOf(true)
        var claveCaso by mutableIntStateOf(0)

        configurarBiometriaDisponible(contexto, false)
        montar {
            key(claveCaso) {
                PantallaBloqueo(usarBiometria = usarBiometria, alDesbloquear = {}, vm = vm)
            }
        }
        compose.onNodeWithContentDescription("Usar biometría").assertDoesNotExist()

        configurarBiometriaDisponible(contexto, true)
        usarBiometria = false
        claveCaso = 1
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Usar biometría").assertDoesNotExist()

        usarBiometria = true
        claveCaso = 2
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Usar biometría")
            .assertIsDisplayed()
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun bloqueoCumpleObjetivosTactilesYTextoAl200PorCientoEnTodosLosTemas() {
        val gestor = GestorPin(almacen)
        runBlocking { gestor.establecer("1234") }
        configurarBiometriaDisponible(contexto, true)
        val vm = BloqueoViewModel(gestor, AutenticadorBiometrico(contexto), preferencias)

        val modos = listOf(
            true to false,
            false to false,
            true to true,
            false to true
        )
        var indiceModo by mutableIntStateOf(0)
        compose.setContent {
            val densidad = LocalDensity.current
            val (oscuro, altoContraste) = modos[indiceModo]
            key(indiceModo) {
                CompositionLocalProvider(LocalDensity provides Density(densidad.density, 2f)) {
                    TemaRedact(
                        oscuro = oscuro,
                        escalaTexto = 1f,
                        altoContraste = altoContraste,
                        animaciones = false
                    ) {
                        Box(Modifier.width(390.dp).height(844.dp).testTag("raizPantalla")) {
                            PantallaBloqueo(usarBiometria = true, alDesbloquear = {}, vm = vm)
                        }
                    }
                }
            }
        }
        for (indice in modos.indices) {
            indiceModo = indice
            compose.waitForIdle()
            (0..9).map { it.toString() }.forEach { d ->
                compose.onNodeWithText(d)
                    .assertWidthIsAtLeast(48.dp)
                    .assertHeightIsAtLeast(48.dp)
            }
            compose.onNodeWithContentDescription("Borrar")
                .assertWidthIsAtLeast(48.dp)
                .assertHeightIsAtLeast(48.dp)
            compose.onNodeWithContentDescription("Usar biometría")
                .assertWidthIsAtLeast(48.dp)
                .assertHeightIsAtLeast(48.dp)
            textoSinCortesHorizontales("Ingresa tu PIN")
            listOf("1", "2", "3", "4").forEach { compose.onNodeWithText(it).performClick() }
            compose.onNodeWithText("Desbloquear")
                .performScrollTo()
                .assertIsDisplayed()
                .assertHeightIsAtLeast(48.dp)
        }
    }

    @Test
    fun bienvenidaRecorreCuatroPaginasYGuardaPerfilCompleto() {
        val gestor = GestorPin(almacen)
        val repoPerfil = RepositorioPerfil(bd.perfilDao())
        val vm = BienvenidaViewModel(repoPerfil, preferencias, gestor, AutenticadorBiometrico(contexto), contexto)
        var terminado = false

        montar {
            PantallaBienvenida(alTerminar = { terminado = true }, vm = vm)
        }

        compose.onNodeWithText("Un editor pensado para tu teléfono").assertIsDisplayed()
        compose.onNodeWithTag("indicadorPaginaBienvenida").assert(hasContentDescription("Página 1 de 4"))
        compose.onNodeWithText("Atrás").assertDoesNotExist()
        compose.onNodeWithText("Continuar").performClick()

        compose.onNodeWithText("Errores que se entienden").assertIsDisplayed()
        compose.onNodeWithTag("indicadorPaginaBienvenida").assert(hasContentDescription("Página 2 de 4"))
        compose.onNodeWithText("Atrás").assertIsDisplayed().performClick()
        compose.onNodeWithText("Un editor pensado para tu teléfono").assertIsDisplayed()

        compose.onNodeWithText("Continuar").performClick()
        compose.onNodeWithText("Continuar").performClick()
        compose.onNodeWithText("Aprende creando").assertIsDisplayed()
        compose.onNodeWithTag("indicadorPaginaBienvenida").assert(hasContentDescription("Página 3 de 4"))

        compose.onNodeWithText("Continuar").performClick()
        compose.onNodeWithText("Tu progreso, en tu dispositivo").assertIsDisplayed()
        compose.onNodeWithTag("indicadorPaginaBienvenida").assert(hasContentDescription("Página 4 de 4"))

        compose.onNodeWithText("Crear mi perfil").performClick()
        compose.onNodeWithText("Tu perfil").assertIsDisplayed()

        compose.onNode(hasSetTextAction()).performTextInput("Lucía")
        compose.onNodeWithText("Intermedio").performScrollTo().performClick()
        compose.onNodeWithText("JavaScript").performScrollTo().performClick()
        compose.onNodeWithText("Claro").performScrollTo().performClick()
        compose.onNodeWithText("Empezar").performScrollTo().assertIsEnabled().performClick()

        compose.waitUntil(5_000) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            terminado
        }
        assertTrue(terminado)

        runBlocking {
            val perfil = repoPerfil.perfil.first()
            assertNotNull(perfil)
            assertEquals("Lucía", perfil!!.nombre)
            assertEquals(NivelExperiencia.INTERMEDIO.name, perfil.nivel)
            assertTrue(perfil.lenguajesInteres.contains(Lenguaje.PYTHON.name))
            assertTrue(perfil.lenguajesInteres.contains(Lenguaje.JAVASCRIPT.name))
            val prefs = preferencias.actuales()
            assertEquals(ModoTema.CLARO, prefs.modoTema)
            assertTrue(prefs.bienvenidaCompletada)
        }
    }

    @Test
    fun bienvenidaConOmitirYPinGuardaPinCorrectamente() {
        val gestor = GestorPin(almacen)
        val repoPerfil = RepositorioPerfil(bd.perfilDao())
        val vm = BienvenidaViewModel(repoPerfil, preferencias, gestor, AutenticadorBiometrico(contexto), contexto)
        var terminado = false

        montar {
            PantallaBienvenida(alTerminar = { terminado = true }, vm = vm)
        }

        compose.onNodeWithText("Omitir").performClick()
        compose.onNodeWithText("Tu perfil").assertIsDisplayed()
        compose.onNode(hasSetTextAction()).performTextInput("Mateo")
        compose.onNodeWithText("Proteger con PIN").performScrollTo().performClick()
        compose.onNodeWithContentDescription("PIN (4 a 8 dígitos)").performScrollTo().performTextInput("4321")
        compose.onNodeWithContentDescription("Confirma tu PIN").performScrollTo().performTextInput("4321")
        compose.onNodeWithText("Empezar").performScrollTo().assertIsEnabled().performClick()

        compose.waitUntil(5_000) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            terminado
        }
        assertTrue(terminado)
        runBlocking {
            assertTrue(preferencias.actuales().bloqueoPin)
            assertTrue(gestor.verificar("4321"))
        }
    }

    @Test
    fun bienvenidaCumpleTextoAl200PorCientoY48DpEnTodosLosTemas() {
        val gestor = GestorPin(almacen)
        val repoPerfil = RepositorioPerfil(bd.perfilDao())
        val vm = BienvenidaViewModel(repoPerfil, preferencias, gestor, AutenticadorBiometrico(contexto), contexto)

        val modos = listOf(
            true to false,
            false to false,
            true to true,
            false to true
        )
        var indiceModo by mutableIntStateOf(0)
        compose.setContent {
            val densidad = LocalDensity.current
            val (oscuro, altoContraste) = modos[indiceModo]
            key(indiceModo) {
                CompositionLocalProvider(LocalDensity provides Density(densidad.density, 2f)) {
                    TemaRedact(
                        oscuro = oscuro,
                        escalaTexto = 1f,
                        altoContraste = altoContraste,
                        animaciones = false
                    ) {
                        Box(Modifier.width(390.dp).height(844.dp).testTag("raizPantalla")) {
                            PantallaBienvenida(alTerminar = {}, vm = vm)
                        }
                    }
                }
            }
        }
        for (indice in modos.indices) {
            indiceModo = indice
            compose.waitForIdle()
            textoSinCortesHorizontales("Redact Code")
            textoSinCortesHorizontales("Un editor pensado para tu teléfono")
            compose.onNodeWithText("Omitir").assertHeightIsAtLeast(48.dp)
            compose.onNodeWithText("Continuar").assertHeightIsAtLeast(48.dp)
            compose.onNodeWithText("Omitir").performClick()
            textoSinCortesHorizontales("Tu perfil")
            compose.onNodeWithText("Empezar").performScrollTo().assertIsDisplayed().assertHeightIsAtLeast(48.dp)
        }
    }

    @Test
    fun textosDeBienvenidaYBloqueoCumplenContrasteAaSobreFondoLucesYSuperficies() {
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
                for (luz in pila) fondo = luz.compositeOver(fondo)

                val valorTextoFondo = contraste(colores.texto, fondo)
                if (valorTextoFondo < 4.5) fallos.add("$nombre · texto sobre fondoLuces = $valorTextoFondo")

                for ((etiqueta, color) in listOf("texto" to colores.texto, "textoSecundario" to colores.textoSecundario)) {
                    val panelEfectivo = cristal.panel.compositeOver(fondo)
                    val valorPanel = contraste(color, panelEfectivo)
                    if (valorPanel < 4.5) fallos.add("$nombre · $etiqueta sobre panel = $valorPanel")
                    val controlEfectivo = cristal.control.compositeOver(fondo)
                    val valorControl = contraste(color, controlEfectivo)
                    if (valorControl < 4.5) fallos.add("$nombre · $etiqueta sobre control = $valorControl")
                }

                val fondoError = cristal.panel.copy(alpha = maxOf(cristal.panel.alpha, 0.95f)).compositeOver(fondo)
                val valorError = contraste(colores.error, fondoError)
                if (valorError < 4.5) fallos.add("$nombre · error sobre respaldo = $valorError")
            }
        }
        assertTrue(fallos.joinToString("\n"), fallos.isEmpty())
    }

    @Test
    fun bienvenidaYBloqueoNoImportanTemaClasicoNiMaterial3() {
        val archivos = listOf(
            File("src/main/java/pe/redactcode/aplicacion/funcionalidades/bienvenida/PantallaBienvenida.kt"),
            File("src/main/java/pe/redactcode/aplicacion/navegacion/acceso/PantallaBloqueo.kt"),
            File("src/main/java/pe/redactcode/aplicacion/navegacion/acceso/TecladoNumericoPin.kt")
        )
        for (archivo in archivos) {
            assertTrue("Falta ${archivo.path}", archivo.exists())
            val contenido = archivo.readText()
            assertFalse("${archivo.name} importa clasico", contenido.contains("base.diseno.clasico"))
            assertFalse("${archivo.name} importa material3", contenido.contains("androidx.compose.material3"))
            assertFalse("${archivo.name} contiene comentarios //", contenido.contains("//"))
            assertFalse("${archivo.name} contiene comentarios /*", contenido.contains("/*"))
        }
    }
}
