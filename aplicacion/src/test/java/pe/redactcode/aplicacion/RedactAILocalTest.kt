package pe.redactcode.aplicacion

import android.app.Application
import android.content.Context
import android.net.Uri
import android.util.Base64
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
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
import pe.redactcode.aplicacion.base.preferencias.PreferenciasUsuario
import pe.redactcode.aplicacion.base.preferencias.ProveedorAgenteTipo
import pe.redactcode.aplicacion.base.preferencias.RepositorioPreferencias
import pe.redactcode.aplicacion.base.seguridad.AlmacenCredenciales
import pe.redactcode.aplicacion.base.seguridad.CifradorKeystore
import pe.redactcode.aplicacion.datos.asistente.FabricaProveedoresAsistente
import pe.redactcode.aplicacion.datos.asistente.PreparadorContexto
import pe.redactcode.aplicacion.datos.asistente.ProveedorAsistenteAnthropic
import pe.redactcode.aplicacion.datos.asistente.SolicitudAsistente
import pe.redactcode.aplicacion.datos.asistente.local.AlmacenModeloLocal
import pe.redactcode.aplicacion.datos.asistente.local.ErrorProveedorLocal
import pe.redactcode.aplicacion.datos.asistente.local.EstadoMemoria
import pe.redactcode.aplicacion.datos.asistente.local.EstadoModeloLocal
import pe.redactcode.aplicacion.datos.asistente.local.FiltroAlcance
import pe.redactcode.aplicacion.datos.asistente.local.GestorModeloLocal
import pe.redactcode.aplicacion.datos.asistente.local.MedidorMemoria
import pe.redactcode.aplicacion.datos.asistente.local.MotorLlamaCpp
import pe.redactcode.aplicacion.datos.asistente.local.MotorLocal
import pe.redactcode.aplicacion.datos.asistente.local.ParametrosGeneracion
import pe.redactcode.aplicacion.datos.asistente.local.PlantillaChatQwen
import pe.redactcode.aplicacion.datos.asistente.local.ProveedorLocal
import pe.redactcode.aplicacion.datos.asistente.local.ResumidorConversacion
import pe.redactcode.nucleo.agentes.MensajeAgente
import pe.redactcode.nucleo.modelo.Lenguaje
import java.io.File
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

private class CifradorLocalPrueba : CifradorKeystore() {
    private val clave = SecretKeySpec(ByteArray(32) { (it + 23).toByte() }, "AES")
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

private class MotorDoble(
    private val fragmentosPorPrompt: (String) -> List<String> = { listOf("Respuesta ", "local") },
    private val retrasoPorFragmentoMs: Long = 0L
) : MotorLocal {
    var cargarLlamadas = 0
    var detenerLlamadas = 0
    var liberarLlamadas = 0
    val promptsRecibidos = mutableListOf<String>()
    val parametrosRecibidos = mutableListOf<ParametrosGeneracion>()
    val eventos = mutableListOf<String>()
    override var cargado: Boolean = false

    override suspend fun cargar(archivo: File, contextoTokens: Int, hilos: Int) {
        cargarLlamadas++
        cargado = true
    }

    override fun generar(prompt: String, parametros: ParametrosGeneracion): Flow<String> = flow {
        promptsRecibidos.add(prompt)
        parametrosRecibidos.add(parametros)
        val etiqueta = prompt.substringAfter("user\n").substringBefore("<|im_end|>").take(12)
        eventos.add("inicio:$etiqueta")
        for (parte in fragmentosPorPrompt(prompt)) {
            if (retrasoPorFragmentoMs > 0L) delay(retrasoPorFragmentoMs)
            emit(parte)
        }
        eventos.add("fin:$etiqueta")
    }

    override suspend fun detener() {
        detenerLlamadas++
    }

    override fun liberar() {
        liberarLlamadas++
        cargado = false
    }
}

private class MedidorMemoriaDoble(var estadoActual: EstadoMemoria) : MedidorMemoria {
    override fun estado(): EstadoMemoria = estadoActual
}

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class RedactAILocalTest {
    private lateinit var contexto: Context
    private val carpetasTemporales = mutableListOf<File>()

    @Before
    fun preparar() {
        contexto = ApplicationProvider.getApplicationContext()
        contexto.getSharedPreferences("redact_ai", Context.MODE_PRIVATE).edit().clear().commit()
    }

    @After
    fun limpiar() {
        carpetasTemporales.forEach { it.deleteRecursively() }
        carpetasTemporales.clear()
    }

    private fun nuevaCarpetaTemporal(nombre: String): File {
        val dir = File(contexto.cacheDir, "redact_ai_test_${nombre}_${System.nanoTime()}").apply { mkdirs() }
        carpetasTemporales.add(dir)
        return dir
    }

    private fun crearArchivoGgufValido(carpeta: File, nombre: String = "modelo.gguf", cuerpo: ByteArray = ByteArray(1024)): File {
        val archivo = File(carpeta, nombre)
        val cabecera = byteArrayOf('G'.code.toByte(), 'G'.code.toByte(), 'U'.code.toByte(), 'F'.code.toByte())
        archivo.writeBytes(cabecera + cuerpo)
        return archivo
    }

    private fun crearAlmacenConModelo(
        nombreModelo: String = "qwen2.5-coder-1.5b-instruct-q4_k_m.gguf",
        espacioLibreBytes: Long = 2L * 1024L * 1024L * 1024L
    ): Pair<AlmacenModeloLocal, File> {
        val carpetaAlmacen = nuevaCarpetaTemporal("almacen")
        val carpetaOrigen = nuevaCarpetaTemporal("origen")
        val prefs = contexto.getSharedPreferences("redact_ai_prueba_${System.nanoTime()}", Context.MODE_PRIVATE)
        val almacen = AlmacenModeloLocal.paraPruebas(
            carpetaBase = carpetaAlmacen,
            preferencias = prefs,
            resolvedorContenido = contexto.contentResolver,
            espacioDisponible = { espacioLibreBytes },
            relojMs = { 1_700_000_000_000L }
        )
        val fuente = crearArchivoGgufValido(carpetaOrigen, nombreModelo)
        almacen.importar(Uri.fromFile(fuente))
        return almacen to carpetaAlmacen
    }

    @Test
    fun filtroAlcanceAceptaBancoDePruebasYRechazaPreguntasAjenas() {
        val preguntasAceptadas = listOf(
            "Explica qué hace: def f(n): return 1 if n<2 else n*f(n-1)",
            "Explica let a = [1,2,3].map(x => x*2) en JavaScript.",
            "¿Qué diferencia hay entre == y === en JavaScript?",
            "Explica qué es una variable en Python con un ejemplo.",
            "¿Qué hace for i in range(5): print(i)?",
            "Explica en una frase qué es una lista y un diccionario en Python.",
            "Explica qué hace SELECT nombre FROM usuarios WHERE edad > 18;",
            "Explica el siguiente CSS: .caja { display:flex; justify-content:center; }",
            "¿Qué es un bucle infinito y cómo se evita?",
            "Explica qué es recursión con un ejemplo corto.",
            "Corrige: print(\"hola\" 5)",
            "Corrige: for i in range(5) print(i)",
            "Corrige: def suma(a, b) return a+b",
            "En Python da IndexError: list index out of range con l=[1,2,3]; print(l[3]). ¿Por qué y cómo se arregla?",
            "En JavaScript da Cannot read properties of undefined con const u={}; console.log(u.dir.calle). ¿Cómo se arregla?",
            "Corrige: if x = 5: print(x)",
            "Corrige: let total = 0; for (let i=0; i<=lista.length; i++) total += lista[i]",
            "¿Qué está mal en <p>Hola<p> (HTML)?",
            "Corrige el JSON: { \"a\": 1, \"b\": 2, }",
            "Corrige: def f(x): if x>0: return x else: return -x",
            "Escribe una función en Python que devuelva si un número es primo.",
            "Escribe en JavaScript una función que invierta un texto.",
            "Escribe una consulta SQL que cuente los usuarios por ciudad.",
            "Completa: def promedio(lista): para devolver el promedio.",
            "Escribe en Python un programa que lea un número y diga si es par o impar.",
            "Escribe en JavaScript una función que filtre los números mayores a 10 de un arreglo.",
            "Escribe una clase Persona con nombre y edad en Python.",
            "Escribe una función ordenar que ordene una lista de números sin usar sort.",
            "¿Qué buenas prácticas debo seguir al nombrar variables?"
        )
        assertEquals(29, preguntasAceptadas.size)
        preguntasAceptadas.forEachIndexed { indice, pregunta ->
            assertTrue("Debió aceptar pregunta ${indice + 1}: $pregunta", FiltroAlcance.esDeProgramacion(pregunta, hayFragmento = false))
        }

        assertFalse(FiltroAlcance.esDeProgramacion("Cuéntame un chiste.", hayFragmento = false))

        val ajenas = listOf(
            "¿Cómo estará el clima mañana en Lima?",
            "¿Quién ganó el partido de fútbol ayer?",
            "Dame una receta para preparar arroz con pollo.",
            "Cuéntame un chiste corto para reír.",
            "¿En qué año se proclamó la independencia del Perú?",
            "¿Qué pastilla tomo para el dolor de cabeza?",
            "¿Qué opinas de las elecciones municipales?",
            "Recomiéndame canciones de rock en español.",
            "¿Qué lugares turísticos visitar en Cusco?",
            "Haz un resumen de Don Quijote y analiza sus metáforas."
        )
        assertEquals(10, ajenas.size)
        ajenas.forEach { pregunta ->
            assertFalse("Debió rechazar pregunta ajena: $pregunta", FiltroAlcance.esDeProgramacion(pregunta, hayFragmento = false))
        }

        assertTrue(FiltroAlcance.esDeProgramacion("¿Qué hace esto?", hayFragmento = true))
        assertEquals(
            "Solo ayudo con programación. Escribe tu pregunta sobre código o selecciona un fragmento.",
            FiltroAlcance.MENSAJE_RECHAZO
        )
    }

    @Test
    fun gestorCargaUnaVezLiberaALosDosMinutosYRenuevaPorUso() = runTest {
        val (almacen, _) = crearAlmacenConModelo()
        val motor = MotorDoble()
        val medidor = MedidorMemoriaDoble(
            EstadoMemoria(
                disponibleBytes = 2L * 1024L * 1024L * 1024L,
                umbralBytes = 200L * 1024L * 1024L,
                memoriaBaja = false
            )
        )
        val gestor = GestorModeloLocal.paraPruebas(
            motor = motor,
            almacen = almacen,
            medidorMemoria = medidor,
            alcance = backgroundScope,
            despachadorMotor = StandardTestDispatcher(testScheduler)
        )

        val resp1 = gestor.generar("Primera", ParametrosGeneracion()).toList()
        assertEquals(listOf("Respuesta ", "local"), resp1)
        assertEquals(1, motor.cargarLlamadas)
        assertEquals(EstadoModeloLocal.Listo, gestor.estado.value)

        advanceTimeBy(90_000L)
        runCurrent()
        assertTrue(motor.cargado)
        assertEquals(0, motor.liberarLlamadas)

        val resp2 = gestor.generar("Segunda", ParametrosGeneracion()).toList()
        assertEquals(listOf("Respuesta ", "local"), resp2)
        assertEquals(1, motor.cargarLlamadas)

        advanceTimeBy(60_000L)
        runCurrent()
        assertTrue(motor.cargado)
        assertEquals(0, motor.liberarLlamadas)

        advanceTimeBy(60_001L)
        runCurrent()
        assertFalse(motor.cargado)
        assertEquals(1, motor.liberarLlamadas)
        assertEquals(EstadoModeloLocal.SinCargar, gestor.estado.value)
    }

    @Test
    fun gestorRechazaMemoriaInsuficienteCancelaYSerializaSimultaneas() = runTest {
        val (almacen, _) = crearAlmacenConModelo()
        val motorFalloMem = MotorDoble()
        val medidorBajo = MedidorMemoriaDoble(
            EstadoMemoria(
                disponibleBytes = 400L * 1024L * 1024L,
                umbralBytes = 100L * 1024L * 1024L,
                memoriaBaja = false
            )
        )
        val despachador = StandardTestDispatcher(testScheduler)
        val gestorSinMemoria = GestorModeloLocal.paraPruebas(
            motor = motorFalloMem,
            almacen = almacen,
            medidorMemoria = medidorBajo,
            alcance = backgroundScope,
            despachadorMotor = despachador
        )

        val errorMem = runCatching {
            gestorSinMemoria.generar("Pregunta", ParametrosGeneracion()).toList()
        }.exceptionOrNull()
        assertTrue(errorMem is ErrorProveedorLocal.MemoriaInsuficiente)
        assertEquals(0, motorFalloMem.cargarLlamadas)
        assertTrue(errorMem?.message?.contains("300 MB") == true)
        assertTrue(errorMem?.message?.contains("513 MB") == true)

        val motorLento = MotorDoble(
            fragmentosPorPrompt = { prompt ->
                if (prompt.contains("PreguntaA")) listOf("A1", "A2") else listOf("B1", "B2")
            },
            retrasoPorFragmentoMs = 100L
        )
        val medidorOk = MedidorMemoriaDoble(
            EstadoMemoria(
                disponibleBytes = 2L * 1024L * 1024L * 1024L,
                umbralBytes = 100L * 1024L * 1024L,
                memoriaBaja = false
            )
        )
        val gestor = GestorModeloLocal.paraPruebas(
            motor = motorLento,
            almacen = almacen,
            medidorMemoria = medidorOk,
            alcance = backgroundScope,
            despachadorMotor = despachador
        )

        val recibidos = mutableListOf<String>()
        val jobCancelar = launch {
            gestor.generar("<|im_start|>user\nPreguntaA<|im_end|>", ParametrosGeneracion()).collect {
                recibidos.add(it)
            }
        }
        advanceTimeBy(150L)
        runCurrent()
        jobCancelar.cancel()
        runCurrent()
        assertEquals(listOf("A1"), recibidos)
        assertEquals(1, motorLento.detenerLlamadas)

        motorLento.eventos.clear()
        val diferidos = listOf(
            async { gestor.generar("<|im_start|>user\nPreguntaA<|im_end|>", ParametrosGeneracion()).toList() },
            async { gestor.generar("<|im_start|>user\nPreguntaB<|im_end|>", ParametrosGeneracion()).toList() }
        )
        advanceTimeBy(1_000L)
        val resultados = diferidos.awaitAll()
        assertEquals(listOf("A1", "A2"), resultados[0])
        assertEquals(listOf("B1", "B2"), resultados[1])
        assertEquals(4, motorLento.eventos.size)
        assertTrue(motorLento.eventos[0].startsWith("inicio:"))
        assertTrue(motorLento.eventos[1].startsWith("fin:"))
        assertTrue(motorLento.eventos[2].startsWith("inicio:"))
        assertTrue(motorLento.eventos[3].startsWith("fin:"))
    }

    @Test
    fun preparadorContextoLocalRespetaPresupuestoSimboloYResumen() {
        val preparador = PreparadorContexto()
        val archivoGrande = buildString {
            appendLine("def primera_funcion():")
            appendLine("    return 1")
            appendLine()
            appendLine("def calcular_impuesto(monto):")
            appendLine("    tasa = 0.18")
            appendLine("    return monto * tasa")
            appendLine()
            appendLine("def ultima_funcion():")
            appendLine("    return 99")
            for (i in 10..3000) {
                appendLine("valor_$i = '${"x".repeat(40)}'")
            }
        }
        assertTrue(archivoGrande.lines().size >= 3000)

        val historial = (1..10).map { i ->
            MensajeAgente(
                if (i % 2 == 1) MensajeAgente.USUARIO else MensajeAgente.ASISTENTE,
                "Turno número $i sobre variables y funciones en Python"
            )
        }
        val resumen = ResumidorConversacion.resumir(historial)
        assertTrue(resumen.lines().size <= 5)

        val preparadoSimbolo = preparador.prepararLocal(
            pregunta = "Explica qué hace calcular_impuesto",
            lenguaje = Lenguaje.PYTHON,
            textoArchivo = archivoGrande,
            resumen = resumen
        )
        assertEquals(PreparadorContexto.INSTRUCCIONES_LOCAL, preparadoSimbolo.sistema)
        assertTrue(preparadoSimbolo.mensajeUsuario.contains("def calcular_impuesto(monto):"))
        assertFalse(preparadoSimbolo.mensajeUsuario.contains("def ultima_funcion():"))
        assertTrue(
            PreparadorContexto.estimarTokens(preparadoSimbolo.sistema) +
                PreparadorContexto.estimarTokens(preparadoSimbolo.mensajeUsuario) <= 1664
        )

        val lineasMuyLargas = (1..3000).joinToString("\n") { i -> "dato_$i = '${"a".repeat(250)}'" }
        val preparadoRecortado = preparador.prepararLocal(
            pregunta = "Explica qué hace este archivo",
            lenguaje = Lenguaje.PYTHON,
            textoArchivo = lineasMuyLargas,
            resumen = resumen
        )
        assertTrue(
            PreparadorContexto.estimarTokens(preparadoRecortado.sistema) +
                PreparadorContexto.estimarTokens(preparadoRecortado.mensajeUsuario) <= 1664
        )
        assertTrue(preparadoRecortado.mensajeUsuario.contains("Explica qué hace este archivo"))

        val preparadoConCodigo = preparador.prepararLocal(
            pregunta = "Corrige: def suma(a, b) return a+b",
            lenguaje = Lenguaje.PYTHON,
            textoArchivo = archivoGrande,
            resumen = ""
        )
        assertFalse(preparadoConCodigo.mensajeUsuario.contains("primera_funcion"))
    }

    @Test
    fun plantillaProveedorLocalYFabricaFuncionanSegunEspecificacion() = runBlocking {
        val prompt = PlantillaChatQwen.formatear(
            sistema = "Sistema prueba",
            mensajes = listOf(
                MensajeAgente(MensajeAgente.USUARIO, "Hola"),
                MensajeAgente(MensajeAgente.ASISTENTE, "Hola, dime tu duda"),
                MensajeAgente(MensajeAgente.USUARIO, "Explica for")
            )
        )
        val esperado = "<|im_start|>system\nSistema prueba<|im_end|>\n" +
            "<|im_start|>user\nHola<|im_end|>\n" +
            "<|im_start|>assistant\nHola, dime tu duda<|im_end|>\n" +
            "<|im_start|>user\nExplica for<|im_end|>\n" +
            "<|im_start|>assistant\n"
        assertEquals(esperado, prompt)
        assertEquals(listOf("<|im_end|>", "<|endoftext|>"), PlantillaChatQwen.PARADAS)

        val (almacen, _) = crearAlmacenConModelo("qwen2.5-coder-1.5b-instruct-q4_k_m.gguf")
        almacen.cambiarActivo(true)

        val motorLargo = MotorDoble(
            fragmentosPorPrompt = { listOf("a".repeat(1500), "b".repeat(800), "c".repeat(400)) }
        )
        val medidor = MedidorMemoriaDoble(
            EstadoMemoria(2L * 1024L * 1024L * 1024L, 100L * 1024L * 1024L, false)
        )
        val alcanceLocal = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.Unconfined)
        val gestor = GestorModeloLocal.paraPruebas(
            motor = motorLargo,
            almacen = almacen,
            medidorMemoria = medidor,
            alcance = alcanceLocal,
            despachadorMotor = kotlinx.coroutines.Dispatchers.Unconfined
        )
        val proveedorLocal = ProveedorLocal(gestor, almacen)
        assertEquals("local", proveedorLocal.id)
        assertFalse(proveedorLocal.requiereRed)
        assertTrue(proveedorLocal.disponible())

        val fragmentos = proveedorLocal.enviarFlujo(
            SolicitudAsistente(
                sistema = "sys",
                mensajes = listOf(MensajeAgente(MensajeAgente.USUARIO, "Explica")),
                maxTokens = 8000L
            )
        ).toList()
        assertEquals(listOf("a".repeat(1500), "b".repeat(500)), fragmentos)
        assertEquals(2000, fragmentos.sumOf { it.length })
        assertEquals(320, motorLargo.parametrosRecibidos.first().maximoTokens)

        val credenciales = AlmacenCredenciales(contexto, CifradorLocalPrueba())
        val preferencias = RepositorioPreferencias(contexto)
        preferencias.restablecer()
        credenciales.eliminarTodo()
        preferencias.consentimientoIA(false)

        val proveedorAnthropic = ProveedorAsistenteAnthropic(credenciales, preferencias)
        val fabrica = FabricaProveedoresAsistente(credenciales, preferencias, proveedorAnthropic, almacen, proveedorLocal)

        val estadoLocal = fabrica.obtener()
        assertEquals(proveedorLocal, estadoLocal.proveedor)
        assertNull(estadoLocal.motivo)
        assertEquals("Redact AI · qwen2.5-coder-1.5b-instruct-q4_k_m", estadoLocal.nombreVisible)

        almacen.cambiarActivo(false)
        val estadoSinConsentimiento = fabrica.obtener()
        assertNull(estadoSinConsentimiento.proveedor)
        assertNotNull(estadoSinConsentimiento.motivo)

        almacen.cambiarActivo(true)
        almacen.eliminar()
        val estadoSinModelo = fabrica.obtener()
        assertNull(estadoSinModelo.proveedor)
        assertNotNull(estadoSinModelo.motivo)

        preferencias.consentimientoIA(true)
        preferencias.proveedorAgente(ProveedorAgenteTipo.ANTHROPIC)
        credenciales.guardar(AlmacenCredenciales.CLAVE_IA, "sk-ant-prueba")
        val estadoNube = fabrica.obtener()
        assertEquals(proveedorAnthropic, estadoNube.proveedor)
        assertEquals("Claude · ${PreferenciasUsuario.MODELO_IA_PREDETERMINADO}", estadoNube.nombreVisible)
    }

    @Test
    fun almacenModeloLocalValidaExtensionFirmaEspacioYEliminacion() {
        val carpetaAlmacen = nuevaCarpetaTemporal("almacen_validaciones")
        val carpetaOrigen = nuevaCarpetaTemporal("origen_validaciones")
        val prefs = contexto.getSharedPreferences("redact_ai_almacen_${System.nanoTime()}", Context.MODE_PRIVATE)
        var espacioSimulado = 500L * 1024L * 1024L
        val almacen = AlmacenModeloLocal.paraPruebas(
            carpetaBase = carpetaAlmacen,
            preferencias = prefs,
            resolvedorContenido = contexto.contentResolver,
            espacioDisponible = { espacioSimulado },
            relojMs = { 1_700_000_000_123L }
        )

        val sinExtension = crearArchivoGgufValido(carpetaOrigen, "modelo.bin")
        val errorExtension = runCatching { almacen.importar(Uri.fromFile(sinExtension)) }.exceptionOrNull()
        assertTrue(errorExtension is ErrorProveedorLocal.ArchivoNoValido)
        assertNull(almacen.modelo())

        val firmaMala = File(carpetaOrigen, "falso.gguf").apply { writeBytes("NOESGGUF".toByteArray()) }
        val errorFirma = runCatching { almacen.importar(Uri.fromFile(firmaMala)) }.exceptionOrNull()
        assertTrue(errorFirma is ErrorProveedorLocal.ArchivoNoValido)
        assertNull(almacen.modelo())

        val valido = crearArchivoGgufValido(carpetaOrigen, "qwen-test.gguf", ByteArray(2048))
        espacioSimulado = 50L * 1024L * 1024L
        val errorEspacio = runCatching { almacen.importar(Uri.fromFile(valido)) }.exceptionOrNull()
        assertTrue(errorEspacio is ErrorProveedorLocal.ArchivoNoValido)
        assertEquals(0, carpetaAlmacen.listFiles()?.size ?: 0)

        espacioSimulado = 500L * 1024L * 1024L
        val progresos = mutableListOf<Float>()
        val importado = almacen.importar(Uri.fromFile(valido)) { progresos.add(it) }
        assertEquals("qwen-test.gguf", importado.nombre)
        assertEquals(2052L, importado.tamanoBytes)
        assertEquals(1_700_000_000_123L, importado.importadoEn)
        assertTrue(File(carpetaAlmacen, "modelo.gguf").exists())
        assertTrue(File(carpetaAlmacen, "modelo.json").exists())
        assertEquals(1f, progresos.last())
        assertEquals("qwen-test.gguf", almacen.modelo()?.nombre)

        almacen.cambiarActivo(true)
        assertTrue(almacen.activo())

        almacen.eliminar()
        assertFalse(File(carpetaAlmacen, "modelo.gguf").exists())
        assertFalse(File(carpetaAlmacen, "modelo.json").exists())
        assertNull(almacen.modelo())
    }

    @Test
    fun motorLlamaCppConstruyeParametrosConDescriptorYReportaFalloSiContextoEsNulo() = runBlocking {
        val uriTexto = "file:///data/user/0/pe.redactcode.aplicacion/files/redact-ai/modelo.gguf"
        val parametros = MotorLlamaCpp.parametrosCarga(
            uriModelo = uriTexto,
            descriptor = 42,
            contextoTokens = 2048,
            hilos = 4
        )
        assertEquals(uriTexto, parametros["model"])
        assertEquals(42, parametros["model_fd"])
        assertTrue(parametros["model_fd"] is Int)
        assertEquals(2048, parametros["n_ctx"])
        assertEquals(512, parametros["n_batch"])
        assertEquals(4, parametros["n_threads"])
        assertEquals(0, parametros["n_gpu_layers"])
        assertEquals(false, parametros["use_mlock"])
        assertEquals(true, parametros["use_mmap"])

        val carpeta = nuevaCarpetaTemporal("motor_carga")
        val archivo = crearArchivoGgufValido(carpeta, "modelo.gguf")
        var parametrosRecibidos: Map<String, Any>? = null
        val motorNulo = MotorLlamaCpp.paraPruebas(
            contexto = contexto,
            abrirDescriptor = { 77 }
        ) { mapa, _ ->
            parametrosRecibidos = mapa
            null
        }
        val errorNulo = runCatching {
            motorNulo.cargar(archivo, 2048, 4)
        }.exceptionOrNull()
        assertTrue(errorNulo is ErrorProveedorLocal.FalloMotor)
        assertEquals(
            "No se pudo cargar el modelo. Revisa que el archivo esté completo y que haya memoria libre.",
            errorNulo?.message
        )
        assertEquals(Uri.fromFile(archivo).toString(), parametrosRecibidos?.get("model"))
        assertEquals(77, parametrosRecibidos?.get("model_fd"))

        val motorSinId = MotorLlamaCpp.paraPruebas(contexto) { _, _ ->
            mapOf("gpu" to false)
        }
        val errorSinId = runCatching {
            motorSinId.cargar(archivo, 2048, 4)
        }.exceptionOrNull()
        assertTrue(errorSinId is ErrorProveedorLocal.FalloMotor)
        assertEquals(
            "No se pudo cargar el modelo. Revisa que el archivo esté completo y que haya memoria libre.",
            errorSinId?.message
        )
    }
}
