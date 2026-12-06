package pe.redactcode.aplicacion.funcionalidades.inicio

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pe.redactcode.aplicacion.base.diseno.EstadoCascada
import pe.redactcode.aplicacion.base.diseno.MovimientoRedact
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.aparicion
import pe.redactcode.aplicacion.base.diseno.componentes.AnilloProgreso
import pe.redactcode.aplicacion.base.diseno.componentes.AndamioRedact
import pe.redactcode.aplicacion.base.diseno.componentes.BarraNavegacion
import pe.redactcode.aplicacion.base.diseno.componentes.BarraNavegacionRedact
import pe.redactcode.aplicacion.base.diseno.componentes.Celda
import pe.redactcode.aplicacion.base.diseno.componentes.EtiquetasRedact
import pe.redactcode.aplicacion.base.diseno.componentes.FinalCelda
import pe.redactcode.aplicacion.base.diseno.componentes.GrupoLista
import pe.redactcode.aplicacion.base.diseno.componentes.IconoRedact
import pe.redactcode.aplicacion.base.diseno.componentes.Tarjeta
import pe.redactcode.aplicacion.base.diseno.componentes.TextoConteo
import pe.redactcode.aplicacion.base.diseno.componentes.elementoGrupoLista
import pe.redactcode.aplicacion.base.diseno.componentes.rememberEstadoBarraNavegacion
import pe.redactcode.aplicacion.base.diseno.rememberEstadoCascada
import pe.redactcode.aplicacion.navegacion.LocalRellenoInferiorPestanas
import pe.redactcode.nucleo.aprendizaje.Recomendacion
import pe.redactcode.nucleo.modelo.Lenguaje
import pe.redactcode.nucleo.retos.CatalogoRetos
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@Suppress("UNUSED_PARAMETER")
@Composable
fun PantallaInicio(
    alAbrirArchivo: (Long, String) -> Unit,
    alAbrirProyecto: (Long) -> Unit,
    alVerProyectos: () -> Unit,
    alAbrirMentor: () -> Unit,
    alAbrirReto: (String) -> Unit,
    alVerPractica: () -> Unit,
    alRepasar: () -> Unit,
    alVerProgreso: () -> Unit,
    alAbrirGitHub: () -> Unit,
    alAbrirFragmentos: () -> Unit,
    alAbrirAjustes: () -> Unit,
    vm: InicioViewModel = hiltViewModel()
) {
    val perfil by vm.perfil.collectAsStateWithLifecycle()
    val recientes by vm.recientes.collectAsStateWithLifecycle()
    val proyectos by vm.proyectos.collectAsStateWithLifecycle()
    val resumen by vm.resumen.collectAsStateWithLifecycle()
    val repasos by vm.repasos.collectAsStateWithLifecycle()
    val recomendaciones by vm.recomendaciones.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { vm.actualizar() }

    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val movimiento = Redact.movimiento
    val direccion = LocalLayoutDirection.current
    val escalaSistema = LocalDensity.current.fontScale
    val escalaEfectiva = maxOf(escalaSistema, tipos.cuerpo.fontSize.value / 17f)

    val hora = LocalTime.now().hour
    val saludoBase = when (hora) {
        in 5..11 -> "Buenos días"
        in 12..18 -> "Buenas tardes"
        else -> "Buenas noches"
    }
    val nombre = perfil?.nombre?.trim()?.takeIf { it.isNotEmpty() }
    val saludo = if (nombre != null) "$saludoBase, $nombre" else saludoBase
    val fechaHoy = remember(escalaEfectiva) {
        val patron = if (escalaEfectiva >= 1.5f) "EEE, d MMM" else "EEEE, d 'de' MMMM"
        LocalDate.now().format(DateTimeFormatter.ofPattern(patron, Locale.forLanguageTag("es-PE"))).uppercase()
    }
    val retoDelDiaId = remember(recomendaciones) {
        recomendaciones.firstOrNull { it.retoId != null }?.retoId ?: run {
            val catalogo = CatalogoRetos.retos
            if (catalogo.isEmpty()) null else catalogo[LocalDate.now().dayOfYear % catalogo.size].id
        }
    }
    val abrirRetoDelDia: () -> Unit = {
        val id = retoDelDiaId
        if (id != null) alAbrirReto(id) else alVerPractica()
    }

    val estadoNav = rememberEstadoBarraNavegacion()
    val rellenoBarraInferior = LocalRellenoInferiorPestanas.current

    AndamioRedact(
        barraSuperior = {
            Box {
                BarraNavegacion(
                    titulo = saludo,
                    estado = estadoNav
                )
                val alfaFecha = (1f - estadoNav.progresoColapso * 2f).coerceIn(0f, 1f)
                val ocultarFechaSemantica = estadoNav.progresoColapso >= BarraNavegacionRedact.UMBRAL_CAMBIO_TITULO
                Box(
                    Modifier
                        .matchParentSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(BarraNavegacionRedact.altoFilaSuperior)
                            .padding(start = espacio.margenTituloGrande, end = espacio.margenTituloGrande, bottom = espacio.cuatro),
                        contentAlignment = Alignment.BottomStart
                    ) {
                        BasicText(
                            fechaHoy,
                            modifier = Modifier
                                .graphicsLayer { alpha = alfaFecha }
                                .then(if (ocultarFechaSemantica) Modifier.clearAndSetSemantics { } else Modifier),
                            style = tipos.nota.copy(color = colores.textoSecundario, fontWeight = FontWeight.SemiBold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    ) { relleno ->
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val ancha = maxWidth >= 840.dp
            val apilarAccesos = maxWidth < 600.dp && escalaEfectiva >= 1.5f
            val paddingLista = PaddingValues(
                start = relleno.calculateStartPadding(direccion),
                top = relleno.calculateTopPadding(),
                end = relleno.calculateEndPadding(direccion),
                bottom = relleno.calculateBottomPadding() + rellenoBarraInferior + espacio.veinticuatro
            )

            val recientesMostrados = proyectos.take(4)

            val trabajo: LazyListScope.(EstadoCascada, MovimientoRedact) -> Unit = { cascada, mov ->
                item(key = "subtitulo_inicio") {
                    BasicText(
                        "¿Qué vamos a construir hoy?",
                        modifier = Modifier
                            .padding(horizontal = espacio.margenTituloGrande)
                            .padding(bottom = espacio.dieciseis),
                        style = tipos.subtitulo.copy(color = colores.textoSecundario)
                    )
                }
                item(key = "tarjeta_continuar") {
                    val animarTarjeta = remember { cascada.puedeAnimarInicialmente() }
                    Box(
                        Modifier
                            .padding(horizontal = espacio.margenPantalla)
                            .padding(bottom = espacio.dieciseis)
                            .aparicion(0, cascada.activa)
                    ) {
                        TarjetaContinuar(
                            ultimo = recientes.firstOrNull(),
                            primerProyecto = proyectos.firstOrNull(),
                            alAbrirArchivo = alAbrirArchivo,
                            alAbrirProyecto = alAbrirProyecto,
                            alVerProyectos = alVerProyectos,
                            animarProgreso = animarTarjeta
                        )
                    }
                }
                item(key = "accesos_rapidos") {
                    Box(
                        Modifier
                            .padding(bottom = espacio.dieciseis)
                            .aparicion(1, cascada.activa)
                    ) {
                        AccesosRapidos(
                            apilar = apilarAccesos,
                            alNuevoProyecto = alVerProyectos,
                            alRetoDelDia = abrirRetoDelDia,
                            alAbrirMentor = alAbrirMentor
                        )
                    }
                }
                if (recientesMostrados.isNotEmpty()) {
                    item(key = "recientes") {
                        CabeceraSeccion(
                            titulo = "Recientes",
                            modifier = Modifier.aparicion(2, cascada.activa),
                            accion = "Ver todos",
                            alPulsarAccion = alVerProyectos
                        )
                    }
                    itemsIndexed(recientesMostrados, key = { _, proyecto -> "reciente_${proyecto.id}" }) { indice, proyecto ->
                        val ultimo = indice == recientesMostrados.lastIndex
                        val lenguaje = Lenguaje.desdeClave(proyecto.lenguajePrincipal)
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .animateItem(
                                    fadeInSpec = if (mov.animaciones) mov.estandar() else null,
                                    placementSpec = if (mov.animaciones) mov.suave() else null,
                                    fadeOutSpec = if (mov.animaciones) mov.estandar() else null
                                )
                                .padding(bottom = if (ultimo) espacio.dieciseis else 0.dp)
                                .aparicion(2 + indice, cascada.activa)
                                .elementoGrupoLista(
                                    primero = indice == 0,
                                    ultimo = ultimo
                                )
                        ) {
                            Celda(
                                titulo = proyecto.nombre,
                                subtitulo = proyecto.descripcion.ifBlank { lenguaje.nombreVisible },
                                icono = { InsigniaLenguaje(lenguaje) },
                                valor = if (proyecto.proyectoGuiadoId != null) "Guiado" else null,
                                final = FinalCelda.Chevron,
                                separador = !ultimo,
                                alPulsar = { alAbrirProyecto(proyecto.id) }
                            )
                        }
                    }
                }
            }

            val aprendizaje: LazyListScope.(EstadoCascada, Int) -> Unit = { cascada, indiceBase ->
                item(key = "tu_progreso") {
                    val animarProgreso = remember { cascada.puedeAnimarInicialmente() }
                    val objetivo = perfil?.objetivoMinutosDiarios ?: 20
                    val racha = resumen?.rachaActual ?: 0
                    val minutosHoy = resumen?.minutosHoy ?: 0
                    val progresoHoy = (minutosHoy / objetivo.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                    val tamanoAnillo = maxOf(64.dp, (36f * escalaEfectiva).dp)
                    Column(
                        Modifier
                            .padding(bottom = espacio.dieciseis)
                            .aparicion(indiceBase, cascada.activa),
                        verticalArrangement = Arrangement.spacedBy(espacio.doce)
                    ) {
                        CabeceraSeccion(
                            titulo = "Tu progreso",
                            accion = "Ver progreso",
                            alPulsarAccion = alVerProgreso
                        )
                        Tarjeta(
                            Modifier.padding(horizontal = espacio.margenPantalla),
                            alPulsar = alVerProgreso
                        ) {
                            Row(
                                Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AnilloProgreso(
                                    progreso = progresoHoy,
                                    tamano = tamanoAnillo,
                                    degradado = true,
                                    descripcion = "Progreso de hoy: $minutosHoy de $objetivo minutos",
                                    animarAlMostrar = animarProgreso
                                ) {
                                    TextoConteo(
                                        valor = racha,
                                        animarAlMostrar = animarProgreso,
                                        style = tipos.destacado.copy(color = colores.texto)
                                    ) { "${it}d" }
                                }
                                Spacer(Modifier.width(espacio.dieciseis))
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(espacio.cuatro)) {
                                    TextoConteo(
                                        valor = racha,
                                        animarAlMostrar = animarProgreso,
                                        style = tipos.destacado.copy(color = colores.texto)
                                    ) { n ->
                                        "Racha de $n ${if (n == 1) "día" else "días"}"
                                    }
                                    TextoConteo(
                                        valor = minutosHoy,
                                        animarAlMostrar = animarProgreso,
                                        style = tipos.subtitulo.copy(color = colores.textoSecundario)
                                    ) { n ->
                                        "$n/$objetivo min hoy"
                                    }
                                }
                            }
                            Spacer(Modifier.height(espacio.dieciseis))
                            GraficoSemana(resumen, animarAlMostrar = animarProgreso)
                        }
                        GrupoLista {
                            Celda(
                                titulo = if (repasos.isEmpty()) "Nada pendiente por hoy" else "${repasos.size} fragmento(s) para repasar",
                                subtitulo = if (repasos.isEmpty()) {
                                    "Guarda fragmentos desde el editor para repasarlos con repetición espaciada."
                                } else {
                                    repasos.take(3).joinToString(" · ") { it.fragmento.titulo }
                                },
                                icono = {
                                    Box(
                                        Modifier
                                            .size(EtiquetasRedact.tamanoCuadro)
                                            .background(colores.acentoSuave, Redact.formas.etiqueta),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        IconoRedact(Icons.Rounded.Replay, colores.textoTintado, EtiquetasRedact.tamanoIconoCuadro)
                                    }
                                },
                                valor = if (repasos.isNotEmpty()) "Repasar" else null,
                                final = if (repasos.isNotEmpty()) FinalCelda.Chevron else FinalCelda.Nada,
                                separador = false,
                                alPulsar = if (repasos.isNotEmpty()) alRepasar else null
                            )
                        }
                    }
                }
                if (recomendaciones.isNotEmpty()) {
                    item(key = "practica_de_hoy") {
                        Column(
                            Modifier
                                .padding(bottom = espacio.dieciseis)
                                .aparicion(indiceBase + 1, cascada.activa)
                        ) {
                            CabeceraSeccion(
                                titulo = "Práctica de hoy",
                                accion = "Ver todos",
                                alPulsarAccion = alVerPractica
                            )
                            GrupoLista {
                                recomendaciones.forEachIndexed { indice, rec: Recomendacion ->
                                    Celda(
                                        titulo = rec.titulo,
                                        subtitulo = rec.detalle,
                                        final = if (rec.retoId != null) FinalCelda.Chevron else FinalCelda.Nada,
                                        separador = indice < recomendaciones.lastIndex,
                                        alPulsar = rec.retoId?.let { id -> { alAbrirReto(id) } }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (ancha) {
                val estadoTrabajo = rememberLazyListState()
                val cascadaTrabajo = rememberEstadoCascada(estadoTrabajo)
                val estadoAprendizaje = rememberLazyListState()
                val cascadaAprendizaje = rememberEstadoCascada(estadoAprendizaje)
                Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(espacio.ocho)) {
                    LazyColumn(
                        Modifier.weight(1f).fillMaxHeight().nestedScroll(estadoNav.conexionDesplazamiento),
                        state = estadoTrabajo,
                        contentPadding = paddingLista
                    ) {
                        trabajo(cascadaTrabajo, movimiento)
                    }
                    LazyColumn(
                        Modifier.weight(1f).fillMaxHeight().nestedScroll(estadoNav.conexionDesplazamiento),
                        state = estadoAprendizaje,
                        contentPadding = paddingLista
                    ) {
                        aprendizaje(cascadaAprendizaje, 0)
                    }
                }
            } else {
                val estadoLista = rememberLazyListState()
                val cascada = rememberEstadoCascada(estadoLista)
                val indiceBaseAprendizaje = 2 + recientesMostrados.size
                LazyColumn(
                    Modifier.fillMaxSize().nestedScroll(estadoNav.conexionDesplazamiento),
                    state = estadoLista,
                    contentPadding = paddingLista
                ) {
                    trabajo(cascada, movimiento)
                    aprendizaje(cascada, indiceBaseAprendizaje)
                }
            }
        }
    }
}
