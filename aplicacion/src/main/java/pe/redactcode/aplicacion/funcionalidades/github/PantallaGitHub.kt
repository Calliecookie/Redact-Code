package pe.redactcode.aplicacion.funcionalidades.github

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.aparicion
import pe.redactcode.aplicacion.base.diseno.componentes.Alerta
import pe.redactcode.aplicacion.base.diseno.componentes.AndamioRedact
import pe.redactcode.aplicacion.base.diseno.componentes.BarraNavegacion
import pe.redactcode.aplicacion.base.diseno.componentes.Boton
import pe.redactcode.aplicacion.base.diseno.componentes.BotonAlerta
import pe.redactcode.aplicacion.base.diseno.componentes.BotonIcono
import pe.redactcode.aplicacion.base.diseno.componentes.EstadoVacio
import pe.redactcode.aplicacion.base.diseno.componentes.EstiloBoton
import pe.redactcode.aplicacion.base.diseno.componentes.EstiloBotonAlerta
import pe.redactcode.aplicacion.base.diseno.componentes.Etiqueta
import pe.redactcode.aplicacion.base.diseno.componentes.GrupoLista
import pe.redactcode.aplicacion.base.diseno.componentes.IndicadorCarga
import pe.redactcode.aplicacion.base.diseno.componentes.TamanoBoton
import pe.redactcode.aplicacion.base.diseno.componentes.rememberEstadoBarraNavegacion

@Composable
fun PantallaGitHub(
    alVolver: () -> Unit,
    alAbrirProyecto: (Long) -> Unit,
    vm: GitHubViewModel = hiltViewModel()
) {
    val estado by vm.estado.collectAsStateWithLifecycle()
    var confirmarDesconectar by remember { mutableStateOf(false) }

    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val direccion = LocalLayoutDirection.current
    val estadoNav = rememberEstadoBarraNavegacion()

    Box(Modifier.fillMaxSize()) {
        AndamioRedact(
            barraSuperior = {
                BarraNavegacion(
                    titulo = "GitHub",
                    tituloGrande = false,
                    tituloAnterior = if (estado.repositorio != null) "Repositorios" else "Atrás",
                    alVolver = if (estado.repositorio != null) vm::volverRepositorios else alVolver,
                    estado = estadoNav,
                    acciones = {
                        if (estado.usuario != null) {
                            BotonIcono(
                                icono = Icons.AutoMirrored.Rounded.Logout,
                                descripcion = "Desconectar cuenta",
                                alPulsar = { confirmarDesconectar = true }
                            )
                        }
                    }
                )
            }
        ) { relleno ->
            when {
                estado.usuario == null -> LazyColumn(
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
                    item(key = "estado_github_desconectado") {
                        BasicText(
                            "Sin conectar",
                            modifier = Modifier.padding(horizontal = espacio.margenPantalla),
                            style = tipos.subtitulo.copy(color = colores.textoSecundario)
                        )
                    }
                    estado.error?.let { mensajeError ->
                        item(key = "error_github") {
                            TarjetaEstadoGitHub(mensajeError, esError = true)
                        }
                    }
                    estado.mensaje?.let { mensajeOk ->
                        item(key = "mensaje_github") {
                            TarjetaEstadoGitHub(mensajeOk, esError = false)
                        }
                    }
                    item(key = "conexion_github") {
                        ConexionGitHub(
                            alConectar = vm::conectar,
                            cargando = estado.cargando
                        )
                    }
                }

                estado.repositorio == null -> LazyColumn(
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
                    item(key = "estado_github_conectado") {
                        BasicText(
                            "Conectado como @${estado.usuario}",
                            modifier = Modifier.padding(horizontal = espacio.margenPantalla),
                            style = tipos.subtitulo.copy(color = colores.textoSecundario)
                        )
                    }
                    estado.error?.let { mensajeError ->
                        item(key = "error_github_repos") {
                            TarjetaEstadoGitHub(mensajeError, esError = true)
                        }
                    }
                    estado.mensaje?.let { mensajeOk ->
                        item(key = "mensaje_github_repos") {
                            TarjetaEstadoGitHub(mensajeOk, esError = false)
                        }
                    }
                    if (estado.cargando) {
                        item(key = "cargando_repos") {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(espacio.dieciseis),
                                contentAlignment = Alignment.Center
                            ) {
                                IndicadorCarga(descripcion = "Cargando repositorios")
                            }
                        }
                    }
                    if (estado.repositorios.isEmpty() && !estado.cargando) {
                        item(key = "sin_repositorios") {
                            EstadoVacio(
                                icono = Icons.Rounded.Cloud,
                                titulo = "Sin repositorios",
                                descripcion = "Tu token no tiene acceso a repositorios o tu cuenta aún no tiene ninguno."
                            )
                        }
                    } else if (estado.repositorios.isNotEmpty()) {
                        item(key = "lista_repositorios") {
                            GrupoLista(
                                modifier = Modifier.aparicion(0),
                                encabezado = "Repositorios"
                            ) {
                                estado.repositorios.forEachIndexed { indice, r ->
                                    FilaRepositorio(
                                        repo = r,
                                        separador = indice < estado.repositorios.lastIndex,
                                        alPulsar = { vm.elegirRepositorio(r) }
                                    )
                                }
                            }
                        }
                    }
                }

                else -> {
                    val repoActual = estado.repositorio!!
                    Column(
                        Modifier
                            .fillMaxSize()
                            .padding(
                                start = relleno.calculateStartPadding(direccion),
                                top = relleno.calculateTopPadding(),
                                end = relleno.calculateEndPadding(direccion)
                            )
                    ) {
                        LazyColumn(
                            Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .nestedScroll(estadoNav.conexionDesplazamiento),
                            contentPadding = PaddingValues(
                                top = espacio.ocho,
                                bottom = espacio.dieciseis
                            ),
                            verticalArrangement = Arrangement.spacedBy(espacio.doce)
                        ) {
                            item(key = "cabecera_repo") {
                                Column(
                                    Modifier.padding(horizontal = espacio.margenPantalla),
                                    verticalArrangement = Arrangement.spacedBy(espacio.cuatro)
                                ) {
                                    BasicText(
                                        repoActual.nombreCompleto,
                                        style = tipos.destacado.copy(color = colores.texto)
                                    )
                                    BasicText(
                                        "Conectado como @${estado.usuario}",
                                        style = tipos.nota.copy(color = colores.textoSecundario)
                                    )
                                }
                            }
                            estado.error?.let { mensajeError ->
                                item(key = "error_contenido") {
                                    TarjetaEstadoGitHub(mensajeError, esError = true)
                                }
                            }
                            estado.mensaje?.let { mensajeOk ->
                                item(key = "mensaje_contenido") {
                                    TarjetaEstadoGitHub(mensajeOk, esError = false)
                                }
                            }
                            if (estado.cargando) {
                                item(key = "cargando_contenido") {
                                    Box(
                                        Modifier
                                            .fillMaxWidth()
                                            .padding(espacio.ocho),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        IndicadorCarga(descripcion = "Cargando archivos")
                                    }
                                }
                            }
                            if (estado.ramas.isNotEmpty()) {
                                item(key = "ramas_repo") {
                                    Row(
                                        Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState())
                                            .padding(horizontal = espacio.margenPantalla),
                                        horizontalArrangement = Arrangement.spacedBy(espacio.ocho)
                                    ) {
                                        estado.ramas.forEach { rama ->
                                            Etiqueta(
                                                texto = rama.name,
                                                activa = rama.name == estado.rama,
                                                alPulsar = { vm.elegirRama(rama.name) }
                                            )
                                        }
                                    }
                                }
                            }
                            item(key = "ruta_repo") {
                                BasicText(
                                    "/${estado.ruta}",
                                    modifier = Modifier.padding(horizontal = espacio.margenPantalla),
                                    style = tipos.nota.copy(color = colores.textoSecundario)
                                )
                            }
                            if (estado.ruta.isNotEmpty() || estado.contenido.isNotEmpty()) {
                                item(key = "archivos_repo") {
                                    GrupoLista {
                                        if (estado.ruta.isNotEmpty()) {
                                            FilaEntradaGitHub(
                                                titulo = "..",
                                                esCarpeta = true,
                                                esArchivo = false,
                                                seleccionado = false,
                                                separador = estado.contenido.isNotEmpty(),
                                                alPulsar = { vm.navegar(estado.ruta.substringBeforeLast('/', "")) }
                                            )
                                        }
                                        estado.contenido.forEachIndexed { indice, entrada ->
                                            FilaEntradaGitHub(
                                                titulo = entrada.name,
                                                esCarpeta = entrada.esCarpeta,
                                                esArchivo = entrada.esArchivo,
                                                seleccionado = entrada.path in estado.seleccionados,
                                                separador = indice < estado.contenido.lastIndex,
                                                alPulsar = {
                                                    if (entrada.esCarpeta) vm.navegar(entrada.path)
                                                    else if (entrada.esArchivo) vm.alternar(entrada.path)
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(colores.separador)
                        )
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .background(colores.celda)
                                .padding(
                                    start = espacio.margenPantalla,
                                    end = espacio.margenPantalla,
                                    top = espacio.doce,
                                    bottom = relleno.calculateBottomPadding() + espacio.doce
                                ),
                            verticalArrangement = Arrangement.spacedBy(espacio.ocho)
                        ) {
                            Boton(
                                texto = "Clonar el repositorio completo",
                                alPulsar = { vm.clonar(alAbrirProyecto) },
                                modifier = Modifier.fillMaxWidth(),
                                estilo = EstiloBoton.Principal,
                                tamano = TamanoBoton.Grande,
                                habilitado = !estado.cargando,
                                cargando = estado.cargando
                            )
                            Boton(
                                texto = "Descargar ${estado.seleccionados.size} archivo(s) seleccionados",
                                alPulsar = { vm.descargar(alAbrirProyecto) },
                                modifier = Modifier.fillMaxWidth(),
                                estilo = EstiloBoton.Secundario,
                                tamano = TamanoBoton.Grande,
                                habilitado = estado.seleccionados.isNotEmpty() && !estado.cargando
                            )
                        }
                    }
                }
            }
        }

        if (confirmarDesconectar) {
            Alerta(
                visible = true,
                titulo = "Desconectar cuenta",
                mensaje = "Se eliminará el token de GitHub guardado en este dispositivo. Tus proyectos locales no se borrarán.",
                alCerrar = { confirmarDesconectar = false },
                botones = listOf(
                    BotonAlerta("Cancelar", { confirmarDesconectar = false }),
                    BotonAlerta(
                        "Desconectar",
                        {
                            confirmarDesconectar = false
                            vm.desconectar()
                        },
                        EstiloBotonAlerta.Destructivo
                    )
                )
            )
        }
    }
}
