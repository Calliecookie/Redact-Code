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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.componentes.Boton
import pe.redactcode.aplicacion.base.diseno.componentes.EstadoVacio
import pe.redactcode.aplicacion.base.diseno.componentes.EstiloBoton
import pe.redactcode.aplicacion.base.diseno.componentes.Etiqueta
import pe.redactcode.aplicacion.base.diseno.componentes.GrupoLista
import pe.redactcode.aplicacion.base.diseno.componentes.TamanoBoton
import pe.redactcode.nucleo.mentor.PropuestaCorreccion
import pe.redactcode.nucleo.modelo.Diagnostico
import pe.redactcode.nucleo.modelo.Severidad

@Composable
private fun iconoYColorSeveridad(severidad: Severidad): Triple<ImageVector, String, Color> {
    val colores = Redact.colores
    return when (severidad) {
        Severidad.ERROR -> Triple(Icons.Rounded.ErrorOutline, "Error", colores.error)
        Severidad.ADVERTENCIA -> Triple(Icons.Rounded.WarningAmber, "Advertencia", colores.aviso)
        Severidad.INFORMACION -> Triple(Icons.Rounded.Info, "Información", colores.acento)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DetalleDiagnostico(
    d: Diagnostico,
    propuesta: PropuestaCorreccion?,
    alCorregir: (() -> Unit)?,
    alPreguntarMentor: () -> Unit
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val (_, nombreSeveridad, colorSeveridad) = iconoYColorSeveridad(d.severidad)
    val e = d.explicacion
    Column(
        Modifier
            .fillMaxWidth()
            .padding(start = espacio.treintaYDos + espacio.doce, end = espacio.dieciseis, bottom = espacio.dieciseis),
        verticalArrangement = Arrangement.spacedBy(espacio.ocho)
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(espacio.cuatro),
            verticalArrangement = Arrangement.spacedBy(espacio.cuatro)
        ) {
            Etiqueta(nombreSeveridad)
            Etiqueta(d.lenguaje.nombreVisible)
            Etiqueta("Línea ${d.linea}, col. ${d.columna}")
            Etiqueta(d.codigo)
        }
        BasicText(
            d.tipo,
            style = tipos.nota.copy(color = colorSeveridad, fontWeight = FontWeight.SemiBold)
        )
        if (e != null) {
            BasicText(e.explicacion, style = tipos.subtitulo.copy(color = colores.texto))
            CampoInforme("Causa probable", e.causaProbable)
            if (e.ejemploIncorrecto.isNotBlank()) {
                BasicText(
                    "Ejemplo incorrecto",
                    style = tipos.nota.copy(color = colores.error, fontWeight = FontWeight.SemiBold)
                )
                Consola(e.ejemploIncorrecto, colores.texto)
            }
            if (e.ejemploCorregido.isNotBlank()) {
                BasicText(
                    "Ejemplo corregido",
                    style = tipos.nota.copy(color = colores.exito, fontWeight = FontWeight.SemiBold)
                )
                Consola(e.ejemploCorregido, colores.texto)
            }
            CampoInforme("Recomendación", e.recomendacion)
        }
        CampoInforme("Mensaje del analizador", d.mensajeOriginal)
        if (propuesta != null) {
            BasicText(
                "Corrección sugerida en la línea ${propuesta.linea}: ${propuesta.descripcion}",
                style = tipos.nota.copy(color = colores.textoSecundario)
            )
            Consola(propuesta.corregida.trim(), colores.texto)
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(espacio.ocho),
            verticalArrangement = Arrangement.spacedBy(espacio.ocho)
        ) {
            if (propuesta != null && alCorregir != null) {
                Boton(
                    texto = "Aplicar corrección",
                    alPulsar = alCorregir,
                    estilo = EstiloBoton.Tintado,
                    tamano = TamanoBoton.Pequeno,
                    icono = Icons.Rounded.AutoFixHigh
                )
            }
            Boton(
                texto = "Preguntar al mentor",
                alPulsar = alPreguntarMentor,
                estilo = EstiloBoton.Secundario,
                tamano = TamanoBoton.Pequeno,
                icono = Icons.Rounded.Psychology
            )
        }
    }
}

@Composable
private fun CampoInforme(titulo: String, texto: String) {
    val colores = Redact.colores
    val tipos = Redact.tipos
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        BasicText(titulo, style = tipos.nota.copy(color = colores.textoSecundario, fontWeight = FontWeight.SemiBold))
        BasicText(texto, style = tipos.subtitulo.copy(color = colores.texto))
    }
}

@Composable
fun PanelProblemas(
    diagnosticos: List<Diagnostico>,
    motor: String,
    duracionMs: Long,
    propuestaPara: (Diagnostico) -> PropuestaCorreccion?,
    alIrALinea: (Diagnostico) -> Unit,
    alCorregir: (PropuestaCorreccion) -> Unit,
    alPreguntarMentor: (Diagnostico) -> Unit,
    modifier: Modifier = Modifier
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val movimiento = Redact.movimiento

    if (diagnosticos.isEmpty()) {
        EstadoVacio(
            Icons.Rounded.CheckCircle,
            "Sin problemas",
            "El analizador no encontró errores en este archivo.\n$motor · $duracionMs ms",
            modifier
        )
        return
    }

    val ordenSeveridades = listOf(Severidad.ERROR, Severidad.ADVERTENCIA, Severidad.INFORMACION)
    val grupos = remember(diagnosticos) {
        ordenSeveridades.mapNotNull { severidad ->
            val items = diagnosticos.withIndex().filter { it.value.severidad == severidad }
            if (items.isEmpty()) null else severidad to items
        }
    }
    var expandido by remember { mutableStateOf<Int?>(null) }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(bottom = espacio.dieciseis),
        verticalArrangement = Arrangement.spacedBy(espacio.doce)
    ) {
        item {
            BasicText(
                "$motor · $duracionMs ms",
                style = tipos.nota.copy(color = colores.textoSecundario),
                modifier = Modifier.padding(horizontal = espacio.margenPantalla, vertical = espacio.cuatro)
            )
        }
        items(grupos.size) { indiceGrupo ->
            val (severidad, elementos) = grupos[indiceGrupo]
            val tituloGrupo = when (severidad) {
                Severidad.ERROR -> "Errores (${elementos.size})"
                Severidad.ADVERTENCIA -> "Advertencias (${elementos.size})"
                Severidad.INFORMACION -> "Información (${elementos.size})"
            }
            GrupoLista(encabezado = tituloGrupo) {
                elementos.forEachIndexed { indiceEnGrupo, indexed ->
                    val indiceGlobal = indexed.index
                    val d = indexed.value
                    val (icono, nombreSeveridad, colorSeveridad) = iconoYColorSeveridad(d.severidad)
                    Column {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = espacio.cuarentaYOcho)
                                .clickable(role = Role.Button) {
                                    expandido = if (expandido == indiceGlobal) null else indiceGlobal
                                    alIrALinea(d)
                                }
                                .padding(horizontal = espacio.dieciseis, vertical = espacio.doce),
                            verticalAlignment = Alignment.Top
                        ) {
                            Image(
                                painter = rememberVectorPainter(icono),
                                contentDescription = nombreSeveridad,
                                modifier = Modifier.padding(top = 2.dp).size(20.dp),
                                colorFilter = ColorFilter.tint(colorSeveridad)
                            )
                            Spacer(Modifier.width(espacio.doce))
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                BasicText(
                                    d.titulo,
                                    style = tipos.subtitulo.copy(color = colores.texto, fontWeight = FontWeight.Medium)
                                )
                                BasicText(
                                    "$nombreSeveridad · Línea ${d.linea}, col. ${d.columna} · ${d.codigo}",
                                    style = tipos.nota.copy(color = colores.textoSecundario)
                                )
                            }
                        }
                        AnimatedVisibility(
                            visible = expandido == indiceGlobal,
                            enter = if (movimiento.animaciones) expandVertically(movimiento.suave()) + fadeIn(movimiento.suave()) else EnterTransition.None,
                            exit = if (movimiento.animaciones) shrinkVertically(movimiento.suave()) + fadeOut(movimiento.suave()) else ExitTransition.None
                        ) {
                            val propuesta = propuestaPara(d)
                            DetalleDiagnostico(
                                d = d,
                                propuesta = propuesta,
                                alCorregir = propuesta?.let { { alCorregir(it) } },
                                alPreguntarMentor = { alPreguntarMentor(d) }
                            )
                        }
                        if (indiceEnGrupo < elementos.lastIndex) {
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
