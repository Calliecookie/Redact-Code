package pe.redactcode.aplicacion

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import pe.redactcode.aplicacion.base.diseno.MaterialCristalConstantes
import pe.redactcode.aplicacion.base.diseno.PaletaRedact
import pe.redactcode.aplicacion.base.diseno.TemaRedact
import pe.redactcode.aplicacion.base.diseno.componentes.Boton
import pe.redactcode.aplicacion.base.diseno.componentes.EstiloBoton
import pe.redactcode.aplicacion.base.diseno.componentes.TamanoBoton
import pe.redactcode.aplicacion.base.diseno.componentes.paletaBoton
import kotlin.math.abs
import kotlin.math.roundToInt

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BotonPrincipalTest {
    @get:Rule
    val compose = createComposeRule()

    private fun colorCercano(actual: Color, esperado: Color): Boolean =
        abs(actual.red - esperado.red) < 0.03f &&
            abs(actual.green - esperado.green) < 0.03f &&
            abs(actual.blue - esperado.blue) < 0.03f

    @Test
    fun rellenoYBordeCoincidenEnEsquinasYLadosParaPrincipalDestructivoYTintado() {
        var oscuro by mutableStateOf(true)
        var altoContraste by mutableStateOf(false)
        var estilo by mutableStateOf(EstiloBoton.Principal)
        var grosorBordePx = 1

        compose.setContent {
            val densidad = LocalDensity.current
            grosorBordePx = with(densidad) { MaterialCristalConstantes.grosorBorde.toPx() }.roundToInt().coerceAtLeast(1)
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
                        .width(240.dp)
                        .background(colores.fondo)
                        .padding(16.dp)
                ) {
                    Boton(
                        texto = "Crear proyecto",
                        alPulsar = {},
                        modifier = Modifier.testTag("botonPrueba"),
                        estilo = estilo,
                        tamano = TamanoBoton.Grande
                    )
                }
            }
        }

        val modos = listOf(
            "oscuro" to (true to false),
            "claro" to (false to false),
            "oscuro alto contraste" to (true to true),
            "claro alto contraste" to (false to true)
        )
        val estilos = listOf(EstiloBoton.Principal, EstiloBoton.Destructivo, EstiloBoton.Tintado)

        for ((nombreModo, parModo) in modos) {
            oscuro = parModo.first
            altoContraste = parModo.second
            val colores = PaletaRedact.para(oscuro = oscuro, altoContraste = altoContraste)
            for (estiloActual in estilos) {
                estilo = estiloActual
                compose.waitForIdle()

                val paleta = paletaBoton(estiloActual, colores)
                val mapa = compose.onNodeWithTag("botonPrueba").captureToImage().toPixelMap()
                val ancho = mapa.width
                val alto = mapa.height
                val radio = minOf(ancho, alto) / 2f
                val desfaseCurva = (radio * 0.21f).roundToInt().coerceAtLeast(2)

                val esquinasFuera = listOf(
                    "sup-izq-borde" to (1 to 1),
                    "sup-der-borde" to (ancho - 2 to 1),
                    "inf-izq-borde" to (1 to alto - 2),
                    "inf-der-borde" to (ancho - 2 to alto - 2),
                    "sup-izq-curva" to (desfaseCurva to desfaseCurva),
                    "sup-der-curva" to (ancho - 1 - desfaseCurva to desfaseCurva),
                    "inf-izq-curva" to (desfaseCurva to alto - 1 - desfaseCurva),
                    "inf-der-curva" to (ancho - 1 - desfaseCurva to alto - 1 - desfaseCurva)
                )
                for ((nombrePunto, punto) in esquinasFuera) {
                    val pixel = mapa[punto.first, punto.second]
                    assertTrue(
                        "$estiloActual en $nombreModo ($nombrePunto=${punto.first},${punto.second}): esperado fondo ${colores.fondo}, obtenido $pixel",
                        colorCercano(pixel, colores.fondo)
                    )
                }

                val margenBorde = if (!altoContraste && estiloActual != EstiloBoton.Tintado) grosorBordePx + 1 else 1
                val centrosLados = listOf(
                    "arriba" to (ancho / 2 to margenBorde),
                    "abajo" to (ancho / 2 to alto - 1 - margenBorde),
                    "izquierda" to (margenBorde to alto / 2),
                    "derecha" to (ancho - 1 - margenBorde to alto / 2)
                )
                for ((nombreLado, punto) in centrosLados) {
                    val pixel = mapa[punto.first, punto.second]
                    assertTrue(
                        "$estiloActual en $nombreModo (lado $nombreLado=${punto.first},${punto.second}): esperado relleno ${paleta.fondo}, obtenido $pixel",
                        colorCercano(pixel, paleta.fondo)
                    )
                }
            }
        }
    }
}
