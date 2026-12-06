package pe.redactcode.aplicacion.funcionalidades.espacio.inferior

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.componentes.BotonIcono
import pe.redactcode.aplicacion.funcionalidades.terminal.TerminalViewModel

@Composable
fun PanelTerminal(vm: TerminalViewModel, modifier: Modifier = Modifier) {
    val estado by vm.estado.collectAsStateWithLifecycle()
    val prefs by vm.preferencias.collectAsStateWithLifecycle()
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    LaunchedEffect(Unit) { vm.iniciar() }
    Column(modifier.fillMaxSize().background(colores.celda)) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = espacio.doce, vertical = espacio.cuatro),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicText(
                "Shell del sistema · ${estado.ruta}",
                style = tipos.nota.copy(color = colores.textoSecundario),
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (estado.ejecutando) {
                BotonIcono(Icons.Rounded.Stop, "Detener comando", vm::cancelar)
            }
            BotonIcono(Icons.Rounded.CleaningServices, "Limpiar terminal", vm::limpiar)
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(colores.separador))
        Box(Modifier.weight(1f).background(colores.fondo)) {
            SalidaLineas(estado.lineas, prefs.tamanoFuenteTerminal) {}
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(colores.separador))
        EntradaComando(
            prefijo = "${estado.ruta} $",
            habilitado = !estado.ejecutando,
            tamano = prefs.tamanoFuenteTerminal,
            alEnviar = vm::ejecutar,
            descripcion = "Línea de comandos",
            alHistorial = vm::historial,
            alCompletar = vm::autocompletar
        )
    }
}
