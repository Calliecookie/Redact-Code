package pe.redactcode.aplicacion.funcionalidades.github

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Error
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import pe.redactcode.aplicacion.base.diseno.componentes.CampoTexto
import pe.redactcode.aplicacion.base.diseno.componentes.EstadoVacio
import pe.redactcode.aplicacion.base.diseno.componentes.EstiloBoton
import pe.redactcode.aplicacion.base.diseno.componentes.IconoRedact
import pe.redactcode.aplicacion.base.diseno.componentes.TamanoBoton
import pe.redactcode.aplicacion.base.diseno.componentes.Tarjeta
import pe.redactcode.aplicacion.base.diseno.componentes.rememberEstadoBarraNavegacion

@Composable
fun PantallaPublicarGitHub(
    alVolver: () -> Unit,
    alConectar: () -> Unit,
    vm: PublicarGitHubViewModel = hiltViewModel()
) {
    val repo by vm.repositorio.collectAsStateWithLifecycle()
    val rama by vm.rama.collectAsStateWithLifecycle()
    val mensaje by vm.mensajeCommit.collectAsStateWithLifecycle()
    val estado by vm.estado.collectAsStateWithLifecycle()
    val publicando by vm.publicando.collectAsStateWithLifecycle()
    val conectado by vm.conectado.collectAsStateWithLifecycle()

    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val direccion = LocalLayoutDirection.current
    val estadoNav = rememberEstadoBarraNavegacion()

    AndamioRedact(
        barraSuperior = {
            BarraNavegacion(
                titulo = "Publicar en GitHub",
                tituloGrande = false,
                tituloAnterior = "Editor",
                alVolver = alVolver,
                estado = estadoNav
            )
        }
    ) { relleno ->
        if (!conectado) {
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(relleno),
                contentAlignment = Alignment.Center
            ) {
                EstadoVacio(
                    icono = Icons.Rounded.CloudOff,
                    titulo = "Cuenta sin conectar",
                    descripcion = "Primero conecta tu cuenta de GitHub.",
                    textoAccion = "Conectar cuenta",
                    estiloAccion = EstiloBoton.Principal,
                    alPulsarAccion = alConectar
                )
            }
        } else {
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
                item(key = "ruta_publicar") {
                    BasicText(
                        vm.ruta,
                        modifier = Modifier.padding(horizontal = espacio.margenPantalla),
                        style = tipos.subtitulo.copy(color = colores.textoSecundario)
                    )
                }

                item(key = "aviso_publicar") {
                    Tarjeta(Modifier.padding(horizontal = espacio.margenPantalla)) {
                        BasicText(
                            "Se creará un commit que agrega o actualiza este archivo en la ruta indicada del repositorio.",
                            style = tipos.subtitulo.copy(color = colores.textoSecundario)
                        )
                    }
                }

                item(key = "repo_publicar") {
                    CampoTexto(
                        valor = repo,
                        alCambiar = { vm.repositorio.value = it },
                        modifier = Modifier.padding(horizontal = espacio.margenPantalla),
                        etiqueta = "Repositorio (usuario/repositorio)",
                        marcador = "usuario/mi-proyecto"
                    )
                }

                item(key = "rama_publicar") {
                    CampoTexto(
                        valor = rama,
                        alCambiar = { vm.rama.value = it },
                        modifier = Modifier.padding(horizontal = espacio.margenPantalla),
                        etiqueta = "Rama",
                        marcador = "main"
                    )
                }

                item(key = "mensaje_publicar") {
                    CampoTexto(
                        valor = mensaje,
                        alCambiar = { vm.mensajeCommit.value = it },
                        modifier = Modifier.padding(horizontal = espacio.margenPantalla),
                        etiqueta = "Mensaje del commit",
                        multilinea = true
                    )
                }

                item(key = "boton_publicar") {
                    Box(Modifier.padding(horizontal = espacio.margenPantalla)) {
                        Boton(
                            texto = if (publicando) "Publicando…" else "Crear commit",
                            alPulsar = vm::publicar,
                            modifier = Modifier.fillMaxWidth(),
                            estilo = EstiloBoton.Principal,
                            tamano = TamanoBoton.Grande,
                            habilitado = !publicando && repo.contains('/') && rama.isNotBlank() && mensaje.isNotBlank(),
                            cargando = publicando
                        )
                    }
                }

                estado?.let { resultado ->
                    item(key = "resultado_publicar") {
                        val esError = resultado.startsWith("Error")
                        Tarjeta(Modifier.padding(horizontal = espacio.margenPantalla)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(espacio.ocho)
                            ) {
                                IconoRedact(
                                    if (esError) Icons.Rounded.Error else Icons.Rounded.CheckCircle,
                                    if (esError) colores.error else colores.exito,
                                    20.dp
                                )
                                BasicText(
                                    resultado,
                                    style = tipos.subtitulo.copy(color = if (esError) colores.error else colores.exito)
                                )
                            }
                        }
                    }
                }

                item(key = "volver_editor_publicar") {
                    Box(Modifier.padding(horizontal = espacio.margenPantalla)) {
                        Boton(
                            texto = "Volver al editor",
                            alPulsar = alVolver,
                            modifier = Modifier.fillMaxWidth(),
                            estilo = EstiloBoton.Texto
                        )
                    }
                }
            }
        }
    }
}
