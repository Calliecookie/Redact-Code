package pe.redactcode.aplicacion.funcionalidades.mentor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.anilloFoco
import pe.redactcode.aplicacion.base.diseno.componentes.AndamioRedact
import pe.redactcode.aplicacion.base.diseno.componentes.BarraNavegacion
import pe.redactcode.aplicacion.base.diseno.componentes.Boton
import pe.redactcode.aplicacion.base.diseno.componentes.CampoTexto
import pe.redactcode.aplicacion.base.diseno.componentes.EstadoVacio
import pe.redactcode.aplicacion.base.diseno.componentes.EstiloBoton
import pe.redactcode.aplicacion.base.diseno.componentes.Etiqueta
import pe.redactcode.aplicacion.base.diseno.componentes.GrupoLista
import pe.redactcode.aplicacion.base.diseno.componentes.IconoRedact
import pe.redactcode.aplicacion.base.diseno.componentes.IndicadorCarga
import pe.redactcode.aplicacion.base.diseno.componentes.TamanoBoton
import pe.redactcode.aplicacion.base.diseno.componentes.Tarjeta
import pe.redactcode.aplicacion.base.diseno.componentes.rememberEstadoBarraNavegacion
import pe.redactcode.nucleo.mentor.TipoSolicitud
import pe.redactcode.nucleo.modelo.CategoriaConcepto
import pe.redactcode.nucleo.modelo.Lenguaje

@Composable
fun PantallaMentor(
    alVolver: (() -> Unit)?,
    alAbrirReto: (String) -> Unit,
    vm: MentorViewModel = hiltViewModel()
) {
    val estado by vm.estado.collectAsStateWithLifecycle()
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val direccion = LocalLayoutDirection.current
    val estadoNav = rememberEstadoBarraNavegacion()
    val necesitaCodigo = estado.tipo != TipoSolicitud.EXPLICAR_CONCEPTO && estado.tipo != TipoSolicitud.PROPONER_EJERCICIO

    AndamioRedact(
        barraSuperior = {
            BarraNavegacion(
                titulo = "Mentor de programación",
                tituloGrande = false,
                tituloAnterior = if (alVolver != null) "Atrás" else null,
                alVolver = alVolver,
                estado = estadoNav
            )
        }
    ) { relleno ->
        LazyColumn(
            Modifier
                .fillMaxSize()
                .nestedScroll(estadoNav.conexionDesplazamiento),
            contentPadding = PaddingValues(
                start = relleno.calculateStartPadding(direccion),
                top = relleno.calculateTopPadding() + espacio.ocho,
                end = relleno.calculateEndPadding(direccion),
                bottom = relleno.calculateBottomPadding() + espacio.treintaYDos
            ),
            verticalArrangement = Arrangement.spacedBy(espacio.doce)
        ) {
            item(key = "subtitulo_mentor") {
                BasicText(
                    "Explicaciones adaptadas a tu nivel",
                    modifier = Modifier.padding(horizontal = espacio.margenPantalla),
                    style = tipos.subtitulo.copy(color = colores.textoSecundario)
                )
            }

            item(key = "tipos_mentor") {
                FilaEtiquetasDesplazable {
                    TipoSolicitud.entries.forEach { t ->
                        Etiqueta(
                            texto = t.nombreVisible,
                            activa = estado.tipo == t,
                            alPulsar = { vm.tipo(t) }
                        )
                    }
                }
            }

            item(key = "lenguajes_mentor") {
                FilaEtiquetasDesplazable {
                    Lenguaje.entries.filter { it != Lenguaje.TEXTO }.forEach { l ->
                        Etiqueta(
                            texto = l.nombreVisible,
                            activa = estado.lenguaje == l,
                            alPulsar = { vm.lenguaje(l) }
                        )
                    }
                }
            }

            if (!necesitaCodigo) {
                item(key = "conceptos_mentor") {
                    FilaEtiquetasDesplazable {
                        CategoriaConcepto.entries.forEach { c ->
                            Etiqueta(
                                texto = c.nombreVisible,
                                activa = estado.concepto == c,
                                alPulsar = { vm.concepto(c) }
                            )
                        }
                    }
                }
            } else {
                item(key = "codigo_mentor") {
                    CampoCodigoMentor(
                        valor = estado.codigo,
                        alCambiar = vm::codigo,
                        modifier = Modifier.padding(horizontal = espacio.margenPantalla)
                    )
                }
                estado.diagnostico?.let { d ->
                    item(key = "diagnostico_mentor") {
                        Tarjeta(Modifier.padding(horizontal = espacio.margenPantalla)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(espacio.ocho)
                            ) {
                                IconoRedact(Icons.Rounded.Error, colores.error, 18.dp)
                                BasicText(
                                    "Error seleccionado: ${d.titulo} (línea ${d.linea})",
                                    style = tipos.nota.copy(color = colores.error, fontWeight = FontWeight.Medium)
                                )
                            }
                        }
                    }
                }
            }

            item(key = "pregunta_mentor") {
                CampoTexto(
                    valor = estado.pregunta,
                    alCambiar = vm::pregunta,
                    modifier = Modifier.padding(horizontal = espacio.margenPantalla),
                    etiqueta = "Pregunta adicional (opcional, se usa con IA externa)",
                    marcador = "Escribe tu duda concreta"
                )
            }

            item(key = "boton_consultar_mentor") {
                Box(Modifier.padding(horizontal = espacio.margenPantalla)) {
                    Boton(
                        texto = if (estado.cargando) "Analizando…" else "Preguntar al mentor",
                        alPulsar = vm::consultar,
                        modifier = Modifier.fillMaxWidth(),
                        estilo = EstiloBoton.Principal,
                        tamano = TamanoBoton.Grande,
                        habilitado = !estado.cargando && (!necesitaCodigo || estado.codigo.isNotBlank()),
                        cargando = estado.cargando
                    )
                }
            }

            if (estado.cargando) {
                item(key = "cargando_mentor") {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = espacio.margenPantalla, vertical = espacio.ocho),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IndicadorCarga(descripcion = "Analizando…")
                        Spacer(Modifier.width(espacio.ocho))
                        BasicText(
                            "Analizando…",
                            style = tipos.subtitulo.copy(color = colores.textoSecundario)
                        )
                    }
                }
            }

            estado.error?.let { mensajeError ->
                item(key = "error_mentor") {
                    Tarjeta(Modifier.padding(horizontal = espacio.margenPantalla)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(espacio.ocho)
                        ) {
                            IconoRedact(Icons.Rounded.Error, colores.error, 20.dp)
                            BasicText(
                                mensajeError,
                                style = tipos.subtitulo.copy(color = colores.error)
                            )
                        }
                    }
                }
            }

            val r = estado.respuesta
            if (r == null && !estado.cargando) {
                item(key = "vacio_mentor") {
                    EstadoVacio(
                        icono = Icons.Rounded.Psychology,
                        titulo = "¿En qué te ayudo?",
                        descripcion = "Pega tu código o ábrelo desde el editor. El mentor funciona sin internet con explicaciones locales; puedes activar un proveedor de IA en Ajustes."
                    )
                }
            }

            if (r != null) {
                item(key = "cabecera_respuesta") {
                    Tarjeta(Modifier.padding(horizontal = espacio.margenPantalla)) {
                        BasicText(
                            r.titulo,
                            modifier = Modifier.semantics { heading() },
                            style = tipos.titulo3.copy(color = colores.texto)
                        )
                        Spacer(Modifier.height(espacio.cuatro))
                        BasicText(
                            if (r.esLocal) "Fuente: ${r.proveedor} (sin conexión)" else "Fuente: ${r.proveedor}",
                            style = tipos.nota.copy(color = colores.textoSecundario)
                        )
                        r.aviso?.let { aviso ->
                            Spacer(Modifier.height(espacio.ocho))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(espacio.ocho)
                            ) {
                                IconoRedact(Icons.Rounded.Warning, colores.aviso, 16.dp)
                                BasicText(
                                    aviso,
                                    style = tipos.nota.copy(color = colores.aviso)
                                )
                            }
                        }
                    }
                }

                itemsIndexed(r.secciones, key = { indice, s -> "sec_${indice}_${s.titulo}" }) { _, s ->
                    Tarjeta(Modifier.padding(horizontal = espacio.margenPantalla)) {
                        BasicText(
                            s.titulo,
                            modifier = Modifier.semantics { heading() },
                            style = tipos.destacado.copy(color = colores.texto)
                        )
                        if (s.texto.isNotBlank()) {
                            Spacer(Modifier.height(espacio.ocho))
                            BasicText(
                                s.texto,
                                style = tipos.cuerpo.copy(color = colores.texto)
                            )
                        }
                        s.codigo?.let { codigoSeccion ->
                            Spacer(Modifier.height(espacio.ocho))
                            BloqueCodigoMentor(codigoSeccion)
                        }
                    }
                }

                if (r.lineas.isNotEmpty()) {
                    item(key = "lineas_mentor") {
                        GrupoLista(encabezado = "Línea por línea") {
                            r.lineas.forEachIndexed { indice, l ->
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .drawBehind {
                                            if (indice < r.lineas.lastIndex) {
                                                val grosor = maxOf(1f, 0.5.dp.toPx())
                                                val inicioPx = espacio.dieciseis.toPx()
                                                drawRect(
                                                    color = colores.separador,
                                                    topLeft = Offset(inicioPx, size.height - grosor),
                                                    size = Size((size.width - inicioPx).coerceAtLeast(0f), grosor)
                                                )
                                            }
                                        }
                                        .padding(
                                            start = espacio.dieciseis + (l.nivel * 12).dp,
                                            end = espacio.dieciseis,
                                            top = espacio.doce,
                                            bottom = espacio.doce
                                        ),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    BasicText(
                                        "${l.linea}".padStart(3),
                                        style = tipos.codigo.copy(color = colores.textoSecundario)
                                    )
                                    Spacer(Modifier.width(espacio.doce))
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(espacio.cuatro)) {
                                        BasicText(
                                            l.codigo,
                                            style = tipos.codigo.copy(color = colores.texto, fontWeight = FontWeight.Medium)
                                        )
                                        BasicText(
                                            l.explicacion,
                                            style = tipos.subtitulo.copy(color = colores.textoSecundario)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                r.propuesta?.let { p ->
                    item(key = "propuesta_mentor") {
                        Tarjeta(Modifier.padding(horizontal = espacio.margenPantalla)) {
                            BasicText(
                                "Corrección propuesta · línea ${p.linea}",
                                modifier = Modifier.semantics { heading() },
                                style = tipos.destacado.copy(color = colores.texto)
                            )
                            Spacer(Modifier.height(espacio.cuatro))
                            BasicText(
                                p.descripcion,
                                style = tipos.subtitulo.copy(color = colores.textoSecundario)
                            )
                            Spacer(Modifier.height(espacio.ocho))
                            BloqueCodigoMentor(p.corregida.trim())
                        }
                    }
                }

                r.retoSugerido?.let { reto ->
                    item(key = "reto_sugerido_mentor") {
                        Box(Modifier.padding(horizontal = espacio.margenPantalla)) {
                            Boton(
                                texto = "Practicar: ${reto.titulo}",
                                alPulsar = { alAbrirReto(reto.id) },
                                modifier = Modifier.fillMaxWidth(),
                                estilo = EstiloBoton.Tintado,
                                tamano = TamanoBoton.Grande
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilaEtiquetasDesplazable(contenido: @Composable RowScope.() -> Unit) {
    val espacio = Redact.espacio
    val scroll = rememberScrollState()
    val anchoDegradado = espacio.veinticuatro

    Box(
        Modifier
            .fillMaxWidth()
            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
            .drawWithContent {
                drawContent()
                val anchoFade = anchoDegradado.toPx()
                if (scroll.canScrollBackward) {
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color.Black, Color.Transparent),
                            startX = 0f,
                            endX = anchoFade
                        ),
                        size = Size(anchoFade, size.height),
                        blendMode = BlendMode.DstOut
                    )
                }
                if (scroll.canScrollForward) {
                    val inicioX = (size.width - anchoFade).coerceAtLeast(0f)
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color.Transparent, Color.Black),
                            startX = inicioX,
                            endX = size.width
                        ),
                        topLeft = Offset(inicioX, 0f),
                        size = Size(size.width - inicioX, size.height),
                        blendMode = BlendMode.DstOut
                    )
                }
            }
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(scroll)
                .padding(horizontal = espacio.margenPantalla),
            horizontalArrangement = Arrangement.spacedBy(espacio.ocho),
            verticalAlignment = Alignment.CenterVertically,
            content = contenido
        )
    }
}

@Composable
private fun CampoCodigoMentor(
    valor: String,
    alCambiar: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val forma = Redact.formas.campo
    val estiloCodigo = tipos.codigo.copy(color = colores.texto)

    Column(modifier) {
        BasicText(
            "Código",
            modifier = Modifier.padding(start = espacio.cuatro, bottom = espacio.cuatro),
            style = tipos.nota.copy(color = colores.textoSecundario, fontWeight = FontWeight.SemiBold)
        )
        BasicTextField(
            value = valor,
            onValueChange = alCambiar,
            modifier = Modifier
                .fillMaxWidth()
                .anilloFoco(forma)
                .background(colores.celdaAlta, forma)
                .semantics { contentDescription = "Código" },
            textStyle = estiloCodigo,
            cursorBrush = SolidColor(colores.acento),
            singleLine = false,
            minLines = 6,
            decorationBox = { campoInterno ->
                Box(
                    Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 132.dp)
                        .padding(horizontal = espacio.doce, vertical = espacio.ocho),
                    contentAlignment = Alignment.TopStart
                ) {
                    if (valor.isEmpty()) {
                        BasicText(
                            "Pega o escribe tu código aquí",
                            style = estiloCodigo.copy(color = colores.textoSecundario)
                        )
                    }
                    campoInterno()
                }
            }
        )
    }
}

@Composable
private fun BloqueCodigoMentor(codigo: String) {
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
