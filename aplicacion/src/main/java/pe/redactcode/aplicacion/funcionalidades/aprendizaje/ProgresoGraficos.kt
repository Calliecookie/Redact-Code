package pe.redactcode.aplicacion.funcionalidades.aprendizaje

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import pe.redactcode.aplicacion.base.diseno.FormaContinua
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.componentes.TextoConteo
import pe.redactcode.aplicacion.base.diseno.componentes.rememberProgresoAnimado
import pe.redactcode.aplicacion.datos.ResumenActividad
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

private val formaBarraGrafico = FormaContinua(4.dp)
private val formaMuestraLeyenda = FormaContinua(3.dp)

@Composable
internal fun GraficoActividadSemanal(
    resumen: ResumenActividad?,
    animarAlMostrar: Boolean = false
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val dias = resumen?.semana.orEmpty()
    val maximo = (dias.maxOfOrNull { it.second } ?: 0).coerceAtLeast(10)
    val descripcion = dias.joinToString(", ") {
        "${it.first.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.forLanguageTag("es-PE"))}: ${it.second} minutos"
    }

    Column(
        Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                contentDescription = "Minutos de práctica de la semana: $descripcion"
            },
        verticalArrangement = Arrangement.spacedBy(espacio.doce)
    ) {
        if (dias.isEmpty()) {
            BasicText(
                "Sin actividad registrada esta semana.",
                style = tipos.nota.copy(color = colores.textoSecundario)
            )
        } else {
            Row(
                Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 96.dp),
                horizontalArrangement = Arrangement.spacedBy(espacio.ocho),
                verticalAlignment = Alignment.Bottom
            ) {
                dias.forEach { (dia, minutos) ->
                    val activo = minutos > 0
                    val altoBarra = (56f * (minutos.toFloat() / maximo)).coerceAtLeast(4f).dp
                    val progresoBarra = rememberProgresoAnimado(if (activo) 1f else 0f, animarAlMostrar)
                    Column(
                        Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        TextoConteo(
                            valor = minutos,
                            animarAlMostrar = animarAlMostrar,
                            style = tipos.leyenda.copy(
                                color = if (activo) colores.texto else colores.textoSecundario,
                                textAlign = TextAlign.Center
                            )
                        )
                        Spacer(Modifier.height(espacio.cuatro))
                        Box(Modifier.fillMaxWidth().height(56.dp), contentAlignment = Alignment.BottomCenter) {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .height(altoBarra)
                                    .clip(formaBarraGrafico)
                                    .drawBehind {
                                        if (activo) {
                                            val altoLleno = size.height * progresoBarra.value
                                            if (altoLleno > 0f) {
                                                drawRect(
                                                    color = colores.acento,
                                                    topLeft = Offset(0f, size.height - altoLleno),
                                                    size = Size(size.width, altoLleno)
                                                )
                                            }
                                        } else {
                                            drawRect(colores.celdaAlta)
                                        }
                                    }
                                    .then(
                                        if (activo) Modifier else Modifier.border(1.dp, colores.separador, formaBarraGrafico)
                                    )
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        BasicText(
                            dia.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.forLanguageTag("es-PE")).uppercase(),
                            style = tipos.leyenda.copy(color = colores.textoSecundario)
                        )
                    }
                }
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(espacio.dieciseis),
            verticalArrangement = Arrangement.spacedBy(espacio.cuatro)
        ) {
            MuestraLeyenda(color = colores.acento, etiqueta = "Con práctica (min)", conBorde = false)
            MuestraLeyenda(color = colores.celdaAlta, etiqueta = "Sin actividad (0 min)", conBorde = true)
        }
    }
}

@Composable
private fun MuestraLeyenda(color: Color, etiqueta: String, conBorde: Boolean, rayado: Boolean = false) {
    val colores = Redact.colores
    val tipos = Redact.tipos
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Canvas(
            Modifier
                .size(10.dp)
                .clip(formaMuestraLeyenda)
                .then(if (conBorde) Modifier.border(1.dp, colores.separador, formaMuestraLeyenda) else Modifier)
        ) {
            drawRect(color)
            if (rayado) {
                drawLine(
                    color = colores.celda,
                    start = Offset(0f, size.height),
                    end = Offset(size.width, 0f),
                    strokeWidth = 2.dp.toPx()
                )
            }
        }
        BasicText(etiqueta, style = tipos.leyenda.copy(color = colores.textoSecundario))
    }
}

@Composable
internal fun BarraGraficoProgreso(
    progreso: Float,
    color: Color,
    rayado: Boolean,
    descripcion: String,
    animarAlMostrar: Boolean = false
) {
    val colores = Redact.colores
    val limitado = progreso.coerceIn(0f, 1f)
    val avance = rememberProgresoAnimado(limitado, animarAlMostrar)
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(Redact.formas.capsula)
            .background(colores.celdaAlta)
            .border(0.75.dp, colores.separador, Redact.formas.capsula)
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(limitado, 0f..1f)
                contentDescription = descripcion
            }
    ) {
        val anchoLleno = size.width * avance.value
        if (anchoLleno > 0f) {
            val radio = CornerRadius(size.height / 2f)
            drawRoundRect(
                color = color,
                size = Size(anchoLleno, size.height),
                cornerRadius = radio
            )
            if (rayado) {
                clipRect(right = anchoLleno) {
                    val paso = 6.dp.toPx()
                    var x = -size.height
                    while (x < anchoLleno + size.height) {
                        drawLine(
                            color = colores.celda.copy(alpha = 0.7f),
                            start = Offset(x, size.height),
                            end = Offset(x + size.height, 0f),
                            strokeWidth = 1.5.dp.toPx(),
                            pathEffect = PathEffect.cornerPathEffect(1f)
                        )
                        x += paso
                    }
                }
            }
        }
    }
}

@Composable
internal fun GraficoEvolucionSemanal(
    evolucion: List<Pair<LocalDate, Int>>,
    dividirEnDosFilas: Boolean,
    animarAlMostrar: Boolean = false
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val grupos = if (dividirEnDosFilas) evolucion.chunked(4) else listOf(evolucion)

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(espacio.doce)) {
        grupos.forEach { fila ->
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                fila.forEach { (semana, puntaje) ->
                    val sinIntentos = puntaje < 0
                    val colorColumna = when {
                        sinIntentos -> colores.celdaAlta
                        puntaje >= 75 -> colores.exito
                        puntaje >= 40 -> colores.acento
                        else -> colores.error
                    }
                    val altoBarra = if (sinIntentos) 4.dp else (52f * (puntaje.coerceIn(0, 100) / 100f)).coerceAtLeast(6f).dp
                    val progresoBarra = rememberProgresoAnimado(if (sinIntentos) 0f else 1f, animarAlMostrar)
                    Column(
                        Modifier
                            .weight(1f)
                            .semantics(mergeDescendants = true) {
                                contentDescription = "Semana ${semana.dayOfMonth}/${semana.monthValue}: " +
                                    if (sinIntentos) "sin intentos" else "$puntaje puntos"
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        if (sinIntentos) {
                            BasicText(
                                "–",
                                style = tipos.leyenda.copy(
                                    color = colores.textoSecundario,
                                    textAlign = TextAlign.Center
                                )
                            )
                        } else {
                            TextoConteo(
                                valor = puntaje,
                                animarAlMostrar = animarAlMostrar,
                                style = tipos.leyenda.copy(
                                    color = colores.texto,
                                    textAlign = TextAlign.Center
                                )
                            )
                        }
                        Spacer(Modifier.height(espacio.cuatro))
                        Box(Modifier.fillMaxWidth().height(52.dp), contentAlignment = Alignment.BottomCenter) {
                            Canvas(
                                Modifier
                                    .fillMaxWidth()
                                    .height(altoBarra)
                                    .clip(formaBarraGrafico)
                                    .then(
                                        if (sinIntentos) Modifier.border(1.dp, colores.separador, formaBarraGrafico) else Modifier
                                    )
                            ) {
                                if (sinIntentos) {
                                    drawRect(colorColumna)
                                } else {
                                    val altoLleno = size.height * progresoBarra.value
                                    val tope = size.height - altoLleno
                                    if (altoLleno > 0f) {
                                        drawRect(
                                            color = colorColumna,
                                            topLeft = Offset(0f, tope),
                                            size = Size(size.width, altoLleno)
                                        )
                                        if (puntaje < 40) {
                                            clipRect(top = tope) {
                                                val paso = 5.dp.toPx()
                                                var y = 0f
                                                while (y < size.height + size.width) {
                                                    drawLine(
                                                        color = colores.celda.copy(alpha = 0.65f),
                                                        start = Offset(0f, y),
                                                        end = Offset(size.width, y - size.width),
                                                        strokeWidth = 1.5.dp.toPx()
                                                    )
                                                    y += paso
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(espacio.cuatro))
                        BasicText(
                            "${semana.dayOfMonth}/${semana.monthValue}",
                            style = tipos.leyenda.copy(color = colores.textoSecundario, textAlign = TextAlign.Center)
                        )
                    }
                }
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(espacio.doce),
            verticalArrangement = Arrangement.spacedBy(espacio.cuatro)
        ) {
            MuestraLeyenda(color = colores.exito, etiqueta = "≥75 alto", conBorde = false)
            MuestraLeyenda(color = colores.acento, etiqueta = "40–74 medio", conBorde = false)
            MuestraLeyenda(color = colores.error, etiqueta = "<40 bajo", conBorde = false, rayado = true)
            MuestraLeyenda(color = colores.celdaAlta, etiqueta = "– sin intentos", conBorde = true)
        }
    }
}
