package pe.redactcode.aplicacion.funcionalidades.aprendizaje

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.componentes.BotonIcono
import pe.redactcode.aplicacion.base.diseno.componentes.Celda
import pe.redactcode.aplicacion.base.diseno.componentes.GrupoLista
import pe.redactcode.aplicacion.base.diseno.componentes.IconoRedact
import pe.redactcode.aplicacion.base.diseno.componentes.Tarjeta
import pe.redactcode.aplicacion.base.diseno.componentes.TextoConteo
import pe.redactcode.aplicacion.funcionalidades.proyectos.InsigniaLenguaje
import pe.redactcode.aplicacion.funcionalidades.proyectos.colorLenguaje
import pe.redactcode.nucleo.aprendizaje.DominioConcepto
import pe.redactcode.nucleo.aprendizaje.EstadoDominio
import pe.redactcode.nucleo.modelo.Lenguaje
import pe.redactcode.nucleo.validacion.CatalogoExplicaciones

@Composable
internal fun SeccionDominioConceptos(
    dominiosConDatos: List<DominioConcepto>,
    animarDominio: Boolean
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    GrupoLista(
        encabezado = "Dominio por concepto",
        pie = "Dominado: ≥75% con 2 o más retos · En progreso · Dificultad recurrente (barra rayada)."
    ) {
        dominiosConDatos.forEachIndexed { indice, d ->
            val (colorEstado, iconoEstado, rayado) = when (d.estado) {
                EstadoDominio.DOMINADO -> Triple(colores.exito, Icons.Rounded.CheckCircle, false)
                EstadoDominio.DIFICULTAD -> Triple(colores.error, Icons.Rounded.Warning, true)
                else -> Triple(colores.acento, Icons.Rounded.Schedule, false)
            }
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = espacio.dieciseis, vertical = espacio.doce),
                verticalArrangement = Arrangement.spacedBy(espacio.ocho)
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(espacio.ocho)
                ) {
                    BasicText(
                        d.categoria.nombreVisible,
                        modifier = Modifier.weight(1f),
                        style = tipos.cuerpo.copy(color = colores.texto, fontWeight = FontWeight.Medium)
                    )
                    TextoConteo(
                        valor = d.puntaje,
                        animarAlMostrar = animarDominio,
                        style = tipos.destacado.copy(color = colores.texto)
                    ) { "$it%" }
                }
                BarraGraficoProgreso(
                    progreso = d.puntaje / 100f,
                    color = colorEstado,
                    rayado = rayado,
                    descripcion = "${d.categoria.nombreVisible}: ${d.puntaje}%, ${d.estado.nombreVisible}",
                    animarAlMostrar = animarDominio
                )
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(espacio.cuatro)
                ) {
                    IconoRedact(iconoEstado, colorEstado, 16.dp)
                    BasicText(
                        d.estado.nombreVisible,
                        style = tipos.nota.copy(color = colorEstado, fontWeight = FontWeight.SemiBold)
                    )
                }
                BasicText(
                    "${d.aprobados} retos superados · ${d.errores} errores en 30 días",
                    style = tipos.nota.copy(color = colores.textoSecundario)
                )
                if (indice < dominiosConDatos.lastIndex) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .padding(top = espacio.cuatro)
                            .height(1.dp)
                            .background(colores.separador)
                    )
                }
            }
        }
    }
}

@Composable
internal fun SeccionMapaErrores(
    erroresFrecuentes: List<Pair<String, Int>>,
    animarErrores: Boolean
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    GrupoLista(encabezado = "Mapa de errores") {
        if (erroresFrecuentes.isEmpty()) {
            Celda(
                titulo = "Sin errores registrados",
                subtitulo = "Los errores frecuentes aparecerán aquí cuando practiques.",
                separador = false
            )
        } else {
            val maximo = erroresFrecuentes.first().second.coerceAtLeast(1)
            val totalErrores = erroresFrecuentes.sumOf { it.second }.coerceAtLeast(1)
            erroresFrecuentes.forEachIndexed { indice, (codigo, cantidad) ->
                val explicacion = CatalogoExplicaciones.buscar(codigo)
                val tituloError = explicacion?.titulo
                    ?: codigo.replace("RETO_", "Reto fallido: ").replace('_', ' ')
                val porcentaje = (cantidad * 100) / totalErrores
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = espacio.dieciseis, vertical = espacio.doce),
                    verticalArrangement = Arrangement.spacedBy(espacio.ocho)
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(espacio.ocho)
                    ) {
                        BasicText(
                            tituloError,
                            modifier = Modifier.weight(1f),
                            style = tipos.cuerpo.copy(color = colores.texto, fontWeight = FontWeight.Medium)
                        )
                        TextoConteo(
                            valor = cantidad,
                            animarAlMostrar = animarErrores,
                            style = tipos.subtitulo.copy(color = colores.error, fontWeight = FontWeight.SemiBold)
                        ) { n -> "$n ($porcentaje%)" }
                    }
                    BarraGraficoProgreso(
                        progreso = cantidad / maximo.toFloat(),
                        color = colores.error,
                        rayado = true,
                        descripcion = "$tituloError: $cantidad errores ($porcentaje%)",
                        animarAlMostrar = animarErrores
                    )
                    BasicText(
                        codigo + (explicacion?.let { " · ${it.lenguaje.nombreVisible}" } ?: ""),
                        style = tipos.nota.copy(color = colores.textoSecundario)
                    )
                    if (indice < erroresFrecuentes.lastIndex) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .padding(top = espacio.cuatro)
                                .height(1.dp)
                                .background(colores.separador)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun SeccionLenguajesUsados(
    lenguajesUsados: List<Pair<Lenguaje, Int>>,
    animarLenguajes: Boolean
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val maximoUso = lenguajesUsados.first().second.coerceAtLeast(1)
    val totalUso = lenguajesUsados.sumOf { it.second }.coerceAtLeast(1)
    GrupoLista(encabezado = "Lenguajes más usados") {
        lenguajesUsados.forEachIndexed { indice, (lenguaje, cantidad) ->
            val porcentaje = (cantidad * 100) / totalUso
            val colorBarra = colorLenguaje(lenguaje, colores)
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = espacio.dieciseis, vertical = espacio.doce),
                verticalArrangement = Arrangement.spacedBy(espacio.ocho)
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(espacio.doce)
                ) {
                    InsigniaLenguaje(lenguaje)
                    BasicText(
                        lenguaje.nombreVisible,
                        modifier = Modifier.weight(1f),
                        style = tipos.cuerpo.copy(color = colores.texto)
                    )
                    TextoConteo(
                        valor = cantidad,
                        animarAlMostrar = animarLenguajes,
                        style = tipos.subtitulo.copy(color = colores.textoSecundario, fontWeight = FontWeight.SemiBold)
                    ) { n -> "$n ($porcentaje%)" }
                }
                BarraGraficoProgreso(
                    progreso = cantidad / maximoUso.toFloat(),
                    color = colorBarra,
                    rayado = false,
                    descripcion = "${lenguaje.nombreVisible}: $cantidad usos ($porcentaje%)",
                    animarAlMostrar = animarLenguajes
                )
                if (indice < lenguajesUsados.lastIndex) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .padding(top = espacio.cuatro)
                            .height(1.dp)
                            .background(colores.separador)
                    )
                }
            }
        }
    }
}

@Composable
internal fun CeldaMetrica(
    numero: Int,
    sufijo: String,
    etiqueta: String,
    animarAlMostrar: Boolean,
    modifier: Modifier = Modifier
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    Tarjeta(
        modifier = modifier.semantics(mergeDescendants = true) {
            contentDescription = "$etiqueta: $numero$sufijo"
        },
        relleno = PaddingValues(espacio.doce)
    ) {
        TextoConteo(
            valor = numero,
            animarAlMostrar = animarAlMostrar,
            style = tipos.titulo2.copy(color = colores.texto)
        ) { "$it$sufijo" }
        Spacer(Modifier.height(espacio.cuatro))
        BasicText(
            etiqueta,
            style = tipos.nota.copy(color = colores.textoSecundario)
        )
    }
}

@Composable
internal fun FilaObjetivo(
    titulo: String,
    valor: String,
    alRestar: () -> Unit,
    alSumar: () -> Unit,
    descripcionRestar: String,
    descripcionSumar: String,
    separador: Boolean
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = espacio.dieciseis, vertical = espacio.doce),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(espacio.ocho)
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                BasicText(
                    titulo,
                    style = tipos.cuerpo.copy(color = colores.texto)
                )
                BasicText(
                    valor,
                    style = tipos.nota.copy(color = colores.textoSecundario, fontWeight = FontWeight.SemiBold)
                )
            }
            BotonIcono(Icons.Rounded.Remove, descripcionRestar, alRestar)
            BotonIcono(Icons.Rounded.Add, descripcionSumar, alSumar)
        }
        if (separador) {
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
