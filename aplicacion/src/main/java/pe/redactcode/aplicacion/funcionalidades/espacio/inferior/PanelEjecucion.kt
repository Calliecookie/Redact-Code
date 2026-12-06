package pe.redactcode.aplicacion.funcionalidades.espacio.inferior

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.componentes.Boton
import pe.redactcode.aplicacion.base.diseno.componentes.CampoTexto
import pe.redactcode.aplicacion.base.diseno.componentes.EstiloBoton
import pe.redactcode.aplicacion.base.diseno.componentes.IndicadorCarga
import pe.redactcode.aplicacion.base.diseno.componentes.TamanoBoton
import pe.redactcode.nucleo.modelo.EstadoEjecucion
import pe.redactcode.nucleo.modelo.ResultadoEjecucion

internal fun formatearDuracionEjecucion(duracionMs: Long): String {
    val acotado = duracionMs.coerceAtLeast(0L)
    val segundos = acotado / 1000L
    val centesimas = if (acotado in 1L..9L) 1L else (acotado % 1000L) / 10L
    return "$segundos,${centesimas.toString().padStart(2, '0')} s"
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PanelEjecucion(
    resultado: ResultadoEjecucion?,
    ejecutando: Boolean,
    entrada: String,
    mostrarEntrada: Boolean,
    alCambiarEntrada: (String) -> Unit,
    alIrALinea: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    Column(
        modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = espacio.margenPantalla, vertical = espacio.doce),
        verticalArrangement = Arrangement.spacedBy(espacio.doce)
    ) {
        if (mostrarEntrada) {
            CampoTexto(
                valor = entrada,
                alCambiar = alCambiarEntrada,
                marcador = "Entrada (una línea por cada input())",
                multilinea = true
            )
        }
        if (resultado != null) {
            val (texto, color) = when (resultado.estado) {
                EstadoEjecucion.EN_CURSO -> "Ejecutando…" to colores.acento
                EstadoEjecucion.EXITO -> "Finalizado correctamente" to colores.exito
                EstadoEjecucion.ERROR -> "Terminó con error" to colores.error
                EstadoEjecucion.TIEMPO_AGOTADO -> "Tiempo agotado" to colores.aviso
                EstadoEjecucion.CANCELADO -> "Cancelado" to colores.textoSecundario
                EstadoEjecucion.NO_DISPONIBLE -> "Motor no disponible" to colores.aviso
            }
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(espacio.ocho),
                verticalArrangement = Arrangement.spacedBy(espacio.cuatro)
            ) {
                Box(
                    Modifier
                        .align(Alignment.CenterVertically)
                        .size(8.dp)
                        .background(color, CircleShape)
                )
                BasicText(
                    texto,
                    style = tipos.subtitulo.copy(color = color, fontWeight = FontWeight.SemiBold),
                    modifier = Modifier.align(Alignment.CenterVertically)
                )
                if (resultado.estado != EstadoEjecucion.EN_CURSO) {
                    BasicText(
                        "· ${formatearDuracionEjecucion(resultado.duracionMs)}",
                        style = tipos.nota.copy(color = colores.textoSecundario),
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                }
                if (ejecutando) {
                    IndicadorCarga(
                        modifier = Modifier.align(Alignment.CenterVertically),
                        color = colores.acento,
                        tamano = 16.dp,
                        descripcion = "Ejecutando programa"
                    )
                }
            }
            BasicText(
                "Salida",
                style = tipos.nota.copy(color = colores.textoSecundario, fontWeight = FontWeight.SemiBold)
            )
            Consola(
                resultado.salida.ifEmpty { if (ejecutando) "" else "(sin salida)" },
                colores.texto
            )
            if (resultado.errores.isNotBlank()) {
                BasicText(
                    "Errores",
                    style = tipos.nota.copy(color = colores.error, fontWeight = FontWeight.SemiBold)
                )
                Consola(resultado.errores, colores.error)
            }
            resultado.lineaExcepcion?.let { linea ->
                Boton(
                    texto = "Ir a la línea $linea",
                    alPulsar = { alIrALinea(linea) },
                    estilo = EstiloBoton.Tintado,
                    tamano = TamanoBoton.Pequeno
                )
            }
        } else {
            BasicText(
                "Pulsa Ejecutar para correr el programa. La ejecución ocurre en tu dispositivo con un límite de tiempo.",
                style = tipos.subtitulo.copy(color = colores.textoSecundario)
            )
        }
    }
}
