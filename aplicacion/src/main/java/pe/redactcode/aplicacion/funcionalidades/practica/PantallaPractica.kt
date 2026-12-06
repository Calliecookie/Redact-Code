package pe.redactcode.aplicacion.funcionalidades.practica

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pe.redactcode.aplicacion.base.base_datos.IntentoRetoEntidad
import pe.redactcode.aplicacion.base.diseno.NivelCristal
import pe.redactcode.aplicacion.base.diseno.PulsableRedact
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.aparicion
import pe.redactcode.aplicacion.base.diseno.componentes.AndamioRedact
import pe.redactcode.aplicacion.base.diseno.componentes.BarraNavegacion
import pe.redactcode.aplicacion.base.diseno.componentes.BotonesRedact
import pe.redactcode.aplicacion.base.diseno.cristal
import pe.redactcode.aplicacion.base.diseno.componentes.ContenedorAvisos
import pe.redactcode.aplicacion.base.diseno.componentes.ControlSegmentado
import pe.redactcode.aplicacion.base.diseno.componentes.EncabezadoGrupoLista
import pe.redactcode.aplicacion.base.diseno.componentes.EstadoVacio
import pe.redactcode.aplicacion.base.diseno.componentes.EstiloBoton
import pe.redactcode.aplicacion.base.diseno.componentes.Etiqueta
import pe.redactcode.aplicacion.base.diseno.componentes.EtiquetasRedact
import pe.redactcode.aplicacion.base.diseno.componentes.IconoRedact
import pe.redactcode.aplicacion.base.diseno.componentes.IndicadorCarga
import pe.redactcode.aplicacion.base.diseno.componentes.ListasRedact
import pe.redactcode.aplicacion.base.diseno.componentes.MenuContextual
import pe.redactcode.aplicacion.base.diseno.componentes.OpcionMenuContextual
import pe.redactcode.aplicacion.base.diseno.componentes.TipoAviso
import pe.redactcode.aplicacion.base.diseno.componentes.elementoGrupoLista
import pe.redactcode.aplicacion.base.diseno.componentes.rememberEstadoAvisos
import pe.redactcode.aplicacion.base.diseno.componentes.rememberEstadoBarraNavegacion
import pe.redactcode.aplicacion.base.diseno.componentes.rememberEstadoMenuContextual
import pe.redactcode.aplicacion.base.diseno.pulsable
import pe.redactcode.aplicacion.base.diseno.rememberEstadoCascada
import pe.redactcode.aplicacion.datos.RetoConEstado
import pe.redactcode.aplicacion.funcionalidades.proyectos.InsigniaLenguaje
import pe.redactcode.aplicacion.navegacion.LocalRellenoInferiorPestanas
import pe.redactcode.nucleo.modelo.Lenguaje
import pe.redactcode.nucleo.retos.Dificultad
import java.text.DateFormat
import java.util.Date

private fun tipoAvisoImportacion(texto: String): TipoAviso = when {
    texto.contains("no se pudo", ignoreCase = true) ||
        texto.contains("supera", ignoreCase = true) ||
        texto.contains("error", ignoreCase = true) -> TipoAviso.Error
    texto.contains("Avisos", ignoreCase = true) -> TipoAviso.Aviso
    texto.contains("Se importaron", ignoreCase = true) -> TipoAviso.Exito
    else -> TipoAviso.Informativo
}

@Composable
fun PantallaPractica(alAbrirReto: (String) -> Unit, vm: PracticaViewModel = hiltViewModel()) {
    val retos by vm.retos.collectAsStateWithLifecycle()
    val filtros by vm.filtros.collectAsStateWithLifecycle()
    val totales by vm.totales.collectAsStateWithLifecycle()
    val titulosRetos by vm.titulosRetos.collectAsStateWithLifecycle()
    val historial by vm.historial.collectAsStateWithLifecycle()
    val mensaje by vm.mensaje.collectAsStateWithLifecycle()

    val avisos = rememberEstadoAvisos()
    val estadoNav = rememberEstadoBarraNavegacion()
    val estadoLista = rememberLazyListState()
    val cascada = rememberEstadoCascada(estadoLista, listo = retos != null)
    val estadoMenuBarra = rememberEstadoMenuContextual()
    val rellenoBarraInferior = LocalRellenoInferiorPestanas.current
    var pestana by rememberSaveable { mutableIntStateOf(0) }

    val selector = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(vm::importar)
    }

    LaunchedEffect(mensaje) {
        mensaje?.let {
            avisos.mostrar(it, tipoAvisoImportacion(it))
            vm.mensaje.value = null
        }
    }

    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val movimiento = Redact.movimiento
    val direccion = LocalLayoutDirection.current
    val escalaSistema = LocalDensity.current.fontScale
    val escalaEfectiva = maxOf(escalaSistema, tipos.cuerpo.fontSize.value / 17f)
    val hayFiltros = filtros != FiltrosRetos()

    Box(Modifier.fillMaxSize()) {
        AndamioRedact(
            barraSuperior = {
                BarraNavegacion(
                    titulo = "Práctica",
                    estado = estadoNav,
                    acciones = {
                        MenuContextual(
                            opciones = listOf(
                                OpcionMenuContextual(
                                    texto = "Importar retos desde JSON",
                                    icono = Icons.Rounded.UploadFile,
                                    alPulsar = {
                                        selector.launch(arrayOf("application/json", "text/plain", "application/octet-stream"))
                                    }
                                )
                            ),
                            estado = estadoMenuBarra,
                            alPulsar = { estadoMenuBarra.abrir() }
                        ) {
                            Box(
                                Modifier
                                    .size(BotonesRedact.diametroBotonIcono)
                                    .cristal(CircleShape, NivelCristal.Control, conSombra = false, recortar = false)
                                    .semantics { contentDescription = "Más opciones" },
                                contentAlignment = Alignment.Center
                            ) {
                                IconoRedact(Icons.Rounded.MoreHoriz, colores.texto, BotonesRedact.tamanoIconoBotonIcono)
                            }
                        }
                    }
                )
            }
        ) { relleno ->
            LazyColumn(
                Modifier
                    .fillMaxSize()
                    .nestedScroll(estadoNav.conexionDesplazamiento),
                state = estadoLista,
                contentPadding = PaddingValues(
                    start = relleno.calculateStartPadding(direccion),
                    top = relleno.calculateTopPadding(),
                    end = relleno.calculateEndPadding(direccion),
                    bottom = relleno.calculateBottomPadding() + rellenoBarraInferior + espacio.veinticuatro
                )
            ) {
                item(key = "subtitulo_practica") {
                    BasicText(
                        "${totales.first} de ${totales.second} retos resueltos",
                        modifier = Modifier
                            .padding(horizontal = espacio.margenTituloGrande)
                            .padding(bottom = espacio.dieciseis),
                        style = tipos.subtitulo.copy(color = colores.textoSecundario)
                    )
                }

                item(key = "selector_practica") {
                    Box(
                        Modifier
                            .padding(horizontal = espacio.margenPantalla)
                            .padding(bottom = espacio.dieciseis)
                    ) {
                        ControlSegmentado(
                            opciones = listOf("Retos", "Historial"),
                            seleccionada = pestana,
                            alSeleccionar = { pestana = it }
                        )
                    }
                }

                if (pestana == 0) {
                    item(key = "filtros_practica") {
                        Box(Modifier.padding(bottom = espacio.dieciseis)) {
                            FilaFiltrosDesplazable {
                                Etiqueta(
                                    texto = "Pendientes",
                                    activa = filtros.soloPendientes,
                                    alPulsar = { vm.filtros.value = filtros.copy(soloPendientes = !filtros.soloPendientes) }
                                )
                                Dificultad.entries.forEach { d ->
                                    Etiqueta(
                                        texto = d.nombreVisible,
                                        activa = filtros.dificultad == d,
                                        alPulsar = {
                                            vm.filtros.value = filtros.copy(dificultad = if (filtros.dificultad == d) null else d)
                                        }
                                    )
                                }
                                listOf(Lenguaje.PYTHON, Lenguaje.JAVASCRIPT).forEach { l ->
                                    Etiqueta(
                                        texto = l.nombreVisible,
                                        activa = filtros.lenguaje == l,
                                        alPulsar = {
                                            vm.filtros.value = filtros.copy(lenguaje = if (filtros.lenguaje == l) null else l)
                                        }
                                    )
                                }
                                categoriasPractica.forEach { c ->
                                    Etiqueta(
                                        texto = c.nombreVisible,
                                        activa = filtros.categoria == c,
                                        alPulsar = {
                                            vm.filtros.value = filtros.copy(categoria = if (filtros.categoria == c) null else c)
                                        }
                                    )
                                }
                            }
                        }
                    }

                    val lista = retos
                    when {
                        lista == null -> item(key = "cargando_retos") {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(espacio.treintaYDos),
                                contentAlignment = Alignment.Center
                            ) {
                                IndicadorCarga(descripcion = "Cargando retos")
                            }
                        }
                        lista.isEmpty() -> item(key = "sin_retos") {
                            EstadoVacio(
                                icono = Icons.Rounded.Bolt,
                                titulo = "Sin retos",
                                descripcion = "No hay retos con estos filtros.",
                                textoAccion = if (hayFiltros) "Limpiar filtros" else null,
                                estiloAccion = EstiloBoton.Tintado,
                                alPulsarAccion = if (hayFiltros) ({ vm.filtros.value = FiltrosRetos() }) else null
                            )
                        }
                        else -> {
                            val grupos = Dificultad.entries.mapNotNull { dificultad ->
                                val elementos = lista.filter { it.definicion.dificultad == dificultad }
                                if (elementos.isEmpty()) null else dificultad to elementos
                            }
                            var indiceFila = 0
                            grupos.forEach { (dificultad, elementos) ->
                                val inicioGrupo = indiceFila
                                item(key = "grupo_${dificultad.name}") {
                                    EncabezadoGrupoLista(
                                        encabezado = dificultad.nombreVisible,
                                        modifier = Modifier.aparicion(inicioGrupo, cascada.activa)
                                    )
                                }
                                itemsIndexed(elementos, key = { _, reto -> reto.definicion.id }) { indiceEnGrupo, reto ->
                                    val ultimo = indiceEnGrupo == elementos.lastIndex
                                    val indiceGlobal = inicioGrupo + indiceEnGrupo
                                    Box(
                                        Modifier
                                            .fillMaxWidth()
                                            .animateItem(
                                                fadeInSpec = if (movimiento.animaciones) movimiento.estandar() else null,
                                                placementSpec = if (movimiento.animaciones) movimiento.suave() else null,
                                                fadeOutSpec = if (movimiento.animaciones) movimiento.estandar() else null
                                            )
                                            .padding(bottom = if (ultimo) espacio.dieciseis else 0.dp)
                                            .aparicion(indiceGlobal, cascada.activa)
                                            .elementoGrupoLista(
                                                primero = indiceEnGrupo == 0,
                                                ultimo = ultimo
                                            )
                                    ) {
                                        FilaReto(
                                            reto = reto,
                                            separador = !ultimo,
                                            alPulsar = { alAbrirReto(reto.definicion.id) }
                                        )
                                    }
                                }
                                indiceFila += elementos.size
                            }
                        }
                    }
                } else {
                    if (historial.isEmpty()) {
                        item(key = "sin_intentos") {
                            EstadoVacio(
                                icono = Icons.Rounded.History,
                                titulo = "Sin intentos",
                                descripcion = "Cuando evalúes un reto, tus intentos aparecerán aquí."
                            )
                        }
                    } else {
                        val recientes = historial.take(200)
                        item(key = "lista_historial") {
                            EncabezadoGrupoLista("Intentos recientes")
                        }
                        itemsIndexed(recientes, key = { _, intento -> "intento_${intento.id}" }) { indice, intento ->
                            val ultimo = indice == recientes.lastIndex
                            val titulo = titulosRetos[intento.retoId] ?: intento.retoId
                            val puedeAbrir = titulosRetos.containsKey(intento.retoId)
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .animateItem(
                                        fadeInSpec = if (movimiento.animaciones) movimiento.estandar() else null,
                                        placementSpec = if (movimiento.animaciones) movimiento.suave() else null,
                                        fadeOutSpec = if (movimiento.animaciones) movimiento.estandar() else null
                                    )
                                    .padding(bottom = if (ultimo) espacio.dieciseis else 0.dp)
                                    .aparicion(indice, cascada.activa)
                                    .elementoGrupoLista(
                                        primero = indice == 0,
                                        ultimo = ultimo
                                    )
                            ) {
                                FilaIntento(
                                    intento = intento,
                                    titulo = titulo,
                                    escalaAlta = escalaEfectiva >= 1.5f,
                                    separador = !ultimo,
                                    alPulsar = if (puedeAbrir) ({ alAbrirReto(intento.retoId) }) else null
                                )
                            }
                        }
                    }
                }
            }
        }

        ContenedorAvisos(avisos)
    }
}

@Composable
private fun FilaFiltrosDesplazable(contenido: @Composable RowScope.() -> Unit) {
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
private fun FilaReto(
    reto: RetoConEstado,
    separador: Boolean,
    alPulsar: () -> Unit
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val minimo = if (Redact.objetivosGrandes) PulsableRedact.objetivoMinimoGrande else ListasRedact.altoMinimoCelda
    val resuelto = reto.entidad.resuelto
    val textoEstado = if (resuelto) "Resuelto" else "Pendiente"
    val iconoEstado = if (resuelto) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked
    val colorEstado = if (resuelto) colores.exito else colores.textoSecundario

    Row(
        Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = minimo)
            .pulsable(alPulsar = alPulsar, rol = Role.Button, formaFoco = Redact.formas.celda)
            .drawBehind {
                if (separador) {
                    val grosor = maxOf(1f, 0.5.dp.toPx())
                    val inicioPx = (espacio.dieciseis + EtiquetasRedact.tamanoCuadro + espacio.doce).toPx()
                    val x = if (layoutDirection == LayoutDirection.Ltr) inicioPx else 0f
                    val ancho = (size.width - inicioPx).coerceAtLeast(0f)
                    drawRect(
                        color = colores.separador,
                        topLeft = Offset(x, size.height - grosor),
                        size = Size(ancho, grosor)
                    )
                }
            }
            .padding(horizontal = espacio.dieciseis, vertical = espacio.doce),
        verticalAlignment = Alignment.CenterVertically
    ) {
        InsigniaLenguaje(reto.definicion.lenguaje)
        Spacer(Modifier.width(espacio.doce))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(espacio.cuatro)) {
            BasicText(
                reto.definicion.titulo,
                style = tipos.destacado.copy(color = colores.texto)
            )
            BasicText(
                "${reto.definicion.categoria.nombreVisible} · ${reto.definicion.dificultad.nombreVisible} · ${reto.definicion.minutosEstimados} min",
                style = tipos.nota.copy(color = colores.textoSecundario)
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(espacio.ocho),
                verticalArrangement = Arrangement.spacedBy(espacio.cuatro),
                itemVerticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(espacio.cuatro)
                ) {
                    IconoRedact(iconoEstado, colorEstado, 16.dp)
                    BasicText(
                        textoEstado,
                        style = tipos.nota.copy(
                            color = colorEstado,
                            fontWeight = if (resuelto) FontWeight.SemiBold else FontWeight.Medium
                        )
                    )
                }
                if (!resuelto && reto.entidad.mejorPuntaje > 0) {
                    BasicText(
                        "Mejor: ${reto.entidad.mejorPuntaje}%",
                        style = tipos.nota.copy(color = colores.textoSecundario)
                    )
                }
            }
        }
        Spacer(Modifier.width(espacio.ocho))
        IconoRedact(
            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            colores.iconoTenue,
            ListasRedact.tamanoChevron
        )
    }
}

@Composable
private fun FilaIntento(
    intento: IntentoRetoEntidad,
    titulo: String,
    escalaAlta: Boolean,
    separador: Boolean,
    alPulsar: (() -> Unit)?
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val minimo = if (Redact.objetivosGrandes) PulsableRedact.objetivoMinimoGrande else ListasRedact.altoMinimoCelda
    val formatoFecha = remember { DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT) }
    val fechaTexto = remember(intento.fecha) { formatoFecha.format(Date(intento.fecha)) }
    val icono = if (intento.aprobado) Icons.Rounded.CheckCircle else Icons.Rounded.Cancel
    val colorEstado = if (intento.aprobado) colores.exito else colores.error
    val textoEstado = if (intento.aprobado) "Aprobado" else "Fallido"
    val resumenPuntaje = "${intento.aprobados}/${intento.total} · ${intento.puntaje}%"
    val base = if (alPulsar != null) {
        Modifier.pulsable(alPulsar = alPulsar, rol = Role.Button, formaFoco = Redact.formas.celda)
    } else {
        Modifier
    }

    Row(
        Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = minimo)
            .then(base)
            .drawBehind {
                if (separador) {
                    val grosor = maxOf(1f, 0.5.dp.toPx())
                    val inicioPx = (espacio.dieciseis + 20.dp + espacio.doce).toPx()
                    val x = if (layoutDirection == LayoutDirection.Ltr) inicioPx else 0f
                    val ancho = (size.width - inicioPx).coerceAtLeast(0f)
                    drawRect(
                        color = colores.separador,
                        topLeft = Offset(x, size.height - grosor),
                        size = Size(ancho, grosor)
                    )
                }
            }
            .padding(horizontal = espacio.dieciseis, vertical = espacio.doce),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconoRedact(icono, colorEstado, 20.dp)
        Spacer(Modifier.width(espacio.doce))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            BasicText(
                titulo,
                style = tipos.destacado.copy(color = colores.texto)
            )
            BasicText(
                "$textoEstado · $fechaTexto",
                style = tipos.nota.copy(color = colores.textoSecundario)
            )
            if (escalaAlta) {
                BasicText(
                    resumenPuntaje,
                    style = tipos.nota.copy(color = colores.texto, fontWeight = FontWeight.SemiBold)
                )
            }
        }
        if (!escalaAlta) {
            Spacer(Modifier.width(espacio.ocho))
            BasicText(
                resumenPuntaje,
                style = tipos.subtitulo.copy(color = colores.texto, fontWeight = FontWeight.SemiBold)
            )
        }
    }
}
