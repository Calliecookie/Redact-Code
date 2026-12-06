package pe.redactcode.aplicacion.funcionalidades.espacio.explorador

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.automirrored.rounded.NoteAdd
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DataObject
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import pe.redactcode.aplicacion.base.archivos.GestorArchivos
import pe.redactcode.aplicacion.base.archivos.NodoArchivo
import pe.redactcode.aplicacion.base.diseno.NivelCristal
import pe.redactcode.aplicacion.base.diseno.RadiosRedact
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.cristal
import pe.redactcode.aplicacion.base.diseno.componentes.Alerta
import pe.redactcode.aplicacion.base.diseno.componentes.Boton
import pe.redactcode.aplicacion.base.diseno.componentes.BotonAlerta
import pe.redactcode.aplicacion.base.diseno.componentes.BotonesRedact
import pe.redactcode.aplicacion.base.diseno.componentes.CampoBusqueda
import pe.redactcode.aplicacion.base.diseno.componentes.CampoTexto
import pe.redactcode.aplicacion.base.diseno.componentes.Celda
import pe.redactcode.aplicacion.base.diseno.componentes.EstadoVacio
import pe.redactcode.aplicacion.base.diseno.componentes.EstiloBoton
import pe.redactcode.aplicacion.base.diseno.componentes.EstiloBotonAlerta
import pe.redactcode.aplicacion.base.diseno.componentes.FinalCelda
import pe.redactcode.aplicacion.base.diseno.componentes.GrupoLista
import pe.redactcode.aplicacion.base.diseno.componentes.IndicadorCarga
import pe.redactcode.aplicacion.base.diseno.componentes.ListasRedact
import pe.redactcode.aplicacion.base.diseno.componentes.MenuContextual
import pe.redactcode.aplicacion.base.diseno.componentes.OpcionMenuContextual
import pe.redactcode.aplicacion.base.diseno.componentes.TamanoBoton
import pe.redactcode.aplicacion.base.diseno.componentes.rememberEstadoMenuContextual
import pe.redactcode.aplicacion.base.preferencias.OrdenArchivos
import pe.redactcode.aplicacion.funcionalidades.espacio.BotonIcono
import pe.redactcode.aplicacion.funcionalidades.espacio.DialogoPantallaCompleta
import pe.redactcode.aplicacion.funcionalidades.espacio.EncabezadoPanel
import pe.redactcode.aplicacion.funcionalidades.espacio.colorLenguajeArchivo
import pe.redactcode.nucleo.modelo.Lenguaje
import java.text.DateFormat
import java.util.Date
import java.util.Locale
import kotlin.time.Duration.Companion.milliseconds

private fun iconoArchivo(l: Lenguaje): ImageVector = when (l) {
    Lenguaje.JSON -> Icons.Rounded.DataObject
    Lenguaje.TEXTO -> Icons.Rounded.Description
    else -> Icons.Rounded.Code
}

private data class FilaArbol(val nodo: NodoArchivo)

private fun aplanar(nodos: List<NodoArchivo>, expandidas: Set<String>): List<FilaArbol> =
    nodos.flatMap { n -> listOf(FilaArbol(n)) + if (n.esCarpeta && n.rutaRelativa in expandidas) aplanar(n.hijos, expandidas) else emptyList() }

private fun formatearTamanoArchivo(bytes: Long): String = when {
    bytes < 1024L -> "$bytes B"
    bytes < 1024L * 1024L -> String.format(Locale.forLanguageTag("es-PE"), "%.1f KB", bytes / 1024.0)
    else -> String.format(Locale.forLanguageTag("es-PE"), "%.1f MB", bytes / (1024.0 * 1024.0))
}

private fun formatearFechaArchivo(modificado: Long): String =
    DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, Locale.forLanguageTag("es-PE")).format(Date(modificado))

@Composable
fun PanelExplorador(
    vm: ExploradorEspacioViewModel,
    nombreProyecto: String,
    rutaActiva: String?,
    alAbrir: (String) -> Unit,
    alCompararCon: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val estado by vm.estado.collectAsStateWithLifecycle()
    val prefs by vm.preferencias.collectAsStateWithLifecycle()
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    var nuevo by remember { mutableStateOf<Pair<String, Boolean>?>(null) }
    var renombrar by remember { mutableStateOf<String?>(null) }
    var mover by remember { mutableStateOf<String?>(null) }
    var eliminar by remember { mutableStateOf<String?>(null) }
    var informacion by remember { mutableStateOf<NodoArchivo?>(null) }
    var buscando by remember { mutableStateOf(false) }
    var consulta by remember { mutableStateOf("") }
    val estadoMenuOrden = rememberEstadoMenuContextual()

    LaunchedEffect(rutaActiva) { rutaActiva?.let(vm::expandirHasta) }
    LaunchedEffect(consulta) { delay(250.milliseconds); vm.buscar(consulta) }
    val filas = remember(estado.nodos, estado.expandidas) { aplanar(estado.nodos, estado.expandidas) }

    val opcionesOrden = remember(prefs.ordenArchivos) {
        OrdenArchivos.entries.map { o ->
            OpcionMenuContextual(
                texto = o.nombreVisible,
                icono = if (prefs.ordenArchivos == o) Icons.Rounded.Check else null
            ) { vm.ordenar(o) }
        }
    }

    Column(modifier.fillMaxSize().background(colores.fondo)) {
        EncabezadoPanel(nombreProyecto) {
            BotonIcono(Icons.Rounded.Search, "Buscar en el proyecto", { buscando = !buscando; if (!buscando) consulta = "" })
            MenuContextual(
                opciones = opcionesOrden,
                estado = estadoMenuOrden,
                alPulsar = { estadoMenuOrden.abrir() }
            ) {
                Box(
                    Modifier
                        .size(BotonesRedact.diametroBotonIcono)
                        .cristal(CircleShape, NivelCristal.Control, conSombra = false, recortar = false)
                        .semantics { contentDescription = "Ordenar" },
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = rememberVectorPainter(Icons.AutoMirrored.Rounded.Sort),
                        contentDescription = null,
                        modifier = Modifier.size(BotonesRedact.tamanoIconoBotonIcono),
                        colorFilter = ColorFilter.tint(colores.textoSecundario)
                    )
                }
            }
            BotonIcono(Icons.AutoMirrored.Rounded.NoteAdd, "Nuevo archivo", { nuevo = "" to false })
            BotonIcono(Icons.Rounded.CreateNewFolder, "Nueva carpeta", { nuevo = "" to true })
            BotonIcono(Icons.Rounded.Refresh, "Actualizar", vm::refrescar)
        }
        if (buscando) {
            Box(Modifier.padding(horizontal = espacio.margenPantalla, vertical = espacio.ocho)) {
                CampoBusqueda(
                    valor = consulta,
                    alCambiar = { consulta = it },
                    marcador = "Buscar nombres y contenido",
                    alCancelar = { buscando = false; consulta = "" }
                )
            }
        }
        val resultados = estado.resultadosBusqueda
        when {
            estado.cargando -> Box(Modifier.fillMaxWidth().padding(espacio.veinticuatro), contentAlignment = Alignment.Center) {
                IndicadorCarga()
            }
            buscando && resultados != null -> {
                if (resultados.isEmpty()) {
                    EstadoVacio(Icons.Rounded.Search, "Sin resultados", "No se encontró «$consulta» en el proyecto.")
                } else {
                    LazyColumn(
                        Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = espacio.margenPantalla, vertical = espacio.ocho)
                    ) {
                        itemsIndexed(resultados) { indice, r ->
                            val forma = when {
                                resultados.size == 1 -> Redact.formas.celda
                                indice == 0 -> RoundedCornerShape(topStart = RadiosRedact.celda, topEnd = RadiosRedact.celda)
                                indice == resultados.lastIndex -> RoundedCornerShape(bottomStart = RadiosRedact.celda, bottomEnd = RadiosRedact.celda)
                                else -> RectangleShape
                            }
                            Column(Modifier.clip(forma).background(colores.celda)) {
                                Celda(
                                    titulo = r.rutaRelativa + if (r.enNombre) "" else " · línea ${r.linea}",
                                    subtitulo = if (r.enNombre) null else r.texto,
                                    final = FinalCelda.Chevron,
                                    separador = indice < resultados.lastIndex,
                                    alPulsar = { alAbrir(r.rutaRelativa) }
                                )
                            }
                        }
                    }
                }
            }
            filas.isEmpty() -> EstadoVacio(
                icono = Icons.Rounded.FolderOpen,
                titulo = "Carpeta vacía",
                descripcion = "Crea un archivo para empezar.",
                textoAccion = "Nuevo archivo",
                alPulsarAccion = { nuevo = "" to false }
            )
            else -> LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = espacio.margenPantalla, vertical = espacio.ocho)
            ) {
                itemsIndexed(filas, key = { _, it -> it.nodo.rutaRelativa }) { indice, fila ->
                    val n = fila.nodo
                    val activo = n.rutaRelativa == rutaActiva
                    val expandida = n.rutaRelativa in estado.expandidas
                    val estadoMenu = rememberEstadoMenuContextual()
                    val opcionesNodo = remember(n, rutaActiva, prefs.confirmarEliminar) {
                        buildList {
                            if (n.esCarpeta) {
                                add(OpcionMenuContextual("Nuevo archivo", Icons.AutoMirrored.Rounded.NoteAdd) { nuevo = n.rutaRelativa to false })
                                add(OpcionMenuContextual("Nueva carpeta", Icons.Rounded.CreateNewFolder) { nuevo = n.rutaRelativa to true })
                            } else {
                                if (rutaActiva != null && rutaActiva != n.rutaRelativa) {
                                    add(OpcionMenuContextual("Comparar con el archivo activo", Icons.AutoMirrored.Rounded.CompareArrows) { alCompararCon(n.rutaRelativa) })
                                }
                                add(OpcionMenuContextual("Información", Icons.Rounded.Info) { informacion = n })
                            }
                            add(OpcionMenuContextual("Renombrar", Icons.Rounded.DriveFileRenameOutline) { renombrar = n.rutaRelativa })
                            add(OpcionMenuContextual("Mover a…", Icons.AutoMirrored.Rounded.DriveFileMove) { mover = n.rutaRelativa })
                            add(OpcionMenuContextual("Eliminar", Icons.Rounded.Delete, destructiva = true, separadorAntes = true) {
                                if (prefs.confirmarEliminar) eliminar = n.rutaRelativa else vm.eliminar(n.rutaRelativa)
                            })
                        }
                    }
                    val forma = when {
                        filas.size == 1 -> Redact.formas.celda
                        indice == 0 -> RoundedCornerShape(topStart = RadiosRedact.celda, topEnd = RadiosRedact.celda)
                        indice == filas.lastIndex -> RoundedCornerShape(bottomStart = RadiosRedact.celda, bottomEnd = RadiosRedact.celda)
                        else -> RectangleShape
                    }
                    Column(Modifier.fillMaxWidth().clip(forma).background(if (activo) colores.acentoSuave else colores.celda)) {
                        MenuContextual(
                            opciones = opcionesNodo,
                            estado = estadoMenu,
                            alPulsar = { if (n.esCarpeta) vm.alternar(n.rutaRelativa) else alAbrir(n.rutaRelativa) }
                        ) {
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = ListasRedact.altoMinimoCelda)
                                    .padding(start = espacio.ocho + (n.profundidad * 14).dp, end = espacio.cuatro)
                                    .semantics { contentDescription = (if (n.esCarpeta) "Carpeta " else "Archivo ") + n.nombre },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (n.esCarpeta) {
                                    Image(
                                        painter = rememberVectorPainter(if (expandida) Icons.Rounded.ExpandMore else Icons.Rounded.ChevronRight),
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                        colorFilter = ColorFilter.tint(colores.textoSecundario)
                                    )
                                } else {
                                    Spacer(Modifier.width(18.dp))
                                }
                                Spacer(Modifier.width(espacio.cuatro))
                                Image(
                                    painter = rememberVectorPainter(
                                        if (n.esCarpeta) {
                                            if (expandida) Icons.Rounded.FolderOpen else Icons.Rounded.Folder
                                        } else {
                                            iconoArchivo(n.lenguaje)
                                        }
                                    ),
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    colorFilter = ColorFilter.tint(if (n.esCarpeta) colores.acento else colorLenguajeArchivo(n.nombre))
                                )
                                Spacer(Modifier.width(espacio.ocho))
                                BasicText(
                                    if (prefs.mostrarExtensiones || n.esCarpeta) n.nombre else n.nombreSinExtension,
                                    style = tipos.cuerpo.copy(
                                        color = if (activo) colores.textoTintado else colores.texto,
                                        fontWeight = if (activo) FontWeight.SemiBold else FontWeight.Normal
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                BotonIcono(
                                    icono = Icons.Rounded.MoreVert,
                                    descripcion = "Opciones de ${n.nombre}",
                                    alPulsar = { estadoMenu.abrir() }
                                )
                            }
                        }
                        if (indice < filas.lastIndex) {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(start = espacio.dieciseis)
                                    .height(1.dp)
                                    .background(colores.separador)
                            )
                        }
                    }
                }
            }
        }
    }

    nuevo?.let { (padre, carpeta) ->
        DialogoEntradaExplorador(
            titulo = if (carpeta) "Nueva carpeta" else "Nuevo archivo",
            marcador = if (carpeta) "Nombre de la carpeta" else "Nombre con extensión (por ejemplo main.py)",
            validar = { GestorArchivos.validarNombre(it, esArchivo = !carpeta) },
            alConfirmar = { vm.crear(padre, it, carpeta); nuevo = null },
            alCerrar = { nuevo = null }
        )
    }
    renombrar?.let { ruta ->
        DialogoEntradaExplorador(
            titulo = "Renombrar",
            marcador = "Nuevo nombre",
            valorInicial = ruta.substringAfterLast('/'),
            textoConfirmar = "Renombrar",
            validar = { GestorArchivos.validarNombre(it, esArchivo = filas.firstOrNull { f -> f.nodo.rutaRelativa == ruta }?.nodo?.esCarpeta == false) },
            alConfirmar = { vm.renombrar(ruta, it); renombrar = null },
            alCerrar = { renombrar = null }
        )
    }
    mover?.let { ruta ->
        val carpetas = remember(estado.nodos, ruta) {
            vm.carpetas().filter { it != ruta && !it.startsWith("$ruta/") }
        }
        DialogoPantallaCompleta("Mover «${ruta.substringAfterLast('/')}» a", { mover = null }) {
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(vertical = espacio.dieciseis)
            ) {
                item {
                    GrupoLista {
                        carpetas.forEachIndexed { indice, carpeta ->
                            Celda(
                                titulo = if (carpeta.isEmpty()) "/ (raíz del proyecto)" else carpeta,
                                final = FinalCelda.Chevron,
                                separador = indice < carpetas.lastIndex,
                                alPulsar = { vm.mover(ruta, carpeta); mover = null }
                            )
                        }
                    }
                }
            }
        }
    }
    eliminar?.let { ruta ->
        Dialog(
            onDismissRequest = { eliminar = null },
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
        ) {
            Alerta(
                visible = true,
                titulo = "Eliminar",
                mensaje = "Se eliminará «$ruta» de forma permanente. Esta acción no se puede deshacer.",
                alCerrar = { eliminar = null },
                botones = listOf(
                    BotonAlerta("Cancelar", { eliminar = null }),
                    BotonAlerta("Eliminar", { vm.eliminar(ruta); eliminar = null }, EstiloBotonAlerta.Destructivo)
                )
            )
        }
    }
    informacion?.let { nodo ->
        DialogoInformacionArchivo(nodo = nodo, alCerrar = { informacion = null })
    }
}

@Composable
private fun DialogoEntradaExplorador(
    titulo: String,
    marcador: String,
    valorInicial: String = "",
    textoConfirmar: String = "Aceptar",
    validar: (String) -> String? = { null },
    alConfirmar: (String) -> Unit,
    alCerrar: () -> Unit
) {
    var valor by remember(valorInicial) { mutableStateOf(valorInicial) }
    val error = if (valor.isEmpty()) null else validar(valor)
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val forma = Redact.formas.tarjeta

    Dialog(
        onDismissRequest = alCerrar,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = espacio.veinticuatro)
                .widthIn(max = 420.dp)
                .shadow(16.dp, forma)
                .clip(forma)
                .background(colores.celda, forma)
                .border(1.dp, colores.separador, forma)
                .verticalScroll(rememberScrollState())
                .padding(espacio.veinte),
            verticalArrangement = Arrangement.spacedBy(espacio.doce)
        ) {
            BasicText(
                titulo,
                style = tipos.titulo3.copy(color = colores.texto),
                modifier = Modifier.semantics { heading() }
            )
            CampoTexto(
                valor = valor,
                alCambiar = { valor = it },
                marcador = marcador,
                error = error
            )
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(espacio.ocho)
            ) {
                Boton(
                    texto = "Cancelar",
                    alPulsar = alCerrar,
                    modifier = Modifier.weight(1f),
                    estilo = EstiloBoton.Secundario,
                    tamano = TamanoBoton.Mediano
                )
                Boton(
                    texto = textoConfirmar,
                    alPulsar = { alConfirmar(valor.trim()) },
                    modifier = Modifier.weight(1f),
                    estilo = EstiloBoton.Principal,
                    tamano = TamanoBoton.Mediano,
                    habilitado = valor.isNotBlank() && error == null
                )
            }
        }
    }
}

@Composable
private fun DialogoInformacionArchivo(
    nodo: NodoArchivo,
    alCerrar: () -> Unit
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val forma = Redact.formas.tarjeta
    val tamano = remember(nodo.tamano) { formatearTamanoArchivo(nodo.tamano) }
    val fecha = remember(nodo.modificado) { formatearFechaArchivo(nodo.modificado) }

    Dialog(
        onDismissRequest = alCerrar,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = espacio.veinticuatro)
                .widthIn(max = 420.dp)
                .shadow(16.dp, forma)
                .clip(forma)
                .background(colores.fondo, forma)
                .border(1.dp, colores.separador, forma)
                .verticalScroll(rememberScrollState())
                .padding(espacio.veinte),
            verticalArrangement = Arrangement.spacedBy(espacio.doce)
        ) {
            BasicText(
                "Información del archivo",
                style = tipos.titulo3.copy(color = colores.texto),
                modifier = Modifier.semantics { heading() }
            )
            GrupoLista(Modifier.fillMaxWidth()) {
                Celda("Nombre", valor = nodo.nombre)
                Celda("Ruta", valor = nodo.rutaRelativa)
                Celda("Tipo", valor = nodo.lenguaje.nombreVisible)
                Celda("Tamaño", valor = tamano)
                Celda("Modificado", valor = fecha, separador = false)
            }
            Boton(
                texto = "Cerrar",
                alPulsar = alCerrar,
                modifier = Modifier.fillMaxWidth(),
                estilo = EstiloBoton.Principal,
                tamano = TamanoBoton.Mediano
            )
        }
    }
}
