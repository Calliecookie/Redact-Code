package pe.redactcode.aplicacion.funcionalidades.fragmentos

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.componentes.AndamioRedact
import pe.redactcode.aplicacion.base.diseno.componentes.BarraNavegacion
import pe.redactcode.aplicacion.base.diseno.componentes.Boton
import pe.redactcode.aplicacion.base.diseno.componentes.EstadoVacio
import pe.redactcode.aplicacion.base.diseno.componentes.EstiloBoton
import pe.redactcode.aplicacion.base.diseno.componentes.Etiqueta
import pe.redactcode.aplicacion.base.diseno.componentes.IndicadorCarga
import pe.redactcode.aplicacion.base.diseno.componentes.TamanoBoton
import pe.redactcode.aplicacion.base.diseno.componentes.Tarjeta
import pe.redactcode.aplicacion.base.diseno.componentes.rememberEstadoBarraNavegacion
import pe.redactcode.aplicacion.funcionalidades.proyectos.InsigniaLenguaje
import pe.redactcode.nucleo.modelo.Lenguaje

@Composable
fun PantallaRepaso(alVolver: () -> Unit, vm: RepasoViewModel = hiltViewModel()) {
    val pendientes by vm.pendientes.collectAsStateWithLifecycle()
    val mostrar by vm.mostrarRespuesta.collectAsStateWithLifecycle()
    val completados by vm.completados.collectAsStateWithLifecycle()

    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val direccion = LocalLayoutDirection.current
    val estadoNav = rememberEstadoBarraNavegacion()

    AndamioRedact(
        barraSuperior = {
            BarraNavegacion(
                titulo = "Repaso",
                tituloGrande = false,
                tituloAnterior = "Fragmentos",
                alVolver = alVolver,
                estado = estadoNav
            )
        }
    ) { relleno ->
        val lista = pendientes
        when {
            lista == null -> Box(
                Modifier
                    .fillMaxSize()
                    .padding(relleno),
                contentAlignment = Alignment.Center
            ) {
                IndicadorCarga(descripcion = "Cargando repasos")
            }
            lista.isEmpty() -> Box(
                Modifier
                    .fillMaxSize()
                    .padding(relleno),
                contentAlignment = Alignment.Center
            ) {
                EstadoVacio(
                    icono = Icons.Rounded.TaskAlt,
                    titulo = "¡Repaso al día!",
                    descripcion = "No hay más fragmentos pendientes por hoy.",
                    textoAccion = "Volver",
                    estiloAccion = EstiloBoton.Principal,
                    alPulsarAccion = alVolver
                )
            }
            else -> {
                val f = lista.first()
                val lenguaje = Lenguaje.desdeClave(f.fragmento.lenguaje)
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
                    verticalArrangement = Arrangement.spacedBy(espacio.dieciseis)
                ) {
                    item(key = "progreso_repaso") {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = espacio.margenPantalla),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BasicText(
                                "$completados completados en esta sesión",
                                style = tipos.subtitulo.copy(color = colores.textoSecundario)
                            )
                            Etiqueta("${lista.size} pendiente(s)")
                        }
                    }

                    item(key = "tarjeta_repaso") {
                        Tarjeta(Modifier.padding(horizontal = espacio.margenPantalla)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                InsigniaLenguaje(lenguaje)
                                Spacer(Modifier.width(espacio.doce))
                                BasicText(
                                    f.fragmento.titulo,
                                    modifier = Modifier.weight(1f).semantics { heading() },
                                    style = tipos.titulo3.copy(color = colores.texto)
                                )
                            }
                            if (f.fragmento.descripcion.isNotBlank()) {
                                Spacer(Modifier.height(espacio.doce))
                                BasicText(
                                    f.fragmento.descripcion,
                                    style = tipos.cuerpo.copy(color = colores.texto)
                                )
                            }
                            Spacer(Modifier.height(espacio.doce))
                            BasicText(
                                "Intenta recordar el código antes de mostrarlo.",
                                style = tipos.subtitulo.copy(color = colores.textoSecundario)
                            )
                        }
                    }

                    if (!mostrar) {
                        item(key = "mostrar_codigo_repaso") {
                            Box(Modifier.padding(horizontal = espacio.margenPantalla)) {
                                Boton(
                                    texto = "Mostrar código",
                                    alPulsar = { vm.mostrarRespuesta.value = true },
                                    modifier = Modifier.fillMaxWidth(),
                                    estilo = EstiloBoton.Principal,
                                    tamano = TamanoBoton.Grande
                                )
                            }
                        }
                    } else {
                        item(key = "codigo_repaso") {
                            Box(Modifier.padding(horizontal = espacio.margenPantalla)) {
                                BloqueCodigoRepaso(f.fragmento.codigo)
                            }
                        }

                        item(key = "calificacion_repaso") {
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = espacio.margenPantalla),
                                verticalArrangement = Arrangement.spacedBy(espacio.ocho)
                            ) {
                                BasicText(
                                    "¿Qué tan bien lo recordaste?",
                                    style = tipos.destacado.copy(color = colores.texto)
                                )
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(espacio.ocho)
                                ) {
                                    Boton(
                                        texto = "Olvidé",
                                        alPulsar = { vm.calificar(f.fragmento.id, 1) },
                                        modifier = Modifier.weight(1f),
                                        estilo = EstiloBoton.Destructivo
                                    )
                                    Boton(
                                        texto = "Difícil",
                                        alPulsar = { vm.calificar(f.fragmento.id, 3) },
                                        modifier = Modifier.weight(1f),
                                        estilo = EstiloBoton.Secundario
                                    )
                                }
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(espacio.ocho)
                                ) {
                                    Boton(
                                        texto = "Bien",
                                        alPulsar = { vm.calificar(f.fragmento.id, 4) },
                                        modifier = Modifier.weight(1f),
                                        estilo = EstiloBoton.Tintado
                                    )
                                    Boton(
                                        texto = "Fácil",
                                        alPulsar = { vm.calificar(f.fragmento.id, 5) },
                                        modifier = Modifier.weight(1f),
                                        estilo = EstiloBoton.Principal
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BloqueCodigoRepaso(codigo: String) {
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
