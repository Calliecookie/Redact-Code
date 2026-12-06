package pe.redactcode.aplicacion.funcionalidades.espacio.busqueda

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pe.redactcode.aplicacion.base.diseno.RadiosRedact
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.componentes.Alerta
import pe.redactcode.aplicacion.base.diseno.componentes.Boton
import pe.redactcode.aplicacion.base.diseno.componentes.BotonAlerta
import pe.redactcode.aplicacion.base.diseno.componentes.CampoBusqueda
import pe.redactcode.aplicacion.base.diseno.componentes.CampoTexto
import pe.redactcode.aplicacion.base.diseno.componentes.EstadoVacio
import pe.redactcode.aplicacion.base.diseno.componentes.EstiloBoton
import pe.redactcode.aplicacion.base.diseno.componentes.EstiloBotonAlerta
import pe.redactcode.aplicacion.base.diseno.componentes.Etiqueta
import pe.redactcode.aplicacion.base.diseno.componentes.ListasRedact
import pe.redactcode.aplicacion.base.diseno.componentes.TamanoBoton
import pe.redactcode.aplicacion.base.diseno.pulsable
import pe.redactcode.aplicacion.funcionalidades.espacio.BotonIcono
import pe.redactcode.aplicacion.funcionalidades.espacio.EncabezadoPanel
import pe.redactcode.aplicacion.funcionalidades.espacio.colorLenguajeArchivo

@Composable
fun PanelBusqueda(
    vm: BusquedaEspacioViewModel,
    alAbrir: (String, Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val estado by vm.estado.collectAsStateWithLifecycle()
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    var filtros by remember { mutableStateOf(false) }
    var confirmar by remember { mutableStateOf(false) }
    var consultaLocal by remember(estado.opciones.consulta) { mutableStateOf(estado.opciones.consulta) }
    val o = estado.opciones

    Column(modifier.fillMaxSize().background(colores.fondo)) {
        EncabezadoPanel("Buscar en el proyecto") {
            BotonIcono(Icons.Rounded.Refresh, "Repetir búsqueda", vm::refrescar)
        }
        Column(
            Modifier.padding(horizontal = espacio.margenPantalla),
            verticalArrangement = Arrangement.spacedBy(espacio.ocho)
        ) {
            CampoBusqueda(
                valor = consultaLocal,
                alCambiar = { consultaLocal = it; vm.opciones(o.copy(consulta = it)) },
                marcador = "Buscar",
                alCancelar = { consultaLocal = ""; vm.opciones(o.copy(consulta = "")) }
            )
            CampoTexto(
                valor = estado.reemplazo,
                alCambiar = vm::reemplazo,
                marcador = "Reemplazar con"
            )
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(espacio.ocho),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Etiqueta("Aa", activa = o.distinguirMayusculas, alPulsar = { vm.opciones(o.copy(distinguirMayusculas = !o.distinguirMayusculas)) })
                Etiqueta("Palabra", activa = o.palabraCompleta, alPulsar = { vm.opciones(o.copy(palabraCompleta = !o.palabraCompleta)) })
                Etiqueta(".*", activa = o.expresionRegular, alPulsar = { vm.opciones(o.copy(expresionRegular = !o.expresionRegular)) })
                Etiqueta("Filtros", activa = filtros, alPulsar = { filtros = !filtros })
            }
            if (filtros) {
                CampoTexto(o.incluir, { vm.opciones(o.copy(incluir = it)) }, marcador = "Incluir (por ejemplo *.js, src/**)")
                CampoTexto(o.excluir, { vm.opciones(o.copy(excluir = it)) }, marcador = "Excluir")
            }
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val r = estado.resultado
                BasicText(
                    when {
                        estado.buscando -> "Buscando…"
                        r?.error != null -> r.error.orEmpty()
                        r == null -> ""
                        else -> "${r.total} resultado(s) en ${r.archivos.size} archivo(s)" + if (r.truncado) " (hay más)" else ""
                    },
                    style = tipos.nota.copy(color = if (r?.error != null) colores.error else colores.textoSecundario),
                    modifier = Modifier.weight(1f)
                )
                Boton(
                    texto = "Reemplazar todo",
                    alPulsar = { confirmar = true },
                    estilo = EstiloBoton.Texto,
                    tamano = TamanoBoton.Pequeno,
                    habilitado = (estado.resultado?.total ?: 0) > 0 && o.consulta.isNotEmpty()
                )
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(colores.separador))

        val r = estado.resultado
        when {
            r != null && r.error == null && r.archivos.isEmpty() -> {
                EstadoVacio(
                    icono = Icons.Rounded.Search,
                    titulo = "Sin resultados",
                    descripcion = "No se encontraron coincidencias para «${o.consulta}»."
                )
            }
            r != null && r.error == null -> {
                LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = espacio.margenPantalla, vertical = espacio.doce)
                ) {
                    r.archivos.forEach { archivo ->
                        val coincidencias = archivo.coincidencias.take(100)
                        item(key = "a:${archivo.ruta}") {
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(top = espacio.ocho, bottom = espacio.cuatro, start = espacio.cuatro),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                BasicText(
                                    archivo.ruta,
                                    style = tipos.nota.copy(
                                        color = colorLenguajeArchivo(archivo.ruta),
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    modifier = Modifier.weight(1f).semantics { heading() },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.width(espacio.ocho))
                                BasicText(
                                    "${archivo.coincidencias.size}",
                                    style = tipos.nota.copy(color = colores.textoSecundario)
                                )
                                Boton(
                                    texto = "Reemplazar",
                                    alPulsar = { vm.reemplazarEn(listOf(archivo.ruta)) },
                                    estilo = EstiloBoton.Texto,
                                    tamano = TamanoBoton.Pequeno,
                                    habilitado = o.consulta.isNotEmpty()
                                )
                            }
                        }
                        itemsIndexed(
                            items = coincidencias,
                            key = { _, c -> "m:${archivo.ruta}:${c.linea}:${c.columna}" }
                        ) { indice, c ->
                            val forma = when {
                                coincidencias.size == 1 -> Redact.formas.celda
                                indice == 0 -> RoundedCornerShape(topStart = RadiosRedact.celda, topEnd = RadiosRedact.celda)
                                indice == coincidencias.lastIndex -> RoundedCornerShape(bottomStart = RadiosRedact.celda, bottomEnd = RadiosRedact.celda)
                                else -> RectangleShape
                            }
                            Column(Modifier.fillMaxWidth().clip(forma).background(colores.celda)) {
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = ListasRedact.altoMinimoCelda)
                                        .pulsable(
                                            alPulsar = { alAbrir(archivo.ruta, c.linea, c.columna) },
                                            etiqueta = "${archivo.ruta}, línea ${c.linea}: ${c.textoLinea.trim()}",
                                            formaFoco = forma
                                        )
                                        .padding(horizontal = espacio.dieciseis, vertical = espacio.ocho),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    BasicText(
                                        "${c.linea}",
                                        style = tipos.codigo.copy(color = colores.textoSecundario),
                                        modifier = Modifier.width(36.dp)
                                    )
                                    BasicText(
                                        c.textoLinea.trim(),
                                        style = tipos.codigo.copy(color = colores.texto),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (indice < coincidencias.lastIndex) {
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
            r == null && o.consulta.isEmpty() -> {
                EstadoVacio(
                    icono = Icons.Rounded.Folder,
                    titulo = "Busca en todo el proyecto",
                    descripcion = "Admite mayúsculas, palabra completa, expresiones regulares y filtros de archivos."
                )
            }
        }
    }

    if (confirmar) {
        val r = estado.resultado
        Dialog(
            onDismissRequest = { confirmar = false },
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
        ) {
            Alerta(
                visible = true,
                titulo = "Reemplazar todo",
                mensaje = "Se reemplazarán ${r?.total ?: 0} coincidencia(s) en ${r?.archivos?.size ?: 0} archivo(s) y se guardarán en disco. Podrás deshacer solo en los archivos abiertos.",
                alCerrar = { confirmar = false },
                botones = listOf(
                    BotonAlerta("Cancelar", { confirmar = false }),
                    BotonAlerta("Reemplazar", { confirmar = false; vm.reemplazarEn(null) }, EstiloBotonAlerta.Destructivo)
                )
            )
        }
    }
}
