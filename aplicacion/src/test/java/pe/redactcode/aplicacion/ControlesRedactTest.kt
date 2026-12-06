package pe.redactcode.aplicacion

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import pe.redactcode.aplicacion.base.diseno.AnilloFocoVisible
import pe.redactcode.aplicacion.base.diseno.ColoresRedact
import pe.redactcode.aplicacion.base.diseno.PaletaRedact
import pe.redactcode.aplicacion.base.diseno.TemaRedact
import pe.redactcode.aplicacion.base.diseno.componentes.AnilloProgreso
import pe.redactcode.aplicacion.base.diseno.componentes.BarraProgreso
import pe.redactcode.aplicacion.base.diseno.componentes.Boton
import pe.redactcode.aplicacion.base.diseno.componentes.BotonIcono
import pe.redactcode.aplicacion.base.diseno.componentes.CampoBusqueda
import pe.redactcode.aplicacion.base.diseno.componentes.CampoTexto
import pe.redactcode.aplicacion.base.diseno.componentes.ControlSegmentado
import pe.redactcode.aplicacion.base.diseno.componentes.Deslizador
import pe.redactcode.aplicacion.base.diseno.componentes.Esqueleto
import pe.redactcode.aplicacion.base.diseno.componentes.EstiloBoton
import pe.redactcode.aplicacion.base.diseno.componentes.Etiqueta
import pe.redactcode.aplicacion.base.diseno.componentes.IconoEnCuadro
import pe.redactcode.aplicacion.base.diseno.componentes.IndicadorCarga
import pe.redactcode.aplicacion.base.diseno.componentes.Insignia
import pe.redactcode.aplicacion.base.diseno.componentes.Interruptor
import pe.redactcode.aplicacion.base.diseno.componentes.TamanoBoton
import pe.redactcode.aplicacion.base.diseno.componentes.paletaBoton
import kotlin.math.pow

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ControlesRedactTest {
    @get:Rule
    val compose = createComposeRule()

    private fun montar(
        oscuro: Boolean = true,
        altoContraste: Boolean = false,
        escalaFuente: Float = 1f,
        animaciones: Boolean = false,
        objetivosGrandes: Boolean = false,
        haptica: HapticFeedback? = null,
        ancho: Int = 300,
        contenido: @Composable () -> Unit
    ) {
        compose.setContent {
            val densidad = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(densidad.density, escalaFuente)) {
                val envuelto: @Composable () -> Unit = {
                    TemaRedact(
                        oscuro = oscuro,
                        altoContraste = altoContraste,
                        animaciones = animaciones,
                        objetivosGrandes = objetivosGrandes
                    ) {
                        Box(Modifier.width(ancho.dp)) { contenido() }
                    }
                }
                if (haptica != null) {
                    CompositionLocalProvider(LocalHapticFeedback provides haptica) { envuelto() }
                } else {
                    envuelto()
                }
            }
        }
    }

    private fun rol(rol: Role) = SemanticsMatcher.expectValue(SemanticsProperties.Role, rol)

    private fun lineas(texto: String): Int {
        val resultados = ArrayList<TextLayoutResult>()
        val nodo = compose.onNodeWithText(texto, useUnmergedTree = true).fetchSemanticsNode()
        nodo.config[SemanticsActions.GetTextLayoutResult].action!!(resultados)
        return resultados.first().lineCount
    }

    private fun textoDentroDe(etiquetaTexto: String, marcaContenedor: String) {
        val texto = compose.onNodeWithText(etiquetaTexto, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val contenedor = compose.onNodeWithTag(marcaContenedor).fetchSemanticsNode().boundsInRoot
        assertTrue("texto cortado: $texto fuera de $contenedor", texto.top >= contenedor.top - 0.5f && texto.bottom <= contenedor.bottom + 0.5f)
        assertTrue("texto cortado: $texto fuera de $contenedor", texto.left >= contenedor.left - 0.5f && texto.right <= contenedor.right + 0.5f)
    }

    private fun luminancia(c: Color): Double {
        fun canal(v: Float): Double {
            val x = v.toDouble()
            return if (x <= 0.03928) x / 12.92 else ((x + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * canal(c.red) + 0.7152 * canal(c.green) + 0.0722 * canal(c.blue)
    }

    private fun contraste(a: Color, b: Color): Double {
        val la = luminancia(a)
        val lb = luminancia(b)
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }

    private fun paletas(): List<Pair<String, ColoresRedact>> = listOf(
        "oscuro" to PaletaRedact.para(true, false),
        "claro" to PaletaRedact.para(false, false),
        "oscuro alto contraste" to PaletaRedact.para(true, true),
        "claro alto contraste" to PaletaRedact.para(false, true)
    )

    @Test
    fun botonResponde() {
        var pulsaciones = 0
        montar { Boton("Guardar", { pulsaciones++ }, Modifier.testTag("b")) }
        compose.onNodeWithTag("b")
            .assertHasClickAction()
            .assert(rol(Role.Button))
            .performClick()
        assertEquals(1, pulsaciones)
        compose.onNodeWithText("Guardar").assertIsDisplayed()
    }

    @Test
    fun botonDeshabilitadoNoActuaYSeAnuncia() {
        var pulsaciones = 0
        montar { Boton("Guardar", { pulsaciones++ }, Modifier.testTag("b"), habilitado = false) }
        compose.onNodeWithTag("b").assertIsNotEnabled().performClick()
        assertEquals(0, pulsaciones)
    }

    @Test
    fun botonCargandoNoActuaConservaElAnchoYAnunciaElEstado() {
        var pulsaciones = 0
        var cargando by mutableStateOf(false)
        montar {
            Boton("Guardar cambios", { pulsaciones++ }, Modifier.testTag("b"), tamano = TamanoBoton.Mediano, cargando = cargando)
        }
        val anchoNormal = compose.onNodeWithTag("b").fetchSemanticsNode().size.width
        cargando = true
        compose.waitForIdle()
        assertEquals(anchoNormal, compose.onNodeWithTag("b").fetchSemanticsNode().size.width)
        compose.onNodeWithTag("b")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Cargando"))
            .performClick()
        assertEquals(0, pulsaciones)
    }

    @Test
    fun losTamanosDeBotonRespetanLasMedidas() {
        montar {
            Column {
                Boton("Grande", {}, Modifier.testTag("grande"), tamano = TamanoBoton.Grande)
                Boton("Mediano", {}, Modifier.testTag("mediano"), tamano = TamanoBoton.Mediano)
                Boton("Pequeno", {}, Modifier.testTag("pequeno"), tamano = TamanoBoton.Pequeno)
            }
        }
        compose.onNodeWithTag("grande").assertHeightIsEqualTo(50.dp).assertWidthIsEqualTo(300.dp)
        compose.onNodeWithTag("mediano").assertHeightIsEqualTo(48.dp)
        compose.onNodeWithTag("pequeno").assertHeightIsEqualTo(48.dp)
    }

    @Test
    fun todosLosEstilosDeBotonSeMuestranConIcono() {
        montar {
            Column {
                for (estilo in EstiloBoton.entries) {
                    Boton(estilo.name, {}, estilo = estilo, icono = Icons.Rounded.Check)
                }
            }
        }
        for (estilo in EstiloBoton.entries) compose.onNodeWithText(estilo.name).assertIsDisplayed()
    }

    @Test
    fun losBotonesCumplenContrasteAAEnLosCuatroModos() {
        for ((nombre, colores) in paletas()) {
            for (estilo in EstiloBoton.entries) {
                val paleta = paletaBoton(estilo, colores)
                for ((superficie, color) in listOf("fondo" to colores.fondo, "celda" to colores.celda)) {
                    val fondo = paleta.fondo.compositeOver(color)
                    val razon = contraste(paleta.contenido, fondo)
                    assertTrue("$estilo en $nombre sobre $superficie: $razon", razon >= 4.5)
                }
            }
        }
    }

    @Test
    fun botonIconoRespondeYTieneDescripcionYObjetivoDe48() {
        var pulsaciones = 0
        montar { BotonIcono(Icons.Rounded.Check, "Aceptar", { pulsaciones++ }, Modifier.testTag("bi")) }
        compose.onNodeWithTag("bi")
            .assert(hasContentDescription("Aceptar"))
            .assert(rol(Role.Button))
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertEquals(1, pulsaciones)
    }

    @Test
    fun interruptorCambiaAnunciaEstadoYDaHaptica() {
        val recibidas = ArrayList<HapticFeedbackType>()
        val falsa = object : HapticFeedback {
            override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
                recibidas.add(hapticFeedbackType)
            }
        }
        var marcado by mutableStateOf(false)
        montar(haptica = falsa) {
            Interruptor(marcado, { marcado = it }, Modifier.testTag("i"), descripcion = "Notificaciones")
        }
        compose.onNodeWithTag("i")
            .assert(rol(Role.Switch))
            .assert(hasContentDescription("Notificaciones"))
            .assertIsOff()
            .assertWidthIsEqualTo(62.dp)
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        compose.onNodeWithTag("i").assertIsOn()
        compose.onNodeWithTag("i").performClick()
        compose.onNodeWithTag("i").assertIsOff()
        assertEquals(listOf(HapticFeedbackType.ToggleOn, HapticFeedbackType.ToggleOff), recibidas)
    }

    @Test
    fun interruptorDeshabilitadoNoActua() {
        var marcado by mutableStateOf(false)
        montar { Interruptor(marcado, { marcado = it }, Modifier.testTag("i"), habilitado = false) }
        compose.onNodeWithTag("i").assertIsNotEnabled().performClick()
        assertFalse(marcado)
    }

    @Test
    fun controlSegmentadoSeleccionaConRolYEstado() {
        var elegida by mutableStateOf(0)
        montar {
            ControlSegmentado(listOf("Claro", "Oscuro", "Sistema"), elegida, { elegida = it })
        }
        compose.onNodeWithText("Claro").assert(rol(Role.Tab)).assertIsSelected()
        compose.onNodeWithText("Oscuro").performClick()
        assertEquals(1, elegida)
        compose.onNodeWithText("Oscuro").assertIsSelected()
        compose.onNodeWithText("Claro").assert(SemanticsMatcher.expectValue(SemanticsProperties.Selected, false))
    }

    @Test
    fun controlSegmentadoRepartePartesIgualesYCumple48() {
        montar {
            ControlSegmentado(listOf("Uno", "Dos", "Tres", "Cuatro", "Cinco"), 0, {})
        }
        val anchos = listOf("Uno", "Dos", "Tres", "Cuatro", "Cinco").map {
            compose.onNodeWithText(it).fetchSemanticsNode().size.width
        }
        assertTrue("anchos desiguales: $anchos", anchos.max() - anchos.min() <= 1)
        compose.onNodeWithText("Uno").assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun controlSegmentadoDeshabilitadoNoActua() {
        var elegida by mutableStateOf(0)
        montar { ControlSegmentado(listOf("A", "B"), elegida, { elegida = it }, habilitado = false) }
        compose.onNodeWithText("B").assertIsNotEnabled().performClick()
        assertEquals(0, elegida)
    }

    @Test
    fun campoTextoEscribeMuestraAyudaYContador() {
        var texto by mutableStateOf("")
        montar {
            CampoTexto(
                valor = texto,
                alCambiar = { texto = it },
                etiqueta = "Nombre",
                marcador = "Escribe aqui",
                ayuda = "Visible en tu perfil",
                maximoCaracteres = 5
            )
        }
        compose.onNodeWithText("Escribe aqui").assertIsDisplayed()
        compose.onNodeWithText("Visible en tu perfil").assertIsDisplayed()
        compose.onNodeWithText("0/5").assertIsDisplayed()
        compose.onNode(hasSetTextAction()).performTextInput("abc")
        assertEquals("abc", texto)
        compose.onNodeWithText("3/5").assertIsDisplayed()
        compose.onNode(hasSetTextAction()).performTextInput("defg")
        assertEquals("abc", texto)
    }

    @Test
    fun campoTextoMuestraElErrorYLoExpone() {
        montar { CampoTexto("x", {}, error = "Muy corto", ayuda = "Ayuda") }
        compose.onNodeWithText("Muy corto").assertIsDisplayed()
        compose.onNodeWithText("Ayuda").assertDoesNotExist()
        compose.onNode(hasSetTextAction()).assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Error))
    }

    @Test
    fun campoTextoDeshabilitadoNoAceptaTexto() {
        var texto by mutableStateOf("")
        montar { CampoTexto(texto, { texto = it }, habilitado = false) }
        compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.EditableText)).assertIsNotEnabled()
    }

    @Test
    fun campoTextoMultilineaEsMasAltoQueUnaLinea() {
        montar {
            Column {
                Box(Modifier.testTag("una")) { CampoTexto("", {}) }
                Box(Modifier.testTag("varias")) { CampoTexto("", {}, multilinea = true) }
            }
        }
        val una = compose.onNodeWithTag("una").fetchSemanticsNode().size.height
        val varias = compose.onNodeWithTag("varias").fetchSemanticsNode().size.height
        assertTrue("una=$una varias=$varias", varias > una)
        compose.onNodeWithTag("una").assertHeightIsAtLeast(44.dp)
    }

    @Test
    fun campoBusquedaBorraYMuestraCancelarAlEnfocar() {
        var texto by mutableStateOf("hola")
        var cancelado = 0
        montar { CampoBusqueda(texto, { texto = it }, alCancelar = { cancelado++ }) }
        compose.onNodeWithText("Cancelar").assertDoesNotExist()
        compose.onNode(hasSetTextAction()).performSemanticsAction(SemanticsActions.RequestFocus)
        compose.waitForIdle()
        compose.onNodeWithText("Cancelar").assertIsDisplayed()
        compose.onNodeWithContentDescription("Borrar búsqueda").performClick()
        assertEquals("", texto)
        compose.onNodeWithContentDescription("Borrar búsqueda").assertDoesNotExist()
        compose.onNodeWithText("Buscar").assertIsDisplayed()
        compose.onNodeWithText("Cancelar").performClick()
        compose.waitForIdle()
        assertEquals(1, cancelado)
        compose.onNodeWithText("Cancelar").assertDoesNotExist()
    }

    @Test
    fun deslizadorExponeValorYResponde() {
        var valor by mutableFloatStateOf(0.25f)
        montar { Deslizador(valor, { valor = it }, Modifier.testTag("d"), descripcion = "Tamano de texto") }
        compose.onNodeWithTag("d")
            .assert(hasContentDescription("Tamano de texto"))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.ProgressBarRangeInfo, ProgressBarRangeInfo(0.25f, 0f..1f, 0)))
            .assertHeightIsAtLeast(48.dp)
            .performSemanticsAction(SemanticsActions.SetProgress) { it(0.6f) }
        assertEquals(0.6f, valor, 0.0001f)
    }

    @Test
    fun deslizadorDiscretoSeAjustaALosPasos() {
        var valor by mutableFloatStateOf(0f)
        montar { Deslizador(valor, { valor = it }, Modifier.testTag("d"), rango = 0f..4f, pasos = 3) }
        compose.onNodeWithTag("d").performSemanticsAction(SemanticsActions.SetProgress) { it(2.4f) }
        assertEquals(2f, valor, 0.0001f)
        compose.onNodeWithTag("d").performSemanticsAction(SemanticsActions.SetProgress) { it(3.6f) }
        assertEquals(4f, valor, 0.0001f)
    }

    @Test
    fun deslizadorDeshabilitadoNoActua() {
        montar { Deslizador(0.5f, {}, Modifier.testTag("d"), habilitado = false) }
        compose.onNodeWithTag("d").assert(SemanticsMatcher.keyNotDefined(SemanticsActions.SetProgress))
    }

    @Test
    fun etiquetaActivaSeAnunciaSeleccionadaYResponde() {
        var activa by mutableStateOf(false)
        montar { Etiqueta("Python", activa = activa, alPulsar = { activa = !activa }) }
        compose.onNodeWithText("Python")
            .assert(rol(Role.Tab))
            .assertHasClickAction()
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        compose.onNodeWithText("Python").assertIsSelected()
    }

    @Test
    fun etiquetaSinAccionNoEsPulsableYMide30() {
        montar { Etiqueta("Solo lectura", Modifier.testTag("e")) }
        compose.onNodeWithTag("e")
            .assert(SemanticsMatcher.keyNotDefined(SemanticsActions.OnClick))
            .assertHeightIsAtLeast(30.dp)
    }

    @Test
    fun etiquetaDeshabilitadaNoActua() {
        var pulsaciones = 0
        montar { Etiqueta("Python", habilitado = false, alPulsar = { pulsaciones++ }) }
        compose.onNodeWithText("Python").assertIsNotEnabled().performClick()
        assertEquals(0, pulsaciones)
    }

    @Test
    fun insigniaMuestraNumeroTopeYPunto() {
        montar {
            Column {
                Insignia(valor = 5)
                Insignia(valor = 250)
                Insignia(Modifier.testTag("punto"), descripcion = "Novedades")
            }
        }
        compose.onNodeWithContentDescription("5").assertIsDisplayed()
        compose.onNodeWithContentDescription("250").assertIsDisplayed()
        compose.onNodeWithText("99+", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("punto").assertWidthIsEqualTo(10.dp).assertHeightIsEqualTo(10.dp)
    }

    @Test
    fun iconoEnCuadroMide30YTieneDescripcion() {
        montar { IconoEnCuadro(Icons.Rounded.Check, Color(0xFF0A66E0), Modifier.testTag("c"), descripcion = "Apariencia") }
        compose.onNodeWithTag("c")
            .assertWidthIsEqualTo(30.dp)
            .assertHeightIsEqualTo(30.dp)
            .assert(hasContentDescription("Apariencia"))
    }

    @Test
    fun indicadorCargaSeAnunciaComoProgresoIndeterminado() {
        montar { IndicadorCarga(Modifier.testTag("ic")) }
        compose.onNodeWithTag("ic")
            .assert(hasContentDescription("Cargando"))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.ProgressBarRangeInfo, ProgressBarRangeInfo.Indeterminate))
    }

    @Test
    fun indicadorYEsqueletoAnimadosNoBloqueanLaInterfaz() {
        compose.mainClock.autoAdvance = false
        montar(animaciones = true) {
            Column {
                IndicadorCarga(Modifier.testTag("ic"))
                Esqueleto(Modifier.size(100.dp, 20.dp).testTag("es"), descripcion = "Cargando contenido")
            }
        }
        compose.mainClock.advanceTimeBy(1000)
        compose.onNodeWithTag("ic").assertIsDisplayed()
        compose.onNodeWithTag("es").assertIsDisplayed()
    }

    @Test
    fun barraYAnilloExponenElProgreso() {
        montar(animaciones = false) {
            Column {
                BarraProgreso(0.4f, Modifier.testTag("barra"), degradado = true, descripcion = "Avance")
                AnilloProgreso(0.75f, Modifier.testTag("anillo"), descripcion = "Racha") {}
            }
        }
        compose.onNodeWithTag("barra")
            .assertHeightIsEqualTo(6.dp)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.ProgressBarRangeInfo, ProgressBarRangeInfo(0.4f, 0f..1f)))
        compose.onNodeWithTag("anillo")
            .assertHeightIsEqualTo(56.dp)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.ProgressBarRangeInfo, ProgressBarRangeInfo(0.75f, 0f..1f)))
    }

    @Test
    fun esqueletoEsInstantaneoSinAnimaciones() {
        montar(animaciones = false) { Esqueleto(Modifier.size(80.dp, 20.dp).testTag("es")) }
        compose.onNodeWithTag("es").assertIsDisplayed().assertWidthIsEqualTo(80.dp)
    }

    @Test
    fun conTextoAl200PorCientoElBotonNoCortaElTexto() {
        val texto = "Guardar los cambios del proyecto"
        montar(escalaFuente = 2f, ancho = 200) {
            Boton(texto, {}, Modifier.testTag("b"), tamano = TamanoBoton.Mediano)
        }
        assertTrue("lineas=${lineas(texto)}", lineas(texto) >= 2)
        textoDentroDe(texto, "b")
        compose.onNodeWithTag("b").assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun conTextoAl200PorCientoLaEtiquetaYElSegmentadoCrecenSinCortar() {
        montar(escalaFuente = 2f, ancho = 200) {
            Column {
                Box(Modifier.testTag("etiqueta")) { Etiqueta("Aprender a programar en Python") }
                Box(Modifier.testTag("segmentado")) {
                    ControlSegmentado(listOf("Claro", "Oscuro", "Del sistema"), 0, {})
                }
            }
        }
        textoDentroDe("Aprender a programar en Python", "etiqueta")
        textoDentroDe("Del sistema", "segmentado")
        textoDentroDe("Oscuro", "segmentado")
    }

    @Test
    fun conTextoAl200PorCientoElCampoNoCortaEtiquetaAyudaNiError() {
        montar(escalaFuente = 2f, ancho = 220) {
            Box(Modifier.testTag("campo")) {
                CampoTexto(
                    valor = "",
                    alCambiar = {},
                    etiqueta = "Nombre del proyecto",
                    error = "El nombre ya existe en tu espacio",
                    maximoCaracteres = 30
                )
            }
        }
        textoDentroDe("Nombre del proyecto", "campo")
        textoDentroDe("El nombre ya existe en tu espacio", "campo")
        textoDentroDe("0/30", "campo")
        assertTrue(lineas("El nombre ya existe en tu espacio") >= 2)
    }

    @Test
    fun losControlesSeMuestranEnLosCuatroModosSinFallar() {
        compose.setContent {
            Column {
                for ((oscuro, alto) in listOf(true to false, false to false, true to true, false to true)) {
                    TemaRedact(oscuro = oscuro, altoContraste = alto, animaciones = false) {
                        Column(Modifier.testTag("modo-$oscuro-$alto")) {
                            Boton("Principal $oscuro $alto", {})
                            Interruptor(true, {})
                            ControlSegmentado(listOf("A", "B"), 1, {})
                            Deslizador(0.3f, {})
                            BarraProgreso(0.5f, degradado = true)
                        }
                    }
                }
            }
        }
        for ((oscuro, alto) in listOf(true to false, false to false, true to true, false to true)) {
            compose.onNodeWithText("Principal $oscuro $alto").assertExists()
        }
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class FocoControlesRedactTest {
    @get:Rule
    val compose = createComposeRule()

    private fun anillo(visible: Boolean) = SemanticsMatcher.expectValue(AnilloFocoVisible, visible)

    @Test
    fun losControlesMuestranElAnilloDeFocoAlRecibirElFoco() {
        compose.setContent {
            TemaRedact(oscuro = true, animaciones = false) {
                Column {
                    Boton("Uno", {}, Modifier.testTag("boton"))
                    Interruptor(false, {}, Modifier.testTag("interruptor"))
                    ControlSegmentado(listOf("A", "B"), 0, {}, Modifier.testTag("segmentado"))
                    Etiqueta("Etiqueta", Modifier.testTag("etiqueta"), alPulsar = {})
                    BotonIcono(Icons.Rounded.Check, "Aceptar", {}, Modifier.testTag("icono"))
                    Deslizador(0.5f, {}, Modifier.testTag("deslizador"))
                    CampoTexto("", {}, etiqueta = "Campo")
                }
            }
        }
        for (marca in listOf("boton", "interruptor", "etiqueta", "icono", "deslizador")) {
            compose.onNodeWithTag(marca).assert(anillo(false))
            compose.onNodeWithTag(marca).performSemanticsAction(SemanticsActions.RequestFocus)
            compose.onNodeWithTag(marca).assertIsFocused().assert(anillo(true))
        }
        compose.onNodeWithText("A").assert(anillo(false))
        compose.onNodeWithText("A").performSemanticsAction(SemanticsActions.RequestFocus)
        compose.onNodeWithText("A").assertIsFocused().assert(anillo(true))
        compose.onNode(hasSetTextAction()).assert(anillo(false))
        compose.onNode(hasSetTextAction()).performSemanticsAction(SemanticsActions.RequestFocus)
        compose.onNode(hasSetTextAction()).assertIsFocused().assert(anillo(true))
    }
}