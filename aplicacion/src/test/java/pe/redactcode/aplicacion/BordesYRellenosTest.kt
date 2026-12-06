package pe.redactcode.aplicacion

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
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
import pe.redactcode.aplicacion.base.diseno.ColoresCristal
import pe.redactcode.aplicacion.base.diseno.ColoresRedact
import pe.redactcode.aplicacion.base.diseno.MaterialCristalConstantes
import pe.redactcode.aplicacion.base.diseno.PaletaCristal
import pe.redactcode.aplicacion.base.diseno.PaletaRedact
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.TemaRedact
import pe.redactcode.aplicacion.base.diseno.componentes.Alerta
import pe.redactcode.aplicacion.base.diseno.componentes.AlertaRedact
import pe.redactcode.aplicacion.base.diseno.componentes.Boton
import pe.redactcode.aplicacion.base.diseno.componentes.BotonAlerta
import pe.redactcode.aplicacion.base.diseno.componentes.Celda
import pe.redactcode.aplicacion.base.diseno.componentes.ContenedorAvisos
import pe.redactcode.aplicacion.base.diseno.componentes.ControlSegmentado
import pe.redactcode.aplicacion.base.diseno.componentes.ControlSegmentadoRedact
import pe.redactcode.aplicacion.base.diseno.componentes.EstadoAvisos
import pe.redactcode.aplicacion.base.diseno.componentes.EstiloBoton
import pe.redactcode.aplicacion.base.diseno.componentes.EstiloBotonAlerta
import pe.redactcode.aplicacion.base.diseno.componentes.Etiqueta
import pe.redactcode.aplicacion.base.diseno.componentes.EtiquetasRedact
import pe.redactcode.aplicacion.base.diseno.componentes.GrupoLista
import pe.redactcode.aplicacion.base.diseno.componentes.Interruptor
import pe.redactcode.aplicacion.base.diseno.componentes.InterruptorRedact
import pe.redactcode.aplicacion.base.diseno.componentes.TamanoBoton
import pe.redactcode.aplicacion.base.diseno.componentes.TarjetaMarca
import pe.redactcode.aplicacion.base.diseno.componentes.TipoAviso
import pe.redactcode.aplicacion.base.diseno.componentes.paletaBoton
import pe.redactcode.aplicacion.base.diseno.componentes.paletaTarjetaMarca
import java.io.File
import kotlin.math.abs
import kotlin.math.roundToInt

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BordesYRellenosTest {
    @get:Rule
    val compose = createComposeRule()

    private data class ModoPrueba(
        val nombre: String,
        val oscuro: Boolean,
        val altoContraste: Boolean
    )

    private val modos = listOf(
        ModoPrueba("oscuro", oscuro = true, altoContraste = false),
        ModoPrueba("claro", oscuro = false, altoContraste = false),
        ModoPrueba("oscuro alto contraste", oscuro = true, altoContraste = true),
        ModoPrueba("claro alto contraste", oscuro = false, altoContraste = true)
    )

    private fun colorCercano(actual: Color, esperado: Color, tolerancia: Float = 0.035f): Boolean =
        abs(actual.red - esperado.red) < tolerancia &&
            abs(actual.green - esperado.green) < tolerancia &&
            abs(actual.blue - esperado.blue) < tolerancia

    private fun verificarEsquinasFuera(
        etiqueta: String,
        mapa: PixelMap,
        fondo: Color,
        xIni: Int = 0,
        yIni: Int = 0,
        ancho: Int = mapa.width,
        alto: Int = mapa.height,
        radioPx: Float = minOf(ancho, alto) / 2f
    ) {
        val radioEfectivo = radioPx.coerceIn(2f, minOf(ancho, alto) / 2f)
        val desfaseCurva = (radioEfectivo * 0.21f).roundToInt().coerceAtLeast(2)
        val esquinas = listOf(
            "sup-izq-borde" to (xIni + 1 to yIni + 1),
            "sup-der-borde" to (xIni + ancho - 2 to yIni + 1),
            "inf-izq-borde" to (xIni + 1 to yIni + alto - 2),
            "inf-der-borde" to (xIni + ancho - 2 to yIni + alto - 2),
            "sup-izq-curva" to (xIni + desfaseCurva to yIni + desfaseCurva),
            "sup-der-curva" to (xIni + ancho - 1 - desfaseCurva to yIni + desfaseCurva),
            "inf-izq-curva" to (xIni + desfaseCurva to yIni + alto - 1 - desfaseCurva),
            "inf-der-curva" to (xIni + ancho - 1 - desfaseCurva to yIni + alto - 1 - desfaseCurva)
        )
        for ((nombrePunto, punto) in esquinas) {
            val pixel = mapa[punto.first, punto.second]
            assertTrue(
                "$etiqueta ($nombrePunto=${punto.first},${punto.second}): esperado fondo $fondo, obtenido $pixel",
                colorCercano(pixel, fondo)
            )
        }
    }

    private fun verificarCentrosLados(
        etiqueta: String,
        mapa: PixelMap,
        margenBorde: Int,
        xIni: Int = 0,
        yIni: Int = 0,
        ancho: Int = mapa.width,
        alto: Int = mapa.height,
        esperadoPorPunto: (Int, Int) -> Color
    ) {
        val centros = listOf(
            "arriba" to (xIni + ancho / 2 to yIni + margenBorde),
            "abajo" to (xIni + ancho / 2 to yIni + alto - 1 - margenBorde),
            "izquierda" to (xIni + margenBorde to yIni + alto / 2),
            "derecha" to (xIni + ancho - 1 - margenBorde to yIni + alto / 2)
        )
        for ((nombreLado, punto) in centros) {
            val pixel = mapa[punto.first, punto.second]
            val esperado = esperadoPorPunto(punto.first, punto.second)
            assertTrue(
                "$etiqueta (lado $nombreLado=${punto.first},${punto.second}): esperado relleno $esperado, obtenido $pixel",
                colorCercano(pixel, esperado)
            )
        }
    }

    @Test
    fun interruptorEtiquetaSegmentadoTarjetaBotonYGrupoCoincidenEnEsquinasYLadosEnTodosLosModos() {
        var oscuro by mutableStateOf(true)
        var altoContraste by mutableStateOf(false)
        var cristalActivo by mutableStateOf(true)
        var interruptorMarcado by mutableStateOf(true)
        var etiquetaActiva by mutableStateOf(true)
        var segmentoSeleccionado by mutableIntStateOf(0)
        var estiloBoton by mutableStateOf(EstiloBoton.Principal)

        var grosorBordePx = 1
        var altoPistaInterruptorPx = 32
        var altoEtiquetaPx = 30
        var margenSegmentadoPx = 3
        var radioTarjetaPx = 26f
        var radioCeldaPx = 26f

        compose.setContent {
            val densidad = LocalDensity.current
            grosorBordePx = with(densidad) { MaterialCristalConstantes.grosorBorde.toPx() }.roundToInt().coerceAtLeast(1)
            altoPistaInterruptorPx = with(densidad) { InterruptorRedact.alto.toPx() }.roundToInt()
            altoEtiquetaPx = with(densidad) { EtiquetasRedact.altoEtiqueta.toPx() }.roundToInt()
            margenSegmentadoPx = with(densidad) { ControlSegmentadoRedact.margenInterno.toPx() }.roundToInt()
            radioTarjetaPx = with(densidad) { Redact.formas.tarjeta.radio.toPx() }
            radioCeldaPx = with(densidad) { Redact.formas.celda.radio.toPx() }

            val colores = PaletaRedact.para(oscuro = oscuro, altoContraste = altoContraste)
            TemaRedact(
                oscuro = oscuro,
                altoContraste = altoContraste,
                animaciones = false,
                cristal = cristalActivo,
                luces = false
            ) {
                Column(
                    Modifier
                        .width(340.dp)
                        .background(colores.fondo)
                        .padding(16.dp)
                ) {
                    Interruptor(
                        marcado = interruptorMarcado,
                        alCambiar = {},
                        modifier = Modifier.testTag("interruptorPrueba")
                    )
                    Etiqueta(
                        texto = "Python",
                        modifier = Modifier.testTag("etiquetaPrueba"),
                        activa = etiquetaActiva,
                        alPulsar = {}
                    )
                    ControlSegmentado(
                        opciones = listOf("Uno", "Dos"),
                        seleccionada = segmentoSeleccionado,
                        alSeleccionar = {},
                        modifier = Modifier.testTag("segmentadoPrueba")
                    )
                    TarjetaMarca(modifier = Modifier.testTag("tarjetaMarcaPrueba")) {
                        Box(Modifier.fillMaxWidth().height(56.dp))
                    }
                    Boton(
                        texto = "Accion",
                        alPulsar = {},
                        modifier = Modifier.testTag("botonPrueba"),
                        estilo = estiloBoton,
                        tamano = TamanoBoton.Grande
                    )
                    GrupoLista {
                        Celda("Primera fila", alPulsar = {})
                        Celda("Segunda fila", separador = false, alPulsar = {})
                    }
                }
            }
        }

        val configuraciones = modos.map { it to true } +
            listOf(modos[0] to false, modos[1] to false)

        for ((modo, cristalEnPrueba) in configuraciones) {
            oscuro = modo.oscuro
            altoContraste = modo.altoContraste
            cristalActivo = cristalEnPrueba
            val usarCristal = cristalEnPrueba && !modo.altoContraste
            val etiquetaModo = "${modo.nombre} cristal=$cristalEnPrueba"
            val colores: ColoresRedact = PaletaRedact.para(oscuro = modo.oscuro, altoContraste = modo.altoContraste)
            val cristal: ColoresCristal = PaletaCristal.para(oscuro = modo.oscuro, altoContraste = modo.altoContraste)
            val margenCristal = if (usarCristal) grosorBordePx + 1 else 1

            for (marcado in listOf(true, false)) {
                interruptorMarcado = marcado
                compose.waitForIdle()
                val mapaInt = compose.onNodeWithTag("interruptorPrueba").captureToImage().toPixelMap()
                val yTopInt = ((mapaInt.height - altoPistaInterruptorPx) / 2).coerceAtLeast(0)
                verificarEsquinasFuera(
                    "Interruptor($marcado) $etiquetaModo",
                    mapaInt,
                    colores.fondo,
                    xIni = 0,
                    yIni = yTopInt,
                    ancho = mapaInt.width,
                    alto = altoPistaInterruptorPx
                )
                val rellenoInt = if (usarCristal) {
                    if (marcado) cristal.interruptorActivo else cristal.control.compositeOver(colores.fondo)
                } else {
                    if (marcado) colores.acento else colores.iconoTenue
                }
                val xLibreInt = if (marcado) mapaInt.width / 4 else mapaInt.width * 3 / 4
                val puntosInt = listOf(
                    "arriba-libre" to (xLibreInt to yTopInt + margenCristal),
                    "abajo-libre" to (xLibreInt to yTopInt + altoPistaInterruptorPx - 1 - margenCristal),
                    "lado-libre" to ((if (marcado) margenCristal else mapaInt.width - 1 - margenCristal) to (mapaInt.height / 2))
                )
                for ((lado, punto) in puntosInt) {
                    val px = mapaInt[punto.first, punto.second]
                    assertTrue(
                        "Interruptor($marcado) $etiquetaModo ($lado=${punto.first},${punto.second}): esperado $rellenoInt, obtenido $px",
                        colorCercano(px, rellenoInt)
                    )
                }
            }

            for (activa in listOf(true, false)) {
                etiquetaActiva = activa
                compose.waitForIdle()
                val mapaEtiq = compose.onNodeWithTag("etiquetaPrueba").captureToImage().toPixelMap()
                val yTopEtiq = ((mapaEtiq.height - altoEtiquetaPx) / 2).coerceAtLeast(0)
                verificarEsquinasFuera(
                    "Etiqueta($activa) $etiquetaModo",
                    mapaEtiq,
                    colores.fondo,
                    xIni = 0,
                    yIni = yTopEtiq,
                    ancho = mapaEtiq.width,
                    alto = altoEtiquetaPx
                )
                val rellenoEtiq = when {
                    activa -> colores.acentoSuave
                    usarCristal -> cristal.control.compositeOver(colores.fondo)
                    else -> colores.celdaAlta
                }
                verificarCentrosLados(
                    "Etiqueta($activa) $etiquetaModo",
                    mapaEtiq,
                    margenCristal,
                    xIni = 0,
                    yIni = yTopEtiq,
                    ancho = mapaEtiq.width,
                    alto = altoEtiquetaPx
                ) { _, _ -> rellenoEtiq }
            }

            for (sel in listOf(0, 1)) {
                segmentoSeleccionado = sel
                compose.waitForIdle()
                val mapaSeg = compose.onNodeWithTag("segmentadoPrueba").captureToImage().toPixelMap()
                verificarEsquinasFuera("ControlSegmentado($sel) $etiquetaModo", mapaSeg, colores.fondo)
                val rellenoFondoSeg = if (usarCristal) {
                    cristal.control.compositeOver(colores.fondo)
                } else {
                    colores.celdaAlta
                }
                val rellenoActivoSeg = if (usarCristal) {
                    if (modo.oscuro) {
                        ControlSegmentadoRedact.segmentoActivoOscuro.compositeOver(rellenoFondoSeg)
                    } else {
                        Color.White
                    }
                } else {
                    if (modo.oscuro) colores.separador else colores.celda
                }
                val anchoSeg = (mapaSeg.width - 2 * margenSegmentadoPx) / 2
                val xActivoCentro = margenSegmentadoPx + sel * anchoSeg + anchoSeg / 2
                val yActivoArriba = margenSegmentadoPx + margenCristal
                val yActivoAbajo = mapaSeg.height - 1 - margenSegmentadoPx - margenCristal
                val xActivoLado = if (sel == 0) {
                    margenSegmentadoPx + margenCristal
                } else {
                    mapaSeg.width - 1 - margenSegmentadoPx - margenCristal
                }
                val xInactivoLado = if (sel == 0) {
                    mapaSeg.width - 1 - margenCristal
                } else {
                    margenCristal
                }
                for ((lado, pt) in listOf(
                    "activo-arriba" to (xActivoCentro to yActivoArriba),
                    "activo-abajo" to (xActivoCentro to yActivoAbajo),
                    "activo-lado" to (xActivoLado to mapaSeg.height / 2)
                )) {
                    val px = mapaSeg[pt.first, pt.second]
                    assertTrue(
                        "ControlSegmentado($sel) $etiquetaModo ($lado=${pt.first},${pt.second}): esperado $rellenoActivoSeg, obtenido $px",
                        colorCercano(px, rellenoActivoSeg)
                    )
                }
                val pxInactivo = mapaSeg[xInactivoLado, mapaSeg.height / 2]
                assertTrue(
                    "ControlSegmentado($sel) $etiquetaModo (inactivo): esperado $rellenoFondoSeg, obtenido $pxInactivo",
                    colorCercano(pxInactivo, rellenoFondoSeg)
                )
            }

            compose.waitForIdle()
            val mapaTarjeta = compose.onNodeWithTag("tarjetaMarcaPrueba").captureToImage().toPixelMap()
            verificarEsquinasFuera("TarjetaMarca $etiquetaModo", mapaTarjeta, colores.fondo, radioPx = radioTarjetaPx)
            val paletaMarca = paletaTarjetaMarca(colores)
            verificarCentrosLados("TarjetaMarca $etiquetaModo", mapaTarjeta, margenCristal) { x, y ->
                val w = mapaTarjeta.width.toFloat()
                val h = mapaTarjeta.height.toFloat()
                val t = ((x * w + y * h) / (w * w + h * h)).coerceIn(0f, 1f)
                Color(
                    red = paletaMarca.inicio.red + (paletaMarca.fin.red - paletaMarca.inicio.red) * t,
                    green = paletaMarca.inicio.green + (paletaMarca.fin.green - paletaMarca.inicio.green) * t,
                    blue = paletaMarca.inicio.blue + (paletaMarca.fin.blue - paletaMarca.inicio.blue) * t,
                    alpha = 1f
                )
            }

            for (estilo in EstiloBoton.entries) {
                estiloBoton = estilo
                compose.waitForIdle()
                val mapaBoton = compose.onNodeWithTag("botonPrueba").captureToImage().toPixelMap()
                verificarEsquinasFuera("Boton($estilo) $etiquetaModo", mapaBoton, colores.fondo)
                val rellenoBoton = when (estilo) {
                    EstiloBoton.Texto -> colores.fondo
                    EstiloBoton.Secundario -> if (usarCristal) {
                        cristal.control.compositeOver(colores.fondo)
                    } else {
                        colores.celdaAlta
                    }
                    else -> paletaBoton(estilo, colores).fondo
                }
                val margenBtn = if (usarCristal && estilo != EstiloBoton.Tintado && estilo != EstiloBoton.Texto) {
                    grosorBordePx + 1
                } else {
                    1
                }
                verificarCentrosLados("Boton($estilo) $etiquetaModo", mapaBoton, margenBtn) { _, _ -> rellenoBoton }
            }

            val mapaGrupo = compose.onNodeWithTag("cuerpoGrupoLista").captureToImage().toPixelMap()
            verificarEsquinasFuera("GrupoLista $etiquetaModo", mapaGrupo, colores.fondo, radioPx = radioCeldaPx)
            val rellenoGrupo = if (usarCristal) {
                cristal.panel.compositeOver(colores.fondo)
            } else {
                colores.celda
            }
            verificarCentrosLados("GrupoLista $etiquetaModo", mapaGrupo, margenCristal) { _, _ -> rellenoGrupo }
        }
    }

    @Test
    fun alertaBotonesYAvisoCoincidenEnEsquinasYLadosEnTodosLosModos() {
        var oscuro by mutableStateOf(true)
        var altoContraste by mutableStateOf(false)
        var mostrarAlerta by mutableStateOf(true)
        val estadoAvisos = EstadoAvisos()
        var grosorBordePx = 1
        var altoBotonAlertaPx = 44

        compose.setContent {
            val densidad = LocalDensity.current
            grosorBordePx = with(densidad) { MaterialCristalConstantes.grosorBorde.toPx() }.roundToInt().coerceAtLeast(1)
            altoBotonAlertaPx = with(densidad) { AlertaRedact.altoMinimoBoton.toPx() }.roundToInt()
            val colores = PaletaRedact.para(oscuro = oscuro, altoContraste = altoContraste)

            TemaRedact(
                oscuro = oscuro,
                altoContraste = altoContraste,
                animaciones = false,
                cristal = true,
                luces = false
            ) {
                Box(
                    Modifier
                        .width(360.dp)
                        .height(540.dp)
                        .background(colores.fondo)
                        .testTag("escenarioAlertaAviso")
                ) {
                    Alerta(
                        visible = mostrarAlerta,
                        titulo = "Confirmar accion",
                        alCerrar = {},
                        botones = listOf(
                            BotonAlerta("Principal", {}, EstiloBotonAlerta.Principal),
                            BotonAlerta("Eliminar", {}, EstiloBotonAlerta.Destructivo),
                            BotonAlerta("Normal", {}, EstiloBotonAlerta.Normal)
                        )
                    )
                    ContenedorAvisos(estadoAvisos)
                }
            }
        }

        for (modo in modos) {
            oscuro = modo.oscuro
            altoContraste = modo.altoContraste
            val colores = PaletaRedact.para(oscuro = modo.oscuro, altoContraste = modo.altoContraste)
            val cristal = PaletaCristal.para(oscuro = modo.oscuro, altoContraste = modo.altoContraste)
            val margenCristal = if (!modo.altoContraste) grosorBordePx + 1 else 1

            mostrarAlerta = true
            estadoAvisos.limpiar()
            compose.waitForIdle()

            val mapaAlerta = compose.onNodeWithTag("escenarioAlertaAviso").captureToImage().toPixelMap()
            val fondoVelo = colores.velo.compositeOver(colores.fondo)
            val fondoAlerta = if (!modo.altoContraste) {
                cristal.panel.copy(alpha = maxOf(cristal.panel.alpha, AlertaRedact.ALFA_RESPALDO)).compositeOver(fondoVelo)
            } else {
                colores.celda
            }

            val botonesAlerta = listOf(
                Triple("Principal", EstiloBotonAlerta.Principal, colores.acento),
                Triple("Eliminar", EstiloBotonAlerta.Destructivo, colores.error),
                Triple("Normal", EstiloBotonAlerta.Normal, if (!modo.altoContraste) cristal.control.compositeOver(fondoAlerta) else colores.celdaAlta)
            )
            for ((texto, _, rellenoEsperado) in botonesAlerta) {
                val limitesBtn = compose.onNodeWithText(texto).fetchSemanticsNode().boundsInRoot
                val xIniBtn = limitesBtn.left.roundToInt()
                val anchoBtn = limitesBtn.width.roundToInt()
                val yTopBtn = limitesBtn.top.roundToInt() + ((limitesBtn.height.roundToInt() - altoBotonAlertaPx) / 2).coerceAtLeast(0)
                verificarEsquinasFuera(
                    "Alerta($texto) ${modo.nombre}",
                    mapaAlerta,
                    fondoAlerta,
                    xIni = xIniBtn,
                    yIni = yTopBtn,
                    ancho = anchoBtn,
                    alto = altoBotonAlertaPx
                )
                verificarCentrosLados(
                    "Alerta($texto) ${modo.nombre}",
                    mapaAlerta,
                    margenCristal,
                    xIni = xIniBtn,
                    yIni = yTopBtn,
                    ancho = anchoBtn,
                    alto = altoBotonAlertaPx
                ) { _, _ -> rellenoEsperado }
            }

            mostrarAlerta = false
            estadoAvisos.limpiar()
            estadoAvisos.mostrar("Aviso guardado", TipoAviso.Exito)
            compose.waitForIdle()

            val mapaAviso = compose.onNodeWithText("Aviso guardado").captureToImage().toPixelMap()
            val radioAviso = mapaAviso.height / 2f
            val desfaseAviso = (radioAviso * 0.21f).roundToInt().coerceAtLeast(2)
            for ((nombrePt, pt) in listOf(
                "sup-izq-curva" to (desfaseAviso / 2 to desfaseAviso / 2),
                "sup-der-curva" to (mapaAviso.width - 1 - desfaseAviso / 2 to desfaseAviso / 2),
                "inf-izq-curva" to (desfaseAviso / 2 to mapaAviso.height - 1 - desfaseAviso / 2),
                "inf-der-curva" to (mapaAviso.width - 1 - desfaseAviso / 2 to mapaAviso.height - 1 - desfaseAviso / 2)
            )) {
                val px = mapaAviso[pt.first, pt.second]
                assertFalse(
                    "Aviso ${modo.nombre} ($nombrePt=${pt.first},${pt.second}) no debe mostrar relleno de celda fuera de la capsula: $px",
                    colorCercano(px, colores.celda)
                )
            }
            verificarCentrosLados("Aviso ${modo.nombre}", mapaAviso, margenBorde = 2) { _, _ -> colores.celda }
        }
    }

    private fun archivoProyecto(rutaRelativa: String): File =
        File("src/main/java/pe/redactcode/aplicacion/$rutaRelativa")
            .takeIf { it.exists() }
            ?: File("aplicacion/src/main/java/pe/redactcode/aplicacion/$rutaRelativa")

    @Test
    fun losComponentesCorregidosNoAnadenCapasDeRecorteNiGraphicsLayer() {
        val sinCapas = listOf(
            "base/diseno/componentes/Interruptor.kt",
            "base/diseno/componentes/Etiquetas.kt",
            "base/diseno/componentes/Tarjetas.kt"
        )
        for (ruta in sinCapas) {
            val texto = archivoProyecto(ruta).readText()
            assertFalse("$ruta no debe usar clip", texto.contains(".clip("))
            assertFalse("$ruta no debe usar graphicsLayer", Regex("\\.graphicsLayer\\s*[({]").containsMatchIn(texto))
        }

        val alertaTexto = archivoProyecto("base/diseno/componentes/Alerta.kt").readText()
        assertFalse("Alerta.kt no debe usar clip", alertaTexto.contains(".clip("))
        assertEquals(
            "Alerta.kt solo debe tener el graphicsLayer de animacion del dialogo",
            1,
            Regex("\\.graphicsLayer\\s*[({]").findAll(alertaTexto).count()
        )

        val aparienciaTexto = archivoProyecto("funcionalidades/ajustes/apariencia/PantallaApariencia.kt").readText()
        assertEquals(
            "PantallaApariencia.kt solo debe tener el clip de VistaPreviaTema",
            1,
            Regex("\\.clip\\(").findAll(aparienciaTexto).count()
        )
        assertFalse(
            "PantallaApariencia.kt no debe usar graphicsLayer",
            Regex("\\.graphicsLayer\\s*[({]").containsMatchIn(aparienciaTexto)
        )

        val bienvenidaTexto = archivoProyecto("funcionalidades/bienvenida/PantallaBienvenida.kt").readText()
        assertEquals(
            "PantallaBienvenida.kt solo debe tener los dos clip preexistentes",
            2,
            Regex("\\.clip\\(").findAll(bienvenidaTexto).count()
        )
        assertFalse(
            "PantallaBienvenida.kt no debe usar graphicsLayer",
            Regex("\\.graphicsLayer\\s*[({]").containsMatchIn(bienvenidaTexto)
        )

        val materialTexto = archivoProyecto("base/diseno/MaterialCristal.kt").readText()
        val bloqueRelleno = materialTexto.substringAfter("internal fun Modifier.rellenoCristal")
            .substringBefore("private fun Density.radioEsquinaSimetricoPx")
        assertFalse("rellenoCristal no debe usar clip", bloqueRelleno.contains("clip"))
        assertFalse("rellenoCristal no debe usar graphicsLayer", bloqueRelleno.contains("graphicsLayer"))
    }
}
