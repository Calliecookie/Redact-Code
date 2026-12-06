package pe.redactcode.aplicacion

import android.app.Application
import android.content.Context
import android.os.Looper
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import pe.redactcode.aplicacion.base.archivos.GestorArchivos
import pe.redactcode.aplicacion.base.base_datos.BaseDatosRedactCode
import pe.redactcode.aplicacion.base.base_datos.ProyectoEntidad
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
import pe.redactcode.aplicacion.datos.RepositorioFragmentos
import pe.redactcode.aplicacion.datos.RepositorioPerfil
import pe.redactcode.aplicacion.datos.RepositorioProyectos
import pe.redactcode.aplicacion.datos.ServicioCodigo
import pe.redactcode.aplicacion.datos.asistente.ProveedorAsistenteAnthropic
import pe.redactcode.aplicacion.funcionalidades.depuracion.DepuradorViewModel
import pe.redactcode.aplicacion.funcionalidades.editor.ControladorEditores
import pe.redactcode.aplicacion.funcionalidades.editor.EditorViewModel
import pe.redactcode.aplicacion.funcionalidades.editor.PosicionCursor
import pe.redactcode.aplicacion.funcionalidades.espacio.busqueda.BusquedaEspacioViewModel
import pe.redactcode.aplicacion.funcionalidades.espacio.explorador.ExploradorEspacioViewModel
import pe.redactcode.aplicacion.funcionalidades.espacio.rememberComandosEspacio
import pe.redactcode.nucleo.javascript.MotorRhino
import pe.redactcode.nucleo.javascript.ServicioJavaScript
import pe.redactcode.nucleo.modelo.Lenguaje

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class EditorRecomposicionTest {
    @get:Rule
    val compose = createComposeRule()

    private lateinit var contexto: Context
    private lateinit var bd: BaseDatosRedactCode
    private lateinit var archivos: GestorArchivos
    private lateinit var proyectos: RepositorioProyectos
    private lateinit var preferencias: RepositorioPreferencias
    private lateinit var motor: MotorJavaScriptCompuesto
    private lateinit var servicio: ServicioCodigo

    @Before
    fun preparar() {
        contexto = ApplicationProvider.getApplicationContext()
        bd = Room.inMemoryDatabaseBuilder(contexto, BaseDatosRedactCode::class.java).allowMainThreadQueries().build()
        archivos = GestorArchivos(contexto).apply { raiz.deleteRecursively(); raiz.mkdirs() }
        proyectos = RepositorioProyectos(bd.proyectoDao(), bd.archivoDao(), archivos)
        preferencias = RepositorioPreferencias(contexto)
        motor = MotorJavaScriptCompuesto(MotorJavaScriptSandbox(contexto), MotorRhino())
        val credenciales = AlmacenCredenciales(contexto, CifradorKeystore())
        servicio = ServicioCodigo(PuentePython(contexto), ServicioJavaScript(motor, motor), ProveedorAsistenteAnthropic(credenciales, preferencias))
        runBlocking {
            preferencias.restablecer()
            preferencias.validacionEnVivo(false)
            preferencias.validacionLenguaje(Lenguaje.PYTHON.name, false)
        }
    }

    @After
    fun cerrar() {
        motor.cerrar()
        bd.close()
        archivos.raiz.deleteRecursively()
    }

    private fun crearProyecto(): ProyectoEntidad = runBlocking {
        val id = proyectos.crear("PruebaRecomposicion", "", PlantillaProyecto.PYTHON)
        proyectos.obtener(id)!!
    }

    private fun crearEditorViewModel(proyectoId: Long): EditorViewModel {
        val actividad = RepositorioActividad(bd.actividadDao())
        val perfil = RepositorioPerfil(bd.perfilDao())
        val aprendizaje = RepositorioAprendizaje(bd.registroErrorDao(), bd.retoDao(), bd.perfilAprendizajeDao(), perfil, proyectos)
        val fragmentos = RepositorioFragmentos(bd.fragmentoDao(), actividad)
        return EditorViewModel(
            SavedStateHandle(mapOf("proyectoId" to proyectoId)),
            proyectos,
            servicio,
            actividad,
            aprendizaje,
            fragmentos,
            preferencias
        )
    }

    private fun esperar(condicion: () -> Boolean) {
        val limite = System.currentTimeMillis() + 5_000
        while (System.currentTimeMillis() < limite) {
            shadowOf(Looper.getMainLooper()).idle()
            if (condicion()) return
            Thread.sleep(20)
        }
        assertTrue("Tiempo agotado esperando la condición", condicion())
    }

    @Test
    fun cambiarTextoOCursorNoRecomponeListaDePestanasNiComandos() {
        val proyecto = crearProyecto()
        val estadoGuardado = SavedStateHandle(mapOf("proyectoId" to proyecto.id))
        val vm = crearEditorViewModel(proyecto.id)
        val explorador = ExploradorEspacioViewModel(estadoGuardado, proyectos, preferencias)
        val busqueda = BusquedaEspacioViewModel(estadoGuardado, proyectos, preferencias)
        val depurador = DepuradorViewModel(estadoGuardado, proyectos, servicio, preferencias)
        val controlador = ControladorEditores(contexto)

        esperar { !vm.estado.value.cargando && vm.estado.value.pestanas.isNotEmpty() }

        var recomposicionesListaYComandos = 0
        var recomposicionesDetalleEditor = 0

        compose.setContent {
            TemaRedact(oscuro = true, animaciones = false) {
                PantallaSoloPestanasYComandos(
                    vm = vm,
                    controlador = controlador,
                    explorador = explorador,
                    busqueda = busqueda,
                    depurador = depurador,
                    contexto = contexto,
                    alRecomponer = { recomposicionesListaYComandos++ }
                )
                ObservadorDetallePorPestana(
                    vm = vm,
                    ruta = "main.py",
                    alRecomponer = { recomposicionesDetalleEditor++ }
                )
            }
        }
        compose.waitForIdle()
        val baseListaYComandos = recomposicionesListaYComandos
        val baseDetalleEditor = recomposicionesDetalleEditor

        vm.alCambiarTexto("main.py", "x = 1\ny = 2\n")
        vm.alMoverCursor("main.py", PosicionCursor(2, 6))
        vm.alCambiarTexto("main.py", "x = 1\ny = 2\nz = 3\n")
        vm.alMoverCursor("main.py", PosicionCursor(3, 6))
        compose.waitForIdle()

        assertEquals(baseListaYComandos, recomposicionesListaYComandos)
        assertTrue(recomposicionesDetalleEditor > baseDetalleEditor)
        assertTrue(vm.estaModificada("main.py"))
        assertEquals(PosicionCursor(3, 6), vm.cursor.value)
    }

    @Test
    fun guardarEscribeElTextoExactoYSinCopiasPorTecla() {
        val proyecto = crearProyecto()
        val vm = crearEditorViewModel(proyecto.id)
        esperar { !vm.estado.value.cargando && vm.estado.value.pestanas.isNotEmpty() }

        val inicial = runBlocking { proyectos.leer(proyecto, "main.py") }
        val buffer = StringBuilder(inicial)
        var copiasCompletas = 0

        vm.vincularEditor(
            obtenerTexto = { ruta ->
                if (ruta == "main.py") {
                    copiasCompletas++
                    buffer.toString()
                } else null
            },
            obtenerSeleccion = { "" },
            verificarModificada = { ruta, guardado ->
                ruta == "main.py" && (buffer.length != guardado.length || buffer.toString() != guardado)
            }
        )

        repeat(25) { indice ->
            buffer.append("\nlinea_").append(indice).append(" = ").append(indice)
            vm.alCambiarTexto("main.py")
        }

        assertEquals(0, copiasCompletas)
        assertTrue(vm.estaModificada("main.py"))

        vm.guardar("main.py")
        esperar { !vm.estaModificada("main.py") }

        assertEquals(1, copiasCompletas)
        val textoEnDisco = runBlocking { proyectos.leer(proyecto, "main.py") }
        assertEquals(buffer.toString(), textoEnDisco)

        vm.desvincularEditor(emptyMap())
        val textoDirecto = "print('guardado exacto')\nvalor = 42\n"
        vm.alCambiarTexto("main.py", textoDirecto)
        assertTrue(vm.estaModificada("main.py"))
        vm.guardar("main.py")
        esperar { !vm.estaModificada("main.py") }

        assertFalse(vm.estaModificada("main.py"))
        assertEquals(textoDirecto, runBlocking { proyectos.leer(proyecto, "main.py") })
    }
}

@Composable
private fun PantallaSoloPestanasYComandos(
    vm: EditorViewModel,
    controlador: ControladorEditores,
    explorador: ExploradorEspacioViewModel,
    busqueda: BusquedaEspacioViewModel,
    depurador: DepuradorViewModel,
    contexto: Context,
    alRecomponer: () -> Unit
) {
    val estado by vm.estado.collectAsStateWithLifecycle()
    val alcance = rememberCoroutineScope()
    val activa = estado.activa
    val lenguajeActivo = estado.pestanaActiva?.lenguaje ?: Lenguaje.TEXTO
    val comandos = rememberComandosEspacio(
        vm = vm,
        controlador = controlador,
        explorador = explorador,
        busqueda = busqueda,
        depurador = depurador,
        alcance = alcance,
        contexto = contexto,
        activa = activa,
        lenguajeActivo = lenguajeActivo,
        ejecutando = estado.ejecutando,
        hayHtml = false,
        proyectoId = estado.proyecto?.id,
        excluirBusqueda = "",
        urlAntigravity = "https://example.com",
        alAbrirPaleta = {},
        alAbrirBusquedaArchivo = {},
        alAbrirNuevoArchivo = {},
        alAbrirFragmento = {},
        alIrAArchivo = { _, _, _ -> },
        alMostrarLateral = {},
        alAlternarLateral = {},
        alGuardarTodo = {},
        alPublicarArchivo = { _, _ -> },
        alAbrirMentor = {},
        alAbrirAjustes = {}
    )
    SideEffect { alRecomponer() }
    BasicText("${estado.pestanas.size}:${comandos.size}")
}

@Composable
private fun ObservadorDetallePorPestana(
    vm: EditorViewModel,
    ruta: String,
    alRecomponer: () -> Unit
) {
    val cursor by vm.cursor.collectAsStateWithLifecycle()
    val ep = remember(ruta) { vm.estadoPestana(ruta) }
    val version by ep?.versionEdicion?.collectAsStateWithLifecycle() ?: remember { mutableLongStateOf(0L) }
    SideEffect { alRecomponer() }
    BasicText("${cursor.linea}:${cursor.columna}:$version")
}
