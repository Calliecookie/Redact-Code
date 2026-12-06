package pe.redactcode.aplicacion.funcionalidades.espacio.control

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.componentes.Alerta
import pe.redactcode.aplicacion.base.diseno.componentes.Boton
import pe.redactcode.aplicacion.base.diseno.componentes.BotonAlerta
import pe.redactcode.aplicacion.base.diseno.componentes.CampoTexto
import pe.redactcode.aplicacion.base.diseno.componentes.Celda
import pe.redactcode.aplicacion.base.diseno.componentes.EstadoVacio
import pe.redactcode.aplicacion.base.diseno.componentes.EstiloBoton
import pe.redactcode.aplicacion.base.diseno.componentes.EstiloBotonAlerta
import pe.redactcode.aplicacion.base.diseno.componentes.FinalCelda
import pe.redactcode.aplicacion.base.diseno.componentes.GrupoLista
import pe.redactcode.aplicacion.base.diseno.componentes.IconoEnCuadro
import pe.redactcode.aplicacion.base.diseno.componentes.IndicadorCarga
import pe.redactcode.aplicacion.base.diseno.componentes.MenuContextual
import pe.redactcode.aplicacion.base.diseno.componentes.OpcionMenuContextual
import pe.redactcode.aplicacion.base.diseno.componentes.TamanoBoton
import pe.redactcode.aplicacion.base.diseno.componentes.rememberEstadoMenuContextual
import pe.redactcode.aplicacion.funcionalidades.espacio.BotonIcono
import pe.redactcode.aplicacion.funcionalidades.espacio.EncabezadoPanel
import pe.redactcode.nucleo.control.EstadoCambio
import java.text.DateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PanelControl(
    vm: ControlCodigoViewModel,
    publicarConfirmado: Boolean,
    alAbrirArchivo: (String) -> Unit,
    alConectarGitHub: () -> Unit,
    alGuardarTodo: () -> Unit,
    modifier: Modifier = Modifier
) {
    val estado by vm.estado.collectAsStateWithLifecycle()
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    var mensaje by remember { mutableStateOf("") }
    val seleccion = remember { mutableStateMapOf<String, Boolean>() }
    var dialogoRama by remember { mutableStateOf(false) }
    var dialogoVinculo by remember { mutableStateOf(false) }
    var dialogoPublicar by remember { mutableStateOf(false) }
    var ramaAEliminar by remember { mutableStateOf<String?>(null) }
    var rutaADescartar by remember { mutableStateOf<String?>(null) }
    var verHistorialRemoto by remember { mutableStateOf(false) }
    val estadoMenuRamas = rememberEstadoMenuContextual()

    LaunchedEffect(estado.cambios) {
        seleccion.keys.retainAll(estado.cambios.map { it.ruta }.toSet())
    }

    if (!estado.inicializado) {
        Column(modifier.fillMaxSize().background(colores.fondo)) {
            EncabezadoPanel("Control de código")
            EstadoVacio(
                icono = Icons.Rounded.AccountTree,
                titulo = "Sin control de versiones",
                descripcion = "Inicializa este proyecto para ver cambios, confirmar commits, crear ramas y sincronizar con GitHub.",
                textoAccion = "Inicializar",
                alPulsarAccion = vm::inicializar
            )
        }
        return
    }

    val opcionesRamas = remember(estado.ramas, estado.rama) {
        buildList {
            estado.ramas.forEach { r ->
                add(
                    OpcionMenuContextual(
                        texto = r,
                        icono = if (r == estado.rama) Icons.Rounded.Check else null
                    ) {
                        if (r != estado.rama) vm.cambiarRama(r)
                    }
                )
            }
            add(
                OpcionMenuContextual(
                    texto = "Nueva rama",
                    icono = Icons.Rounded.Add,
                    separadorAntes = true
                ) { dialogoRama = true }
            )
            if (estado.ramas.size > 1) {
                add(
                    OpcionMenuContextual(
                        texto = "Eliminar rama",
                        icono = Icons.Rounded.Delete,
                        destructiva = true
                    ) { ramaAEliminar = estado.ramas.firstOrNull { it != estado.rama } }
                )
            }
        }
    }

    val gruposCambios = remember(estado.cambios) {
        val porEstado = estado.cambios.groupBy { it.estado }
        listOf(
            EstadoCambio.MODIFICADO to "Modificados",
            EstadoCambio.AGREGADO to "Nuevos",
            EstadoCambio.ELIMINADO to "Eliminados"
        ).mapNotNull { (tipo, titulo) ->
            porEstado[tipo]?.takeIf { it.isNotEmpty() }?.let { titulo to it }
        }
    }

    Column(modifier.fillMaxSize().background(colores.fondo).verticalScroll(rememberScrollState())) {
        EncabezadoPanel("Control de código") {
            BotonIcono(Icons.Rounded.Refresh, "Actualizar", { alGuardarTodo(); vm.refrescar() })
        }

        estado.ocupado?.let { tarea ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = espacio.margenPantalla, vertical = espacio.cuatro),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(espacio.ocho)
            ) {
                IndicadorCarga()
                BasicText("$tarea…", style = tipos.nota.copy(color = colores.textoSecundario))
            }
        }

        GrupoLista(encabezado = "Rama") {
            MenuContextual(
                opciones = opcionesRamas,
                estado = estadoMenuRamas,
                alPulsar = { estadoMenuRamas.abrir() }
            ) {
                Celda(
                    titulo = estado.rama,
                    subtitulo = "${estado.ramas.size} rama(s)",
                    icono = { IconoEnCuadro(Icons.Rounded.AccountTree, colores.acento) },
                    final = FinalCelda.Chevron,
                    separador = false
                )
            }
        }

        Spacer(Modifier.height(espacio.ocho))

        EncabezadoPanel("Cambios (${estado.cambios.size})") {
            if (estado.cambios.isNotEmpty()) {
                Boton(
                    texto = "Seleccionar todo",
                    alPulsar = {
                        val todos = estado.cambios.all { seleccion[it.ruta] == true }
                        estado.cambios.forEach { seleccion[it.ruta] = !todos }
                    },
                    estilo = EstiloBoton.Texto,
                    tamano = TamanoBoton.Pequeno
                )
            }
        }

        if (estado.cambios.isEmpty()) {
            BasicText(
                "No hay cambios sin confirmar.",
                style = tipos.subtitulo.copy(color = colores.textoSecundario),
                modifier = Modifier.padding(horizontal = espacio.margenPantalla, vertical = espacio.cuatro)
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(espacio.ocho)) {
                gruposCambios.forEach { (tituloGrupo, cambiosGrupo) ->
                    GrupoLista(encabezado = "$tituloGrupo (${cambiosGrupo.size})") {
                        cambiosGrupo.forEachIndexed { indice, cambio ->
                            FilaCambio(
                                cambio = cambio,
                                marcado = seleccion[cambio.ruta] == true,
                                alMarcar = { seleccion[cambio.ruta] = it },
                                alVer = { vm.verDiferencia(cambio.ruta) },
                                alSolicitarDescarte = { rutaADescartar = cambio.ruta },
                                separador = indice < cambiosGrupo.lastIndex
                            )
                        }
                    }
                }
            }
        }

        Column(
            Modifier.padding(horizontal = espacio.margenPantalla, vertical = espacio.doce),
            verticalArrangement = Arrangement.spacedBy(espacio.ocho)
        ) {
            CampoTexto(
                valor = mensaje,
                alCambiar = { mensaje = it },
                marcador = "Mensaje del commit",
                multilinea = true
            )
            val rutas = seleccion.filterValues { it }.keys
            Boton(
                texto = if (rutas.isEmpty()) "Confirmar todo" else "Confirmar ${rutas.size} seleccionado(s)",
                alPulsar = {
                    alGuardarTodo()
                    vm.confirmar(mensaje, rutas.takeIf { it.isNotEmpty() })
                    mensaje = ""
                },
                modifier = Modifier.fillMaxWidth(),
                estilo = EstiloBoton.Principal,
                tamano = TamanoBoton.Grande,
                habilitado = estado.cambios.isNotEmpty() && mensaje.isNotBlank() && estado.ocupado == null
            )
        }

        Box(Modifier.fillMaxWidth().height(1.dp).background(colores.separador))

        EncabezadoPanel("GitHub")
        SeccionGitHubPanelControl(
            estado = estado,
            vm = vm,
            alAbrirArchivo = alAbrirArchivo,
            alConectarGitHub = alConectarGitHub,
            alGuardarTodo = alGuardarTodo,
            alAbrirVinculo = { dialogoVinculo = true },
            alAbrirPublicar = { dialogoPublicar = true },
            alAbrirHistorialRemoto = { verHistorialRemoto = true; vm.cargarHistorialRemoto() }
        )

        Spacer(Modifier.height(espacio.doce))
        Box(Modifier.fillMaxWidth().height(1.dp).background(colores.separador))

        EncabezadoPanel("Historial (${estado.historial.size})")
        if (estado.historial.isEmpty()) {
            BasicText(
                "Aún no hay commits.",
                style = tipos.subtitulo.copy(color = colores.textoSecundario),
                modifier = Modifier.padding(horizontal = espacio.margenPantalla, vertical = espacio.cuatro)
            )
        } else {
            val formatoFecha = remember {
                DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT, Locale.forLanguageTag("es-PE"))
            }
            GrupoLista {
                estado.historial.forEachIndexed { indice, c ->
                    val detalle = "${c.id.take(7)} · ${c.autor} · ${formatoFecha.format(Date(c.fecha))}" +
                        if (c.remoto != null) " · publicado" else ""
                    Celda(
                        titulo = c.mensaje.lineSequence().first(),
                        subtitulo = detalle,
                        final = FinalCelda.Chevron,
                        separador = indice < estado.historial.lastIndex,
                        alPulsar = { vm.verCommit(c) }
                    )
                }
            }
        }
        Spacer(Modifier.height(espacio.veinticuatro))
    }

    estado.diferencia?.let { d ->
        DialogoDiferenciaArchivo(d.ruta, listOf(d), vm::cerrarDiferencias)
    }
    estado.diferenciasCommit?.let { (c, lista) ->
        DialogoDiferenciaArchivo("${c.id.take(7)} · ${c.mensaje.lineSequence().first()}", lista, vm::cerrarDiferencias)
    }
    if (verHistorialRemoto) {
        DialogoHistorialRemoto(
            historialRemoto = estado.historialRemoto,
            alCerrar = { verHistorialRemoto = false }
        )
    }
    if (dialogoRama) {
        DialogoNuevaRama(
            alConfirmar = { vm.crearRama(it); dialogoRama = false },
            alCerrar = { dialogoRama = false }
        )
    }
    if (dialogoVinculo) {
        DialogoVinculo(
            ramaActual = estado.rama,
            alConfirmar = { repo, rama -> vm.vincular(repo, rama); dialogoVinculo = false },
            alCerrar = { dialogoVinculo = false }
        )
    }
    ramaAEliminar?.let { r ->
        Dialog(
            onDismissRequest = { ramaAEliminar = null },
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
        ) {
            Alerta(
                visible = true,
                titulo = "Eliminar rama",
                mensaje = "Se eliminará la rama «$r» solo en este dispositivo. Sus commits dejarán de ser accesibles desde el historial.",
                alCerrar = { ramaAEliminar = null },
                botones = listOf(
                    BotonAlerta("Cancelar", { ramaAEliminar = null }),
                    BotonAlerta("Eliminar", { vm.eliminarRama(r); ramaAEliminar = null }, EstiloBotonAlerta.Destructivo)
                )
            )
        }
    }
    rutaADescartar?.let { ruta ->
        Dialog(
            onDismissRequest = { rutaADescartar = null },
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
        ) {
            Alerta(
                visible = true,
                titulo = "Descartar cambios",
                mensaje = "Se perderán los cambios de «$ruta» y volverá a su última versión confirmada. Esta acción no se puede deshacer.",
                alCerrar = { rutaADescartar = null },
                botones = listOf(
                    BotonAlerta("Cancelar", { rutaADescartar = null }),
                    BotonAlerta("Descartar", { vm.descartar(ruta); rutaADescartar = null }, EstiloBotonAlerta.Destructivo)
                )
            )
        }
    }
    if (dialogoPublicar) {
        DialogoPublicar(
            pedirConfirmacion = publicarConfirmado,
            mensajeSugerido = estado.historial.firstOrNull()?.mensaje.orEmpty(),
            rama = estado.vinculo?.rama.orEmpty(),
            alConfirmar = { m, r -> vm.publicar(m, r); dialogoPublicar = false },
            alCerrar = { dialogoPublicar = false }
        )
    }
}
