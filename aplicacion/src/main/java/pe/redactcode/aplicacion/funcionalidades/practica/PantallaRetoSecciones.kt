package pe.redactcode.aplicacion.funcionalidades.practica

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.componentes.BarraProgreso
import pe.redactcode.aplicacion.base.diseno.componentes.Boton
import pe.redactcode.aplicacion.base.diseno.componentes.EstadoBarraNavegacion
import pe.redactcode.aplicacion.base.diseno.componentes.EstadoVacio
import pe.redactcode.aplicacion.base.diseno.componentes.EstiloBoton
import pe.redactcode.aplicacion.base.diseno.componentes.GrupoLista
import pe.redactcode.aplicacion.base.diseno.componentes.IconoRedact
import pe.redactcode.aplicacion.base.diseno.componentes.IndicadorCarga
import pe.redactcode.aplicacion.base.diseno.componentes.TamanoBoton
import pe.redactcode.aplicacion.base.diseno.componentes.Tarjeta
import pe.redactcode.aplicacion.funcionalidades.espacio.inferior.Consola
import pe.redactcode.nucleo.retos.ComparadorValores
import pe.redactcode.nucleo.retos.ResultadoCaso
import pe.redactcode.nucleo.retos.ResultadoPruebas

@Composable
internal fun BloqueCodigoReto(codigo: String) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val forma = Redact.formas.celda
    Box(
        Modifier
            .fillMaxWidth()
            .clip(forma)
            .background(colores.celdaAlta, forma)
            .border(1.dp, colores.separador, forma)
            .horizontalScroll(rememberScrollState())
            .padding(espacio.doce)
    ) {
        BasicText(
            codigo,
            style = tipos.codigo.copy(color = colores.texto),
            softWrap = false
        )
    }
}

@Composable
internal fun PanelResultadoReto(
    resultado: ResultadoPruebas?,
    evaluando: Boolean,
    rellenoInferior: Dp,
    alEvaluar: () -> Unit,
    estadoNav: EstadoBarraNavegacion,
    modifier: Modifier = Modifier
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos

    if (evaluando) {
        Box(modifier, contentAlignment = Alignment.Center) {
            IndicadorCarga(descripcion = "Evaluando solución")
        }
        return
    }

    if (resultado == null) {
        Box(modifier, contentAlignment = Alignment.Center) {
            EstadoVacio(
                icono = Icons.Rounded.PlayArrow,
                titulo = "Sin evaluar",
                descripcion = "Escribe tu solución y pulsa Evaluar para ejecutar las pruebas automáticas en tu dispositivo.",
                textoAccion = "Evaluar",
                estiloAccion = EstiloBoton.Principal,
                alPulsarAccion = alEvaluar
            )
        }
        return
    }

    LazyColumn(
        modifier.nestedScroll(estadoNav.conexionDesplazamiento),
        contentPadding = PaddingValues(
            top = espacio.ocho,
            bottom = rellenoInferior + espacio.treintaYDos
        ),
        verticalArrangement = Arrangement.spacedBy(espacio.dieciseis)
    ) {
        item(key = "resumen_resultado") {
            Tarjeta(Modifier.padding(horizontal = espacio.margenPantalla)) {
                when {
                    resultado.errorGeneral != null -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(espacio.ocho)
                        ) {
                            IconoRedact(Icons.Rounded.Error, colores.error, 20.dp)
                            BasicText(
                                "No se pudo evaluar",
                                style = tipos.titulo3.copy(color = colores.error)
                            )
                        }
                        Spacer(Modifier.height(espacio.ocho))
                        BasicText(
                            resultado.errorGeneral + (resultado.lineaError?.let { " (línea $it)" } ?: ""),
                            style = tipos.cuerpo.copy(color = colores.texto)
                        )
                    }
                    resultado.todosAprobados -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(espacio.ocho)
                        ) {
                            IconoRedact(Icons.Rounded.CheckCircle, colores.exito, 22.dp)
                            BasicText(
                                "¡Reto superado!",
                                style = tipos.titulo3.copy(color = colores.exito)
                            )
                        }
                        Spacer(Modifier.height(espacio.cuatro))
                        BasicText(
                            "Todas las pruebas pasaron en ${resultado.duracionMs} ms.",
                            style = tipos.subtitulo.copy(color = colores.textoSecundario)
                        )
                    }
                    else -> {
                        BasicText(
                            "${resultado.aprobados} de ${resultado.total} pruebas aprobadas",
                            style = tipos.titulo3.copy(color = colores.texto)
                        )
                        Spacer(Modifier.height(espacio.ocho))
                        BarraProgreso(
                            progreso = if (resultado.total == 0) 0f else resultado.aprobados / resultado.total.toFloat(),
                            descripcion = "${resultado.aprobados} de ${resultado.total} pruebas aprobadas"
                        )
                    }
                }
            }
        }

        if (resultado.casos.isNotEmpty()) {
            item(key = "casos_resultado") {
                GrupoLista(encabezado = "Casos de prueba") {
                    resultado.casos.forEachIndexed { indice, caso ->
                        FilaCasoResultado(
                            caso = caso,
                            separador = indice < resultado.casos.lastIndex
                        )
                    }
                }
            }
        }

        if (resultado.salida.isNotBlank()) {
            item(key = "salida_resultado") {
                GrupoLista(encabezado = "Salida del programa") {
                    Box(Modifier.padding(espacio.doce)) {
                        Consola(resultado.salida, colores.texto)
                    }
                }
            }
        }

        item(key = "reevaluar_resultado") {
            Box(Modifier.padding(horizontal = espacio.margenPantalla)) {
                Boton(
                    texto = "Evaluar",
                    alPulsar = alEvaluar,
                    modifier = Modifier.fillMaxWidth(),
                    estilo = EstiloBoton.Principal,
                    tamano = TamanoBoton.Grande,
                    icono = Icons.Rounded.PlayArrow
                )
            }
        }
    }
}

@Composable
private fun FilaCasoResultado(
    caso: ResultadoCaso,
    separador: Boolean
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val colorEstado = if (caso.aprobado) colores.exito else colores.error
    val icono = if (caso.aprobado) Icons.Rounded.CheckCircle else Icons.Rounded.Cancel
    val estadoTexto = if (caso.aprobado) "Aprobado" else "Fallido"
    val tituloPrueba = "Prueba ${caso.indice + 1}" + if (caso.caso.oculto) " (oculta)" else ""

    Column(
        Modifier
            .fillMaxWidth()
            .drawBehind {
                if (separador) {
                    val grosor = maxOf(1f, 0.5.dp.toPx())
                    val inicioPx = espacio.dieciseis.toPx()
                    drawRect(
                        color = colores.separador,
                        topLeft = Offset(inicioPx, size.height - grosor),
                        size = Size((size.width - inicioPx).coerceAtLeast(0f), grosor)
                    )
                }
            }
            .padding(horizontal = espacio.dieciseis, vertical = espacio.doce),
        verticalArrangement = Arrangement.spacedBy(espacio.cuatro)
    ) {
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(espacio.ocho),
            verticalArrangement = Arrangement.spacedBy(espacio.cuatro),
            itemVerticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(espacio.ocho)
            ) {
                IconoRedact(icono, colorEstado, 18.dp)
                BasicText(
                    tituloPrueba,
                    style = tipos.destacado.copy(color = colores.texto)
                )
            }
            BasicText(
                estadoTexto,
                style = tipos.nota.copy(color = colorEstado, fontWeight = FontWeight.SemiBold)
            )
        }
        if (!caso.caso.oculto || !caso.aprobado) {
            BasicText(
                "Entrada: ${if (caso.caso.oculto) "oculta" else ComparadorValores.formatearEntrada(caso.caso.entrada)}",
                style = tipos.nota.copy(color = colores.textoSecundario)
            )
            if (!caso.caso.oculto) {
                BasicText(
                    "Esperado: ${ComparadorValores.formatear(caso.caso.esperado)}",
                    style = tipos.nota.copy(color = colores.textoSecundario)
                )
            }
            caso.obtenido?.let {
                BasicText(
                    "Obtenido: $it",
                    style = tipos.nota.copy(color = if (caso.aprobado) colores.textoSecundario else colores.error)
                )
            }
            caso.error?.let {
                BasicText(
                    it,
                    style = tipos.nota.copy(color = colores.error)
                )
            }
        }
    }
}
