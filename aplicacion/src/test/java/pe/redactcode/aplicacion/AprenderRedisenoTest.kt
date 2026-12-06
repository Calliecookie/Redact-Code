package pe.redactcode.aplicacion

import android.app.Application
import android.os.Looper
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToKeyAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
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
import pe.redactcode.aplicacion.base.base_datos.ActividadDiariaEntidad
import pe.redactcode.aplicacion.base.base_datos.BaseDatosRedactCode
import pe.redactcode.aplicacion.base.base_datos.IntentoRetoEntidad
import pe.redactcode.aplicacion.base.base_datos.RegistroErrorEntidad
import pe.redactcode.aplicacion.base.diseno.PaletaRedact
import pe.redactcode.aplicacion.base.diseno.TemaRedact
import pe.redactcode.aplicacion.base.ejecucion.MotorJavaScriptCompuesto
import pe.redactcode.aplicacion.base.ejecucion.MotorJavaScriptSandbox
import pe.redactcode.aplicacion.base.ejecucion.PuentePython
import pe.redactcode.aplicacion.base.preferencias.RepositorioPreferencias
import pe.redactcode.aplicacion.base.seguridad.AlmacenCredenciales
import pe.redactcode.aplicacion.base.seguridad.CifradorKeystore
import pe.redactcode.aplicacion.datos.PlantillaProyecto
import pe.redactcode.aplicacion.datos.RepositorioActividad
import pe.redactcode.aplicacion.datos.RepositorioAprendizaje
import pe.redactcode.aplicacion.datos.RepositorioPerfil
import pe.redactcode.aplicacion.datos.RepositorioProyectos
import pe.redactcode.aplicacion.datos.RepositorioRetos
import pe.redactcode.aplicacion.datos.ServicioCodigo
import pe.redactcode.aplicacion.datos.asistente.ProveedorAsistenteAnthropic
import pe.redactcode.aplicacion.datos.comoDia
import pe.redactcode.aplicacion.funcionalidades.aprendizaje.AprenderViewModel
import pe.redactcode.aplicacion.funcionalidades.aprendizaje.PantallaAprender
import pe.redactcode.aplicacion.funcionalidades.aprendizaje.PantallaProgreso
import pe.redactcode.aplicacion.funcionalidades.aprendizaje.PantallaProyectoGuiado
import pe.redactcode.aplicacion.funcionalidades.aprendizaje.ProgresoViewModel
import pe.redactcode.aplicacion.funcionalidades.aprendizaje.ProyectoGuiadoViewModel
import pe.redactcode.aplicacion.funcionalidades.proyectos.colorLenguaje
import pe.redactcode.aplicacion.navegacion.Aprender
import pe.redactcode.aplicacion.navegacion.Guiado
import pe.redactcode.aplicacion.navegacion.LocalRellenoInferiorPestanas
import pe.redactcode.aplicacion.navegacion.Progreso
import pe.redactcode.nucleo.javascript.MotorRhino
import pe.redactcode.nucleo.javascript.ServicioJavaScript
import pe.redactcode.nucleo.modelo.Lenguaje
import pe.redactcode.nucleo.modelo.NivelExperiencia
import pe.redactcode.nucleo.proyectos.CatalogoProyectosGuiados
import java.io.File
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AprenderRedisenoTest {
    @get:Rule
    val compose = createComposeRule()

    private lateinit var contexto: Application
    private lateinit var bd: BaseDatosRedactCode
    private lateinit var gestor: GestorArchivos
    private lateinit var motor: MotorJavaScriptCompuesto
    private lateinit var servicio: ServicioCodigo
    private lateinit var proyectos: RepositorioProyectos
    private lateinit var actividad: RepositorioActividad
    private lateinit var perfil: RepositorioPerfil
    private lateinit var aprendizaje: RepositorioAprendizaje
    private lateinit var retos: RepositorioRetos

    @Before
    fun preparar() {
        contexto = ApplicationProvider.getApplicationContext()
        bd = Room.inMemoryDatabaseBuilder(contexto, BaseDatosRedactCode::class.java).allowMainThreadQueries().build()
        gestor = GestorArchivos(contexto).apply { raiz.deleteRecursively(); raiz.mkdirs() }
        motor = MotorJavaScriptCompuesto(MotorJavaScriptSandbox(contexto), MotorRhino())
        val preferencias = RepositorioPreferencias(contexto)
        val proveedor = ProveedorAsistenteAnthropic(AlmacenCredenciales(contexto, CifradorKeystore()), preferencias)
        servicio = ServicioCodigo(PuentePython(contexto), ServicioJavaScript(motor, motor), proveedor)
        proyectos = RepositorioProyectos(bd.proyectoDao(), bd.archivoDao(), gestor)
        actividad = RepositorioActividad(bd.actividadDao())
        perfil = RepositorioPerfil(bd.perfilDao())
        aprendizaje = RepositorioAprendizaje(bd.registroErrorDao(), bd.retoDao(), bd.perfilAprendizajeDao(), perfil, proyectos)
        retos = RepositorioRetos(bd.retoDao(), servicio, actividad, aprendizaje)
    }

    @After
    fun cerrar() {
        bd.close()
        motor.cerrar()
        gestor.raiz.deleteRecursively()
    }

    private fun contraste(a: Color, b: Color): Double {
        val la = a.luminance().toDouble()
        val lb = b.luminance().toDouble()
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }

    private fun esperarHasta(tiempoMs: Long = 5_000, condicion: () -> Boolean) {
        compose.waitUntil(tiempoMs) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            condicion()
        }
        compose.waitForIdle()
    }

    private fun montar(
        oscuro: Boolean = true,
        escalaFuente: Float = 1f,
        ancho: Int = 390,
        alto: Int = 844,
        contenido: @Composable () -> Unit
    ) {
        compose.setContent {
            val densidad = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(densidad.density, escalaFuente),
                LocalRellenoInferiorPestanas provides 80.dp
            ) {
                TemaRedact(oscuro = oscuro, animaciones = false) {
                    Box(Modifier.width(ancho.dp).height(alto.dp).testTag("raizAprendizaje")) {
                        contenido()
                    }
                }
            }
        }
    }

    private fun textoSinCortesHorizontales(texto: String) {
        val nodos = compose.onAllNodesWithText(texto, useUnmergedTree = true).fetchSemanticsNodes()
        assertTrue("No se encontro '$texto'", nodos.isNotEmpty())
        val limitesRaiz = compose.onNodeWithTag("raizAprendizaje").fetchSemanticsNode().boundsInRoot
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

    private fun poblarDatosProgreso() = runBlocking {
        perfil.crear("Ana", NivelExperiencia.INTERMEDIO, listOf(Lenguaje.JAVASCRIPT, Lenguaje.PYTHON))
        retos.sincronizarCatalogo()
        val hoy = LocalDate.now()
        actividad.registrarTiempo(900)
        bd.actividadDao().guardar(ActividadDiariaEntidad(hoy.minusDays(1).comoDia(), segundosPractica = 1200, retosResueltos = 2))
        bd.actividadDao().guardar(ActividadDiariaEntidad(hoy.minusDays(2).comoDia(), segundosPractica = 600, retosResueltos = 1))

        val listaRetos = bd.retoDao().todos()
        val primero = listaRetos[0]
        val segundo = listaRetos[1]
        val tercero = listaRetos[2]
        bd.retoDao().guardar(primero.copy(resuelto = true, mejorPuntaje = 95))
        bd.retoDao().guardar(segundo.copy(resuelto = true, mejorPuntaje = 85))
        repeat(2) {
            bd.retoDao().registrarIntento(
                IntentoRetoEntidad(
                    retoId = primero.id,
                    fecha = hoy.minusDays(it.toLong()).comoDia(),
                    aprobado = true,
                    puntaje = 95,
                    aprobados = 3,
                    total = 3,
                    duracionMs = 150,
                    codigo = "ok"
                )
            )
        }
        bd.retoDao().registrarIntento(
            IntentoRetoEntidad(
                retoId = segundo.id,
                fecha = hoy.minusDays(7).comoDia(),
                aprobado = true,
                puntaje = 85,
                aprobados = 2,
                total = 2,
                duracionMs = 200,
                codigo = "ok"
            )
        )
        repeat(3) {
            bd.retoDao().registrarIntento(
                IntentoRetoEntidad(
                    retoId = tercero.id,
                    fecha = hoy.minusDays(14).comoDia(),
                    aprobado = false,
                    puntaje = 20,
                    aprobados = 1,
                    total = 5,
                    duracionMs = 300,
                    codigo = "fallo"
                )
            )
            bd.registroErrorDao().insertar(
                RegistroErrorEntidad(
                    codigo = "JS001",
                    lenguaje = Lenguaje.JAVASCRIPT.name,
                    categoria = tercero.categoria,
                    origen = "RETO",
                    fecha = hoy.comoDia(),
                    marcaTiempo = System.currentTimeMillis()
                )
            )
        }
        repeat(5) {
            bd.registroErrorDao().insertar(
                RegistroErrorEntidad(
                    codigo = "PY001",
                    lenguaje = Lenguaje.PYTHON.name,
                    categoria = "BUCLES",
                    origen = "EDITOR",
                    fecha = hoy.comoDia(),
                    marcaTiempo = System.currentTimeMillis()
                )
            )
        }
        val idPy = proyectos.crear("Demo Py", "", PlantillaProyecto.PYTHON)
        val pPy = proyectos.obtener(idPy)!!
        proyectos.guardar(pPy, "main.py", "print(1)\n")
    }

    @Test
    fun navegacionEntreLasTresPantallas() {
        val vmAprender = AprenderViewModel(proyectos)
        val vmProgreso = ProgresoViewModel(aprendizaje, actividad, perfil)

        montar {
            val nav = rememberNavController()
            NavHost(nav, startDestination = Aprender) {
                composable<Aprender> {
                    PantallaAprender(
                        alAbrirGuiado = { nav.navigate(Guiado(it)) },
                        alVerProgreso = { nav.navigate(Progreso) },
                        vm = vmAprender
                    )
                }
                composable<Progreso> {
                    PantallaProgreso(
                        alVolver = { nav.popBackStack() },
                        alAbrirReto = {},
                        vm = vmProgreso
                    )
                }
                composable<Guiado> { entrada ->
                    val id = entrada.toRoute<Guiado>().guiadoId
                    val vmGuiado = androidx.compose.runtime.remember(id) {
                        ProyectoGuiadoViewModel(
                            SavedStateHandle(mapOf("guiadoId" to id)),
                            proyectos,
                            servicio
                        )
                    }
                    PantallaProyectoGuiado(
                        alVolver = { nav.popBackStack() },
                        alAbrirArchivo = { _, _ -> },
                        vm = vmGuiado
                    )
                }
            }
        }
        compose.waitForIdle()

        compose.onNodeWithText("Aprender").assertIsDisplayed()
        compose.onNodeWithText("Tu perfil de aprendizaje").assertIsDisplayed().performClick()
        esperarHasta { compose.onAllNodesWithText("Nivel estimado").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Progreso").assertIsDisplayed()

        compose.onNodeWithContentDescription("Volver a Atrás").performClick()
        esperarHasta { compose.onAllNodesWithText("Tu perfil de aprendizaje").fetchSemanticsNodes().isNotEmpty() }

        compose.onNode(hasScrollToKeyAction()).performScrollToKey("nivel_BASICO")
        compose.onNodeWithText("Página web personal").assertIsDisplayed().performClick()
        esperarHasta { compose.onAllNodesWithText("Comenzar proyecto").fetchSemanticsNodes().isNotEmpty() }
        compose.onNode(hasScrollToKeyAction()).performScrollToKey("requisitos_guiado")
        compose.onNodeWithText("REQUISITOS").assertIsDisplayed()
        compose.onNode(hasScrollToKeyAction()).performScrollToKey("resultado_esperado")
        compose.onNodeWithText("RESULTADO ESPERADO").assertIsDisplayed()

        compose.onNodeWithContentDescription("Volver a Aprender").performClick()
        esperarHasta { compose.onAllNodesWithText("Tu perfil de aprendizaje").fetchSemanticsNodes().isNotEmpty() }
    }

    @Test
    fun aprenderAgrupaPorNivelYMuestraProgresoYCompletado() {
        runBlocking {
            val calc = CatalogoProyectosGuiados.buscar("calculadora")!!
            val idCalc = proyectos.crearDesdeGuiado(calc)
            proyectos.actualizar(proyectos.obtener(idCalc)!!.copy(pasoActual = 2))

            val tareas = CatalogoProyectosGuiados.buscar("lista-tareas")!!
            val idTareas = proyectos.crearDesdeGuiado(tareas)
            proyectos.actualizar(proyectos.obtener(idTareas)!!.copy(pasoActual = tareas.pasos.size))
        }
        val vmAprender = AprenderViewModel(proyectos)

        montar {
            PantallaAprender(alAbrirGuiado = {}, alVerProgreso = {}, vm = vmAprender)
        }
        esperarHasta { compose.onAllNodesWithText("Completado").fetchSemanticsNodes().isNotEmpty() }

        compose.onNodeWithText("BÁSICO").assertIsDisplayed()
        compose.onNodeWithText("Paso 3 de 4").assertIsDisplayed()
        compose.onNodeWithText("Completado").assertIsDisplayed()
        compose.onNodeWithText("3 de 3 pasos").assertIsDisplayed()
        compose.onNode(hasScrollToKeyAction()).performScrollToKey("nivel_INTERMEDIO")
        compose.onNodeWithText("INTERMEDIO").assertIsDisplayed()
    }

    @Test
    fun proyectoGuiadoIniciaMuestraPistaAbreCodigoYVerificaPaso() {
        val vm = ProyectoGuiadoViewModel(
            SavedStateHandle(mapOf("guiadoId" to "pagina-personal")),
            proyectos,
            servicio
        )
        val archivosAbiertos = mutableListOf<Pair<Long, String>>()

        montar {
            PantallaProyectoGuiado(
                alVolver = {},
                alAbrirArchivo = { id, ruta -> archivosAbiertos.add(id to ruta) },
                vm = vm
            )
        }
        compose.waitForIdle()

        compose.onNodeWithText("Comenzar proyecto").assertIsDisplayed().performClick()
        esperarHasta { compose.onAllNodesWithText("0 de 5 pasos completados").fetchSemanticsNodes().isNotEmpty() }

        compose.onNode(hasScrollToKeyAction()).performScrollToKey("paso_0")
        compose.onNodeWithText("Abrir código").performScrollTo().assertIsDisplayed().performClick()
        assertEquals(1, archivosAbiertos.size)
        assertEquals("index.html", archivosAbiertos.first().second)

        compose.onNodeWithText("Ver pista").performScrollTo().assertIsDisplayed().performClick()
        compose.waitForIdle()
        compose.onNodeWithText("<header>", substring = true).performScrollTo().assertIsDisplayed()

        compose.onNodeWithText("Verificar").performScrollTo().assertIsDisplayed().performClick()
        esperarHasta { vm.verificando.value == null && vm.resultados.value.containsKey(0) }

        runBlocking {
            val p = proyectos.proyectoDeGuiado("pagina-personal")!!
            proyectos.guardar(
                p,
                "index.html",
                "<!DOCTYPE html><html><body><header><h1>Ana</h1></header><main></main><footer></footer></body></html>"
            )
        }

        vm.verificando.value = 0
        compose.waitForIdle()
        compose.onNode(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Cargando")).performScrollTo().assertIsDisplayed()
        vm.verificando.value = null
        compose.waitForIdle()

        compose.onNodeWithText("Verificar").performScrollTo().performClick()
        esperarHasta { (vm.proyecto.value?.pasoActual ?: 0) >= 1 }
        compose.onNodeWithText("Paso completado").assertIsDisplayed()
        compose.onNode(hasScrollToKeyAction()).performScrollToKey("estado_proyecto_guiado")
        compose.onNodeWithText("1 de 5 pasos completados").assertIsDisplayed()
    }

    @Test
    fun progresoSinDatosMuestraEstadoVacioYActualizaObjetivos() {
        runBlocking {
            perfil.crear("Luis", NivelExperiencia.PRINCIPIANTE, listOf(Lenguaje.PYTHON))
        }
        val vm = ProgresoViewModel(aprendizaje, actividad, perfil)

        montar {
            PantallaProgreso(alVolver = {}, alAbrirReto = {}, vm = vm)
        }
        esperarHasta { !vm.estado.value.cargando }

        compose.onNodeWithText("Racha (días)").assertIsDisplayed()
        compose.onNodeWithText("Mejor racha").assertIsDisplayed()
        compose.onNodeWithText("Retos resueltos").assertIsDisplayed()
        compose.onNodeWithText("Min. esta semana").assertIsDisplayed()
        compose.onNodeWithText("Retos de la semana").assertIsDisplayed()
        compose.onNodeWithText("Días activos").assertIsDisplayed()

        compose.onNode(hasScrollToKeyAction()).performScrollToKey("objetivos_personales")
        compose.onNodeWithText("20 min").assertIsDisplayed()
        compose.onNodeWithContentDescription("Aumentar minutos diarios").performClick()
        esperarHasta { compose.onAllNodesWithText("25 min").fetchSemanticsNodes().isNotEmpty() }

        compose.onNodeWithContentDescription("Aumentar retos por semana").performClick()
        esperarHasta { compose.onAllNodesWithText("6").fetchSemanticsNodes().isNotEmpty() }

        compose.onNode(hasScrollToKeyAction()).performScrollToKey("sin_datos")
        compose.onNodeWithText("Aún no hay datos").assertIsDisplayed()
    }

    @Test
    fun progresoConDatosMuestraListasAgrupadasYGraficosConLeyenda() {
        poblarDatosProgreso()
        val vm = ProgresoViewModel(aprendizaje, actividad, perfil)
        val retosAbiertos = mutableListOf<String>()

        montar {
            PantallaProgreso(alVolver = {}, alAbrirReto = { retosAbiertos.add(it) }, vm = vm)
        }
        esperarHasta { !vm.estado.value.cargando }

        compose.onNode(hasScrollToKeyAction()).performScrollToKey("actividad_semanal")
        compose.onNodeWithText("Con práctica (min)").assertIsDisplayed()
        compose.onNodeWithText("Sin actividad (0 min)").assertIsDisplayed()

        compose.onNode(hasScrollToKeyAction()).performScrollToKey("recomendaciones")
        compose.onNodeWithText("RECOMENDACIONES").assertIsDisplayed()

        compose.onNode(hasScrollToKeyAction()).performScrollToKey("dominio_conceptos")
        compose.onNodeWithText("DOMINIO POR CONCEPTO").assertIsDisplayed()
        assertTrue(compose.onAllNodesWithText("Dificultad recurrente").fetchSemanticsNodes().isNotEmpty())

        compose.onNode(hasScrollToKeyAction()).performScrollToKey("mapa_errores")
        compose.onNodeWithText("MAPA DE ERRORES").assertIsDisplayed()

        compose.onNode(hasScrollToKeyAction()).performScrollToKey("lenguajes_usados")
        compose.onNodeWithText("LENGUAJES MÁS USADOS").assertIsDisplayed()

        compose.onNode(hasScrollToKeyAction()).performScrollToKey("evolucion_rendimiento")
        compose.onNodeWithText("EVOLUCIÓN DEL RENDIMIENTO").assertIsDisplayed()
        compose.onNodeWithText("≥75 alto").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w400dp-h900dp")
    fun aprenderNoSeCortaA360DpConTextoAl200PorCiento() {
        runBlocking {
            val calc = CatalogoProyectosGuiados.buscar("calculadora")!!
            val id = proyectos.crearDesdeGuiado(calc)
            proyectos.actualizar(proyectos.obtener(id)!!.copy(pasoActual = calc.pasos.size))
        }
        val vmAprender = AprenderViewModel(proyectos)
        montar(oscuro = true, escalaFuente = 2f, ancho = 360, alto = 800) {
            PantallaAprender(alAbrirGuiado = {}, alVerProgreso = {}, vm = vmAprender)
        }
        esperarHasta { compose.onAllNodesWithText("Completado").fetchSemanticsNodes().isNotEmpty() }
        textoSinCortesHorizontales("Aprender")
        textoSinCortesHorizontales("Tu perfil de aprendizaje")
        textoSinCortesHorizontales("Calculadora")
        textoSinCortesHorizontales("Completado")
    }

    @Test
    @Config(qualifiers = "w400dp-h900dp")
    fun progresoNoSeCortaA360DpConTextoAl200PorCiento() {
        poblarDatosProgreso()
        val vmProgreso = ProgresoViewModel(aprendizaje, actividad, perfil)
        montar(oscuro = true, escalaFuente = 2f, ancho = 360, alto = 800) {
            PantallaProgreso(alVolver = {}, alAbrirReto = {}, vm = vmProgreso)
        }
        esperarHasta { !vmProgreso.estado.value.cargando }
        textoSinCortesHorizontales("Progreso")
        textoSinCortesHorizontales("Racha (días)")
        textoSinCortesHorizontales("Retos de la semana")
        compose.onNode(hasScrollToKeyAction()).performScrollToKey("objetivos_personales")
        textoSinCortesHorizontales("Minutos diarios")
        compose.onNode(hasScrollToKeyAction()).performScrollToKey("evolucion_rendimiento")
        val hoy = LocalDate.now()
        textoSinCortesHorizontales("${hoy.dayOfMonth}/${hoy.monthValue}")
    }

    @Test
    @Config(qualifiers = "w400dp-h900dp")
    fun proyectoGuiadoNoSeCortaA360DpConTextoAl200PorCiento() {
        runBlocking {
            val calc = CatalogoProyectosGuiados.buscar("calculadora")!!
            val id = proyectos.crearDesdeGuiado(calc)
            proyectos.actualizar(proyectos.obtener(id)!!.copy(pasoActual = calc.pasos.size))
        }
        val vmGuiado = ProyectoGuiadoViewModel(
            SavedStateHandle(mapOf("guiadoId" to "calculadora")),
            proyectos,
            servicio
        )
        montar(oscuro = true, escalaFuente = 2f, ancho = 360, alto = 800) {
            PantallaProyectoGuiado(alVolver = {}, alAbrirArchivo = { _, _ -> }, vm = vmGuiado)
        }
        esperarHasta { compose.onAllNodesWithText("4 de 4 pasos completados").fetchSemanticsNodes().isNotEmpty() }
        textoSinCortesHorizontales("Calculadora")
        textoSinCortesHorizontales("4 de 4 pasos completados")
        compose.onNode(hasScrollToKeyAction()).performScrollToKey("paso_3")
        textoSinCortesHorizontales("Abrir código")
        textoSinCortesHorizontales("Verificar")
    }

    @Test
    fun graficosYEstadosDeProgresoCumplenContrasteAA() {
        val variantes = listOf(
            "claro" to PaletaRedact.para(oscuro = false, altoContraste = false),
            "oscuro" to PaletaRedact.para(oscuro = true, altoContraste = false),
            "claro alto contraste" to PaletaRedact.para(oscuro = false, altoContraste = true),
            "oscuro alto contraste" to PaletaRedact.para(oscuro = true, altoContraste = true)
        )
        for ((nombre, colores) in variantes) {
            val coloresGrafico = mutableListOf(
                "acento" to colores.acento,
                "exito" to colores.exito,
                "error" to colores.error,
                "texto" to colores.texto,
                "textoSecundario" to colores.textoSecundario
            )
            for (lenguaje in Lenguaje.entries) {
                coloresGrafico += "lenguaje_${lenguaje.name}" to colorLenguaje(lenguaje, colores)
            }
            for ((etiqueta, color) in coloresGrafico) {
                val ratio = contraste(color, colores.celda)
                assertTrue("$etiqueta sobre celda en $nombre: $ratio", ratio >= 4.5)
            }
            val ratioTintado = contraste(colores.textoTintado, colores.acentoSuave)
            assertTrue("textoTintado sobre acentoSuave en $nombre: $ratioTintado", ratioTintado >= 4.5)
            assertTrue(setOf(colores.exito, colores.acento, colores.error, colores.celdaAlta).size == 4)
        }
    }

    @Test
    fun archivosRedisenadosDeAprendizajeNoImportanDisenoClasicoNiMaterial3() {
        val rutas = listOf(
            "funcionalidades/aprendizaje/PantallaAprender.kt",
            "funcionalidades/aprendizaje/PantallaProgreso.kt",
            "funcionalidades/aprendizaje/PantallaProyectoGuiado.kt",
            "funcionalidades/aprendizaje/AprenderViewModel.kt",
            "funcionalidades/aprendizaje/ProgresoViewModel.kt",
            "funcionalidades/aprendizaje/ProyectoGuiadoViewModel.kt",
            "navegacion/NavegacionPrincipal.kt"
        )
        rutas.forEach { relativa ->
            val archivo = File("src/main/java/pe/redactcode/aplicacion/$relativa").takeIf { it.exists() }
                ?: File("aplicacion/src/main/java/pe/redactcode/aplicacion/$relativa")
            val contenido = archivo.readText()
            assertFalse("${archivo.name} importa clasico", contenido.contains("base.diseno.clasico"))
            assertFalse("${archivo.name} importa material3", contenido.contains("androidx.compose.material3"))
        }
    }
}
