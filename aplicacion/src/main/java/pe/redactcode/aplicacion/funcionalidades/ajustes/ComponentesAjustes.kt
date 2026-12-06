package pe.redactcode.aplicacion.funcionalidades.ajustes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import pe.redactcode.aplicacion.base.diseno.LocalAltoContrasteRedact
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.componentes.Deslizador

internal data class EdicionTexto(
    val titulo: String,
    val etiqueta: String,
    val valor: String,
    val secreto: Boolean = false,
    val validar: (String) -> String? = { null },
    val guardar: (String) -> Unit
)

@Composable
internal fun NotaAjuste(texto: String, modifier: Modifier = Modifier) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    BasicText(
        texto,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = espacio.margenPantalla + espacio.dieciseis),
        style = tipos.nota.copy(color = colores.textoSecundario)
    )
}

@Composable
internal fun SeccionAbierta(
    encabezado: String,
    modifier: Modifier = Modifier,
    pie: String? = null,
    contenido: @Composable () -> Unit
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val textoEncabezado = if (tipos.encabezadoSeccionEnMayusculas) encabezado.uppercase() else encabezado

    Column(modifier.fillMaxWidth().padding(horizontal = espacio.margenPantalla)) {
        BasicText(
            textoEncabezado,
            modifier = Modifier
                .padding(start = espacio.dieciseis, end = espacio.dieciseis, bottom = espacio.ocho)
                .semantics { heading() },
            style = tipos.encabezadoSeccion.copy(color = colores.textoSecundario)
        )
        contenido()
        if (pie != null) {
            BasicText(
                pie,
                modifier = Modifier.padding(start = espacio.dieciseis, end = espacio.dieciseis, top = espacio.ocho),
                style = tipos.nota.copy(color = colores.textoSecundario)
            )
        }
    }
}

@Composable
internal fun DeslizadorAjuste(
    titulo: String,
    valorTexto: String,
    valor: Float,
    rango: ClosedFloatingPointRange<Float>,
    pasos: Int,
    separador: Boolean = false,
    alCambiar: (Float) -> Unit
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val usarCristal = Redact.cristalActivo && !LocalAltoContrasteRedact.current
    val colorSeparador = if (usarCristal) {
        if (colores.esOscuro) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f)
    } else {
        colores.separador
    }
    Column(
        Modifier
            .fillMaxWidth()
            .drawBehind {
                if (separador) {
                    val grosor = maxOf(1f, 0.5.dp.toPx())
                    val inicioPx = espacio.dieciseis.toPx()
                    val x = if (layoutDirection == LayoutDirection.Ltr) inicioPx else 0f
                    val ancho = (size.width - inicioPx).coerceAtLeast(0f)
                    drawRect(
                        color = colorSeparador,
                        topLeft = Offset(x, size.height - grosor),
                        size = Size(ancho, grosor)
                    )
                }
            }
            .padding(horizontal = espacio.dieciseis, vertical = espacio.doce)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicText(
                titulo,
                modifier = Modifier.weight(1f),
                style = tipos.cuerpo.copy(color = colores.texto)
            )
            Spacer(Modifier.width(espacio.ocho))
            BasicText(
                valorTexto,
                style = tipos.llamada.copy(color = colores.textoSecundario, fontWeight = FontWeight.SemiBold)
            )
        }
        Spacer(Modifier.height(espacio.cuatro))
        Deslizador(
            valor = valor,
            alCambiar = alCambiar,
            rango = rango,
            pasos = pasos,
            descripcion = titulo
        )
    }
}
