package pe.redactcode.aplicacion.funcionalidades.espacio.paleta

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.componentes.CampoBusqueda
import pe.redactcode.aplicacion.base.diseno.componentes.CampoTexto
import pe.redactcode.aplicacion.base.diseno.componentes.Celda
import pe.redactcode.aplicacion.base.diseno.componentes.EstadoVacio
import pe.redactcode.aplicacion.base.diseno.componentes.Etiqueta
import pe.redactcode.aplicacion.base.diseno.componentes.FinalCelda
import pe.redactcode.aplicacion.base.diseno.componentes.HojaInferior
import pe.redactcode.aplicacion.base.diseno.componentes.PosicionHoja
import pe.redactcode.aplicacion.funcionalidades.espacio.BotonIcono
import pe.redactcode.nucleo.ide.CoincidenciaDifusa
import pe.redactcode.nucleo.ide.SimboloCodigo

data class ComandoIde(
    val id: String,
    val titulo: String,
    val categoria: String,
    val icono: ImageVector? = null,
    val enMenu: Boolean = false,
    val habilitado: Boolean = true,
    val estaHabilitado: () -> Boolean = { habilitado },
    val ejecutar: () -> Unit
)

enum class ModoPaleta(val prefijo: String, val etiqueta: String, val sugerencia: String) {
    ARCHIVOS("", "Archivos", "Buscar archivo por nombre"),
    COMANDOS(">", "Comandos", "Escribe un comando"),
    SIMBOLOS("@", "Símbolos", "Ir a un símbolo del archivo"),
    LINEA(":", "Línea", "Número de línea")
}

private sealed interface Elemento {
    val titulo: String
    val detalle: String
    val categoriaGrupo: String

    data class Archivo(val ruta: String, val posiciones: List<Int>) : Elemento {
        override val titulo get() = ruta.substringAfterLast('/')
        override val detalle get() = ruta.substringBeforeLast('/', "")
        override val categoriaGrupo get() = detalle.ifEmpty { "Raíz del proyecto" }
    }

    data class Comando(val comando: ComandoIde, val posiciones: List<Int>) : Elemento {
        override val titulo get() = comando.titulo
        override val detalle get() = ""
        override val categoriaGrupo get() = comando.categoria
    }

    data class Simbolo(val simbolo: SimboloCodigo) : Elemento {
        override val titulo get() = simbolo.nombre
        override val detalle get() = "Línea ${simbolo.linea}"
        override val categoriaGrupo get() = simbolo.tipo.nombreVisible
    }
}

@Composable
fun PaletaComandos(
    modoInicial: ModoPaleta,
    archivos: List<String>,
    comandos: List<ComandoIde>,
    simbolos: () -> List<SimboloCodigo>,
    alAbrirArchivo: (String) -> Unit,
    alIrALinea: (Int) -> Unit,
    alIrASimbolo: (SimboloCodigo) -> Unit,
    alCerrar: () -> Unit
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    var modo by remember(modoInicial) { mutableStateOf(modoInicial) }
    var consulta by remember(modoInicial) { mutableStateOf("") }
    val foco = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { foco.requestFocus() } }
    val listaSimbolos = remember { simbolos() }

    val elementos: List<Elemento> = remember(modo, consulta, archivos, comandos, listaSimbolos) {
        when (modo) {
            ModoPaleta.ARCHIVOS -> CoincidenciaDifusa.filtrar(consulta, archivos, { it }, 80).map { Elemento.Archivo(it.elemento, it.posiciones) }
            ModoPaleta.COMANDOS -> CoincidenciaDifusa.filtrar(consulta, comandos.filter { it.estaHabilitado() }, { "${it.categoria}: ${it.titulo}" }, 80).map { Elemento.Comando(it.elemento, emptyList()) }
            ModoPaleta.SIMBOLOS -> CoincidenciaDifusa.filtrar(consulta, listaSimbolos, { it.nombre }, 120).map { Elemento.Simbolo(it.elemento) }
            ModoPaleta.LINEA -> emptyList()
        }
    }
    val grupos = remember(elementos) {
        elementos.groupBy { it.categoriaGrupo }.entries.toList()
    }

    fun cambiarEntrada(nuevo: String) {
        val m = ModoPaleta.entries.firstOrNull { it.prefijo.isNotEmpty() && nuevo.startsWith(it.prefijo) }
        if (m != null && m != modo) {
            modo = m
            consulta = nuevo.removePrefix(m.prefijo)
        } else {
            consulta = nuevo
        }
    }

    fun elegir(e: Elemento) {
        alCerrar()
        when (e) {
            is Elemento.Archivo -> alAbrirArchivo(e.ruta)
            is Elemento.Comando -> e.comando.ejecutar()
            is Elemento.Simbolo -> alIrASimbolo(e.simbolo)
        }
    }

    HojaInferior(
        visible = true,
        alCerrar = alCerrar,
        posicionInicial = PosicionHoja.Media,
        permitirCompleta = true
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicText(
                "Paleta de comandos",
                style = tipos.titulo3.copy(color = colores.texto),
                modifier = Modifier.weight(1f).semantics { heading() }
            )
            BotonIcono(Icons.Rounded.Close, "Cerrar paleta", alCerrar)
        }
        Spacer(Modifier.height(espacio.ocho))
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(espacio.ocho)
        ) {
            ModoPaleta.entries.forEach { m ->
                Etiqueta(
                    texto = m.etiqueta,
                    activa = m == modo,
                    alPulsar = { modo = m; consulta = "" }
                )
            }
        }
        Spacer(Modifier.height(espacio.doce))
        if (modo == ModoPaleta.LINEA) {
            CampoTexto(
                valor = consulta,
                alCambiar = ::cambiarEntrada,
                marcador = modo.sugerencia,
                modifier = Modifier.focusRequester(foco),
                opcionesTeclado = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
        } else {
            CampoBusqueda(
                valor = consulta,
                alCambiar = ::cambiarEntrada,
                marcador = modo.sugerencia,
                modifier = Modifier.focusRequester(foco),
                alBuscar = { elementos.firstOrNull()?.let(::elegir) },
                alCancelar = { consulta = "" }
            )
        }
        Spacer(Modifier.height(espacio.doce))

        if (modo == ModoPaleta.LINEA) {
            val n = consulta.toIntOrNull()
            val forma = Redact.formas.celda
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(forma)
                    .background(colores.fondo, forma)
                    .border(1.dp, colores.separador, forma)
            ) {
                Celda(
                    titulo = if (n == null) "Escribe un número de línea" else "Ir a la línea $n",
                    final = if (n != null) FinalCelda.Chevron else FinalCelda.Nada,
                    habilitado = n != null,
                    separador = false,
                    alPulsar = {
                        alCerrar()
                        n?.let(alIrALinea)
                    }
                )
            }
        } else if (grupos.isEmpty()) {
            EstadoVacio(
                icono = Icons.Rounded.Search,
                titulo = if (modo == ModoPaleta.SIMBOLOS && listaSimbolos.isEmpty()) "Sin símbolos" else "Sin resultados",
                descripcion = if (modo == ModoPaleta.SIMBOLOS && listaSimbolos.isEmpty()) {
                    "Este archivo no tiene símbolos reconocidos."
                } else {
                    "No hay coincidencias para tu búsqueda."
                }
            )
        } else {
            LazyColumn(
                Modifier.fillMaxWidth().weight(1f, fill = false),
                contentPadding = PaddingValues(bottom = espacio.ocho),
                verticalArrangement = Arrangement.spacedBy(espacio.doce)
            ) {
                grupos.forEach { (categoria, lista) ->
                    item(key = "cat:$categoria") {
                        val textoEncabezado = if (tipos.encabezadoSeccionEnMayusculas) categoria.uppercase() else categoria
                        val forma = Redact.formas.celda
                        Column(Modifier.fillMaxWidth()) {
                            BasicText(
                                textoEncabezado,
                                modifier = Modifier
                                    .padding(start = espacio.doce, end = espacio.doce, bottom = espacio.ocho)
                                    .semantics { heading() },
                                style = tipos.encabezadoSeccion.copy(color = colores.textoSecundario)
                            )
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(forma)
                                    .background(colores.fondo, forma)
                                    .border(1.dp, colores.separador, forma)
                            ) {
                                lista.forEachIndexed { indice, e ->
                                    Celda(
                                        titulo = e.titulo,
                                        subtitulo = e.detalle.takeIf { it.isNotEmpty() },
                                        final = FinalCelda.Chevron,
                                        separador = indice < lista.lastIndex,
                                        alPulsar = { elegir(e) }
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
