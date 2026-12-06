package pe.redactcode.aplicacion.funcionalidades.aprendizaje

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pe.redactcode.aplicacion.base.base_datos.ProyectoEntidad
import pe.redactcode.aplicacion.base.diseno.PulsableRedact
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.aparicion
import pe.redactcode.aplicacion.base.diseno.componentes.AndamioRedact
import pe.redactcode.aplicacion.base.diseno.componentes.BarraNavegacion
import pe.redactcode.aplicacion.base.diseno.componentes.BarraProgreso
import pe.redactcode.aplicacion.base.diseno.componentes.EncabezadoGrupoLista
import pe.redactcode.aplicacion.base.diseno.componentes.Etiqueta
import pe.redactcode.aplicacion.base.diseno.componentes.EtiquetasRedact
import pe.redactcode.aplicacion.base.diseno.componentes.IconoRedact
import pe.redactcode.aplicacion.base.diseno.componentes.ListasRedact
import pe.redactcode.aplicacion.base.diseno.componentes.Tarjeta
import pe.redactcode.aplicacion.base.diseno.componentes.elementoGrupoLista
import pe.redactcode.aplicacion.base.diseno.componentes.rememberEstadoBarraNavegacion
import pe.redactcode.aplicacion.base.diseno.pulsable
import pe.redactcode.aplicacion.base.diseno.rememberEstadoCascada
import pe.redactcode.aplicacion.funcionalidades.proyectos.InsigniaLenguaje
import pe.redactcode.aplicacion.navegacion.LocalRellenoInferiorPestanas
import pe.redactcode.nucleo.proyectos.ProyectoGuiado
import pe.redactcode.nucleo.retos.Dificultad

@Composable
fun PantallaAprender(
    alAbrirGuiado: (String) -> Unit,
    alVerProgreso: () -> Unit,
    vm: AprenderViewModel = hiltViewModel()
) {
    val iniciados by vm.iniciados.collectAsStateWithLifecycle()
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val movimiento = Redact.movimiento
    val direccion = LocalLayoutDirection.current
    val estadoNav = rememberEstadoBarraNavegacion()
    val estadoLista = rememberLazyListState()
    val cascada = rememberEstadoCascada(estadoLista)
    val rellenoBarraInferior = LocalRellenoInferiorPestanas.current

    val gruposPorNivel = Dificultad.entries.mapNotNull { nivel ->
        val lista = vm.catalogo.filter { it.nivel == nivel }
        if (lista.isEmpty()) null else nivel to lista
    }

    AndamioRedact(
        barraSuperior = {
            BarraNavegacion(
                titulo = "Aprender",
                estado = estadoNav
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
            item(key = "subtitulo_aprender") {
                BasicText(
                    "Proyectos guiados por niveles",
                    modifier = Modifier
                        .padding(horizontal = espacio.margenTituloGrande)
                        .padding(bottom = espacio.dieciseis),
                    style = tipos.subtitulo.copy(color = colores.textoSecundario)
                )
            }

            item(key = "perfil_aprendizaje") {
                Tarjeta(
                    Modifier
                        .padding(horizontal = espacio.margenPantalla)
                        .padding(bottom = espacio.dieciseis)
                        .aparicion(0, cascada.activa),
                    alPulsar = alVerProgreso
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier
                                .size(EtiquetasRedact.tamanoCuadro)
                                .background(colores.acentoSuave, Redact.formas.etiqueta),
                            contentAlignment = Alignment.Center
                        ) {
                            IconoRedact(Icons.Rounded.Insights, colores.textoTintado, EtiquetasRedact.tamanoIconoCuadro)
                        }
                        Spacer(Modifier.width(espacio.doce))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            BasicText(
                                "Tu perfil de aprendizaje",
                                style = tipos.destacado.copy(color = colores.texto)
                            )
                            BasicText(
                                "Conceptos dominados, mapa de errores y recomendaciones",
                                style = tipos.nota.copy(color = colores.textoSecundario)
                            )
                        }
                        Spacer(Modifier.width(espacio.ocho))
                        IconoRedact(
                            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            colores.iconoTenue,
                            ListasRedact.tamanoChevron
                        )
                    }
                }
            }

            var indiceFila = 1
            gruposPorNivel.forEach { (nivel, listaNivel) ->
                val inicioGrupo = indiceFila
                item(key = "nivel_${nivel.name}") {
                    EncabezadoGrupoLista(
                        encabezado = nivel.nombreVisible,
                        modifier = Modifier.aparicion(inicioGrupo, cascada.activa)
                    )
                }
                itemsIndexed(listaNivel, key = { _, guiado -> guiado.id }) { indiceEnGrupo, guiado ->
                    val ultimo = indiceEnGrupo == listaNivel.lastIndex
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
                        FilaProyectoGuiado(
                            guiado = guiado,
                            proyecto = iniciados[guiado.id],
                            separador = !ultimo,
                            animarProgreso = androidx.compose.runtime.remember { cascada.puedeAnimarInicialmente() },
                            alPulsar = { alAbrirGuiado(guiado.id) }
                        )
                    }
                }
                indiceFila += listaNivel.size
            }
        }
    }
}

@Composable
private fun FilaProyectoGuiado(
    guiado: ProyectoGuiado,
    proyecto: ProyectoEntidad?,
    separador: Boolean,
    animarProgreso: Boolean,
    alPulsar: () -> Unit
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val minimo = if (Redact.objetivosGrandes) PulsableRedact.objetivoMinimoGrande else ListasRedact.altoMinimoCelda

    Column(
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
            .padding(horizontal = espacio.dieciseis, vertical = espacio.doce)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            InsigniaLenguaje(guiado.lenguaje)
            Spacer(Modifier.width(espacio.doce))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                BasicText(
                    guiado.titulo,
                    style = tipos.destacado.copy(color = colores.texto)
                )
                BasicText(
                    guiado.objetivo,
                    style = tipos.nota.copy(color = colores.textoSecundario)
                )
            }
            Spacer(Modifier.width(espacio.ocho))
            IconoRedact(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                colores.iconoTenue,
                ListasRedact.tamanoChevron
            )
        }

        if (proyecto != null && guiado.pasos.isNotEmpty()) {
            val total = guiado.pasos.size
            val completados = proyecto.pasoActual.coerceIn(0, total)
            val terminado = completados >= total
            val fraccion = completados / total.toFloat()
            val textoAvance = if (terminado) {
                "$total de $total pasos"
            } else {
                "Paso ${completados + 1} de $total"
            }
            Spacer(Modifier.height(espacio.doce))
            BarraProgreso(
                progreso = fraccion,
                degradado = terminado,
                descripcion = "${guiado.titulo}: $textoAvance",
                animarAlMostrar = animarProgreso
            )
            Spacer(Modifier.height(espacio.ocho))
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(espacio.ocho),
                verticalArrangement = Arrangement.spacedBy(espacio.cuatro),
                itemVerticalAlignment = Alignment.CenterVertically
            ) {
                if (terminado) {
                    Etiqueta(
                        texto = "Completado",
                        activa = true,
                        icono = Icons.Rounded.CheckCircle
                    )
                }
                BasicText(
                    textoAvance,
                    modifier = Modifier.semantics { },
                    style = tipos.nota.copy(
                        color = if (terminado) colores.textoTintado else colores.textoSecundario,
                        fontWeight = if (terminado) FontWeight.SemiBold else FontWeight.Normal
                    )
                )
            }
        }
    }
}
