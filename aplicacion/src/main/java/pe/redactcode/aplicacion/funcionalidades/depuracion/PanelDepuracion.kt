package pe.redactcode.aplicacion.funcionalidades.depuracion

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.componentes.BotonIcono
import pe.redactcode.aplicacion.base.diseno.componentes.Celda
import pe.redactcode.aplicacion.base.diseno.componentes.Etiqueta
import pe.redactcode.aplicacion.base.diseno.componentes.GrupoLista
import pe.redactcode.aplicacion.funcionalidades.espacio.inferior.EntradaComando
import pe.redactcode.nucleo.depuracion.EstadoDepuracion
import pe.redactcode.nucleo.depuracion.FaseSesion
import pe.redactcode.nucleo.modelo.Lenguaje

private object DepuracionConstantes {
    val anchoDegradado = 24.dp
    val tamanoPuntoEstado = 8.dp
}

private fun Modifier.degradadoDesplazamiento(scroll: ScrollState, fondo: Color): Modifier = drawWithContent {
    drawContent()
    val ancho = minOf(DepuracionConstantes.anchoDegradado.toPx(), size.width / 3f)
    if (scroll.canScrollBackward && ancho > 0f) {
        drawRect(
            brush = Brush.horizontalGradient(listOf(fondo, Color.Transparent), 0f, ancho),
            topLeft = Offset.Zero,
            size = Size(ancho, size.height)
        )
    }
    if (scroll.canScrollForward && ancho > 0f) {
        drawRect(
            brush = Brush.horizontalGradient(listOf(Color.Transparent, fondo), size.width - ancho, size.width),
            topLeft = Offset(size.width - ancho, 0f),
            size = Size(ancho, size.height)
        )
    }
}

@Composable
fun PanelDepuracion(
    vm: DepuradorViewModel,
    rutaActiva: String?,
    lenguajeActivo: Lenguaje?,
    textoActivo: () -> String,
    lineaCursor: () -> Int,
    alIrALinea: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val estado by vm.estado.collectAsStateWithLifecycle()
    val puntos by vm.puntos.collectAsStateWithLifecycle()
    val archivoSesion by vm.archivo.collectAsStateWithLifecycle()
    LaunchedEffect(estado.lineaActual, rutaActiva) {
        if (rutaActiva != null && rutaActiva == archivoSesion) estado.lineaActual?.let(alIrALinea)
    }
    PanelDepuracionContenido(
        estado = estado,
        puntos = puntos,
        archivoSesion = archivoSesion,
        rutaActiva = rutaActiva,
        lenguajeActivo = lenguajeActivo,
        alIniciar = { depurar -> vm.iniciar(rutaActiva.orEmpty(), Lenguaje.PYTHON, textoActivo(), depurar) },
        alComando = vm::comando,
        alDetener = vm::detener,
        alLimpiar = vm::limpiar,
        alAlternarPunto = vm::alternarPunto,
        alIrALinea = alIrALinea,
        alEnviarEntrada = vm::enviarEntrada,
        alEvaluar = vm::evaluar,
        lineaCursor = lineaCursor,
        modifier = modifier
    )
}

@Composable
internal fun PanelDepuracionContenido(
    estado: EstadoDepuracion,
    puntos: Map<String, List<Int>>,
    archivoSesion: String?,
    rutaActiva: String?,
    lenguajeActivo: Lenguaje?,
    alIniciar: (Boolean) -> Unit,
    alComando: (String) -> Unit,
    alDetener: () -> Unit,
    alLimpiar: () -> Unit,
    alAlternarPunto: (String, Int) -> Unit,
    alIrALinea: (Int) -> Unit,
    alEnviarEntrada: (String) -> Unit,
    alEvaluar: (String) -> Unit,
    lineaCursor: () -> Int,
    modifier: Modifier = Modifier
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val enSesion = estado.fase != FaseSesion.INACTIVA && estado.fase != FaseSesion.TERMINADA
    val pausada = estado.fase == FaseSesion.PAUSADA
    val puedeIniciar = !enSesion && rutaActiva != null && lenguajeActivo == Lenguaje.PYTHON
    val scrollBotones = rememberScrollState()
    val scrollPuntos = rememberScrollState()

    Column(modifier.fillMaxSize().background(colores.celda)) {
        Row(
            Modifier
                .fillMaxWidth()
                .degradadoDesplazamiento(scrollBotones, colores.celda)
                .horizontalScroll(scrollBotones)
                .padding(horizontal = espacio.ocho, vertical = espacio.cuatro),
            horizontalArrangement = Arrangement.spacedBy(espacio.cuatro),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BotonIcono(Icons.Rounded.PlayArrow, "Ejecutar", { alIniciar(false) }, habilitado = puedeIniciar)
            BotonIcono(Icons.Rounded.BugReport, "Depurar", { alIniciar(true) }, habilitado = puedeIniciar)
            BotonIcono(Icons.Rounded.FastForward, "Continuar", { alComando("continuar") }, habilitado = pausada)
            BotonIcono(Icons.AutoMirrored.Rounded.Redo, "Paso", { alComando("paso") }, habilitado = pausada)
            BotonIcono(Icons.Rounded.ArrowDownward, "Entrar", { alComando("entrar") }, habilitado = pausada)
            BotonIcono(Icons.Rounded.ArrowUpward, "Salir", { alComando("salir") }, habilitado = pausada)
            BotonIcono(Icons.Rounded.Stop, "Detener", alDetener, habilitado = enSesion)
            BotonIcono(Icons.Rounded.CleaningServices, "Limpiar", alLimpiar, habilitado = !enSesion)
        }
        Row(
            Modifier
                .fillMaxWidth()
                .degradadoDesplazamiento(scrollPuntos, colores.celda)
                .horizontalScroll(scrollPuntos)
                .padding(horizontal = espacio.doce, vertical = espacio.cuatro),
            horizontalArrangement = Arrangement.spacedBy(espacio.ocho),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Etiqueta(
                texto = "Punto en la línea del cursor",
                habilitado = rutaActiva != null,
                alPulsar = { rutaActiva?.let { alAlternarPunto(it, lineaCursor()) } }
            )
            rutaActiva?.let { ruta ->
                puntos[ruta].orEmpty().forEach { l ->
                    Etiqueta(
                        texto = "Punto $l",
                        activa = true,
                        icono = Icons.Rounded.Close,
                        modifier = Modifier.semantics { contentDescription = "Quitar punto $l" },
                        alPulsar = { alAlternarPunto(ruta, l) }
                    )
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(colores.separador))
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(colores.fondo)
                .verticalScroll(rememberScrollState())
                .padding(vertical = espacio.doce),
            verticalArrangement = Arrangement.spacedBy(espacio.doce)
        ) {
            if (lenguajeActivo != null && lenguajeActivo != Lenguaje.PYTHON && !enSesion) {
                BasicText(
                    "La ejecución interactiva y la depuración solo funcionan con Python.",
                    style = tipos.nota.copy(color = colores.textoSecundario),
                    modifier = Modifier.padding(horizontal = espacio.margenPantalla)
                )
            } else if (estado.fase == FaseSesion.INACTIVA && estado.salida.isEmpty()) {
                BasicText(
                    "Pulsa Ejecutar o Depurar para iniciar una sesión interactiva de Python.",
                    style = tipos.subtitulo.copy(color = colores.textoSecundario),
                    modifier = Modifier.padding(horizontal = espacio.margenPantalla)
                )
            }
            estado.lineaActual?.let { linea ->
                FlowRow(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = espacio.margenPantalla),
                    horizontalArrangement = Arrangement.spacedBy(espacio.ocho),
                    verticalArrangement = Arrangement.spacedBy(espacio.cuatro)
                ) {
                    Box(
                        Modifier
                            .align(Alignment.CenterVertically)
                            .size(DepuracionConstantes.tamanoPuntoEstado)
                            .background(colores.aviso, CircleShape)
                    )
                    BasicText(
                        "Pausado en ${archivoSesion ?: ""} línea $linea",
                        style = tipos.subtitulo.copy(color = colores.aviso, fontWeight = FontWeight.SemiBold),
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                }
            }
            if (estado.salida.isNotEmpty()) {
                val formaSalida = Redact.formas.campo
                SelectionContainer {
                    BasicText(
                        salidaAnotada(estado, colores.texto, colores.error),
                        style = tipos.codigo.copy(color = colores.texto),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = espacio.margenPantalla)
                            .clip(formaSalida)
                            .background(colores.celda, formaSalida)
                            .border(1.dp, colores.separador, formaSalida)
                            .padding(espacio.doce)
                    )
                }
            }
            if (estado.fase == FaseSesion.TERMINADA) {
                val ok = estado.estadoFinal == "EXITO"
                val colorFinal = if (ok) colores.exito else colores.error
                val textoFinal = (if (ok) "Terminó correctamente" else "${estado.estadoFinal ?: "Terminó"}: ${estado.mensajeFinal.orEmpty()}") +
                    (estado.lineaError?.let { " (línea $it)" } ?: "")
                FlowRow(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = espacio.margenPantalla),
                    horizontalArrangement = Arrangement.spacedBy(espacio.ocho),
                    verticalArrangement = Arrangement.spacedBy(espacio.cuatro)
                ) {
                    Box(
                        Modifier
                            .align(Alignment.CenterVertically)
                            .size(DepuracionConstantes.tamanoPuntoEstado)
                            .background(colorFinal, CircleShape)
                    )
                    BasicText(
                        textoFinal,
                        style = tipos.subtitulo.copy(color = colorFinal, fontWeight = FontWeight.SemiBold),
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                    BasicText(
                        "· ${estado.duracionMs} ms",
                        style = tipos.nota.copy(color = colores.textoSecundario),
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                }
            }
            if (pausada) {
                GrupoLista(encabezado = "Pila de llamadas") {
                    if (estado.pila.isEmpty()) {
                        Celda("Sin marcos de pila", separador = false)
                    } else {
                        estado.pila.forEachIndexed { indice, m ->
                            Celda(
                                titulo = m.funcion,
                                valor = "línea ${m.linea}",
                                separador = indice < estado.pila.lastIndex,
                                alPulsar = { alIrALinea(m.linea) }
                            )
                        }
                    }
                }
                GrupoLista(encabezado = "Variables") {
                    if (estado.variables.isEmpty()) {
                        Celda("Sin variables en este ámbito", separador = false)
                    } else {
                        estado.variables.forEachIndexed { indice, v ->
                            Celda(
                                titulo = v.nombre,
                                subtitulo = v.tipo,
                                valor = v.valor,
                                separador = indice < estado.variables.lastIndex
                            )
                        }
                    }
                }
                if (estado.evaluaciones.isNotEmpty()) {
                    GrupoLista(encabezado = "Evaluaciones") {
                        estado.evaluaciones.forEachIndexed { indice, e ->
                            SelectionContainer {
                                Column(
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = espacio.dieciseis, vertical = espacio.doce),
                                    verticalArrangement = Arrangement.spacedBy(espacio.cuatro)
                                ) {
                                    BasicText("> ${e.expresion}", style = tipos.codigo.copy(color = colores.acento))
                                    BasicText(
                                        e.resultado,
                                        style = tipos.codigo.copy(color = if (e.error) colores.error else colores.texto)
                                    )
                                }
                            }
                            if (indice < estado.evaluaciones.lastIndex) {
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
        if (estado.fase == FaseSesion.ESPERANDO_ENTRADA) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(colores.separador))
            EntradaComando(
                prefijo = "input>",
                habilitado = true,
                tamano = 13,
                alEnviar = alEnviarEntrada,
                descripcion = "Entrada del programa",
                solicitarFocoAlHabilitar = true
            )
        }
        if (pausada) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(colores.separador))
            EntradaComando(
                prefijo = "eval>",
                habilitado = true,
                tamano = 13,
                alEnviar = alEvaluar,
                descripcion = "Evaluar expresión"
            )
        }
    }
}

private fun salidaAnotada(e: EstadoDepuracion, normal: Color, error: Color): AnnotatedString = buildAnnotatedString {
    e.salida.forEach { s -> withStyle(SpanStyle(color = if (s.error) error else normal)) { append(s.texto) } }
}
