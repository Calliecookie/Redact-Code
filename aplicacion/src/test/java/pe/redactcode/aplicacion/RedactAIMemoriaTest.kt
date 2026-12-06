package pe.redactcode.aplicacion

import android.app.Application
import android.content.Context
import android.os.Looper
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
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
import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import pe.redactcode.aplicacion.base.archivos.GestorArchivos
import pe.redactcode.aplicacion.base.base_datos.BaseDatosRedactCode
import pe.redactcode.aplicacion.base.base_datos.ProyectoEntidad
import pe.redactcode.aplicacion.base.diseno.PaletaRedact
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.TemaRedact
import pe.redactcode.aplicacion.base.ejecucion.MotorJavaScriptCompuesto
import pe.redactcode.aplicacion.base.ejecucion.MotorJavaScriptSandbox
import pe.redactcode.aplicacion.base.ejecucion.PuentePython
import pe.redactcode.aplicacion.base.preferencias.RepositorioPreferencias
import pe.redactcode.aplicacion.base.seguridad.AlmacenCredenciales
import pe.redactcode.aplicacion.base.seguridad.CifradorKeystore
import pe.redactcode.aplicacion.datos.PlantillaProyecto
import pe.redactcode.aplicacion.datos.RepositorioGitHub
import pe.redactcode.aplicacion.datos.RepositorioProyectos
import pe.redactcode.aplicacion.datos.ServicioCodigo
import pe.redactcode.aplicacion.datos.asistente.EstadoProveedorAsistente
import pe.redactcode.aplicacion.datos.asistente.FabricaAsistente
import pe.redactcode.aplicacion.datos.asistente.PreparadorContexto
import pe.redactcode.aplicacion.datos.asistente.ProveedorAsistente
import pe.redactcode.aplicacion.datos.asistente.ProveedorAsistenteAnthropic
import pe.redactcode.aplicacion.datos.asistente.RespuestaAsistente
import pe.redactcode.aplicacion.datos.asistente.SolicitudAsistente
import pe.redactcode.aplicacion.datos.asistente.local.AlmacenConversaciones
import pe.redactcode.aplicacion.datos.asistente.local.AlmacenModeloLocal
import pe.redactcode.aplicacion.datos.asistente.local.ContadorContexto
import pe.redactcode.aplicacion.datos.asistente.local.ConversacionLocalGuardada
import pe.redactcode.aplicacion.datos.asistente.local.EscrituraMensajeLocal
import pe.redactcode.aplicacion.datos.asistente.local.EstadoMemoria
import pe.redactcode.aplicacion.datos.asistente.local.EstadoModeloLocal
import pe.redactcode.aplicacion.datos.asistente.local.FiltroAlcance
import pe.redactcode.aplicacion.datos.asistente.local.MedidorMemoria
import pe.redactcode.aplicacion.datos.asistente.local.NivelContexto
import pe.redactcode.aplicacion.datos.asistente.local.TipoEscrituraMensaje
import pe.redactcode.aplicacion.funcionalidades.ajustes.RedactAIViewModel
import pe.redactcode.aplicacion.funcionalidades.ajustes.SeccionAjustes
import pe.redactcode.aplicacion.funcionalidades.ajustes.buscarEnAjustes
import pe.redactcode.aplicacion.funcionalidades.ajustes.secciones.SeccionRedactAI
import pe.redactcode.aplicacion.funcionalidades.espacio.agente.AgenteViewModel
import pe.redactcode.aplicacion.funcionalidades.espacio.agente.EstadoEscrituraLocal
import pe.redactcode.aplicacion.funcionalidades.espacio.agente.PanelAgente
import pe.redactcode.aplicacion.funcionalidades.terminal.ServicioPuenteTerminal
import pe.redactcode.nucleo.agentes.MensajeAgente
import pe.redactcode.nucleo.agentes.PermisosAgente
import pe.redactcode.nucleo.github.ClienteGitHub
import pe.redactcode.nucleo.javascript.MotorRhino
import pe.redactcode.nucleo.javascript.ServicioJavaScript
import pe.redactcode.nucleo.modelo.Lenguaje
import java.io.File

private class MedidorMemoriaMemoriaTest : MedidorMemoria {
    override fun estado(): EstadoMemoria = EstadoMemoria(2L * 1024L * 1024L * 1024L, 128L * 1024L * 1024L, false)
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "w420dp-h900dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class RedactAIMemoriaTest {
    @get:Rule
    val compose = createComposeRule()

    private lateinit var contexto: Context
    private lateinit var bd: BaseDatosRedactCode
    private lateinit var archivos: GestorArchivos
    private lateinit var proyectos: RepositorioProyectos
    private lateinit var preferencias: RepositorioPreferencias
    private lateinit var credenciales: AlmacenCredenciales
    private lateinit var motor: MotorJavaScriptCompuesto
    private lateinit var servicio: ServicioCodigo
    private lateinit var clienteGitHub: ClienteGitHub
    private lateinit var repoGitHub: RepositorioGitHub
    private val carpetas = mutableListOf<File>()

    @Before
    fun preparar() {
        contexto = ApplicationProvider.getApplicationContext()
        bd = Room.inMemoryDatabaseBuilder(contexto, BaseDatosRedactCode::class.java).allowMainThreadQueries().build()
        archivos = GestorArchivos(contexto).apply { raiz.deleteRecursively(); raiz.mkdirs() }
        proyectos = RepositorioProyectos(bd.proyectoDao(), bd.archivoDao(), archivos)
        preferencias = RepositorioPreferencias(contexto)
        credenciales = AlmacenCredenciales(contexto, CifradorKeystore())
        motor = MotorJavaScriptCompuesto(MotorJavaScriptSandbox(contexto), MotorRhino())
        servicio = ServicioCodigo(PuentePython(contexto), ServicioJavaScript(motor, motor), ProveedorAsistenteAnthropic(credenciales, preferencias))
        clienteGitHub = ClienteGitHub(proveedorToken = { null })
        repoGitHub = RepositorioGitHub(clienteGitHub, credenciales, proyectos)
        runBlocking { preferencias.restablecer() }
    }

    @After
    fun cerrar() {
        motor.cerrar()
        bd.close()
        archivos.raiz.deleteRecursively()
        carpetas.forEach { it.deleteRecursively() }
        carpetas.clear()
    }

    private fun nuevaCarpeta(nombre: String): File {
        val dir = File(contexto.cacheDir, "redact_ai_memoria_${nombre}_${System.nanoTime()}").apply { mkdirs() }
        carpetas.add(dir)
        return dir
    }

    private fun crearProyecto(nombre: String = "ProyectoMemoria"): ProyectoEntidad = runBlocking {
        proyectos.obtener(proyectos.crear(nombre, "", PlantillaProyecto.PYTHON))!!
    }

    private fun esperar(condicion: () -> Boolean) {
        val limite = System.currentTimeMillis() + 8_000
        while (System.currentTimeMillis() < limite) {
            shadowOf(Looper.getMainLooper()).idle()
            compose.waitForIdle()
            if (condicion()) return
            Thread.sleep(20)
        }
        assertTrue("Tiempo agotado esperando la condición", condicion())
    }

    private fun contraste(a: Color, b: Color): Double {
        val la = a.luminance().toDouble()
        val lb = b.luminance().toDouble()
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }

    private fun crearAgenteLocal(
        proyectoId: Long,
        almacenConversaciones: AlmacenConversaciones,
        solicitudes: MutableList<SolicitudAsistente> = mutableListOf(),
        respuestaPorTurno: (Int) -> String = { n -> "Respuesta corta #$n sobre Python" },
        escribirDirecto: () -> Boolean = { false }
    ): AgenteViewModel {
        var contadorLlamadas = 0
        val proveedorFalso = object : ProveedorAsistente {
            override val id = "local"
            override val nombre = "Redact AI"
            override val requiereRed = false
            override suspend fun disponible() = true
            override suspend fun enviar(solicitud: SolicitudAsistente): RespuestaAsistente {
                throw AssertionError("En modo local debe usarse enviarFlujo")
            }

            override fun enviarFlujo(solicitud: SolicitudAsistente): Flow<String> = flow {
                contadorLlamadas++
                solicitudes.add(solicitud)
                emit(respuestaPorTurno(contadorLlamadas))
            }
        }
        val fabrica = object : FabricaAsistente {
            override suspend fun obtener() = EstadoProveedorAsistente(proveedorFalso, null, "Redact AI · qwen-demo")
            override suspend fun permisos() = PermisosAgente()
        }
        val puente = ServicioPuenteTerminal(contexto, servicio, preferencias, clienteGitHub, repoGitHub)
        return AgenteViewModel(
            estadoGuardado = SavedStateHandle(mapOf("proyectoId" to proyectoId)),
            proyectos = proyectos,
            fabrica = fabrica,
            preparadorContexto = PreparadorContexto(),
            puente = puente,
            repositorioPreferencias = preferencias,
            estadoModeloLocal = MutableStateFlow(EstadoModeloLocal.SinCargar),
            leerEscribirDirecto = escribirDirecto,
            almacenConversaciones = almacenConversaciones
        )
    }

    @Test
    fun contadorContextoCalculaNivelesYFormatoEn69_70_84Y85PorCiento() {
        fun textoParaTokens(tokens: Int): String = "a".repeat(tokens * 3)

        val estado69 = ContadorContexto.calcular(
            instrucciones = textoParaTokens(100),
            resumen = textoParaTokens(200),
            turnos = listOf(MensajeAgente(MensajeAgente.USUARIO, textoParaTokens(793))),
            total = 2048,
            reservaRespuesta = 320
        )
        assertEquals(1413, estado69.usados)
        assertEquals(635, estado69.queda)
        assertEquals(69, estado69.porcentaje)
        assertEquals(NivelContexto.Normal, estado69.nivel)
        assertEquals("≈ 1 413 / 2 048 · 69 %", ContadorContexto.formatearTexto(estado69))
        assertEquals("Contexto usado: 69 por ciento", ContadorContexto.descripcionAccesible(estado69))

        val estado70 = ContadorContexto.calcular(
            instrucciones = textoParaTokens(100),
            resumen = textoParaTokens(200),
            turnos = listOf(MensajeAgente(MensajeAgente.USUARIO, textoParaTokens(814))),
            total = 2048,
            reservaRespuesta = 320
        )
        assertEquals(70, estado70.porcentaje)
        assertEquals(NivelContexto.Cerca, estado70.nivel)

        val estado84 = ContadorContexto.calcular(
            instrucciones = textoParaTokens(100),
            resumen = textoParaTokens(200),
            turnos = listOf(MensajeAgente(MensajeAgente.USUARIO, textoParaTokens(1100))),
            total = 2048,
            reservaRespuesta = 320
        )
        assertEquals(84, estado84.porcentaje)
        assertEquals(NivelContexto.Cerca, estado84.nivel)

        val estado85 = ContadorContexto.calcular(
            instrucciones = textoParaTokens(100),
            resumen = textoParaTokens(200),
            turnos = listOf(MensajeAgente(MensajeAgente.USUARIO, textoParaTokens(1121))),
            total = 2048,
            reservaRespuesta = 320
        )
        assertEquals(85, estado85.porcentaje)
        assertEquals(NivelContexto.Lleno, estado85.nivel)
    }

    @Test
    fun prepararLocalConHistorialLargoRespetaLimiteYOrdenDeRecorte() {
        val preparador = PreparadorContexto()
        val turnos = listOf(
            MensajeAgente(MensajeAgente.USUARIO, "TURNO_1_ANTIGUO " + "x".repeat(450)),
            MensajeAgente(MensajeAgente.ASISTENTE, "RESPUESTA_1_ANTIGUA " + "y".repeat(450)),
            MensajeAgente(MensajeAgente.USUARIO, "TURNO_2_ANTIGUO " + "z".repeat(450)),
            MensajeAgente(MensajeAgente.ASISTENTE, "RESPUESTA_2_ANTIGUA " + "w".repeat(450)),
            MensajeAgente(MensajeAgente.USUARIO, "INTERCAMBIO_PENULTIMO_U"),
            MensajeAgente(MensajeAgente.ASISTENTE, "INTERCAMBIO_PENULTIMO_A"),
            MensajeAgente(MensajeAgente.USUARIO, "INTERCAMBIO_ULTIMO_U"),
            MensajeAgente(MensajeAgente.ASISTENTE, "INTERCAMBIO_ULTIMO_A")
        )
        val resumenLargo = (1..8).joinToString("\n") { i -> "Linea resumen $i " + "r".repeat(60) }
        val codigo = (1..40).joinToString("\n") { i -> "variable_$i = 'fragmento_archivo_${"c".repeat(40)}'" }

        val resultado = preparador.prepararLocal(
            pregunta = "Explica la función principal",
            lenguaje = Lenguaje.PYTHON,
            textoArchivo = codigo,
            resumen = resumenLargo,
            turnosRecientes = turnos
        )

        val totalTokens = PreparadorContexto.estimarTokens(resultado.sistema) +
            PreparadorContexto.estimarTokens(resultado.mensajeUsuario)
        assertTrue(totalTokens <= 2048 - 320)
        assertTrue(totalTokens <= PreparadorContexto.PRESUPUESTO_TOKENS_LOCAL)
        assertFalse(resultado.mensajeUsuario.contains("TURNO_1_ANTIGUO"))
        assertTrue(resultado.mensajeUsuario.contains("INTERCAMBIO_PENULTIMO_U"))
        assertTrue(resultado.mensajeUsuario.contains("INTERCAMBIO_PENULTIMO_A"))
        assertTrue(resultado.mensajeUsuario.contains("INTERCAMBIO_ULTIMO_U"))
        assertTrue(resultado.mensajeUsuario.contains("INTERCAMBIO_ULTIMO_A"))
        assertTrue(resultado.mensajeUsuario.contains("Linea resumen 8"))

        val fragmentoGrande = (1..40).joinToString("\n") { i -> "linea_codigo_$i = '${"f".repeat(70)}'" }
        val sinTurnos = preparador.prepararLocal(
            pregunta = "Explica este bloque",
            lenguaje = Lenguaje.PYTHON,
            textoArchivo = fragmentoGrande,
            resumen = "Resumen importante que debe sobrevivir",
            turnosRecientes = listOf(
                MensajeAgente(MensajeAgente.USUARIO, "TURNO_QUE_SE_RECORTA " + "q".repeat(1600)),
                MensajeAgente(MensajeAgente.ASISTENTE, "RESP_QUE_SE_RECORTA " + "a".repeat(1600))
            )
        )
        assertFalse(sinTurnos.mensajeUsuario.contains("TURNO_QUE_SE_RECORTA"))
        assertTrue(sinTurnos.mensajeUsuario.contains("Resumen importante que debe sobrevivir"))
        assertTrue(sinTurnos.mensajeUsuario.contains("linea_codigo_1"))
        val tokensSinTurnos = PreparadorContexto.estimarTokens(sinTurnos.sistema) +
            PreparadorContexto.estimarTokens(sinTurnos.mensajeUsuario)
        assertTrue(tokensSinTurnos <= 2048 - 320)
    }

    @Test
    fun comandoCompactarDejaDosIntercambiosResumenHasta8LineasYBajaElPorcentaje() {
        val proyecto = crearProyecto("ProyectoCompactar")
        val almacen = AlmacenConversaciones.paraPruebas(nuevaCarpeta("compactar"))
        val solicitudes = mutableListOf<SolicitudAsistente>()
        val vm = crearAgenteLocal(
            proyectoId = proyecto.id,
            almacenConversaciones = almacen,
            solicitudes = solicitudes,
            respuestaPorTurno = { n ->
                "```python\nresultado_$n = '${"k".repeat(420)}'\n```"
            },
            escribirDirecto = { true }
        )

        esperar { vm.estado.value.modoLocal }
        repeat(4) { indice ->
            vm.enviar("Pregunta número ${indice + 1} sobre Python ${"p".repeat(360)}", "main.py", mapOf("main.py" to "x = 1\n"))
            esperar { !vm.estado.value.trabajando && vm.estado.value.conversacion.size == (indice + 1) * 2 }
            if (vm.estado.value.escrituraPendiente != null) {
                vm.confirmarEscritura(exito = true, nombreArchivo = "main.py")
            }
        }

        val porcentajeAntes = vm.estado.value.contadorContexto.porcentaje
        assertTrue("El porcentaje debió superar 70 %, fue $porcentajeAntes", porcentajeAntes >= 70)
        val llamadasAntes = solicitudes.size

        vm.enviar("/compactar", null, emptyMap())
        esperar { vm.estado.value.avisoCompactacion != null }

        assertEquals(llamadasAntes, solicitudes.size)
        val estado = vm.estado.value
        val turnosActivos = estado.conversacion.drop(estado.inicioContextoLocal)
        assertEquals(4, turnosActivos.size)
        assertTrue(estado.resumenLocal.isNotBlank())
        assertTrue(estado.resumenLocal.lines().size <= 8)
        assertTrue(estado.resumenLocal.contains("Código escrito en main.py"))
        assertTrue(estado.contadorContexto.porcentaje < porcentajeAntes)
        assertEquals(
            "Contexto liberado: $porcentajeAntes % → ${estado.contadorContexto.porcentaje} %",
            estado.avisoCompactacion
        )
    }

    @Test
    fun compactacionAutomaticaSeActivaCuandoQuedanMenosDe300Tokens() {
        val proyecto = crearProyecto("ProyectoAutoCompactar")
        val almacen = AlmacenConversaciones.paraPruebas(nuevaCarpeta("autocompactar"))
        val solicitudes = mutableListOf<SolicitudAsistente>()
        val vm = crearAgenteLocal(
            proyectoId = proyecto.id,
            almacenConversaciones = almacen,
            solicitudes = solicitudes,
            respuestaPorTurno = { n -> "Respuesta larga #$n en Python " + "r".repeat(650) }
        )

        esperar { vm.estado.value.modoLocal }
        repeat(4) { indice ->
            vm.enviar("Consulta Python #$indice " + "u".repeat(480), null, emptyMap())
            esperar { !vm.estado.value.trabajando && vm.estado.value.conversacion.size == (indice + 1) * 2 }
        }

        assertTrue(
            "Debían quedar menos de 300 tokens, quedan ${vm.estado.value.contadorContexto.queda}",
            vm.estado.value.contadorContexto.queda < 300
        )

        vm.enviar("Última pregunta sobre listas en Python", null, emptyMap())
        esperar { !vm.estado.value.trabajando && vm.estado.value.conversacion.size == 10 }

        assertEquals(AgenteViewModel.AVISO_COMPACTACION_AUTOMATICA, vm.estado.value.avisoCompactacion)
        assertTrue(vm.estado.value.resumenLocal.isNotBlank())
        assertEquals(6, vm.estado.value.conversacion.drop(vm.estado.value.inicioContextoLocal).size)
        assertNull(vm.estado.value.error)
        assertTrue(solicitudes.last().mensajes.single().texto.contains("Resumen previo:"))
    }

    @Test
    fun almacenConversacionesGuardaCargaCap200ArchivoDanadoYBorrado() {
        val carpeta = nuevaCarpeta("almacen_conv")
        val almacen = AlmacenConversaciones.paraPruebas(carpeta)

        val inicial = ConversacionLocalGuardada(
            resumen = "Usuario: hola",
            inicioContexto = 0,
            mensajes = listOf(
                MensajeAgente(MensajeAgente.USUARIO, "Explica print"),
                MensajeAgente(MensajeAgente.ASISTENTE, "```python\nprint(1)\n```")
            ),
            mensajesLocales = setOf(1),
            escrituras = mapOf(1 to EscrituraMensajeLocal(TipoEscrituraMensaje.ESCRITO, "main.py"))
        )
        almacen.guardar(10L, inicial)
        assertFalse(File(carpeta, "10.json.tmp").exists())

        val leida = almacen.leer(10L)
        assertEquals(inicial, leida)

        val muchos = (1..210).map { i ->
            MensajeAgente(
                if (i % 2 == 1) MensajeAgente.USUARIO else MensajeAgente.ASISTENTE,
                "Mensaje número $i"
            )
        }
        val guardada = almacen.guardar(20L, ConversacionLocalGuardada(mensajes = muchos, mensajesLocales = setOf(1, 209)))
        assertEquals(200, guardada.mensajes.size)
        assertEquals("Mensaje número 11", guardada.mensajes.first().texto)
        assertTrue(guardada.resumen.isNotBlank())
        assertTrue(guardada.resumen.lines().size <= 8)
        assertEquals(200, almacen.leer(20L).mensajes.size)

        File(carpeta, "30.json").writeText("{json roto sin cerrar", Charsets.UTF_8)
        val danada = almacen.leer(30L)
        assertTrue(danada.mensajes.isEmpty())
        assertEquals("", danada.resumen)

        almacen.borrar(10L)
        assertTrue(almacen.leer(10L).mensajes.isEmpty())
        assertEquals(200, almacen.leer(20L).mensajes.size)

        almacen.borrarTodas()
        assertTrue(almacen.leer(20L).mensajes.isEmpty())
    }

    @Test
    fun conversacionPersistePorProyectoAlRecrearViewModelYSeBorraDesdeAjustes() {
        val proyectoA = crearProyecto("ProyectoA")
        val proyectoB = crearProyecto("ProyectoB")
        val carpetaChats = nuevaCarpeta("chats_proyectos")
        val almacen = AlmacenConversaciones.paraPruebas(carpetaChats)

        val vm1 = crearAgenteLocal(proyectoA.id, almacen)
        esperar { vm1.estado.value.modoLocal }
        vm1.enviar("Haz una calculadora en Python", null, emptyMap())
        esperar { !vm1.estado.value.trabajando && vm1.estado.value.conversacion.size == 2 }

        val vm1Recreado = crearAgenteLocal(proyectoA.id, almacen)
        esperar { vm1Recreado.estado.value.conversacion.size == 2 }
        assertEquals("Haz una calculadora en Python", vm1Recreado.estado.value.conversacion[0].texto)
        assertEquals("Respuesta corta #1 sobre Python", vm1Recreado.estado.value.conversacion[1].texto)

        val vmOtroProyecto = crearAgenteLocal(proyectoB.id, almacen)
        esperar { vmOtroProyecto.estado.value.modoLocal }
        assertTrue(vmOtroProyecto.estado.value.conversacion.isEmpty())

        val vmB = crearAgenteLocal(proyectoB.id, almacen)
        esperar { vmB.estado.value.modoLocal }
        vmB.enviar("Explica una función", null, emptyMap())
        esperar { !vmB.estado.value.trabajando && vmB.estado.value.conversacion.size == 2 }

        val resultadosBusqueda = buscarEnAjustes("conversaciones")
        assertTrue(resultadosBusqueda.opciones.any {
            it.seccion == SeccionAjustes.REDACT_AI && it.titulo == "Borrar todas las conversaciones"
        })

        val carpetaModelo = nuevaCarpeta("modelo_ajustes")
        val prefs = contexto.getSharedPreferences("ajustes_memoria_${System.nanoTime()}", Context.MODE_PRIVATE)
        val almacenModelo = AlmacenModeloLocal.paraPruebas(
            carpetaBase = carpetaModelo,
            preferencias = prefs,
            resolvedorContenido = contexto.contentResolver,
            espacioDisponible = { 4L * 1024L * 1024L * 1024L }
        )
        val vmAjustes = RedactAIViewModel.paraPruebas(
            almacen = almacenModelo,
            medidorMemoria = MedidorMemoriaMemoriaTest(),
            almacenConversaciones = almacen
        )
        compose.setContent {
            TemaRedact(oscuro = true, animaciones = false) {
                Box(Modifier.width(360.dp).height(800.dp)) {
                    Column(
                        Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(Redact.espacio.veinte)
                    ) {
                        SeccionRedactAI(vmAjustes)
                    }
                }
            }
        }
        compose.onNodeWithText("Borrar todas las conversaciones").performScrollTo().performClick()
        compose.onNodeWithText("Se eliminarán todos los chats guardados de Redact AI en este teléfono.").assertIsDisplayed()
        compose.onNodeWithText("Borrar").performClick()

        esperar { vmAjustes.estado.value.conversacionesBorradas }
        assertTrue(almacen.leer(proyectoA.id).mensajes.isEmpty())
        assertTrue(almacen.leer(proyectoB.id).mensajes.isEmpty())
    }

    @Test
    fun filtroAceptaNuevasPalabrasArchivoAbiertoYOrdenesConBarra() {
        assertTrue(FiltroAlcance.esDeProgramacion("haz una calculadora", hayFragmento = false))
        assertTrue(FiltroAlcance.esDeProgramacion("haz una calculadora", hayFragmento = true))
        assertTrue(FiltroAlcance.esDeProgramacion("crea un hola mundo", hayFragmento = false))
        assertTrue(FiltroAlcance.esDeProgramacion("haz un juego sencillo", hayFragmento = false))
        assertTrue(FiltroAlcance.esDeProgramacion("arma una pagina web con formulario y boton", hayFragmento = false))
        assertTrue(FiltroAlcance.esDeProgramacion("imprime los numeros con suma y resta", hayFragmento = false))
        assertTrue(FiltroAlcance.esDeProgramacion("necesito ordenar y buscar en un menu", hayFragmento = false))

        assertFalse(FiltroAlcance.esDeProgramacion("¿quién ganó el mundial?", hayFragmento = false))
        assertTrue(FiltroAlcance.esDeProgramacion("¿quién ganó el mundial?", hayFragmento = true))
        assertTrue(FiltroAlcance.esDeProgramacion("/compactar", hayFragmento = false))
    }

    @Test
    fun contadorYBotonCompactarCumplenContrasteAa48DpY200PorCientoEnLosTresTemas() {
        val variantes = listOf(
            "claro" to PaletaRedact.para(oscuro = false, altoContraste = false),
            "oscuro" to PaletaRedact.para(oscuro = true, altoContraste = false),
            "claro alto contraste" to PaletaRedact.para(oscuro = false, altoContraste = true),
            "oscuro alto contraste" to PaletaRedact.para(oscuro = true, altoContraste = true)
        )
        variantes.forEach { (nombre, c) ->
            assertTrue("$nombre aviso/celda", contraste(c.aviso, c.celda) >= 4.5)
            assertTrue("$nombre error/celda", contraste(c.error, c.celda) >= 4.5)
            assertTrue("$nombre textoTintado/acentoSuave", contraste(c.textoTintado, c.acentoSuave) >= 4.5)
        }

        val proyecto = crearProyecto("ProyectoUiContador")
        val almacen = AlmacenConversaciones.paraPruebas(nuevaCarpeta("ui_contador"))
        val mensajeLargo = "x".repeat(1450 * 3)
        almacen.guardar(
            proyecto.id,
            ConversacionLocalGuardada(
                mensajes = listOf(
                    MensajeAgente(MensajeAgente.USUARIO, "Haz una calculadora"),
                    MensajeAgente(MensajeAgente.ASISTENTE, mensajeLargo)
                ),
                mensajesLocales = setOf(1)
            )
        )
        val vm = crearAgenteLocal(proyecto.id, almacen)
        esperar { vm.estado.value.contadorContexto.nivel == NivelContexto.Lleno }

        val modos = listOf(false to false, true to false, false to true, true to true)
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
                        Box(Modifier.width(320.dp).height(800.dp).testTag("raizPanelMemoria")) {
                            PanelAgente(
                                vm = vm,
                                archivoActivo = "main.py",
                                textosAbiertos = { mapOf("main.py" to "print(1)\n") },
                                alAbrirAjustes = {},
                                alGuardarTodo = {}
                            )
                        }
                    }
                }
            }
        }

        fun sinCorteHorizontal(texto: String) {
            val limitesRaiz = compose.onNodeWithTag("raizPanelMemoria").fetchSemanticsNode().boundsInRoot
            val nodos = compose.onAllNodesWithText(texto, useUnmergedTree = true).fetchSemanticsNodes()
            assertTrue("No se encontró '$texto'", nodos.isNotEmpty())
            nodos.forEach { nodo ->
                val limites = nodo.boundsInRoot
                assertTrue("Texto '$texto' cortado a la izquierda", limites.left >= limitesRaiz.left - 1f)
                assertTrue("Texto '$texto' cortado a la derecha", limites.right <= limitesRaiz.right + 1f)
            }
        }

        val textoEsperado = ContadorContexto.formatearTexto(vm.estado.value.contadorContexto)
        val descripcionEsperada = ContadorContexto.descripcionAccesible(vm.estado.value.contadorContexto)

        for (indice in modos.indices) {
            indiceModo = indice
            compose.waitForIdle()
            compose.onNodeWithContentDescription(descripcionEsperada).assertIsDisplayed()
            sinCorteHorizontal(textoEsperado)
            sinCorteHorizontal("Compacta para liberar espacio")
            compose.onNodeWithText("Compactar").performScrollTo().assertHeightIsAtLeast(48.dp)
            sinCorteHorizontal("Compactar")
        }
    }

    @Test
    fun modoNubeNoMuestraContadorNiConfirmacionDeNuevaConversacion() {
        val proyecto = crearProyecto("ProyectoNube")
        val proveedorNube = object : ProveedorAsistente {
            override val id = "nube"
            override val nombre = "Proveedor nube"
            override val requiereRed = true
            override suspend fun disponible() = true
            override suspend fun enviar(solicitud: SolicitudAsistente) = RespuestaAsistente(
                texto = """{"resumen":"Respuesta en nube.","cambios":[]}""",
                modelo = "nube"
            )
        }
        val fabrica = object : FabricaAsistente {
            override suspend fun obtener() = EstadoProveedorAsistente(proveedorNube, null, "Claude · demo")
            override suspend fun permisos() = PermisosAgente()
        }
        val almacen = AlmacenConversaciones.paraPruebas(nuevaCarpeta("nube_sin_cambios"))
        val puente = ServicioPuenteTerminal(contexto, servicio, preferencias, clienteGitHub, repoGitHub)
        val vm = AgenteViewModel(
            estadoGuardado = SavedStateHandle(mapOf("proyectoId" to proyecto.id)),
            proyectos = proyectos,
            fabrica = fabrica,
            preparadorContexto = PreparadorContexto(),
            puente = puente,
            repositorioPreferencias = preferencias,
            almacenConversaciones = almacen
        )

        compose.setContent {
            TemaRedact(oscuro = false, animaciones = false) {
                Box(Modifier.width(390.dp).height(780.dp)) {
                    PanelAgente(vm, "main.py", { mapOf("main.py" to "print(1)\n") }, {}, {})
                }
            }
        }

        compose.onNode(hasSetTextAction()).performTextInput("Revisa main.py")
        compose.onNodeWithText("Enviar al agente").performClick()
        esperar { vm.estado.value.conversacion.size == 2 }

        compose.onAllNodesWithText("Compactar").assertCountEquals(0)
        compose.onAllNodesWithText("Cerca del límite").assertCountEquals(0)
        compose.onNodeWithContentDescription("Nueva conversación").performClick()
        compose.waitForIdle()
        assertTrue(vm.estado.value.conversacion.isEmpty())
    }

    @Test
    fun nuevaConversacionLocalPideConfirmacionYAlAceptarBorraArchivo() {
        val proyecto = crearProyecto("ProyectoConfirmarBorrado")
        val almacen = AlmacenConversaciones.paraPruebas(nuevaCarpeta("confirmar_borrado"))
        val vm = crearAgenteLocal(proyecto.id, almacen)
        esperar { vm.estado.value.modoLocal }

        compose.setContent {
            TemaRedact(oscuro = false, animaciones = false) {
                Box(Modifier.width(390.dp).height(780.dp)) {
                    PanelAgente(vm, "main.py", { mapOf("main.py" to "print(1)\n") }, {}, {})
                }
            }
        }

        compose.onNode(hasSetTextAction()).performTextInput("Haz una calculadora en Python")
        compose.onNodeWithText("Enviar al agente").performClick()
        esperar { !vm.estado.value.trabajando && vm.estado.value.conversacion.size == 2 }
        assertEquals(2, almacen.leer(proyecto.id).mensajes.size)

        compose.onNodeWithContentDescription("Nueva conversación").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Se borrará la conversación guardada de este proyecto en el teléfono.").assertIsDisplayed()
        compose.onNodeWithText("Cancelar").performClick()
        compose.waitForIdle()
        assertEquals(2, vm.estado.value.conversacion.size)
        assertEquals(2, almacen.leer(proyecto.id).mensajes.size)

        compose.onNodeWithContentDescription("Nueva conversación").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Borrar").performClick()
        esperar { vm.estado.value.conversacion.isEmpty() && almacen.leer(proyecto.id).mensajes.isEmpty() }
    }

    @Test
    fun seccionRedactAIBotonBorrarConversacionesCumple48DpY200PorCiento() {
        val almacen = AlmacenConversaciones.paraPruebas(nuevaCarpeta("ui_ajustes_200"))
        val carpetaModelo = nuevaCarpeta("modelo_200")
        val prefs = contexto.getSharedPreferences("ajustes_200_${System.nanoTime()}", Context.MODE_PRIVATE)
        val almacenModelo = AlmacenModeloLocal.paraPruebas(
            carpetaBase = carpetaModelo,
            preferencias = prefs,
            resolvedorContenido = contexto.contentResolver,
            espacioDisponible = { 4L * 1024L * 1024L * 1024L }
        )
        val vm = RedactAIViewModel.paraPruebas(almacenModelo, MedidorMemoriaMemoriaTest(), almacenConversaciones = almacen)
        val modos = listOf(false to false, true to false, false to true, true to true)
        var indiceModo by mutableIntStateOf(0)

        compose.setContent {
            val densidad = LocalDensity.current
            val (oscuro, altoContraste) = modos[indiceModo]
            key(indiceModo) {
                CompositionLocalProvider(LocalDensity provides Density(densidad.density, 2f)) {
                    TemaRedact(oscuro = oscuro, altoContraste = altoContraste, animaciones = false) {
                        Box(Modifier.width(360.dp).height(800.dp).testTag("raizAjustes200")) {
                            Column(
                                Modifier.verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(Redact.espacio.veinte)
                            ) {
                                SeccionRedactAI(vm)
                            }
                        }
                    }
                }
            }
        }

        for (indice in modos.indices) {
            indiceModo = indice
            compose.waitForIdle()
            val boton = compose.onNodeWithText("Borrar todas las conversaciones").performScrollTo()
            boton.assertHeightIsAtLeast(48.dp)
            val limitesRaiz = compose.onNodeWithTag("raizAjustes200").fetchSemanticsNode().boundsInRoot
            val limites = boton.fetchSemanticsNode().boundsInRoot
            assertTrue(limites.left >= limitesRaiz.left - 1f)
            assertTrue(limites.right <= limitesRaiz.right + 1f)
        }
    }
}
