package pe.redactcode.aplicacion.funcionalidades.proyectos

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pe.redactcode.aplicacion.base.base_datos.ProyectoEntidad
import pe.redactcode.aplicacion.base.diseno.NivelCristal
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.aparicion
import pe.redactcode.aplicacion.base.diseno.componentes.Alerta
import pe.redactcode.aplicacion.base.diseno.componentes.AndamioRedact
import pe.redactcode.aplicacion.base.diseno.componentes.BarraNavegacion
import pe.redactcode.aplicacion.base.diseno.componentes.BotonAlerta
import pe.redactcode.aplicacion.base.diseno.componentes.BotonIcono
import pe.redactcode.aplicacion.base.diseno.componentes.BotonesRedact
import pe.redactcode.aplicacion.base.diseno.cristal
import pe.redactcode.aplicacion.base.diseno.componentes.CampoBusqueda
import pe.redactcode.aplicacion.base.diseno.componentes.ContenedorAvisos
import pe.redactcode.aplicacion.base.diseno.componentes.EncabezadoGrupoLista
import pe.redactcode.aplicacion.base.diseno.componentes.EstadoVacio
import pe.redactcode.aplicacion.base.diseno.componentes.EstiloBoton
import pe.redactcode.aplicacion.base.diseno.componentes.EstiloBotonAlerta
import pe.redactcode.aplicacion.base.diseno.componentes.IconoRedact
import pe.redactcode.aplicacion.base.diseno.componentes.MenuContextual
import pe.redactcode.aplicacion.base.diseno.componentes.OpcionMenuContextual
import pe.redactcode.aplicacion.base.diseno.componentes.TipoAviso
import pe.redactcode.aplicacion.base.diseno.componentes.elementoGrupoLista
import pe.redactcode.aplicacion.base.diseno.componentes.rememberEstadoAvisos
import pe.redactcode.aplicacion.base.diseno.componentes.rememberEstadoBarraNavegacion
import pe.redactcode.aplicacion.base.diseno.componentes.rememberEstadoMenuContextual
import pe.redactcode.aplicacion.base.diseno.rememberEstadoCascada
import pe.redactcode.aplicacion.base.diseno.transicionCompartida
import pe.redactcode.aplicacion.navegacion.LocalRellenoInferiorPestanas

private fun tipoAvisoMensaje(texto: String): TipoAviso = when {
    texto.contains("error", ignoreCase = true) ||
        texto.contains("no se pudo", ignoreCase = true) ||
        texto.contains("supera", ignoreCase = true) ||
        texto.contains("no contiene", ignoreCase = true) ||
        texto.contains("no válido", ignoreCase = true) -> TipoAviso.Error
    texto.contains("Importados") || texto.contains("eliminado") -> TipoAviso.Exito
    else -> TipoAviso.Informativo
}

@Composable
fun PantallaProyectos(alAbrirProyecto: (Long) -> Unit, vm: ProyectosViewModel = hiltViewModel()) {
    val proyectos by vm.proyectos.collectAsStateWithLifecycle()
    val conteoArchivos by vm.conteoArchivos.collectAsStateWithLifecycle()
    val busqueda by vm.textoBusqueda.collectAsStateWithLifecycle()
    val mensaje by vm.mensaje.collectAsStateWithLifecycle()

    val avisos = rememberEstadoAvisos()
    val estadoNav = rememberEstadoBarraNavegacion()
    val estadoMenuBarra = rememberEstadoMenuContextual()
    val rellenoBarraInferior = LocalRellenoInferiorPestanas.current

    var crear by remember { mutableStateOf(false) }
    var renombrar by remember { mutableStateOf<ProyectoEntidad?>(null) }
    var eliminar by remember { mutableStateOf<ProyectoEntidad?>(null) }

    LaunchedEffect(mensaje) {
        mensaje?.let {
            avisos.mostrar(it, tipoAvisoMensaje(it))
            vm.mensaje.value = null
        }
    }

    val selectorZip = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {
        it?.let { uri -> vm.importarZip(uri, alAbrirProyecto) }
    }

    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val movimiento = Redact.movimiento
    val direccion = LocalLayoutDirection.current
    val escalaSistema = LocalDensity.current.fontScale
    val escalaEfectiva = maxOf(escalaSistema, tipos.cuerpo.fontSize.value / 17f)
    val estadoLista = rememberLazyListState()
    val cascada = rememberEstadoCascada(estadoLista)

    Box(Modifier.fillMaxSize()) {
        AndamioRedact(
            barraSuperior = {
                BarraNavegacion(
                    titulo = "Proyectos",
                    estado = estadoNav,
                    acciones = {
                        BotonIcono(
                            icono = Icons.Rounded.Add,
                            descripcion = "Nuevo proyecto",
                            alPulsar = { crear = true }
                        )
                        MenuContextual(
                            opciones = listOf(
                                OpcionMenuContextual(
                                    texto = "Importar proyecto desde ZIP",
                                    icono = Icons.Rounded.Unarchive,
                                    alPulsar = {
                                        selectorZip.launch(
                                            arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream")
                                        )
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
                    },
                    busqueda = {
                        CampoBusqueda(
                            valor = busqueda,
                            alCambiar = vm::buscar,
                            marcador = "Buscar proyectos"
                        )
                    }
                )
            }
        ) { relleno ->
            val paddingLista = PaddingValues(
                start = relleno.calculateStartPadding(direccion),
                top = relleno.calculateTopPadding() + espacio.ocho,
                end = relleno.calculateEndPadding(direccion),
                bottom = relleno.calculateBottomPadding() + rellenoBarraInferior + espacio.veinticuatro
            )

            LazyColumn(
                Modifier
                    .fillMaxSize()
                    .nestedScroll(estadoNav.conexionDesplazamiento),
                state = estadoLista,
                contentPadding = paddingLista
            ) {
                if (proyectos.isEmpty()) {
                    item(key = "estado_vacio") {
                        Box(Modifier.aparicion(0, cascada.activa)) {
                            if (busqueda.isBlank()) {
                                EstadoVacio(
                                    icono = Icons.Rounded.FolderOpen,
                                    titulo = "Sin proyectos",
                                    descripcion = "Crea un proyecto para empezar a programar o importa uno desde un archivo ZIP.",
                                    textoAccion = "Crear proyecto",
                                    estiloAccion = EstiloBoton.Principal,
                                    alPulsarAccion = { crear = true }
                                )
                            } else {
                                EstadoVacio(
                                    icono = Icons.Rounded.SearchOff,
                                    titulo = "Sin coincidencias",
                                    descripcion = "No hay proyectos que coincidan con «${busqueda.trim()}».",
                                    textoAccion = "Limpiar búsqueda",
                                    estiloAccion = EstiloBoton.Tintado,
                                    alPulsarAccion = { vm.buscar("") }
                                )
                            }
                        }
                    }
                } else {
                    val encabezado = if (busqueda.isBlank()) {
                        "${proyectos.size} en este dispositivo"
                    } else {
                        "${proyectos.size} ${if (proyectos.size == 1) "coincidencia" else "coincidencias"}"
                    }
                    item(key = "encabezado_proyectos") {
                        EncabezadoGrupoLista(
                            encabezado = encabezado,
                            modifier = Modifier.aparicion(0, cascada.activa)
                        )
                    }
                    itemsIndexed(proyectos, key = { _, proyecto -> proyecto.id }) { indice, proyecto ->
                        val ultimo = indice == proyectos.lastIndex
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .animateItem(
                                    fadeInSpec = if (movimiento.animaciones) movimiento.estandar() else null,
                                    placementSpec = if (movimiento.animaciones) movimiento.suave() else null,
                                    fadeOutSpec = if (movimiento.animaciones) movimiento.estandar() else null
                                )
                                .aparicion(indice, cascada.activa)
                                .elementoGrupoLista(
                                    primero = indice == 0,
                                    ultimo = ultimo
                                )
                                .transicionCompartida("proyecto_${proyecto.id}")
                        ) {
                            FilaProyecto(
                                proyecto = proyecto,
                                cantidadArchivos = conteoArchivos[proyecto.id],
                                escalaAlta = escalaEfectiva >= 1.5f,
                                separador = !ultimo,
                                alAbrir = { alAbrirProyecto(proyecto.id) },
                                alRenombrar = { renombrar = proyecto },
                                alEliminar = { eliminar = proyecto }
                            )
                        }
                    }
                }
            }
        }

        ContenedorAvisos(avisos)
    }

    if (crear) {
        Dialog(
            onDismissRequest = { crear = false },
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
        ) {
            HojaNuevoProyecto(
                alCerrar = { crear = false },
                alCrear = { nombre, descripcion, plantilla ->
                    crear = false
                    vm.crear(nombre, descripcion, plantilla, alAbrirProyecto)
                }
            )
        }
    }

    renombrar?.let { proyecto ->
        Dialog(
            onDismissRequest = { renombrar = null },
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
        ) {
            HojaRenombrarProyecto(
                nombreActual = proyecto.nombre,
                alCerrar = { renombrar = null },
                alRenombrar = { nuevoNombre ->
                    vm.renombrar(proyecto, nuevoNombre)
                    renombrar = null
                }
            )
        }
    }

    eliminar?.let { proyecto ->
        Dialog(
            onDismissRequest = { eliminar = null },
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
        ) {
            Alerta(
                visible = true,
                titulo = "Eliminar proyecto",
                mensaje = "Se eliminarán «${proyecto.nombre}» y todos sus archivos de este dispositivo. Esta acción no se puede deshacer.",
                alCerrar = { eliminar = null },
                botones = listOf(
                    BotonAlerta("Cancelar", { eliminar = null }),
                    BotonAlerta(
                        "Eliminar",
                        {
                            vm.eliminar(proyecto)
                            eliminar = null
                        },
                        EstiloBotonAlerta.Destructivo
                    )
                )
            )
        }
    }
}
