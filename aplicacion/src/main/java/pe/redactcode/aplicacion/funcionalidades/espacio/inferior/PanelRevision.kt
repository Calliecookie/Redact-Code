package pe.redactcode.aplicacion.funcionalidades.espacio.inferior

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.componentes.EstadoVacio
import pe.redactcode.aplicacion.base.diseno.componentes.Etiqueta
import pe.redactcode.aplicacion.base.diseno.componentes.GrupoLista
import pe.redactcode.aplicacion.base.diseno.componentes.IndicadorCarga
import pe.redactcode.nucleo.revision.InformeRevision
import pe.redactcode.nucleo.revision.TipoHallazgo

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PanelRevision(
    informe: InformeRevision?,
    revisando: Boolean,
    alIrALinea: (Int) -> Unit,
    modifier: Modifier = Modifier,
    alRevisar: (() -> Unit)? = null
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val movimiento = Redact.movimiento

    if (revisando) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            IndicadorCarga(descripcion = "Revisando calidad del código")
        }
        return
    }
    if (informe == null) {
        EstadoVacio(
            Icons.Rounded.Shield,
            "Revisión de calidad",
            "Ejecuta la revisión para analizar este archivo.",
            modifier,
            textoAccion = if (alRevisar != null) "Revisar código" else null,
            alPulsarAccion = alRevisar
        )
        return
    }
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(bottom = espacio.dieciseis),
        verticalArrangement = Arrangement.spacedBy(espacio.doce)
    ) {
        item {
            Column(
                Modifier.padding(horizontal = espacio.margenPantalla, vertical = espacio.ocho),
                verticalArrangement = Arrangement.spacedBy(espacio.ocho)
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(espacio.ocho),
                    verticalArrangement = Arrangement.spacedBy(espacio.cuatro)
                ) {
                    Etiqueta("${informe.confirmados.size} errores confirmados")
                    Etiqueta("${informe.advertencias.size} advertencias")
                }
                BasicText(informe.avisoAlcance, style = tipos.nota.copy(color = colores.textoSecundario))
                if (informe.herramientas.isNotEmpty()) {
                    BasicText(
                        "Herramientas: ${informe.herramientas.joinToString(" · ")}",
                        style = tipos.nota.copy(color = colores.textoSecundario)
                    )
                }
            }
        }
        if (informe.hallazgos.isEmpty()) {
            item {
                EstadoVacio(
                    Icons.Rounded.CheckCircle,
                    "Sin observaciones",
                    "No se detectaron problemas con las reglas disponibles."
                )
            }
        } else {
            item {
                GrupoLista(encabezado = "Hallazgos (${informe.hallazgos.size})") {
                    informe.hallazgos.forEachIndexed { indice, h ->
                        var abierto by remember { mutableStateOf(false) }
                        val (icono, color) = when (h.tipo) {
                            TipoHallazgo.CONFIRMADO -> Icons.Rounded.ErrorOutline to colores.error
                            TipoHallazgo.SEGURIDAD -> Icons.Rounded.Security to colores.error
                            TipoHallazgo.ADVERTENCIA -> Icons.Rounded.WarningAmber to colores.aviso
                            TipoHallazgo.SUGERENCIA -> Icons.Rounded.Info to colores.acento
                        }
                        Column {
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = espacio.cuarentaYOcho)
                                    .clickable(role = Role.Button) {
                                        abierto = !abierto
                                        alIrALinea(h.linea)
                                    }
                                    .padding(horizontal = espacio.dieciseis, vertical = espacio.doce),
                                verticalAlignment = Alignment.Top
                            ) {
                                Image(
                                    painter = rememberVectorPainter(icono),
                                    contentDescription = h.tipo.nombreVisible,
                                    modifier = Modifier.padding(top = 2.dp).size(20.dp),
                                    colorFilter = ColorFilter.tint(color)
                                )
                                Spacer(Modifier.width(espacio.doce))
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    BasicText(
                                        h.tipo.nombreVisible.uppercase(),
                                        style = tipos.leyenda.copy(color = color)
                                    )
                                    BasicText(
                                        h.titulo,
                                        style = tipos.subtitulo.copy(color = colores.texto, fontWeight = FontWeight.Medium)
                                    )
                                    BasicText(
                                        "Línea ${h.linea}",
                                        style = tipos.nota.copy(color = colores.textoSecundario)
                                    )
                                }
                            }
                            AnimatedVisibility(
                                visible = abierto,
                                enter = if (movimiento.animaciones) expandVertically(movimiento.suave()) + fadeIn(movimiento.suave()) else EnterTransition.None,
                                exit = if (movimiento.animaciones) shrinkVertically(movimiento.suave()) + fadeOut(movimiento.suave()) else ExitTransition.None
                            ) {
                                Column(
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(start = espacio.treintaYDos + espacio.doce, end = espacio.dieciseis, bottom = espacio.dieciseis),
                                    verticalArrangement = Arrangement.spacedBy(espacio.ocho)
                                ) {
                                    BasicText(h.detalle, style = tipos.subtitulo.copy(color = colores.texto))
                                    BasicText(
                                        "Recomendación: ${h.recomendacion}",
                                        style = tipos.subtitulo.copy(color = colores.texto)
                                    )
                                    if (h.ejemploAntes.isNotBlank()) {
                                        BasicText("Antes", style = tipos.nota.copy(color = colores.textoSecundario, fontWeight = FontWeight.SemiBold))
                                        Consola(h.ejemploAntes, colores.texto)
                                    }
                                    if (h.ejemploDespues.isNotBlank()) {
                                        BasicText("Después", style = tipos.nota.copy(color = colores.exito, fontWeight = FontWeight.SemiBold))
                                        Consola(h.ejemploDespues, colores.texto)
                                    }
                                }
                            }
                            if (indice < informe.hallazgos.lastIndex) {
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(start = espacio.dieciseis)
                                        .height(1.dp)
                                        .background(colores.separador)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
