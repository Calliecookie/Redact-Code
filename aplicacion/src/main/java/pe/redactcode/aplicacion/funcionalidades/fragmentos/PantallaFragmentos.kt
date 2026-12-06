package pe.redactcode.aplicacion.funcionalidades.fragmentos

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pe.redactcode.aplicacion.base.base_datos.FragmentoConRepaso
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.aparicion
import pe.redactcode.aplicacion.base.diseno.componentes.Alerta
import pe.redactcode.aplicacion.base.diseno.componentes.AndamioRedact
import pe.redactcode.aplicacion.base.diseno.componentes.BarraNavegacion
import pe.redactcode.aplicacion.base.diseno.componentes.BotonAlerta
import pe.redactcode.aplicacion.base.diseno.componentes.BotonIcono
import pe.redactcode.aplicacion.base.diseno.componentes.CampoBusqueda
import pe.redactcode.aplicacion.base.diseno.componentes.ContenedorAvisos
import pe.redactcode.aplicacion.base.diseno.componentes.EstadoVacio
import pe.redactcode.aplicacion.base.diseno.componentes.EstiloBoton
import pe.redactcode.aplicacion.base.diseno.componentes.EstiloBotonAlerta
import pe.redactcode.aplicacion.base.diseno.componentes.Etiqueta
import pe.redactcode.aplicacion.base.diseno.componentes.EtiquetasRedact
import pe.redactcode.aplicacion.base.diseno.componentes.GrupoLista
import pe.redactcode.aplicacion.base.diseno.componentes.IconoRedact
import pe.redactcode.aplicacion.base.diseno.componentes.IndicadorCarga
import pe.redactcode.aplicacion.base.diseno.componentes.ListasRedact
import pe.redactcode.aplicacion.base.diseno.componentes.MenuContextual
import pe.redactcode.aplicacion.base.diseno.componentes.OpcionMenuContextual
import pe.redactcode.aplicacion.base.diseno.componentes.Tarjeta
import pe.redactcode.aplicacion.base.diseno.componentes.TipoAviso
import pe.redactcode.aplicacion.base.diseno.componentes.rememberEstadoAvisos
import pe.redactcode.aplicacion.base.diseno.componentes.rememberEstadoBarraNavegacion
import pe.redactcode.aplicacion.base.diseno.componentes.rememberEstadoMenuContextual
import pe.redactcode.aplicacion.datos.comoFecha
import pe.redactcode.aplicacion.funcionalidades.proyectos.InsigniaLenguaje
import pe.redactcode.nucleo.modelo.Lenguaje
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

private fun tipoAvisoFragmento(texto: String): TipoAviso = when {
    texto.contains("error", ignoreCase = true) ||
        texto.contains("no se pudo", ignoreCase = true) -> TipoAviso.Error
    texto.contains("copiado", ignoreCase = true) ||
        texto.contains("eliminado", ignoreCase = true) -> TipoAviso.Exito
    else -> TipoAviso.Informativo
}

@Composable
fun PantallaFragmentos(
    alEditar: (Long?) -> Unit,
    alRepasar: () -> Unit,
    alAbrirArchivo: (Long, String) -> Unit,
    vm: FragmentosViewModel = hiltViewModel()
) {
    val lista by vm.filtrados.collectAsStateWithLifecycle()
    val todos by vm.todos.collectAsStateWithLifecycle()
    val pendientes by vm.pendientes.collectAsStateWithLifecycle()
    val consulta by vm.consulta.collectAsStateWithLifecycle()
    val etiqueta by vm.etiqueta.collectAsStateWithLifecycle()
    val lenguaje by vm.lenguaje.collectAsStateWithLifecycle()
    val mensaje by vm.mensaje.collectAsStateWithLifecycle()

    val avisos = rememberEstadoAvisos()
    val estadoNav = rememberEstadoBarraNavegacion()
    val contexto = LocalContext.current
    var eliminar by remember { mutableStateOf<FragmentoConRepaso?>(null) }

    LaunchedEffect(mensaje) {
        mensaje?.let {
            avisos.mostrar(it, tipoAvisoFragmento(it))
            vm.mensaje.value = null
        }
    }

    val etiquetas = remember(todos) { todos.flatMap { it.fragmento.listaEtiquetas }.distinct().sorted() }
    val hayFiltros = consulta.isNotBlank() || lenguaje != null || etiqueta != null

    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val direccion = LocalLayoutDirection.current
    val escalaSistema = LocalDensity.current.fontScale
    val escalaEfectiva = maxOf(escalaSistema, tipos.cuerpo.fontSize.value / 17f)

    Box(Modifier.fillMaxSize()) {
        AndamioRedact(
            barraSuperior = {
                BarraNavegacion(
                    titulo = "Biblioteca de fragmentos",
                    estado = estadoNav,
                    acciones = {
                        BotonIcono(
                            icono = Icons.Rounded.Add,
                            descripcion = "Nuevo fragmento",
                            alPulsar = { alEditar(null) }
                        )
                    },
                    busqueda = {
                        CampoBusqueda(
                            valor = consulta,
                            alCambiar = { vm.consulta.value = it },
                            marcador = "Buscar por título o código"
                        )
                    }
                )
            }
        ) { relleno ->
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
                item(key = "subtitulo_fragmentos") {
                    BasicText(
                        "${todos.size} guardados",
                        modifier = Modifier.padding(horizontal = espacio.margenTituloGrande),
                        style = tipos.subtitulo.copy(color = colores.textoSecundario)
                    )
                }

                item(key = "tarjeta_repaso_fragmentos") {
                    Tarjeta(
                        Modifier
                            .padding(horizontal = espacio.margenPantalla)
                            .aparicion(0),
                        alPulsar = if (pendientes.isNotEmpty()) alRepasar else null
                    ) {
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                Modifier
                                    .size(EtiquetasRedact.tamanoCuadro)
                                    .background(
                                        if (pendientes.isNotEmpty()) colores.acentoSuave else colores.celdaAlta,
                                        Redact.formas.etiqueta
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                IconoRedact(
                                    Icons.Rounded.Replay,
                                    if (pendientes.isNotEmpty()) colores.textoTintado else colores.textoSecundario,
                                    EtiquetasRedact.tamanoIconoCuadro
                                )
                            }
                            Spacer(Modifier.width(espacio.doce))
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                BasicText(
                                    if (pendientes.isEmpty()) "Sin repasos pendientes" else "${pendientes.size} para repasar hoy",
                                    style = tipos.destacado.copy(color = colores.texto)
                                )
                                BasicText(
                                    "Repetición espaciada con el algoritmo SM-2",
                                    style = tipos.nota.copy(color = colores.textoSecundario)
                                )
                            }
                            if (pendientes.isNotEmpty()) {
                                Spacer(Modifier.width(espacio.ocho))
                                IconoRedact(
                                    Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    colores.iconoTenue,
                                    ListasRedact.tamanoChevron
                                )
                            }
                        }
                    }
                }

                item(key = "filtros_fragmentos") {
                    FilaFiltrosFragmentos {
                        Lenguaje.entries.forEach { l ->
                            Etiqueta(
                                texto = l.nombreVisible,
                                activa = lenguaje == l,
                                alPulsar = { vm.lenguaje.value = if (lenguaje == l) null else l }
                            )
                        }
                        etiquetas.forEach { e ->
                            Etiqueta(
                                texto = "#$e",
                                activa = etiqueta == e,
                                alPulsar = { vm.etiqueta.value = if (etiqueta == e) null else e }
                            )
                        }
                    }
                }

                val datos = lista
                when {
                    datos == null -> item(key = "cargando_fragmentos") {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .padding(espacio.treintaYDos),
                            contentAlignment = Alignment.Center
                        ) {
                            IndicadorCarga(descripcion = "Cargando fragmentos")
                        }
                    }
                    datos.isEmpty() -> item(key = "vacio_fragmentos") {
                        EstadoVacio(
                            icono = Icons.Rounded.CollectionsBookmark,
                            titulo = "Sin fragmentos",
                            descripcion = "Guarda código útil para reutilizarlo y repasarlo.",
                            textoAccion = if (hayFiltros) "Limpiar filtros" else "Nuevo fragmento",
                            estiloAccion = if (hayFiltros) EstiloBoton.Tintado else EstiloBoton.Principal,
                            alPulsarAccion = {
                                if (hayFiltros) {
                                    vm.consulta.value = ""
                                    vm.lenguaje.value = null
                                    vm.etiqueta.value = null
                                } else {
                                    alEditar(null)
                                }
                            }
                        )
                    }
                    else -> item(key = "lista_fragmentos") {
                        GrupoLista(
                            modifier = Modifier.aparicion(1),
                            encabezado = "Guardados (${datos.size})"
                        ) {
                            datos.forEachIndexed { indice, f ->
                                key(f.fragmento.id) {
                                    FilaFragmento(
                                        item = f,
                                        escalaAlta = escalaEfectiva >= 1.5f,
                                        separador = indice < datos.lastIndex,
                                        alAbrir = { alEditar(f.fragmento.id) },
                                        alCopiar = {
                                            copiar(contexto, f.fragmento.codigo)
                                            vm.mensaje.value = "Código copiado"
                                        },
                                        alAbrirEnEditor = { vm.abrirEnEditor(f, alAbrirArchivo) },
                                        alEditar = { alEditar(f.fragmento.id) },
                                        alSolicitarEliminar = { eliminar = f }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        eliminar?.let { f ->
            Alerta(
                visible = true,
                titulo = "Eliminar fragmento",
                mensaje = "Se eliminará «${f.fragmento.titulo}» y su historial de repaso.",
                alCerrar = { eliminar = null },
                botones = listOf(
                    BotonAlerta("Cancelar", { eliminar = null }),
                    BotonAlerta(
                        "Eliminar",
                        {
                            vm.eliminar(f.fragmento.id)
                            eliminar = null
                        },
                        EstiloBotonAlerta.Destructivo
                    )
                )
            )
        }

        ContenedorAvisos(avisos)
    }
}

@Composable
private fun FilaFiltrosFragmentos(contenido: @Composable RowScope.() -> Unit) {
    val espacio = Redact.espacio
    val scroll = rememberScrollState()
    val anchoDegradado = espacio.veinticuatro

    Box(
        Modifier
            .fillMaxWidth()
            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
            .drawWithContent {
                drawContent()
                val anchoFade = anchoDegradado.toPx()
                if (scroll.canScrollBackward) {
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color.Black, Color.Transparent),
                            startX = 0f,
                            endX = anchoFade
                        ),
                        size = Size(anchoFade, size.height),
                        blendMode = BlendMode.DstOut
                    )
                }
                if (scroll.canScrollForward) {
                    val inicioX = (size.width - anchoFade).coerceAtLeast(0f)
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color.Transparent, Color.Black),
                            startX = inicioX,
                            endX = size.width
                        ),
                        topLeft = Offset(inicioX, 0f),
                        size = Size(size.width - inicioX, size.height),
                        blendMode = BlendMode.DstOut
                    )
                }
            }
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(scroll)
                .padding(horizontal = espacio.margenPantalla),
            horizontalArrangement = Arrangement.spacedBy(espacio.ocho),
            verticalAlignment = Alignment.CenterVertically,
            content = contenido
        )
    }
}

@Composable
private fun FilaFragmento(
    item: FragmentoConRepaso,
    escalaAlta: Boolean,
    separador: Boolean,
    alAbrir: () -> Unit,
    alCopiar: () -> Unit,
    alAbrirEnEditor: () -> Unit,
    alEditar: () -> Unit,
    alSolicitarEliminar: () -> Unit
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val lenguaje = Lenguaje.desdeClave(item.fragmento.lenguaje)
    val estadoMenu = rememberEstadoMenuContextual()
    val proximo = item.repaso?.proximaFecha?.comoFecha()
    val detalle = buildString {
        append(lenguaje.nombreVisible)
        if (proximo != null) append(" · repaso: ${describirFecha(proximo)}")
        if (item.fragmento.listaEtiquetas.isNotEmpty()) {
            append(" · ")
            append(item.fragmento.listaEtiquetas.joinToString(" ") { "#$it" })
        }
    }
    val opciones = remember(item.fragmento.id, item.fragmento.titulo) {
        listOf(
            OpcionMenuContextual(
                texto = "Copiar código",
                icono = Icons.Rounded.ContentCopy,
                alPulsar = alCopiar
            ),
            OpcionMenuContextual(
                texto = "Abrir en el editor",
                icono = Icons.AutoMirrored.Rounded.OpenInNew,
                alPulsar = alAbrirEnEditor
            ),
            OpcionMenuContextual(
                texto = "Editar",
                icono = Icons.Rounded.Edit,
                alPulsar = alEditar
            ),
            OpcionMenuContextual(
                texto = "Eliminar",
                icono = Icons.Rounded.Delete,
                destructiva = true,
                separadorAntes = true,
                alPulsar = alSolicitarEliminar
            )
        )
    }

    Column(Modifier.fillMaxWidth()) {
        MenuContextual(
            opciones = opciones,
            estado = estadoMenu,
            alPulsar = alAbrir
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = ListasRedact.altoMinimoCelda)
                    .padding(
                        start = espacio.dieciseis,
                        end = espacio.ocho,
                        top = espacio.doce,
                        bottom = espacio.doce
                    ),
                verticalArrangement = Arrangement.spacedBy(espacio.ocho)
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    InsigniaLenguaje(lenguaje)
                    Spacer(Modifier.width(espacio.doce))
                    Column(
                        Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        BasicText(
                            item.fragmento.titulo,
                            style = tipos.destacado.copy(color = colores.texto),
                            maxLines = if (escalaAlta) 2 else 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        BasicText(
                            detalle,
                            style = tipos.nota.copy(color = colores.textoSecundario),
                            maxLines = if (escalaAlta) 2 else 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(espacio.cuatro))
                    BotonIcono(
                        icono = Icons.Rounded.MoreVert,
                        descripcion = "Opciones de ${item.fragmento.titulo}",
                        alPulsar = { estadoMenu.abrir() }
                    )
                }
                Box(Modifier.padding(end = espacio.ocho)) {
                    BloqueCodigoFragmento(item.fragmento.codigo.lines().take(6).joinToString("\n"))
                }
            }
        }
        if (separador) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(start = espacio.dieciseis + EtiquetasRedact.tamanoCuadro + espacio.doce)
                    .height(0.5.dp)
                    .background(colores.separador)
            )
        }
    }
}

@Composable
private fun BloqueCodigoFragmento(codigo: String) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val forma = Redact.formas.campo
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

private fun describirFecha(fecha: LocalDate): String {
    val dias = ChronoUnit.DAYS.between(LocalDate.now(), fecha)
    return when {
        dias <= 0 -> "hoy"
        dias == 1L -> "mañana"
        dias < 7 -> "en $dias días"
        else -> fecha.format(DateTimeFormatter.ofPattern("d/M/yyyy"))
    }
}

fun copiar(contexto: Context, texto: String) {
    val portapapeles = contexto.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    portapapeles.setPrimaryClip(ClipData.newPlainText("Código", texto))
}
