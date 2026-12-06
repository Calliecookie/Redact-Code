package pe.redactcode.aplicacion.base.diseno.componentes

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import pe.redactcode.aplicacion.base.diseno.ColoresRedact
import pe.redactcode.aplicacion.base.diseno.NivelCristal
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.bordeLuzCristal
import pe.redactcode.aplicacion.base.diseno.cristal
import pe.redactcode.aplicacion.base.diseno.formaParaCristal
import pe.redactcode.aplicacion.base.diseno.pulsable
import pe.redactcode.aplicacion.base.diseno.rellenoCristal

@Immutable
data class PaletaTarjetaMarca(
    val inicio: Color,
    val fin: Color,
    val contenido: Color
)

private const val OSCURECIMIENTO_MARCA_CLARO = 0.26f

fun paletaTarjetaMarca(colores: ColoresRedact): PaletaTarjetaMarca = if (colores.esOscuro) {
    PaletaTarjetaMarca(colores.marcaInicio, colores.marcaFin, colores.sobreAcento)
} else {
    PaletaTarjetaMarca(
        inicio = lerp(colores.marcaInicio, Color.Black, OSCURECIMIENTO_MARCA_CLARO),
        fin = lerp(colores.marcaFin, Color.Black, OSCURECIMIENTO_MARCA_CLARO),
        contenido = colores.sobreAcento
    )
}

val LocalColorContenidoTarjeta = staticCompositionLocalOf { Color.Unspecified }

@Composable
fun Tarjeta(
    modifier: Modifier = Modifier,
    alPulsar: (() -> Unit)? = null,
    habilitado: Boolean = true,
    relleno: PaddingValues = PaddingValues(Redact.espacio.dieciseis),
    contenido: @Composable ColumnScope.() -> Unit
) {
    val forma = Redact.formas.tarjeta
    val interaccion = if (alPulsar != null) {
        Modifier.pulsable(alPulsar = alPulsar, habilitado = habilitado, formaFoco = formaParaCristal(forma))
    } else {
        Modifier
    }
    Column(
        modifier
            .fillMaxWidth()
            .then(interaccion)
            .cristal(forma, NivelCristal.Panel)
            .padding(relleno),
        content = contenido
    )
}

@Composable
fun TarjetaMarca(
    modifier: Modifier = Modifier,
    alPulsar: (() -> Unit)? = null,
    habilitado: Boolean = true,
    relleno: PaddingValues = PaddingValues(Redact.espacio.veinte),
    contenido: @Composable ColumnScope.(Color) -> Unit
) {
    val paleta = paletaTarjetaMarca(Redact.colores)
    val forma = Redact.formas.tarjeta
    val interaccion = if (alPulsar != null) {
        Modifier.pulsable(alPulsar = alPulsar, habilitado = habilitado, formaFoco = formaParaCristal(forma))
    } else {
        Modifier
    }
    CompositionLocalProvider(LocalColorContenidoTarjeta provides paleta.contenido) {
        Column(
            modifier
                .fillMaxWidth()
                .then(interaccion)
                .bordeLuzCristal(forma)
                .rellenoCristal(Brush.linearGradient(listOf(paleta.inicio, paleta.fin)), forma)
                .padding(relleno)
        ) {
            contenido(paleta.contenido)
        }
    }
}
