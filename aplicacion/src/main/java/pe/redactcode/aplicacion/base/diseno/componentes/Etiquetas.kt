package pe.redactcode.aplicacion.base.diseno.componentes

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import pe.redactcode.aplicacion.base.diseno.NivelCristal
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.TipoHaptica
import pe.redactcode.aplicacion.base.diseno.bordeLuzCristal
import pe.redactcode.aplicacion.base.diseno.cristal
import pe.redactcode.aplicacion.base.diseno.formaParaCristal
import pe.redactcode.aplicacion.base.diseno.pulsable
import pe.redactcode.aplicacion.base.diseno.rellenoCristal

object EtiquetasRedact {
    val altoEtiqueta: Dp = 30.dp
    val tamanoCuadro: Dp = 30.dp
    val tamanoIconoCuadro: Dp = 17.dp
    val tamanoPunto: Dp = 10.dp
    val minimoInsignia: Dp = 18.dp
    val tamanoIconoEtiqueta: Dp = 14.dp
    const val TOPE_INSIGNIA = 99
}

@Composable
internal fun IconoRedact(icono: ImageVector, color: Color, tamano: Dp, modifier: Modifier = Modifier) {
    Image(
        painter = rememberVectorPainter(icono),
        contentDescription = null,
        modifier = modifier.size(tamano),
        colorFilter = ColorFilter.tint(color)
    )
}

@Composable
fun Etiqueta(
    texto: String,
    modifier: Modifier = Modifier,
    activa: Boolean = false,
    icono: ImageVector? = null,
    habilitado: Boolean = true,
    alPulsar: (() -> Unit)? = null
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val forma = Redact.formas.capsula
    val contenido = if (activa) colores.textoTintado else colores.texto
    val estilo = Redact.tipos.nota.copy(color = contenido, fontWeight = FontWeight.SemiBold)
    val base = if (alPulsar != null) {
        modifier
            .pulsable(
                alPulsar = alPulsar,
                habilitado = habilitado,
                rol = Role.Tab,
                haptica = TipoHaptica.Seleccion,
                formaFoco = formaParaCristal(forma)
            )
            .semantics { selected = activa }
    } else {
        modifier.semantics { selected = activa }
    }
    val fondoModificador = if (activa) {
        Modifier
            .bordeLuzCristal(forma)
            .rellenoCristal(colores.acentoSuave, forma)
    } else {
        Modifier.cristal(forma, NivelCristal.Control, conSombra = false)
    }
    Box(base, contentAlignment = Alignment.Center) {
        Row(
            Modifier
                .defaultMinSize(minHeight = EtiquetasRedact.altoEtiqueta)
                .then(fondoModificador)
                .padding(horizontal = espacio.doce, vertical = espacio.cuatro),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icono != null) {
                IconoRedact(icono, contenido, EtiquetasRedact.tamanoIconoEtiqueta)
                Spacer(Modifier.width(espacio.cuatro))
            }
            BasicText(texto, style = estilo)
        }
    }
}

@Composable
fun Insignia(
    modifier: Modifier = Modifier,
    valor: Int? = null,
    descripcion: String? = null
) {
    val colores = Redact.colores
    if (valor == null) {
        Box(
            modifier
                .size(EtiquetasRedact.tamanoPunto)
                .background(colores.error, CircleShape)
                .clearAndSetSemantics { contentDescription = descripcion ?: "Novedad" }
        )
    } else {
        val texto = if (valor > EtiquetasRedact.TOPE_INSIGNIA) "${EtiquetasRedact.TOPE_INSIGNIA}+" else valor.toString()
        Box(
            modifier
                .defaultMinSize(EtiquetasRedact.minimoInsignia, EtiquetasRedact.minimoInsignia)
                .background(colores.error, Redact.formas.capsula)
                .padding(horizontal = Redact.espacio.cuatro)
                .clearAndSetSemantics { contentDescription = descripcion ?: valor.toString() },
            contentAlignment = Alignment.Center
        ) {
            BasicText(texto, style = Redact.tipos.leyenda.copy(color = colores.sobreAcento))
        }
    }
}

@Composable
fun IconoEnCuadro(
    icono: ImageVector,
    color: Color,
    modifier: Modifier = Modifier,
    descripcion: String? = null
) {
    val semantica = if (descripcion != null) {
        Modifier.semantics { contentDescription = descripcion }
    } else {
        Modifier.clearAndSetSemantics { }
    }
    Box(
        modifier
            .size(EtiquetasRedact.tamanoCuadro)
            .background(color, Redact.formas.etiqueta)
            .then(semantica),
        contentAlignment = Alignment.Center
    ) {
        IconoRedact(icono, Color.White, EtiquetasRedact.tamanoIconoCuadro)
    }
}
