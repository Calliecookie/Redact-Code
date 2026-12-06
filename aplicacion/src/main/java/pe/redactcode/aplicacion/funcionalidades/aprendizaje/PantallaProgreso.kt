package pe.redactcode.aplicacion.funcionalidades.aprendizaje

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.School
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.aparicion
import pe.redactcode.aplicacion.base.diseno.componentes.AndamioRedact
import pe.redactcode.aplicacion.base.diseno.componentes.BarraNavegacion
import pe.redactcode.aplicacion.base.diseno.componentes.Celda
import pe.redactcode.aplicacion.base.diseno.componentes.EstadoVacio
import pe.redactcode.aplicacion.base.diseno.componentes.FinalCelda
import pe.redactcode.aplicacion.base.diseno.componentes.GrupoLista
import pe.redactcode.aplicacion.base.diseno.componentes.IndicadorCarga
import pe.redactcode.aplicacion.base.diseno.componentes.Tarjeta
import pe.redactcode.aplicacion.base.diseno.componentes.rememberEstadoBarraNavegacion
import pe.redactcode.aplicacion.base.diseno.rememberEstadoCascada
import pe.redactcode.nucleo.aprendizaje.EstadoDominio

@Composable
fun PantallaProgreso(
    alVolver: () -> Unit,
    alAbrirReto: (String) -> Unit,
    vm: ProgresoViewModel = hiltViewModel()
) {
    val estado by vm.estado.collectAsStateWithLifecycle()
    val resumen by vm.resumen.collectAsStateWithLifecycle()
    val resueltos by vm.retosResueltos.collectAsStateWithLifecycle()
    val perfilUsuario by vm.perfilUsuario.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { vm.cargar() }

    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val direccion = LocalLayoutDirection.current
    val escalaSistema = LocalDensity.current.fontScale
    val escalaEfectiva = maxOf(escalaSistema, tipos.cuerpo.fontSize.value / 17f)
    val estadoNav = rememberEstadoBarraNavegacion()
    val estadoLista = rememberLazyListState()
    val cascada = rememberEstadoCascada(estadoLista, listo = !estado.cargando)

    AndamioRedact(
        barraSuperior = {
            BarraNavegacion(
                titulo = "Progreso",
                tituloGrande = false,
                tituloAnterior = "Atrás",
                alVolver = alVolver,
                estado = estadoNav
            )
        }
    ) { relleno ->
        val paddingLista = PaddingValues(
            start = relleno.calculateStartPadding(direccion),
            top = relleno.calculateTopPadding() + espacio.doce,
            end = relleno.calculateEndPadding(direccion),
            bottom = relleno.calculateBottomPadding() + espacio.treintaYDos
        )

        if (estado.cargando) {
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(paddingLista),
                contentAlignment = Alignment.Center
            ) {
                IndicadorCarga(descripcion = "Cargando progreso")
            }
            return@AndamioRedact
        }

        val perfil = estado.perfil!!
        val objetivoRetos = perfilUsuario?.objetivoRetosSemanales ?: 5
        val metricas = listOf(
            Triple(resumen?.rachaActual ?: 0, "", "Racha (días)"),
            Triple(resumen?.mejorRacha ?: 0, "", "Mejor racha"),
            Triple(resueltos, "", "Retos resueltos"),
            Triple(resumen?.minutosSemana ?: 0, "", "Min. esta semana"),
            Triple(resumen?.retosSemana ?: 0, "/$objetivoRetos", "Retos de la semana"),
            Triple(resumen?.diasActivos ?: 0, "", "Días activos")
        )

        LazyColumn(
            Modifier
                .fillMaxSize()
                .nestedScroll(estadoNav.conexionDesplazamiento),
            state = estadoLista,
            contentPadding = paddingLista,
            verticalArrangement = Arrangement.spacedBy(espacio.dieciseis)
        ) {
            item(key = "nivel_estimado") {
                GrupoLista(Modifier.aparicion(0, cascada.activa)) {
                    Celda(
                        titulo = "Nivel estimado",
                        valor = perfil.nivelSugerido.nombreVisible,
                        separador = false
                    )
                }
            }

            item(key = "metricas_dos_columnas") {
                val animarMetricas = remember { cascada.puedeAnimarInicialmente() }
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = espacio.margenPantalla)
                        .aparicion(1, cascada.activa),
                    verticalArrangement = Arrangement.spacedBy(espacio.doce)
                ) {
                    metricas.chunked(2).forEach { fila ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(espacio.doce)
                        ) {
                            fila.forEach { (numero, sufijo, etiqueta) ->
                                CeldaMetrica(
                                    numero = numero,
                                    sufijo = sufijo,
                                    etiqueta = etiqueta,
                                    animarAlMostrar = animarMetricas,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                )
                            }
                            if (fila.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }

            item(key = "actividad_semanal") {
                val animarActividad = remember { cascada.puedeAnimarInicialmente() }
                Tarjeta(
                    Modifier
                        .padding(horizontal = espacio.margenPantalla)
                        .aparicion(2, cascada.activa)
                ) {
                    BasicText(
                        "Actividad de esta semana",
                        style = tipos.destacado.copy(color = colores.texto)
                    )
                    Spacer(Modifier.height(espacio.doce))
                    GraficoActividadSemanal(resumen, animarAlMostrar = animarActividad)
                }
            }

            val pu = perfilUsuario
            if (pu != null) {
                item(key = "objetivos_personales") {
                    GrupoLista(
                        modifier = Modifier.aparicion(3, cascada.activa),
                        encabezado = "Objetivos personales"
                    ) {
                        FilaObjetivo(
                            titulo = "Minutos diarios",
                            valor = "${pu.objetivoMinutosDiarios} min",
                            alRestar = { vm.objetivos(pu.objetivoMinutosDiarios - 5, pu.objetivoRetosSemanales) },
                            alSumar = { vm.objetivos(pu.objetivoMinutosDiarios + 5, pu.objetivoRetosSemanales) },
                            descripcionRestar = "Disminuir minutos diarios",
                            descripcionSumar = "Aumentar minutos diarios",
                            separador = true
                        )
                        FilaObjetivo(
                            titulo = "Retos por semana",
                            valor = "${pu.objetivoRetosSemanales}",
                            alRestar = { vm.objetivos(pu.objetivoMinutosDiarios, pu.objetivoRetosSemanales - 1) },
                            alSumar = { vm.objetivos(pu.objetivoMinutosDiarios, pu.objetivoRetosSemanales + 1) },
                            descripcionRestar = "Disminuir retos por semana",
                            descripcionSumar = "Aumentar retos por semana",
                            separador = false
                        )
                    }
                }
            }

            if (!perfil.tieneDatos) {
                item(key = "sin_datos") {
                    Tarjeta(Modifier.padding(horizontal = espacio.margenPantalla)) {
                        EstadoVacio(
                            icono = Icons.Rounded.School,
                            titulo = "Aún no hay datos",
                            descripcion = "Resuelve retos y escribe código: tu perfil se construirá con tu actividad real."
                        )
                    }
                }
            } else {
                if (estado.recomendaciones.isNotEmpty()) {
                    item(key = "recomendaciones") {
                        GrupoLista(encabezado = "Recomendaciones") {
                            estado.recomendaciones.forEachIndexed { indice, r ->
                                Celda(
                                    titulo = r.titulo,
                                    subtitulo = r.detalle,
                                    final = if (r.retoId != null) FinalCelda.Chevron else FinalCelda.Nada,
                                    separador = indice < estado.recomendaciones.lastIndex,
                                    alPulsar = r.retoId?.let { id -> { alAbrirReto(id) } }
                                )
                            }
                        }
                    }
                }

                val dominiosConDatos = perfil.dominios.filter { it.estado != EstadoDominio.SIN_DATOS }
                if (dominiosConDatos.isNotEmpty()) {
                    item(key = "dominio_conceptos") {
                        val animarDominio = remember { cascada.puedeAnimarInicialmente() }
                        SeccionDominioConceptos(dominiosConDatos, animarDominio)
                    }
                }

                item(key = "mapa_errores") {
                    val animarErrores = remember { cascada.puedeAnimarInicialmente() }
                    SeccionMapaErrores(perfil.erroresFrecuentes, animarErrores)
                }

                if (perfil.lenguajesUsados.isNotEmpty()) {
                    item(key = "lenguajes_usados") {
                        val animarLenguajes = remember { cascada.puedeAnimarInicialmente() }
                        SeccionLenguajesUsados(perfil.lenguajesUsados, animarLenguajes)
                    }
                }

                item(key = "evolucion_rendimiento") {
                    val animarEvolucion = remember { cascada.puedeAnimarInicialmente() }
                    GrupoLista(
                        encabezado = "Evolución del rendimiento",
                        pie = "Puntaje promedio semanal de las últimas 8 semanas. «–» indica semanas sin intentos."
                    ) {
                        BoxWithConstraints(
                            Modifier
                                .fillMaxWidth()
                                .padding(espacio.dieciseis)
                        ) {
                            val enDosFilas = maxWidth < 520.dp && escalaEfectiva >= 1.4f
                            GraficoEvolucionSemanal(
                                evolucion = perfil.evolucionSemanal,
                                dividirEnDosFilas = enDosFilas,
                                animarAlMostrar = animarEvolucion
                            )
                        }
                    }
                }
            }
        }
    }
}
