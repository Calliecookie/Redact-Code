package pe.redactcode.aplicacion.funcionalidades.espacio.inferior

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.componentes.BotonIcono
import pe.redactcode.aplicacion.base.diseno.componentes.Etiqueta
import pe.redactcode.aplicacion.funcionalidades.terminal.TerminalViewModel
import pe.redactcode.nucleo.modelo.Lenguaje

@Composable
fun PanelConsola(vm: TerminalViewModel, modifier: Modifier = Modifier) {
    val estado by vm.estado.collectAsStateWithLifecycle()
    val prefs by vm.preferencias.collectAsStateWithLifecycle()
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val esPython = estado.lenguajeConsola == Lenguaje.PYTHON
    Column(modifier.fillMaxSize().background(colores.celda)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = espacio.doce, vertical = espacio.cuatro),
            horizontalArrangement = Arrangement.spacedBy(espacio.ocho),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Etiqueta("JavaScript", activa = !esPython, alPulsar = { vm.lenguajeConsola(Lenguaje.JAVASCRIPT) })
            Etiqueta("Python", activa = esPython, alPulsar = { vm.lenguajeConsola(Lenguaje.PYTHON) })
            Box(Modifier.weight(1f))
            BotonIcono(Icons.Rounded.RestartAlt, "Reiniciar sesión", vm::reiniciarConsola)
        }
        BasicText(
            if (esPython) "Sesión de Python con variables persistentes. Se evalúa expresión por expresión."
            else "Sesión de JavaScript: se vuelven a ejecutar tus entradas correctas anteriores para conservar el estado.",
            style = tipos.nota.copy(color = colores.textoSecundario),
            modifier = Modifier.padding(horizontal = espacio.margenPantalla, vertical = espacio.cuatro)
        )
        Box(Modifier.fillMaxWidth().height(1.dp).background(colores.separador))
        Box(Modifier.weight(1f).background(colores.fondo)) { SalidaLineas(estado.consola, prefs.tamanoFuenteTerminal) {} }
        Box(Modifier.fillMaxWidth().height(1.dp).background(colores.separador))
        EntradaComando(
            if (esPython) ">>>" else ">",
            !estado.evaluando,
            prefs.tamanoFuenteTerminal,
            vm::evaluar,
            "Entrada de la consola ${if (esPython) "Python" else "JavaScript"}"
        )
    }
}
