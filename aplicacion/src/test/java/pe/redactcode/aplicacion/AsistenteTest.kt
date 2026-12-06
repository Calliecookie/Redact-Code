package pe.redactcode.aplicacion

import android.app.Application
import android.content.Context
import android.os.Build
import android.util.Base64
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import pe.redactcode.aplicacion.base.PerfilDispositivo
import pe.redactcode.aplicacion.base.ejecucion.MotorJavaScriptCompuesto
import pe.redactcode.aplicacion.base.ejecucion.MotorJavaScriptSandbox
import pe.redactcode.aplicacion.base.ejecucion.PuentePython
import pe.redactcode.aplicacion.base.preferencias.PreferenciasUsuario
import pe.redactcode.aplicacion.base.preferencias.ProveedorAgenteTipo
import pe.redactcode.aplicacion.base.preferencias.RepositorioPreferencias
import pe.redactcode.aplicacion.base.seguridad.AlmacenCredenciales
import pe.redactcode.aplicacion.base.seguridad.CifradorKeystore
import pe.redactcode.aplicacion.datos.ServicioCodigo
import pe.redactcode.aplicacion.datos.asistente.EntradaContexto
import pe.redactcode.aplicacion.datos.asistente.FabricaProveedoresAsistente
import pe.redactcode.aplicacion.datos.asistente.PreparadorContexto
import pe.redactcode.aplicacion.datos.asistente.ProveedorAsistenteAnthropic
import pe.redactcode.aplicacion.datos.asistente.SolicitudAsistente
import pe.redactcode.aplicacion.datos.asistente.local.AlmacenModeloLocal
import pe.redactcode.aplicacion.datos.asistente.local.GestorModeloLocal
import pe.redactcode.aplicacion.datos.asistente.local.MedidorMemoriaAndroid
import pe.redactcode.aplicacion.datos.asistente.local.MotorLlamaCpp
import pe.redactcode.aplicacion.datos.asistente.local.ProveedorLocal
import pe.redactcode.nucleo.agentes.AgenteCodigo
import pe.redactcode.nucleo.agentes.ErrorAgente
import pe.redactcode.nucleo.agentes.MensajeAgente
import pe.redactcode.nucleo.agentes.PermisosAgente
import pe.redactcode.nucleo.javascript.MotorRhino
import pe.redactcode.nucleo.javascript.ServicioJavaScript
import pe.redactcode.nucleo.mentor.ConstructorPrompt
import pe.redactcode.nucleo.mentor.ContextoAprendizaje
import pe.redactcode.nucleo.mentor.SolicitudMentor
import pe.redactcode.nucleo.mentor.TipoSolicitud
import pe.redactcode.nucleo.modelo.CategoriaConcepto
import pe.redactcode.nucleo.modelo.Diagnostico
import pe.redactcode.nucleo.modelo.Lenguaje
import pe.redactcode.nucleo.modelo.NivelExperiencia
import pe.redactcode.nucleo.modelo.Severidad
import java.io.BufferedInputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicBoolean
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec
import kotlin.concurrent.thread

private class CifradorPrueba : CifradorKeystore() {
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

private data class RespuestaHttpSimulada(
    val codigo: Int,
    val tipoContenido: String,
    val cuerpo: String
)

private class ServidorHttpSimulado(
    private val manejador: (cabeceras: Map<String, String>, cuerpo: String) -> RespuestaHttpSimulada
) {
    private val socket = ServerSocket(0, 16, InetAddress.getByName("127.0.0.1"))
    private val activo = AtomicBoolean(true)
    val puerto: Int get() = socket.localPort

    private val hilo = thread(isDaemon = true) {
        while (activo.get()) {
            val cliente = runCatching { socket.accept() }.getOrNull() ?: break
            runCatching {
                cliente.use { s ->
                    val entrada = BufferedInputStream(s.getInputStream())
                    val cabeceraCruda = leerHastaFinCabecera(entrada)
                    val lineas = cabeceraCruda.split("\r\n")
                    val cabeceras = linkedMapOf<String, String>()
                    lineas.drop(1).forEach { linea ->
                        val sep = linea.indexOf(':')
                        if (sep > 0) cabeceras[linea.substring(0, sep).trim().lowercase()] = linea.substring(sep + 1).trim()
                    }
                    val longitud = cabeceras["content-length"]?.toIntOrNull() ?: 0
                    val bytesCuerpo = if (longitud > 0) leerExacto(entrada, longitud) else ByteArray(0)
                    val resp = manejador(cabeceras, bytesCuerpo.toString(Charsets.UTF_8))
                    val salidaBytes = resp.cuerpo.toByteArray(Charsets.UTF_8)
                    val estadoTexto = if (resp.codigo == 200) "OK" else "Error"
                    val respuestaCabecera = buildString {
                        append("HTTP/1.1 ${resp.codigo} $estadoTexto\r\n")
                        append("Content-Type: ${resp.tipoContenido}\r\n")
                        append("Content-Length: ${salidaBytes.size}\r\n")
                        append("Connection: close\r\n\r\n")
                    }.toByteArray(Charsets.UTF_8)
                    val salida = s.getOutputStream()
                    salida.write(respuestaCabecera)
                    salida.write(salidaBytes)
                    salida.flush()
                }
            }
        }
    }

    private fun leerHastaFinCabecera(entrada: BufferedInputStream): String {
        val buffer = ArrayList<Byte>(512)
        while (true) {
            val b = entrada.read()
            if (b < 0) break
            buffer.add(b.toByte())
            val n = buffer.size
            if (n >= 4 &&
                buffer[n - 4] == '\r'.code.toByte() &&
                buffer[n - 3] == '\n'.code.toByte() &&
                buffer[n - 2] == '\r'.code.toByte() &&
                buffer[n - 1] == '\n'.code.toByte()
            ) {
                break
            }
        }
        return buffer.toByteArray().toString(Charsets.UTF_8)
    }

    private fun leerExacto(entrada: BufferedInputStream, total: Int): ByteArray {
        val datos = ByteArray(total)
        var leidos = 0
        while (leidos < total) {
            val r = entrada.read(datos, leidos, total - leidos)
            if (r < 0) break
            leidos += r
        }
        return datos
    }

    fun cerrar() {
        activo.set(false)
        runCatching { socket.close() }
        hilo.join(1000)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class AsistenteTest {
    private lateinit var contexto: Context
    private lateinit var credenciales: AlmacenCredenciales
    private lateinit var preferencias: RepositorioPreferencias
    private lateinit var motor: MotorJavaScriptCompuesto
    private var servidor: ServidorHttpSimulado? = null
    private val cuerposRecibidos = CopyOnWriteArrayList<String>()
    private val cabecerasBeta = CopyOnWriteArrayList<String>()

    @Before
    fun preparar() {
        contexto = ApplicationProvider.getApplicationContext()
        credenciales = AlmacenCredenciales(contexto, CifradorPrueba())
        preferencias = RepositorioPreferencias(contexto)
        motor = MotorJavaScriptCompuesto(MotorJavaScriptSandbox(contexto), MotorRhino())
        runBlocking {
            preferencias.restablecer()
            credenciales.eliminarTodo()
        }
        cuerposRecibidos.clear()
        cabecerasBeta.clear()
    }

    @After
    fun cerrar() {
        servidor?.cerrar()
        motor.cerrar()
    }

    @Test
    fun preparadorContextoProduceTextoIdenticoParaTresCasosReales() {
        val preparador = PreparadorContexto()

        val aprendizaje = ContextoAprendizaje(
            nivel = NivelExperiencia.INTERMEDIO,
            lenguajesUsados = listOf(Lenguaje.PYTHON, Lenguaje.JAVASCRIPT),
            retosCompletados = 4,
            conceptosDominados = listOf(CategoriaConcepto.VARIABLES),
            conceptosPendientes = listOf(CategoriaConcepto.FUNCIONES),
            erroresRecurrentes = mapOf("PY001" to 2)
        )
        val solicitudMentor = SolicitudMentor(
            tipo = TipoSolicitud.EXPLICAR_ERROR,
            lenguaje = Lenguaje.PYTHON,
            codigo = "if True\n    print(1)",
            contexto = aprendizaje,
            diagnostico = Diagnostico(Lenguaje.PYTHON, 1, 8, Severidad.ERROR, "PY001", "SyntaxError"),
            pregunta = "Por qué falla?"
        )
        val esperadoMentorSistema = ConstructorPrompt.sistema(aprendizaje)
        val esperadoMentorUsuario = ConstructorPrompt.usuario(solicitudMentor)
        val resultadoMentor = preparador.preparar(EntradaContexto.Mentor(solicitudMentor))
        assertEquals(esperadoMentorSistema, resultadoMentor.sistema)
        assertEquals(esperadoMentorUsuario, resultadoMentor.mensajeUsuario)

        val archivos = mapOf(
            "main.py" to "def saludar():\n    return 'hola'\n",
            "util.py" to "VALOR = 42\n"
        )
        val permisos = PermisosAgente(leerProyecto = true, crearArchivos = true, modificarArchivos = true, eliminarArchivos = false)
        val contextoEsperado = AgenteCodigo.contexto(archivos, listOf("main.py", "util.py"), permisos)
        val mensajeEsperadoAgente = buildString {
            appendLine(contextoEsperado.texto)
            appendLine("Archivo activo en el editor: main.py")
            appendLine()
            appendLine("Instrucción del usuario: Agrega un parámetro nombre")
        }
        val resultadoAgente = preparador.preparar(
            EntradaContexto.Agente(
                instruccion = "Agrega un parámetro nombre",
                archivos = archivos,
                archivoActivo = "main.py",
                textosAbiertos = archivos,
                permisos = permisos
            )
        )
        assertEquals(AgenteCodigo.sistema(permisos), resultadoAgente.sistema)
        assertEquals(mensajeEsperadoAgente, resultadoAgente.mensajeUsuario)
        assertEquals(contextoEsperado.incluidos, resultadoAgente.incluidos)
        assertEquals(contextoEsperado.omitidos, resultadoAgente.omitidos)

        val resultadoMensaje = preparador.preparar(
            EntradaContexto.Mensaje(
                instrucciones = "Revisa la función",
                archivo = "app.js",
                seleccion = "sumar(a, b)",
                error = "ReferenceError"
            )
        )
        val esperadoMensaje = "Revisa la función\nArchivo:\napp.js\nSelección:\nsumar(a, b)\nError:\nReferenceError"
        assertEquals(esperadoMensaje, resultadoMensaje.mensajeUsuario)
    }

    @Test
    fun proveedorUnificadoSirveMentorYFlujoConServidorSimulado() = runBlocking {
        val srv = ServidorHttpSimulado { cabeceras, cuerpo ->
            cuerposRecibidos.add(cuerpo)
            cabeceras["anthropic-beta"]?.let { cabecerasBeta.add(it) }
            val esFlujo = cuerpo.contains("\"stream\":true") || cuerpo.contains("\"stream\": true")
            if (esFlujo) {
                val sse = buildString {
                    append("event: message_start\n")
                    append("data: {\"type\":\"message_start\",\"message\":{\"id\":\"msg_1\",\"type\":\"message\",\"role\":\"assistant\",\"model\":\"claude-sonnet-4-6\",\"content\":[],\"stop_reason\":null,\"stop_sequence\":null,\"usage\":{\"input_tokens\":10,\"output_tokens\":0}}}\n\n")
                    append("event: content_block_start\n")
                    append("data: {\"type\":\"content_block_start\",\"index\":0,\"content_block\":{\"type\":\"text\",\"text\":\"\"}}\n\n")
                    append("event: content_block_delta\n")
                    append("data: {\"type\":\"content_block_delta\",\"index\":0,\"delta\":{\"type\":\"text_delta\",\"text\":\"Hola \"}}\n\n")
                    append("event: content_block_delta\n")
                    append("data: {\"type\":\"content_block_delta\",\"index\":0,\"delta\":{\"type\":\"text_delta\",\"text\":\"mundo\"}}\n\n")
                    append("event: content_block_stop\n")
                    append("data: {\"type\":\"content_block_stop\",\"index\":0}\n\n")
                    append("event: message_delta\n")
                    append("data: {\"type\":\"message_delta\",\"delta\":{\"stop_reason\":\"end_turn\",\"stop_sequence\":null},\"usage\":{\"output_tokens\":2}}\n\n")
                    append("event: message_stop\n")
                    append("data: {\"type\":\"message_stop\"}\n\n")
                }
                RespuestaHttpSimulada(200, "text/event-stream", sse)
            } else {
                val json = """{"id":"msg_2","type":"message","role":"assistant","model":"claude-sonnet-4-6","content":[{"type":"text","text":"## Resumen\nTodo funciona bien."}],"stop_reason":"end_turn","stop_sequence":null,"usage":{"input_tokens":12,"output_tokens":6}}"""
                RespuestaHttpSimulada(200, "application/json", json)
            }
        }
        servidor = srv

        credenciales.guardar(AlmacenCredenciales.CLAVE_IA, "sk-ant-prueba-simulada")
        preferencias.consentimientoIA(true)
        preferencias.proveedorIA(PreferenciasUsuario.PROVEEDOR_IA_ANTHROPIC)
        preferencias.proveedorAgente(ProveedorAgenteTipo.ANTHROPIC)
        preferencias.modeloIA(PreferenciasUsuario.MODELO_IA_PREDETERMINADO)

        val proveedor = ProveedorAsistenteAnthropic.conUrlBase(credenciales, preferencias, "http://127.0.0.1:${srv.puerto}")
        assertTrue(proveedor.disponible())

        val servicio = ServicioCodigo(PuentePython(contexto), ServicioJavaScript(motor, motor), proveedor)
        val respuestaMentor = servicio.mentor.responder(
            SolicitudMentor(
                tipo = TipoSolicitud.EXPLICAR_CODIGO,
                lenguaje = Lenguaje.HTML,
                codigo = "<h1>Hola</h1>",
                contexto = ContextoAprendizaje(NivelExperiencia.PRINCIPIANTE, listOf(Lenguaje.HTML), 0, emptyList(), emptyList(), emptyMap())
            )
        )
        assertFalse(respuestaMentor.esLocal)
        assertEquals("Claude (Anthropic) · claude-sonnet-4-6", respuestaMentor.proveedor)
        assertEquals("Todo funciona bien.", respuestaMentor.secciones.first().texto)

        val fragmentos = proveedor.enviarFlujo(
            SolicitudAsistente(
                sistema = "Responde breve",
                mensajes = listOf(MensajeAgente(MensajeAgente.USUARIO, "Di hola"))
            )
        ).toList()
        assertEquals(listOf("Hola ", "mundo"), fragmentos)
        assertEquals(2, cuerposRecibidos.size)
        assertTrue(cabecerasBeta.all { it == "server-side-fallback-2026-07-01" })

        val almacenLocal = AlmacenModeloLocal(contexto)
        val gestorLocal = GestorModeloLocal(
            MotorLlamaCpp(contexto),
            almacenLocal,
            MedidorMemoriaAndroid(contexto),
            contexto
        )
        val proveedorLocal = ProveedorLocal(gestorLocal, almacenLocal)
        val fabrica = FabricaProveedoresAsistente(credenciales, preferencias, proveedor, almacenLocal, proveedorLocal)
        val estado = fabrica.obtener()
        assertNotNull(estado.proveedor)
        assertNull(estado.motivo)
        assertEquals("Claude · ${PreferenciasUsuario.MODELO_IA_PREDETERMINADO}", estado.nombreVisible)
    }

    @Test
    fun proveedorMapeaErroresYRechazaCortePorLongitudEnModoAgente() = runBlocking {
        val srv = ServidorHttpSimulado { _, cuerpo ->
            if (cuerpo.contains("forzar-401")) {
                RespuestaHttpSimulada(
                    401,
                    "application/json",
                    """{"type":"error","error":{"type":"authentication_error","message":"invalid key"}}"""
                )
            } else {
                RespuestaHttpSimulada(
                    200,
                    "application/json",
                    """{"id":"msg_3","type":"message","role":"assistant","model":"claude-sonnet-4-6","content":[{"type":"text","text":"parcial"}],"stop_reason":"max_tokens","stop_sequence":null,"usage":{"input_tokens":10,"output_tokens":16000}}"""
                )
            }
        }
        servidor = srv
        credenciales.guardar(AlmacenCredenciales.CLAVE_IA, "sk-ant-prueba-simulada")
        preferencias.consentimientoIA(true)
        preferencias.proveedorIA(PreferenciasUsuario.PROVEEDOR_IA_ANTHROPIC)
        val proveedor = ProveedorAsistenteAnthropic.conUrlBase(credenciales, preferencias, "http://127.0.0.1:${srv.puerto}")

        val errorAuth = runCatching {
            proveedor.enviar(SolicitudAsistente("sys", listOf(MensajeAgente(MensajeAgente.USUARIO, "forzar-401"))))
        }.exceptionOrNull()
        assertTrue(errorAuth is ErrorAgente)
        assertEquals("La clave de API no es válida", errorAuth?.message)

        val errorCorte = runCatching {
            proveedor.enviar(
                SolicitudAsistente(
                    sistema = "sys",
                    mensajes = listOf(MensajeAgente(MensajeAgente.USUARIO, "genera todo")),
                    rechazarEnMaximoTokens = true
                )
            )
        }.exceptionOrNull()
        assertTrue(errorCorte is ErrorAgente)
        assertEquals("La respuesta se cortó por longitud; pide cambios más pequeños o en menos archivos", errorCorte?.message)
    }

    @Test
    fun perfilDispositivoDecideDesenfoqueYFormateaResumen() {
        val antiguo = PerfilDispositivo(8_000_000_000L, "arm64-v8a", 4096L, "11", Build.VERSION_CODES.R)
        assertFalse(antiguo.desenfoquePorDefecto)

        val pocaRam = PerfilDispositivo(4_000_000_000L, "x86_64", 4096L, "12", Build.VERSION_CODES.S)
        assertFalse(pocaRam.desenfoquePorDefecto)

        val justo = PerfilDispositivo(6_000_000_000L, "arm64-v8a", 4096L, "12", Build.VERSION_CODES.S)
        assertTrue(justo.desenfoquePorDefecto)

        val moderno = PerfilDispositivo(8_000_000_000L, "arm64-v8a", 4096L, "16", 36)
        assertTrue(moderno.desenfoquePorDefecto)
        assertEquals("8 GB · arm64-v8a · páginas de 4 KB · Android 16", moderno.resumen())

        val leido = PerfilDispositivo.obtener(contexto)
        assertTrue(leido.resumen().contains("páginas de"))
    }
}
