package pe.redactcode.aplicacion.funcionalidades.practica

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.componentes.AndamioRedact
import pe.redactcode.aplicacion.base.diseno.componentes.BarraNavegacion
import pe.redactcode.aplicacion.base.diseno.componentes.Boton
import pe.redactcode.aplicacion.base.diseno.componentes.BotonIcono
import pe.redactcode.aplicacion.base.diseno.componentes.Celda
import pe.redactcode.aplicacion.base.diseno.componentes.ContenedorAvisos
import pe.redactcode.aplicacion.base.diseno.componentes.ControlSegmentado
import pe.redactcode.aplicacion.base.diseno.componentes.EstiloBoton
import pe.redactcode.aplicacion.base.diseno.componentes.Etiqueta
import pe.redactcode.aplicacion.base.diseno.componentes.GrupoLista
import pe.redactcode.aplicacion.base.diseno.componentes.IconoRedact
import pe.redactcode.aplicacion.base.diseno.componentes.IndicadorCarga
import pe.redactcode.aplicacion.base.diseno.componentes.TamanoBoton
import pe.redactcode.aplicacion.base.diseno.componentes.Tarjeta
import pe.redactcode.aplicacion.base.diseno.componentes.TipoAviso
import pe.redactcode.aplicacion.base.diseno.componentes.rememberEstadoAvisos
import pe.redactcode.aplicacion.base.diseno.componentes.rememberEstadoBarraNavegacion
import pe.redactcode.aplicacion.funcionalidades.editor.BarraSimbolos
import pe.redactcode.aplicacion.funcionalidades.editor.VistaEditor
import pe.redactcode.aplicacion.funcionalidades.editor.rememberControladorEditores
import pe.redactcode.aplicacion.funcionalidades.proyectos.InsigniaLenguaje
import pe.redactcode.nucleo.retos.ComparadorValores
import java.text.DateFormat
import java.util.Date

@Composable
fun PantallaReto(alVolver: () -> Unit, vm: RetoViewModel = hiltViewModel()) {
    val reto by vm.reto.collectAsStateWithLifecycle()
    val resultado by vm.resultado.collectAsStateWithLifecycle()
    val evaluando by vm.evaluando.collectAsStateWithLifecycle()
    val intentos by vm.intentos.collectAsStateWithLifecycle()
    val preferencias by vm.preferencias.collectAsStateWithLifecycle()
    val controlador = rememberControladorEditores()
    val avisos = rememberEstadoAvisos()
    val estadoNav = rememberEstadoBarraNavegacion()

    var pestana by rememberSaveable { mutableIntStateOf(0) }
    var pistasVisibles by rememberSaveable { mutableIntStateOf(0) }
    var reinicio by rememberSaveable { mutableIntStateOf(0) }

    val r = reto
    if (r == null) {
        AndamioRedact(
            barraSuperior = {
                BarraNavegacion(
                    titulo = "Reto",
                    tituloGrande = false,
                    tituloAnterior = "Práctica",
                    alVolver = alVolver,
                    estado = estadoNav
                )
            }
        ) { relleno ->
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(relleno),
                contentAlignment = Alignment.Center
            ) {
                IndicadorCarga(descripcion = "Cargando reto")
            }
        }
        return
    }

    val d = r.definicion
    val inicial = remember(d.id, reinicio) {
        if (reinicio == 0) r.entidad.codigoGuardado ?: d.codigoInicial else d.codigoInicial
    }
    LaunchedEffect(inicial, reinicio) { vm.codigoActual = inicial }
    controlador.alCambiarTexto = { _, texto -> vm.codigoActual = texto }

    LaunchedEffect(resultado) {
        val res = resultado
        if (res != null) {
            pestana = 2
            when {
                res.todosAprobados -> {
                    avisos.limpiar()
                    avisos.mostrar("¡Reto superado!", TipoAviso.Exito)
                }
                res.errorGeneral != null -> {
                    avisos.limpiar()
                    avisos.mostrar("No se pudo evaluar el código", TipoAviso.Error)
                }
            }
        }
    }

    DisposableEffect(Unit) { onDispose { vm.guardarBorrador() } }

    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val direccion = LocalLayoutDirection.current

    Box(Modifier.fillMaxSize()) {
        AndamioRedact(
            barraSuperior = {
                BarraNavegacion(
                    titulo = d.titulo,
                    tituloGrande = false,
                    tituloAnterior = "Práctica",
                    alVolver = {
                        vm.guardarBorrador()
                        alVolver()
                    },
                    estado = estadoNav,
                    acciones = {
                        BotonIcono(
                            icono = Icons.Rounded.RestartAlt,
                            descripcion = "Restablecer código inicial",
                            alPulsar = {
                                reinicio++
                                vm.codigoActual = d.codigoInicial
                                controlador.cerrar("reto:${d.id}:${reinicio - 1}")
                                avisos.limpiar()
                                avisos.mostrar("Código restablecido", TipoAviso.Informativo)
                            }
                        )
                    }
                )
            }
        ) { relleno ->
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(
                        start = relleno.calculateStartPadding(direccion),
                        top = relleno.calculateTopPadding(),
                        end = relleno.calculateEndPadding(direccion)
                    )
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = espacio.margenPantalla,
                            vertical = espacio.ocho
                        )
                ) {
                    ControlSegmentado(
                        opciones = listOf("Enunciado", "Código", "Resultado"),
                        seleccionada = pestana,
                        alSeleccionar = { pestana = it }
                    )
                }

                when (pestana) {
                    0 -> {
                        val ocultas = d.pruebas.count { it.oculto }
                        val visibles = d.pruebas.filterNot { it.oculto }
                        LazyColumn(
                            Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .nestedScroll(estadoNav.conexionDesplazamiento),
                            contentPadding = PaddingValues(
                                top = espacio.ocho,
                                bottom = relleno.calculateBottomPadding() + espacio.treintaYDos
                            ),
                            verticalArrangement = Arrangement.spacedBy(espacio.dieciseis)
                        ) {
                            item(key = "resumen_reto") {
                                Tarjeta(Modifier.padding(horizontal = espacio.margenPantalla)) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(espacio.ocho),
                                        verticalArrangement = Arrangement.spacedBy(espacio.ocho),
                                        itemVerticalAlignment = Alignment.CenterVertically
                                    ) {
                                        InsigniaLenguaje(d.lenguaje)
                                        Etiqueta(d.categoria.nombreVisible)
                                        Etiqueta(d.dificultad.nombreVisible)
                                        if (r.entidad.resuelto) {
                                            Etiqueta(
                                                texto = "Resuelto",
                                                activa = true,
                                                icono = Icons.Rounded.CheckCircle
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(espacio.doce))
                                    BasicText(
                                        d.enunciado,
                                        style = tipos.cuerpo.copy(color = colores.texto)
                                    )
                                }
                            }

                            if (visibles.isNotEmpty() || ocultas > 0) {
                                item(key = "ejemplos_reto") {
                                    GrupoLista(
                                        encabezado = "Ejemplos",
                                        pie = if (ocultas > 0) "Además hay $ocultas prueba(s) oculta(s)." else null
                                    ) {
                                        Column(
                                            Modifier
                                                .fillMaxWidth()
                                                .padding(espacio.dieciseis),
                                            verticalArrangement = Arrangement.spacedBy(espacio.ocho)
                                        ) {
                                            visibles.forEach { caso ->
                                                BloqueCodigoReto(
                                                    "${d.funcion}(${ComparadorValores.formatearEntrada(caso.entrada)}) → ${ComparadorValores.formatear(caso.esperado)}"
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (d.pistas.isNotEmpty()) {
                                item(key = "pistas_reto") {
                                    GrupoLista(encabezado = "Pistas") {
                                        val reveladas = d.pistas.take(pistasVisibles)
                                        val hayBotonPista = pistasVisibles < d.pistas.size
                                        reveladas.forEachIndexed { indice, pista ->
                                            Celda(
                                                titulo = "${indice + 1}. $pista",
                                                separador = indice < reveladas.lastIndex || hayBotonPista
                                            )
                                        }
                                        if (hayBotonPista) {
                                            Box(
                                                Modifier
                                                    .fillMaxWidth()
                                                    .padding(espacio.dieciseis)
                                            ) {
                                                Boton(
                                                    texto = "Ver pista ${pistasVisibles + 1}",
                                                    alPulsar = { pistasVisibles++ },
                                                    estilo = EstiloBoton.Tintado,
                                                    tamano = TamanoBoton.Pequeno,
                                                    icono = Icons.Rounded.Lightbulb
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (intentos.isNotEmpty()) {
                                item(key = "intentos_reto") {
                                    val recientes = intentos.take(5)
                                    val formatoFecha = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
                                    GrupoLista(encabezado = "Tus intentos") {
                                        recientes.forEachIndexed { indice, intento ->
                                            val icono = if (intento.aprobado) Icons.Rounded.CheckCircle else Icons.Rounded.Cancel
                                            val color = if (intento.aprobado) colores.exito else colores.error
                                            Celda(
                                                titulo = "${intento.aprobados}/${intento.total} pruebas · ${intento.puntaje}%",
                                                subtitulo = formatoFecha.format(Date(intento.fecha)),
                                                icono = { IconoRedact(icono, color, 20.dp) },
                                                valor = if (intento.aprobado) "Aprobado" else "Fallido",
                                                separador = indice < recientes.lastIndex
                                            )
                                        }
                                    }
                                }
                            }

                            item(key = "ir_al_codigo") {
                                Box(Modifier.padding(horizontal = espacio.margenPantalla)) {
                                    Boton(
                                        texto = "Ir al código",
                                        alPulsar = { pestana = 1 },
                                        modifier = Modifier.fillMaxWidth(),
                                        estilo = EstiloBoton.Principal,
                                        tamano = TamanoBoton.Grande
                                    )
                                }
                            }
                        }
                    }

                    1 -> {
                        Column(
                            Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(bottom = relleno.calculateBottomPadding())
                        ) {
                            VistaEditor(
                                controlador = controlador,
                                clave = "reto:${d.id}:$reinicio",
                                textoInicial = inicial,
                                lenguaje = d.lenguaje,
                                preferencias = preferencias,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            )
                            BarraSimbolos(controlador, d.lenguaje)
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .background(colores.celda)
                                    .padding(horizontal = espacio.margenPantalla, vertical = espacio.ocho)
                            ) {
                                Boton(
                                    texto = "Evaluar",
                                    alPulsar = vm::evaluar,
                                    modifier = Modifier.fillMaxWidth(),
                                    estilo = EstiloBoton.Principal,
                                    tamano = TamanoBoton.Grande,
                                    icono = Icons.Rounded.PlayArrow,
                                    habilitado = !evaluando,
                                    cargando = evaluando
                                )
                            }
                        }
                    }

                    else -> {
                        PanelResultadoReto(
                            resultado = resultado,
                            evaluando = evaluando,
                            rellenoInferior = relleno.calculateBottomPadding(),
                            alEvaluar = vm::evaluar,
                            estadoNav = estadoNav,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        )
                    }
                }
            }
        }

        ContenedorAvisos(avisos)
    }
}
