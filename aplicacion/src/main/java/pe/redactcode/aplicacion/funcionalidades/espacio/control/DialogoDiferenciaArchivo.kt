package pe.redactcode.aplicacion.funcionalidades.espacio.control

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.funcionalidades.espacio.DialogoPantallaCompleta
import pe.redactcode.aplicacion.funcionalidades.espacio.ResumenDiferencia
import pe.redactcode.aplicacion.funcionalidades.espacio.VisorDiferencias
import pe.redactcode.nucleo.control.DiferenciaArchivo

@Composable
fun DialogoDiferenciaArchivo(titulo: String, lista: List<DiferenciaArchivo>, alCerrar: () -> Unit) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    DialogoPantallaCompleta(titulo, alCerrar) {
        LazyColumn(Modifier.fillMaxSize().background(colores.fondo)) {
            items(lista, key = { it.ruta }) { d ->
                Column(Modifier.fillMaxWidth()) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .background(colores.celda)
                            .padding(horizontal = espacio.margenPantalla, vertical = espacio.doce),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            BasicText(
                                d.ruta,
                                style = tipos.codigo.copy(color = colores.texto, fontWeight = FontWeight.SemiBold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            BasicText(
                                d.estado.nombreVisible,
                                style = tipos.nota.copy(color = colores.textoSecundario)
                            )
                        }
                        d.diferencias?.let { ResumenDiferencia(it.agregadas, it.eliminadas) }
                    }
                    Box(Modifier.fillMaxWidth().height(1.dp).background(colores.separador))
                    val resultado = d.diferencias
                    if (d.esBinario || resultado == null) {
                        BasicText(
                            "Archivo binario: no se puede mostrar la diferencia.",
                            style = tipos.nota.copy(color = colores.textoSecundario),
                            modifier = Modifier.padding(espacio.dieciseis)
                        )
                    } else {
                        Box(Modifier.heightIn(max = 520.dp)) { VisorDiferencias(resultado) }
                    }
                }
            }
        }
    }
}
