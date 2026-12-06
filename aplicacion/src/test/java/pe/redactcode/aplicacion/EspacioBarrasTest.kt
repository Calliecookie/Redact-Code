package pe.redactcode.aplicacion

import android.app.Application
import android.content.Context
import android.os.Looper
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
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
import pe.redactcode.aplicacion.base.ejecucion.MotorJavaScriptCompuesto
import pe.redactcode.aplicacion.base.ejecucion.MotorJavaScriptSandbox
import pe.redactcode.aplicacion.base.ejecucion.PuentePython
import pe.redactcode.aplicacion.base.diseno.PaletaRedact
import pe.redactcode.aplicacion.base.diseno.TemaRedact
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
import pe.redactcode.aplicacion.funcionalidades.editor.BarraSimbolos
import pe.redactcode.aplicacion.funcionalidades.editor.ControladorEditores
import pe.redactcode.aplicacion.funcionalidades.editor.EditorViewModel
import pe.redactcode.aplicacion.funcionalidades.editor.Pestana
import pe.redactcode.aplicacion.funcionalidades.editor.coloresEsquemaEditor
import pe.redactcode.aplicacion.funcionalidades.espacio.BarraBusquedaArchivo
import pe.redactcode.aplicacion.funcionalidades.espacio.BarraPestanasYEstado
import pe.redactcode.aplicacion.funcionalidades.espacio.BarraSuperior
import pe.redactcode.aplicacion.funcionalidades.espacio.DialogoGuardarFragmento
import pe.redactcode.aplicacion.funcionalidades.espacio.DialogoNuevoArchivo
import pe.redactcode.aplicacion.funcionalidades.espacio.InsigniaEstado
import pe.redactcode.aplicacion.funcionalidades.espacio.PestanaBarra
import pe.redactcode.aplicacion.funcionalidades.espacio.paleta.ComandoIde
import pe.redactcode.nucleo.javascript.MotorRhino
import pe.redactcode.nucleo.javascript.ServicioJavaScript
import pe.redactcode.nucleo.modelo.Lenguaje

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class EspacioBarrasTest {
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

    private fun crearViewModel(): EditorViewModel {
        val proyectoId = runBlocking { proyectos.crear("ProyectoPrueba", "", PlantillaProyecto.PYTHON) }
        val actividad = RepositorioActividad(bd.actividadDao())
        val perfil = RepositorioPerfil(bd.perfilDao())
        val aprendizaje = RepositorioAprendizaje(bd.registroErrorDao(), bd.retoDao(), bd.perfilAprendizajeDao(), perfil, proyectos)
        val fragmentos = RepositorioFragmentos(bd.fragmentoDao(), actividad)
        val vm = EditorViewModel(
            SavedStateHandle(mapOf("proyectoId" to proyectoId)),
            proyectos,
            servicio,
            actividad,
            aprendizaje,
            fragmentos,
            preferencias
        )
        val limite = System.currentTimeMillis() + 5_000
        while (System.currentTimeMillis() < limite) {
            shadowOf(Looper.getMainLooper()).idle()
            if (!vm.estado.value.cargando && vm.estado.value.pestanas.isNotEmpty()) break
            Thread.sleep(20)
        }
        return vm
    }

    private fun montar(
        oscuro: Boolean = true,
        escalaFuente: Float = 1f,
        anchoDp: Int = 390,
        contenido: @Composable () -> Unit
    ) {
        compose.setContent {
            val densidad = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(densidad.density, escalaFuente)) {
                TemaRedact(oscuro = oscuro, animaciones = false) {
                    Box(Modifier.width(anchoDp.dp)) {
                        contenido()
                    }
                }
            }
        }
    }

    private fun contraste(a: Color, b: Color): Double {
        val la = a.luminance().toDouble()
        val lb = b.luminance().toDouble()
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }

    private fun textoDentroDe(texto: String, marcaContenedor: String) {
        val limitesTexto = compose.onNodeWithText(texto, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val contenedor = compose.onNodeWithTag(marcaContenedor).fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Texto '$texto' ($limitesTexto) fuera de '$marcaContenedor' ($contenedor)",
            limitesTexto.top >= contenedor.top - 0.5f &&
                limitesTexto.bottom <= contenedor.bottom + 0.5f &&
                limitesTexto.left >= contenedor.left - 0.5f &&
                limitesTexto.right <= contenedor.right + 0.5f
        )
    }

    private fun noSeSolapan(primero: String, segundo: String) {
        val a = compose.onNodeWithText(primero, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val b = compose.onNodeWithText(segundo, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val solapan = a.left < b.right && a.right > b.left && a.top < b.bottom && a.bottom > b.top
        assertTrue("'$primero' ($a) y '$segundo' ($b) se solapan", !solapan)
    }

    @Test
    fun contrasteAaEnColoresEditorYBarrasEnLasCuatroVariantes() {
        val variantes = listOf(
            "claro" to PaletaRedact.para(oscuro = false, altoContraste = false),
            "oscuro" to PaletaRedact.para(oscuro = true, altoContraste = false),
            "claro alto contraste" to PaletaRedact.para(oscuro = false, altoContraste = true),
            "oscuro alto contraste" to PaletaRedact.para(oscuro = true, altoContraste = true)
        )
        val fallos = mutableListOf<String>()
        for ((nombre, colores) in variantes) {
            val e = coloresEsquemaEditor(colores)
            val pares = listOf(
                "texto/fondo" to (e.texto to e.fondo),
                "palabraClave/fondo" to (e.palabraClave to e.fondo),
                "funcion/fondo" to (e.funcion to e.fondo),
                "cadena/fondo" to (e.cadena to e.fondo),
                "numero/fondo" to (e.numero to e.fondo),
                "comentario/fondo" to (e.comentario to e.fondo),
                "tipo/fondo" to (e.tipo to e.fondo),
                "operador/fondo" to (e.operador to e.fondo),
                "etiqueta/fondo" to (e.etiqueta to e.fondo),
                "atributo/fondo" to (e.atributo to e.fondo),
                "texto/lineaActual" to (e.texto to e.lineaActual),
                "numeroLineaActual/lineaActual" to (e.numeroLineaActual to e.lineaActual),
                "pestanaActiva/celdaAlta" to (colores.texto to colores.celdaAlta),
                "pestanaInactiva/fondo" to (colores.textoSecundario to colores.fondo),
                "exito/celda" to (colores.exito to colores.celda),
                "error/celda" to (colores.error to colores.celda),
                "sobreAcento/acento" to (colores.sobreAcento to colores.acento)
            )
            for ((etiqueta, par) in pares) {
                val c = contraste(par.first, par.second)
                if (c < 4.5) fallos.add("$nombre $etiqueta = ${"%.2f".format(c)}")
            }
        }
        assertTrue(fallos.joinToString("\n"), fallos.isEmpty())
    }

    @Test
    fun objetivosTactilesCumplenMinimo48Dp() {
        val vm = crearViewModel()
        val controlador = ControladorEditores(contexto)
        val pestanas = listOf(
            Pestana("main.py", "main.py"),
            Pestana("util.py", "util.py")
        )
        vm.alCambiarTexto("main.py", "print(1)")
        montar {
            Column {
                BarraSuperior(
                    activa = "main.py",
                    nombreArchivo = "main.py",
                    nombreProyecto = "MiProyecto",
                    lenguajeActivo = Lenguaje.PYTHON,
                    ejecutando = false,
                    vm = vm,
                    controlador = controlador,
                    alVolver = {},
                    alAlternarLateral = {},
                    alPaleta = {},
                    comandos = emptyList()
                )
                BarraPestanasYEstado(
                    pestanas = pestanas,
                    activa = "main.py",
                    erroresActivos = 0,
                    vm = vm,
                    alActivar = {},
                    alCerrar = {},
                    alAbrirProblemas = {}
                )
                BarraSimbolos(controlador, Lenguaje.PYTHON)
            }
        }
        compose.onNodeWithContentDescription("Volver a proyectos").assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
        compose.onNodeWithContentDescription("Más opciones").assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
        compose.onNodeWithContentDescription("Ejecutar").assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
        compose.onNodeWithContentDescription("Pestaña main.py, modificada").assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
        compose.onNodeWithContentDescription("Sin errores. Abrir problemas").assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
        compose.onNodeWithContentDescription("Insertar sangría").assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
        compose.onNodeWithContentDescription("Insertar {").assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
    }

    @Test
    @Config(qualifiers = "w420dp-h1200dp")
    fun textoAl200PorCientoSinCortesEnBarrasBusquedaYDialogos() {
        val vm = crearViewModel()
        val controlador = ControladorEditores(contexto)
        montar(oscuro = false, escalaFuente = 2f, anchoDp = 390) {
            Column(Modifier.testTag("raiz200")) {
                Box(Modifier.testTag("barraSup")) {
                    BarraSuperior(
                        activa = "main.py",
                        nombreArchivo = "main.py",
                        nombreProyecto = "Proyecto",
                        lenguajeActivo = Lenguaje.PYTHON,
                        ejecutando = false,
                        vm = vm,
                        controlador = controlador,
                        alVolver = {},
                        alAlternarLateral = {},
                        alPaleta = {},
                        comandos = emptyList()
                    )
                }
                Box(Modifier.testTag("pestanas")) {
                    BarraPestanasYEstado(
                        pestanas = listOf(Pestana("main.py", "main.py")),
                        activa = "main.py",
                        erroresActivos = 2,
                        vm = vm,
                        alActivar = {},
                        alCerrar = {},
                        alAbrirProblemas = {}
                    )
                }
                Box(Modifier.testTag("busqueda")) {
                    BarraBusquedaArchivo(controlador) {}
                }
                Box(Modifier.testTag("simbolos")) {
                    BarraSimbolos(controlador, Lenguaje.PYTHON)
                }
            }
        }
        listOf("Proyectos", "Proyecto", "Python", "Ejecutar").forEach { texto ->
            compose.onNodeWithText(texto).assertIsDisplayed()
            textoDentroDe(texto, "barraSup")
        }
        noSeSolapan("Proyectos", "Ejecutar")
        noSeSolapan("Proyecto", "Ejecutar")
        listOf("main.py", "2 errores").forEach { texto ->
            compose.onNodeWithText(texto).assertIsDisplayed()
            textoDentroDe(texto, "pestanas")
        }
        noSeSolapan("main.py", "2 errores")
        listOf("Uno", "Todos", "Aa", "Palabra completa").forEach { texto ->
            compose.onNodeWithText(texto).assertIsDisplayed()
            textoDentroDe(texto, "busqueda")
        }
        compose.onNodeWithText("Tab").assertIsDisplayed()
        textoDentroDe("Tab", "simbolos")
    }

    @Test
    @Config(qualifiers = "w420dp-h900dp")
    fun dialogoNuevoArchivoAl200PorCientoSinCortes() {
        montar(oscuro = true, escalaFuente = 2f, anchoDp = 390) {
            Column(Modifier.fillMaxSize()) {
                DialogoNuevoArchivo(alConfirmar = {}, alCerrar = {})
            }
        }
        compose.onNodeWithText("Nuevo archivo").assertIsDisplayed()
        compose.onNodeWithText("Aceptar").assertIsDisplayed()
        compose.onNodeWithText("Cancelar").assertIsDisplayed()
        noSeSolapan("Cancelar", "Aceptar")
    }

    @Test
    @Config(qualifiers = "w420dp-h900dp")
    fun dialogoFragmentoAl200PorCientoSinCortes() {
        montar(oscuro = false, escalaFuente = 2f, anchoDp = 390) {
            Column(Modifier.fillMaxSize()) {
                DialogoGuardarFragmento(haySeleccion = false, alConfirmar = { _, _ -> }, alCerrar = {})
            }
        }
        compose.onNodeWithText("Guardar como fragmento").assertIsDisplayed()
        compose.onNodeWithText("Guardar").assertIsDisplayed()
        compose.onNodeWithText("Cancelar").assertIsDisplayed()
        noSeSolapan("Cancelar", "Guardar")
    }

    @Test
    fun menuYHojaHerramientasConservanTodasLasAcciones() {
        val vm = crearViewModel()
        val controlador = ControladorEditores(contexto)
        vm.alCambiarTexto("main.py", "print(1)")
        val ejecutadas = mutableListOf<String>()
        fun cmd(id: String, titulo: String, categoria: String, enMenu: Boolean = true) =
            ComandoIde(id, titulo, categoria, enMenu = enMenu) { ejecutadas.add(id) }

        val comandos = listOf(
            cmd("guardar_todo", "Guardar todo", "Archivo", enMenu = false),
            cmd("nuevo_archivo", "Nuevo archivo", "Archivo"),
            cmd("buscar_archivo", "Buscar y reemplazar en el archivo", "Editar"),
            cmd("formatear", "Formatear documento", "Editar"),
            cmd("comparar_guardado", "Comparar con la versión guardada", "Editar"),
            cmd("ejecutar_script", "Ejecutar como script", "Ejecutar"),
            cmd("panel_problemas", "Mostrar problemas", "Ver"),
            cmd("revisar", "Revisar calidad del código", "Herramientas"),
            cmd("mentor_explicar", "Explicar con el mentor", "Mentor"),
            cmd("mentor_lineas", "Explicar línea por línea", "Mentor"),
            cmd("fragmento", "Guardar como fragmento", "Mentor"),
            cmd("publicar_archivo", "Publicar este archivo en GitHub", "GitHub"),
            cmd("ajustes", "Abrir ajustes", "Ajustes")
        )

        montar {
            BarraSuperior(
                activa = "main.py",
                nombreArchivo = "main.py",
                nombreProyecto = "Proyecto",
                lenguajeActivo = Lenguaje.JAVASCRIPT,
                ejecutando = false,
                vm = vm,
                controlador = controlador,
                alVolver = { ejecutadas.add("volver") },
                alAlternarLateral = { ejecutadas.add("lateral") },
                alPaleta = { ejecutadas.add("paleta") },
                comandos = comandos
            )
        }

        compose.onNodeWithContentDescription("Volver a proyectos").performClick()
        assertTrue("volver" in ejecutadas)

        compose.onNodeWithContentDescription("Más opciones").performClick()
        listOf(
            "Guardar",
            "Buscar en el archivo",
            "Paleta de comandos",
            "Panel lateral",
            "Nuevo archivo",
            "Formatear",
            "Publicar en GitHub",
            "Más herramientas…",
            "Abrir ajustes"
        ).forEach { texto ->
            compose.onNodeWithText(texto).assertIsDisplayed()
        }

        compose.onNodeWithText("Más herramientas…").performClick()
        listOf(
            "Deshacer",
            "Rehacer",
            "Guardar todo",
            "Comparar con la versión guardada",
            "Ejecutar como script",
            "Mostrar problemas",
            "Revisar calidad del código",
            "Explicar con el mentor",
            "Explicar línea por línea",
            "Guardar como fragmento"
        ).forEach { texto ->
            compose.onNodeWithText(texto).assertExists()
        }
        compose.onNodeWithText("Comparar con la versión guardada").performClick()
        assertTrue("comparar_guardado" in ejecutadas)
    }

    @Test
    fun pestanasCierreLargoYAbrirProblemasFuncionan() {
        val cerradas = mutableListOf<String>()
        var problemasAbiertos = false
        montar {
            Column {
                PestanaBarra(
                    nombre = "main.py",
                    activa = true,
                    modificada = true,
                    totalPestanas = 2,
                    alActivar = {},
                    alCerrar = { cerradas.add("main.py") }
                )
                InsigniaEstado(errores = 1, alPulsar = { problemasAbiertos = true })
            }
        }
        compose.onNodeWithContentDescription("Pestaña main.py, modificada").performTouchInput { longClick() }
        compose.onNodeWithText("Cerrar main.py").performClick()
        assertEquals(listOf("main.py"), cerradas)

        compose.onNodeWithContentDescription("1 error. Abrir problemas").performClick()
        assertTrue(problemasAbiertos)
    }

    @Test
    fun pestanaExponeAccionAccesibleDeCierre() {
        var cerrada = false
        montar {
            PestanaBarra(
                nombre = "util.py",
                activa = false,
                modificada = false,
                alActivar = {},
                alCerrar = { cerrada = true }
            )
        }
        val nodo = compose.onNodeWithContentDescription("Pestaña util.py").fetchSemanticsNode()
        val acciones = nodo.config[SemanticsActions.CustomActions]
        val cerrar = acciones.firstOrNull { it.label == "Cerrar util.py" }
        assertTrue(cerrar != null)
        compose.runOnUiThread { cerrar!!.action() }
        compose.waitForIdle()
        assertTrue(cerrada)
    }
}
