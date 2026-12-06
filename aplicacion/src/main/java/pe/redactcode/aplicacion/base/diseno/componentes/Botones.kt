package pe.redactcode.aplicacion.base.diseno.componentes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import pe.redactcode.aplicacion.base.diseno.ColoresRedact
import pe.redactcode.aplicacion.base.diseno.NivelCristal
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.bordeLuzCristal
import pe.redactcode.aplicacion.base.diseno.cristal
import pe.redactcode.aplicacion.base.diseno.pulsable

enum class EstiloBoton { Principal, Tintado, Secundario, Destructivo, Texto }

enum class TamanoBoton { Grande, Mediano, Pequeno }

object BotonesRedact {
    val altoGrande: Dp = 50.dp
    val altoMediano: Dp = 44.dp
    val altoPequeno: Dp = 34.dp
    val tamanoIcono: Dp = 18.dp
    val diametroBotonIcono: Dp = 36.dp
    val tamanoIconoBotonIcono: Dp = 20.dp
}

internal data class PaletaBoton(val fondo: Color, val contenido: Color)

internal fun paletaBoton(estilo: EstiloBoton, colores: ColoresRedact): PaletaBoton = when (estilo) {
    EstiloBoton.Principal -> PaletaBoton(colores.acento, colores.sobreAcento)
    EstiloBoton.Tintado -> PaletaBoton(colores.acentoSuave, colores.textoTintado)
    EstiloBoton.Secundario -> PaletaBoton(colores.celdaAlta, colores.texto)
    EstiloBoton.Destructivo -> PaletaBoton(colores.error, colores.sobreAcento)
    EstiloBoton.Texto -> PaletaBoton(Color.Transparent, colores.acento)
}

@Composable
fun Boton(
    texto: String,
    alPulsar: () -> Unit,
    modifier: Modifier = Modifier,
    estilo: EstiloBoton = EstiloBoton.Principal,
    tamano: TamanoBoton = TamanoBoton.Mediano,
    icono: ImageVector? = null,
    habilitado: Boolean = true,
    cargando: Boolean = false
) {
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val paleta = paletaBoton(estilo, Redact.colores)
    val forma = CircleShape
    val completo = tamano == TamanoBoton.Grande
    val alto = when (tamano) {
        TamanoBoton.Grande -> BotonesRedact.altoGrande
        TamanoBoton.Mediano -> BotonesRedact.altoMediano
        TamanoBoton.Pequeno -> BotonesRedact.altoPequeno
    }
    val base = when (tamano) {
        TamanoBoton.Grande -> tipos.destacado
        TamanoBoton.Mediano -> tipos.llamada
        TamanoBoton.Pequeno -> tipos.subtitulo
    }
    val estiloTexto = base.copy(color = paleta.contenido, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
    val ancho = if (completo) Modifier.fillMaxWidth() else Modifier
    val accion: () -> Unit = if (cargando) ({}) else alPulsar
    val fondoModificador = when (estilo) {
        EstiloBoton.Secundario -> Modifier.cristal(forma, NivelCristal.Control, conSombra = false, recortar = false)
        EstiloBoton.Principal, EstiloBoton.Destructivo -> Modifier
            .bordeLuzCristal(forma)
            .background(paleta.fondo, forma)
        EstiloBoton.Tintado -> Modifier.background(paleta.fondo, forma)
        EstiloBoton.Texto -> Modifier
    }
    Box(
        modifier
            .then(ancho)
            .pulsable(alPulsar = accion, habilitado = habilitado, formaFoco = forma)
            .semantics { if (cargando) stateDescription = "Cargando" },
        contentAlignment = Alignment.Center
    ) {
        Row(
            Modifier
                .then(ancho)
                .defaultMinSize(minHeight = alto)
                .then(fondoModificador)
                .padding(horizontal = if (completo) espacio.veinte else espacio.dieciseis, vertical = espacio.cuatro)
                .graphicsLayer { alpha = if (cargando) 0f else 1f },
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icono != null) {
                IconoRedact(icono, paleta.contenido, BotonesRedact.tamanoIcono)
                Spacer(Modifier.width(espacio.ocho))
            }
            BasicText(texto, style = estiloTexto)
        }
        if (cargando) IndicadorCarga(color = paleta.contenido, descripcion = null)
    }
}

@Composable
fun BotonIcono(
    icono: ImageVector,
    descripcion: String,
    alPulsar: () -> Unit,
    modifier: Modifier = Modifier,
    habilitado: Boolean = true
) {
    val colores = Redact.colores
    Box(
        modifier.pulsable(alPulsar = alPulsar, habilitado = habilitado, etiqueta = descripcion, formaFoco = CircleShape)
    ) {
        Box(
            Modifier
                .size(BotonesRedact.diametroBotonIcono)
                .cristal(CircleShape, NivelCristal.Control, conSombra = false, recortar = false),
            contentAlignment = Alignment.Center
        ) {
            IconoRedact(icono, colores.texto, BotonesRedact.tamanoIconoBotonIcono)
        }
    }
}
