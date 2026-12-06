package pe.redactcode.aplicacion.navegacion.acceso

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import pe.redactcode.aplicacion.base.diseno.NivelCristal
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.TipoHaptica
import pe.redactcode.aplicacion.base.diseno.componentes.IconoRedact
import pe.redactcode.aplicacion.base.diseno.cristal
import pe.redactcode.aplicacion.base.diseno.pulsable

private val filasTecladoPin = listOf(
    listOf("1", "2", "3"),
    listOf("4", "5", "6"),
    listOf("7", "8", "9")
)

@Composable
internal fun TecladoNumericoPin(
    puedeAgregar: Boolean,
    puedeBorrar: Boolean,
    mostrarBiometria: Boolean,
    alPulsarDigito: (String) -> Unit,
    alBorrar: () -> Unit,
    alPulsarBiometria: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colores = Redact.colores
    val espacio = Redact.espacio

    Column(
        modifier = modifier.widthIn(max = 300.dp).fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(espacio.doce)
    ) {
        filasTecladoPin.forEach { fila ->
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(espacio.doce)
            ) {
                fila.forEach { digito ->
                    TeclaDigitoPin(
                        digito = digito,
                        habilitado = puedeAgregar,
                        alPulsar = { alPulsarDigito(digito) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(espacio.doce)
        ) {
            if (mostrarBiometria) {
                TeclaAccionPin(
                    icono = Icons.Rounded.Fingerprint,
                    descripcion = "Usar biometría",
                    tinte = colores.acento,
                    habilitado = true,
                    alPulsar = alPulsarBiometria,
                    modifier = Modifier.weight(1f)
                )
            } else {
                Spacer(Modifier.weight(1f))
            }
            TeclaDigitoPin(
                digito = "0",
                habilitado = puedeAgregar,
                alPulsar = { alPulsarDigito("0") },
                modifier = Modifier.weight(1f)
            )
            TeclaAccionPin(
                icono = Icons.AutoMirrored.Rounded.Backspace,
                descripcion = "Borrar",
                tinte = colores.texto,
                habilitado = puedeBorrar,
                alPulsar = alBorrar,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun TeclaDigitoPin(
    digito: String,
    habilitado: Boolean,
    alPulsar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    Box(
        modifier
            .pulsable(
                alPulsar = alPulsar,
                habilitado = habilitado,
                haptica = TipoHaptica.Seleccion,
                formaFoco = CircleShape
            )
            .cristal(CircleShape, NivelCristal.Control, conSombra = false, recortar = false)
            .defaultMinSize(minHeight = 54.dp)
            .padding(horizontal = espacio.doce, vertical = espacio.ocho),
        contentAlignment = Alignment.Center
    ) {
        BasicText(
            digito,
            style = Redact.tipos.titulo2.copy(
                color = colores.texto,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center
            )
        )
    }
}

@Composable
private fun TeclaAccionPin(
    icono: ImageVector,
    descripcion: String,
    tinte: Color,
    habilitado: Boolean,
    alPulsar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val espacio = Redact.espacio
    Box(
        modifier
            .pulsable(
                alPulsar = alPulsar,
                habilitado = habilitado,
                etiqueta = descripcion,
                haptica = TipoHaptica.Suave,
                formaFoco = CircleShape
            )
            .cristal(CircleShape, NivelCristal.Control, conSombra = false, recortar = false)
            .defaultMinSize(minHeight = 54.dp)
            .padding(horizontal = espacio.doce, vertical = espacio.ocho),
        contentAlignment = Alignment.Center
    ) {
        IconoRedact(icono, tinte, 24.dp)
    }
}
