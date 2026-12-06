package pe.redactcode.aplicacion.base.diseno.componentes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import pe.redactcode.aplicacion.base.diseno.Redact

object EstadoVacioRedact {
    val tamanoIcono: Dp = 52.dp
}

@Composable
fun EstadoVacio(
    icono: ImageVector,
    titulo: String,
    descripcion: String,
    modifier: Modifier = Modifier,
    textoAccion: String? = null,
    estiloAccion: EstiloBoton = EstiloBoton.Tintado,
    alPulsarAccion: (() -> Unit)? = null
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos

    Column(
        modifier
            .fillMaxWidth()
            .padding(espacio.treintaYDos),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        IconoRedact(icono, colores.iconoTenue, EstadoVacioRedact.tamanoIcono)
        Spacer(Modifier.height(espacio.dieciseis))
        BasicText(
            titulo,
            style = tipos.titulo3.copy(color = colores.texto, textAlign = TextAlign.Center)
        )
        Spacer(Modifier.height(espacio.ocho))
        BasicText(
            descripcion,
            style = tipos.subtitulo.copy(color = colores.textoSecundario, textAlign = TextAlign.Center)
        )
        if (textoAccion != null && alPulsarAccion != null) {
            Spacer(Modifier.height(espacio.veinte))
            Boton(
                texto = textoAccion,
                alPulsar = alPulsarAccion,
                estilo = estiloAccion
            )
        }
    }
}
