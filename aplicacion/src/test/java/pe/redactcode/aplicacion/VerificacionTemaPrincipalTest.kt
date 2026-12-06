package pe.redactcode.aplicacion

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.util.Base64
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.WorkManager
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import pe.redactcode.aplicacion.base.archivos.GestorArchivos
import pe.redactcode.aplicacion.base.base_datos.BaseDatosRedactCode
import pe.redactcode.aplicacion.base.base_datos.PerfilEntidad
import pe.redactcode.aplicacion.base.diseno.TemaRedact
import pe.redactcode.aplicacion.base.ejecucion.MotorJavaScriptCompuesto
import pe.redactcode.aplicacion.base.ejecucion.MotorJavaScriptSandbox
import pe.redactcode.aplicacion.base.ejecucion.PuentePython
import pe.redactcode.aplicacion.base.preferencias.RepositorioPreferencias
import pe.redactcode.aplicacion.base.seguridad.AlmacenCredenciales
import pe.redactcode.aplicacion.base.seguridad.AutenticadorBiometrico
import pe.redactcode.aplicacion.base.seguridad.CifradorKeystore
import pe.redactcode.aplicacion.base.seguridad.GestorPin
import pe.redactcode.aplicacion.datos.GestorCopiasSeguridad
import pe.redactcode.aplicacion.datos.RepositorioActividad
import pe.redactcode.aplicacion.datos.RepositorioAprendizaje
import pe.redactcode.aplicacion.datos.RepositorioExtensiones
import pe.redactcode.aplicacion.datos.RepositorioFragmentos
import pe.redactcode.aplicacion.datos.RepositorioGitHub
import pe.redactcode.aplicacion.datos.RepositorioPerfil
import pe.redactcode.aplicacion.datos.RepositorioProyectos
import pe.redactcode.aplicacion.datos.ServicioCodigo
import pe.redactcode.aplicacion.datos.asistente.ProveedorAsistenteAnthropic
import pe.redactcode.aplicacion.funcionalidades.ajustes.AjustesViewModel
import pe.redactcode.aplicacion.funcionalidades.ajustes.PantallaAjustes
import pe.redactcode.aplicacion.funcionalidades.espacio.extensiones.ExtensionesViewModel
import pe.redactcode.aplicacion.funcionalidades.inicio.InicioViewModel
import pe.redactcode.aplicacion.funcionalidades.inicio.PantallaInicio
import pe.redactcode.aplicacion.funcionalidades.terminal.ServicioPuenteTerminal
import pe.redactcode.nucleo.extensiones.ClienteOpenVsx
import pe.redactcode.nucleo.github.ClienteGitHub
import pe.redactcode.nucleo.javascript.MotorRhino
import pe.redactcode.nucleo.javascript.ServicioJavaScript
import java.io.File
import java.io.FileOutputStream
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

private class CifradorPruebaTema : CifradorKeystore() {
    private val clave = SecretKeySpec(ByteArray(32) { (it + 31).toByte() }, "AES")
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
@Config(sdk = [35], application = Application::class, qualifiers = "w390dp-h844dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class VerificacionTemaPrincipalTest {
    @get:Rule
    val compose = createComposeRule()

    private lateinit var contexto: Context
    private lateinit var bd: BaseDatosRedactCode
    private lateinit var archivos: GestorArchivos
    private lateinit var motor: MotorJavaScriptCompuesto

    @Before
    fun preparar() {
        contexto = ApplicationProvider.getApplicationContext()
        if (!WorkManager.isInitialized()) {
            WorkManager.initialize(contexto, Configuration.Builder().build())
        }
        bd = Room.inMemoryDatabaseBuilder(contexto, BaseDatosRedactCode::class.java).allowMainThreadQueries().build()
        archivos = GestorArchivos(contexto).apply { raiz.deleteRecursively(); raiz.mkdirs() }
        motor = MotorJavaScriptCompuesto(MotorJavaScriptSandbox(contexto), MotorRhino())
    }

    @After
    fun cerrar() {
        motor.cerrar()
        bd.close()
        archivos.raiz.deleteRecursively()
    }

    private fun archivoFuente(rutaRelativa: String): File =
        File("src/main/java/pe/redactcode/aplicacion/$rutaRelativa").takeIf { it.exists() }
            ?: File("aplicacion/src/main/java/pe/redactcode/aplicacion/$rutaRelativa")

    private fun guardarPng(etiquetaNodo: String, nombreArchivo: String) {
        val raizModulo = if (File("src/main").exists()) File(".") else File("aplicacion")
        val carpeta = File(raizModulo, "build/capturas-cierre-tema").apply { mkdirs() }
        val mapa = compose.onNodeWithTag(etiquetaNodo).captureToImage().asAndroidBitmap()
        val destino = File(carpeta, nombreArchivo)
        FileOutputStream(destino).use { salida ->
            assertTrue(mapa.compress(Bitmap.CompressFormat.PNG, 100, salida))
        }
        assertTrue(destino.exists() && destino.length() > 0L)
    }

    @Test
    fun actividadPrincipalUsaTemaRedactSinTemaClasicoNiMaterial3() {
        val fuente = archivoFuente("ActividadPrincipal.kt").readText()
        assertTrue(fuente.contains("TemaRedact("))
        assertTrue(fuente.contains("Redact.colores.fondo"))
        assertTrue(fuente.contains("aplicarModoNocturno"))
        assertTrue(fuente.contains("SystemBarStyle"))
        assertFalse(fuente.contains("TemaRedactCode"))
        assertFalse(fuente.contains("base.diseno.clasico"))
        assertFalse(fuente.contains("androidx.compose.material3"))

        val carpetaClasico = File("src/main/java/pe/redactcode/aplicacion/base/diseno/clasico")
            .takeIf { it.exists() }
            ?: File("aplicacion/src/main/java/pe/redactcode/aplicacion/base/diseno/clasico")
        assertFalse(carpetaClasico.exists())
    }

    @Test
    fun generaCapturasInicioYAjustesEnTresModos() {
        val preferencias = RepositorioPreferencias(contexto)
        val almacen = AlmacenCredenciales(contexto, CifradorPruebaTema())
        val perfiles = RepositorioPerfil(bd.perfilDao())
        runBlocking {
            preferencias.restablecer()
            almacen.eliminarTodo()
            bd.perfilDao().guardar(
                PerfilEntidad(
                    nombre = "Lucía",
                    nivel = "PRINCIPIANTE",
                    lenguajesInteres = "PYTHON",
                    creadoEn = 1L
                )
            )
        }
        val proyectos = RepositorioProyectos(bd.proyectoDao(), bd.archivoDao(), archivos)
        val actividad = RepositorioActividad(bd.actividadDao())
        val fragmentos = RepositorioFragmentos(bd.fragmentoDao(), actividad)
        val aprendizaje = RepositorioAprendizaje(bd.registroErrorDao(), bd.retoDao(), bd.perfilAprendizajeDao(), perfiles, proyectos)
        val copias = GestorCopiasSeguridad(contexto, bd.proyectoDao(), bd.fragmentoDao(), archivos, proyectos, fragmentos)
        val servicio = ServicioCodigo(PuentePython(contexto), ServicioJavaScript(motor, motor), ProveedorAsistenteAnthropic(almacen, preferencias))
        val extensiones = RepositorioExtensiones(contexto, preferencias)
        val clienteGitHub = ClienteGitHub({ null })
        val repoGitHub = RepositorioGitHub(clienteGitHub, almacen, proyectos)
        val puenteTerminal = ServicioPuenteTerminal(contexto, servicio, preferencias, clienteGitHub, repoGitHub)
        val ajustesVm = AjustesViewModel(
            contexto, preferencias, perfiles, GestorPin(almacen), AutenticadorBiometrico(contexto),
            almacen, copias, bd, archivos, servicio, extensiones, puenteTerminal
        )
        val extensionesVm = ExtensionesViewModel(extensiones, preferencias, ClienteOpenVsx())
        val inicioVm = InicioViewModel(perfiles, proyectos, actividad, fragmentos, aprendizaje)

        var oscuro by mutableStateOf(true)
        var altoContraste by mutableStateOf(false)
        var mostrarAjustes by mutableStateOf(false)

        compose.setContent {
            TemaRedact(oscuro = oscuro, altoContraste = altoContraste, animaciones = false) {
                Box(Modifier.width(390.dp).height(844.dp).testTag("capturaTema")) {
                    if (mostrarAjustes) {
                        PantallaAjustes(
                            alAbrirGitHub = {},
                            alReiniciar = {},
                            vm = ajustesVm,
                            extensionesVm = extensionesVm
                        )
                    } else {
                        PantallaInicio(
                            alAbrirArchivo = { _, _ -> },
                            alAbrirProyecto = {},
                            alVerProyectos = {},
                            alAbrirMentor = {},
                            alAbrirReto = {},
                            alVerPractica = {},
                            alRepasar = {},
                            alVerProgreso = {},
                            alAbrirGitHub = {},
                            alAbrirFragmentos = {},
                            alAbrirAjustes = {},
                            vm = inicioVm
                        )
                    }
                }
            }
        }

        val modos = listOf(
            Triple(true, false, "oscuro"),
            Triple(false, false, "claro"),
            Triple(true, true, "alto_contraste")
        )

        for ((modoOscuro, modoAlto, etiqueta) in modos) {
            oscuro = modoOscuro
            altoContraste = modoAlto
            mostrarAjustes = false
            compose.waitForIdle()
            guardarPng("capturaTema", "inicio_$etiqueta.png")

            mostrarAjustes = true
            compose.waitForIdle()
            guardarPng("capturaTema", "ajustes_$etiqueta.png")
        }
    }
}
