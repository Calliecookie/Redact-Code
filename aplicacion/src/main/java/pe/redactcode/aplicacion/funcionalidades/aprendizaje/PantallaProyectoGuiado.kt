package pe.redactcode.aplicacion.funcionalidades.aprendizaje

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.pulsable
import pe.redactcode.aplicacion.base.diseno.componentes.AndamioRedact
import pe.redactcode.aplicacion.base.diseno.componentes.BarraNavegacion
import pe.redactcode.aplicacion.base.diseno.componentes.BarraProgreso
import pe.redactcode.aplicacion.base.diseno.componentes.Boton
import pe.redactcode.aplicacion.base.diseno.componentes.Celda
import pe.redactcode.aplicacion.base.diseno.componentes.ContenedorAvisos
import pe.redactcode.aplicacion.base.diseno.componentes.EstiloBoton
import pe.redactcode.aplicacion.base.diseno.componentes.Etiqueta
import pe.redactcode.aplicacion.base.diseno.componentes.GrupoLista
import pe.redactcode.aplicacion.base.diseno.componentes.IconoRedact
import pe.redactcode.aplicacion.base.diseno.componentes.TamanoBoton
import pe.redactcode.aplicacion.base.diseno.componentes.Tarjeta
import pe.redactcode.aplicacion.base.diseno.componentes.TipoAviso
import pe.redactcode.aplicacion.base.diseno.componentes.rememberEstadoAvisos
import pe.redactcode.aplicacion.base.diseno.componentes.rememberEstadoBarraNavegacion
import pe.redactcode.aplicacion.funcionalidades.proyectos.InsigniaLenguaje
import pe.redactcode.nucleo.proyectos.PasoProyecto
import pe.redactcode.nucleo.proyectos.ResultadoPaso

@Composable
fun PantallaProyectoGuiado(
    alVolver: () -> Unit,
    alAbrirArchivo: (Long, String) -> Unit,
    vm: ProyectoGuiadoViewModel = hiltViewModel()
) {
    val proyecto by vm.proyecto.collectAsStateWithLifecycle()
    val resultados by vm.resultados.collectAsStateWithLifecycle()
    val verificando by vm.verificando.collectAsStateWithLifecycle()
    val mensaje by vm.mensaje.collectAsStateWithLifecycle()

    val avisos = rememberEstadoAvisos()
    val estadoNav = rememberEstadoBarraNavegacion()
    val g = vm.guiado

    LaunchedEffect(mensaje) {
        mensaje?.let {
            val tipo = when {
                it.contains("completado", ignoreCase = true) -> TipoAviso.Exito
                it.contains("error", ignoreCase = true) || it.contains("no se", ignoreCase = true) -> TipoAviso.Error
                else -> TipoAviso.Informativo
            }
            avisos.mostrar(it, tipo)
            vm.mensaje.value = null
        }
    }

    var expandido by remember { mutableIntStateOf(0) }
    var sincronizadoInicial by remember { mutableStateOf(false) }
    LaunchedEffect(proyecto?.id) {
        val p = proyecto
        if (!sincronizadoInicial && p != null && g.pasos.isNotEmpty()) {
            expandido = p.pasoActual.coerceIn(0, g.pasos.lastIndex)
            sincronizadoInicial = true
        }
    }

    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val movimiento = Redact.movimiento
    val direccion = LocalLayoutDirection.current
    val escalaSistema = LocalDensity.current.fontScale
    val escalaEfectiva = maxOf(escalaSistema, tipos.cuerpo.fontSize.value / 17f)

    Box(Modifier.fillMaxSize()) {
        AndamioRedact(
            barraSuperior = {
                BarraNavegacion(
                    titulo = g.titulo,
                    tituloGrande = false,
                    tituloAnterior = "Aprender",
                    alVolver = alVolver,
                    estado = estadoNav
                )
            }
        ) { relleno ->
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val apilarAccionesPaso = maxWidth < 420.dp && escalaEfectiva >= 1.5f
                LazyColumn(
                    Modifier
                        .fillMaxSize()
                        .nestedScroll(estadoNav.conexionDesplazamiento),
                    contentPadding = PaddingValues(
                        start = relleno.calculateStartPadding(direccion),
                        top = relleno.calculateTopPadding() + espacio.doce,
                        end = relleno.calculateEndPadding(direccion),
                        bottom = relleno.calculateBottomPadding() + espacio.treintaYDos
                    ),
                    verticalArrangement = Arrangement.spacedBy(espacio.dieciseis)
                ) {
                    item(key = "resumen_guiado") {
                        Tarjeta(Modifier.padding(horizontal = espacio.margenPantalla)) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(espacio.ocho),
                                verticalArrangement = Arrangement.spacedBy(espacio.ocho),
                                itemVerticalAlignment = Alignment.CenterVertically
                            ) {
                                InsigniaLenguaje(g.lenguaje)
                                Etiqueta(g.nivel.nombreVisible)
                                Etiqueta(g.lenguaje.nombreVisible)
                            }
                            Spacer(Modifier.height(espacio.doce))
                            BasicText(
                                g.objetivo,
                                style = tipos.titulo3.copy(color = colores.texto)
                            )
                            Spacer(Modifier.height(espacio.ocho))
                            BasicText(
                                g.descripcion,
                                style = tipos.subtitulo.copy(color = colores.textoSecundario)
                            )
                        }
                    }

                    item(key = "estado_proyecto_guiado") {
                        val p = proyecto
                        if (p == null) {
                            Boton(
                                texto = "Comenzar proyecto",
                                alPulsar = { vm.iniciar { } },
                                modifier = Modifier.padding(horizontal = espacio.margenPantalla),
                                estilo = EstiloBoton.Principal,
                                tamano = TamanoBoton.Grande
                            )
                        } else {
                            val total = g.pasos.size.coerceAtLeast(1)
                            val completados = p.pasoActual.coerceIn(0, g.pasos.size)
                            val terminado = completados >= g.pasos.size
                            Tarjeta(Modifier.padding(horizontal = espacio.margenPantalla)) {
                                BarraProgreso(
                                    progreso = completados / total.toFloat(),
                                    degradado = terminado,
                                    descripcion = "$completados de ${g.pasos.size} pasos completados"
                                )
                                Spacer(Modifier.height(espacio.ocho))
                                FlowRow(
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
                                        "$completados de ${g.pasos.size} pasos completados",
                                        style = tipos.nota.copy(color = colores.textoSecundario)
                                    )
                                }
                            }
                        }
                    }

                    item(key = "requisitos_guiado") {
                        GrupoLista(
                            encabezado = "Requisitos",
                            pie = "Archivos iniciales: ${g.archivosIniciales.keys.joinToString(", ")}"
                        ) {
                            g.requisitos.forEachIndexed { indice, requisito ->
                                Celda(
                                    titulo = requisito,
                                    icono = { IconoRedact(Icons.Rounded.Check, colores.acento, 18.dp) },
                                    separador = indice < g.requisitos.lastIndex
                                )
                            }
                        }
                    }

                    item(key = "resultado_esperado") {
                        GrupoLista(encabezado = "Resultado esperado") {
                            Celda(
                                titulo = g.resultadoEsperado,
                                separador = false
                            )
                        }
                    }

                    item(key = "titulo_pasos") {
                        val encabezado = if (tipos.encabezadoSeccionEnMayusculas) "PASOS" else "Pasos"
                        BasicText(
                            encabezado,
                            modifier = Modifier
                                .padding(horizontal = espacio.margenPantalla + espacio.dieciseis)
                                .semantics { heading() },
                            style = tipos.encabezadoSeccion.copy(color = colores.textoSecundario)
                        )
                    }

                    items(g.pasos.size, key = { "paso_$it" }) { i ->
                        val paso = g.pasos[i]
                        val completado = (proyecto?.pasoActual ?: 0) > i
                        val resultado = resultados[i]
                        val abierto = expandido == i
                        val entrada = if (movimiento.animaciones) {
                            expandVertically(movimiento.estandar()) + fadeIn(movimiento.estandar())
                        } else {
                            EnterTransition.None
                        }
                        val salida = if (movimiento.animaciones) {
                            shrinkVertically(movimiento.estandar()) + fadeOut(movimiento.estandar())
                        } else {
                            ExitTransition.None
                        }
                        TarjetaPaso(
                            indice = i,
                            paso = paso,
                            completado = completado,
                            abierto = abierto,
                            resultado = resultado,
                            proyectoId = proyecto?.id,
                            verificandoEste = verificando == i,
                            verificandoAlguno = verificando != null,
                            apilarAcciones = apilarAccionesPaso,
                            entrada = entrada,
                            salida = salida,
                            alAlternar = { expandido = if (abierto) -1 else i },
                            alAbrirArchivo = alAbrirArchivo,
                            alVerificar = { vm.verificar(i) }
                        )
                    }
                }
            }
        }

        ContenedorAvisos(avisos)
    }
}

@Composable
private fun TarjetaPaso(
    indice: Int,
    paso: PasoProyecto,
    completado: Boolean,
    abierto: Boolean,
    resultado: ResultadoPaso?,
    proyectoId: Long?,
    verificandoEste: Boolean,
    verificandoAlguno: Boolean,
    apilarAcciones: Boolean,
    entrada: EnterTransition,
    salida: ExitTransition,
    alAlternar: () -> Unit,
    alAbrirArchivo: (Long, String) -> Unit,
    alVerificar: () -> Unit
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos

    Tarjeta(
        Modifier.padding(horizontal = espacio.margenPantalla)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .pulsable(alPulsar = alAlternar, formaFoco = Redact.formas.celda),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(espacio.doce)
        ) {
            IconoRedact(
                icono = if (completado) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                color = if (completado) colores.exito else colores.textoSecundario,
                tamano = 20.dp
            )
            BasicText(
                "${indice + 1}. ${paso.titulo}",
                modifier = Modifier.weight(1f),
                style = tipos.destacado.copy(color = colores.texto)
            )
            IconoRedact(
                icono = if (abierto) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                color = colores.iconoTenue,
                tamano = 20.dp
            )
        }

        AnimatedVisibility(visible = abierto, enter = entrada, exit = salida) {
            Column(
                Modifier.padding(top = espacio.doce),
                verticalArrangement = Arrangement.spacedBy(espacio.doce)
            ) {
                BasicText(
                    paso.explicacion,
                    style = tipos.cuerpo.copy(color = colores.texto)
                )
                Column(verticalArrangement = Arrangement.spacedBy(espacio.cuatro)) {
                    BasicText(
                        "Objetivo",
                        style = tipos.encabezadoSeccion.copy(color = colores.acento)
                    )
                    BasicText(
                        paso.objetivo,
                        style = tipos.cuerpo.copy(color = colores.texto)
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(espacio.ocho)) {
                    BasicText(
                        "Pruebas de este paso",
                        style = tipos.encabezadoSeccion.copy(color = colores.textoSecundario)
                    )
                    paso.verificaciones.forEach { v ->
                        val r = resultado?.resultados?.firstOrNull { it.verificacion == v }
                        val (iconoVerif, colorVerif) = when (r?.aprobada) {
                            true -> Icons.Rounded.CheckCircle to colores.exito
                            false -> Icons.Rounded.Cancel to colores.error
                            null -> Icons.Rounded.RadioButtonUnchecked to colores.textoSecundario
                        }
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(espacio.ocho)
                        ) {
                            IconoRedact(iconoVerif, colorVerif, 18.dp, Modifier.padding(top = 2.dp))
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                BasicText(
                                    "${v.descripcion} (${v.archivo})",
                                    style = tipos.subtitulo.copy(color = colores.texto)
                                )
                                r?.takeIf { !it.aprobada }?.let { fallo ->
                                    BasicText(
                                        fallo.detalle,
                                        style = tipos.nota.copy(color = colores.error)
                                    )
                                }
                            }
                        }
                    }
                }

                var mostrarPista by remember(indice) { mutableStateOf(false) }
                if (paso.pista.isNotBlank()) {
                    if (mostrarPista) {
                        BloqueCodigoPista(paso.pista)
                    } else {
                        Boton(
                            texto = "Ver pista",
                            alPulsar = { mostrarPista = true },
                            estilo = EstiloBoton.Tintado,
                            tamano = TamanoBoton.Pequeno,
                            icono = Icons.Rounded.Lightbulb
                        )
                    }
                }

                if (proyectoId != null) {
                    val abrir: () -> Unit = { alAbrirArchivo(proyectoId, paso.verificaciones.first().archivo) }
                    if (apilarAcciones) {
                        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(espacio.ocho)) {
                            Boton(
                                texto = "Abrir código",
                                alPulsar = abrir,
                                modifier = Modifier.fillMaxWidth(),
                                estilo = EstiloBoton.Secundario,
                                tamano = TamanoBoton.Mediano,
                                icono = Icons.Rounded.Code
                            )
                            Boton(
                                texto = "Verificar",
                                alPulsar = alVerificar,
                                modifier = Modifier.fillMaxWidth(),
                                estilo = EstiloBoton.Principal,
                                tamano = TamanoBoton.Mediano,
                                habilitado = !verificandoAlguno,
                                cargando = verificandoEste
                            )
                        }
                    } else {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(espacio.ocho)
                        ) {
                            Boton(
                                texto = "Abrir código",
                                alPulsar = abrir,
                                estilo = EstiloBoton.Secundario,
                                tamano = TamanoBoton.Mediano,
                                icono = Icons.Rounded.Code
                            )
                            Boton(
                                texto = "Verificar",
                                alPulsar = alVerificar,
                                modifier = Modifier.weight(1f),
                                estilo = EstiloBoton.Principal,
                                tamano = TamanoBoton.Mediano,
                                habilitado = !verificandoAlguno,
                                cargando = verificandoEste
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BloqueCodigoPista(codigo: String) {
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
