package pe.redactcode.aplicacion.funcionalidades.espacio

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.NoteAdd
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.automirrored.rounded.ViewSidebar
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.KeyboardHide
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.UnfoldLess
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pe.redactcode.aplicacion.base.diseno.NivelCristal
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.componentes.Boton
import pe.redactcode.aplicacion.base.diseno.componentes.BotonesRedact
import pe.redactcode.aplicacion.base.diseno.componentes.CampoTexto
import pe.redactcode.aplicacion.base.diseno.componentes.Celda
import pe.redactcode.aplicacion.base.diseno.componentes.EstiloBoton
import pe.redactcode.aplicacion.base.diseno.componentes.FinalCelda
import pe.redactcode.aplicacion.base.diseno.componentes.GrupoLista
import pe.redactcode.aplicacion.base.diseno.componentes.HojaInferior
import pe.redactcode.aplicacion.base.diseno.componentes.MenuContextual
import pe.redactcode.aplicacion.base.diseno.componentes.OpcionMenuContextual
import pe.redactcode.aplicacion.base.diseno.componentes.TamanoBoton
import pe.redactcode.aplicacion.base.diseno.componentes.rememberEstadoMenuContextual
import pe.redactcode.aplicacion.base.diseno.cristal
import pe.redactcode.aplicacion.base.diseno.pulsable
import pe.redactcode.aplicacion.funcionalidades.editor.ControladorEditores
import pe.redactcode.aplicacion.funcionalidades.editor.EditorViewModel
import pe.redactcode.aplicacion.funcionalidades.espacio.paleta.ComandoIde
import pe.redactcode.nucleo.modelo.Lenguaje

private val ID_COMANDOS_MENU_DIRECTO = setOf(
    "guardar",
    "buscar_archivo",
    "nuevo_archivo",
    "formatear",
    "publicar_archivo",
    "ajustes"
)

@Composable
fun BarraSuperior(
    activa: String?,
    nombreArchivo: String?,
    nombreProyecto: String?,
    lenguajeActivo: Lenguaje?,
    ejecutando: Boolean,
    vm: EditorViewModel,
    controlador: ControladorEditores,
    alVolver: () -> Unit,
    alAlternarLateral: () -> Unit,
    alPaleta: () -> Unit,
    comandos: List<ComandoIde>,
    mostrarBotonLateral: Boolean = true
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val hayPestana = activa != null
    val ep = remember(activa) { activa?.let(vm::estadoPestana) }
    val modificada by ep?.modificada?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(false) }
    val estadoMenu = rememberEstadoMenuContextual()
    var hojaHerramientas by remember { mutableStateOf(false) }
    var dialogoMoverLinea by remember { mutableStateOf(false) }
    val seleccionActiva = controlador.estadoSeleccion.activa

    val porId = remember(comandos) { comandos.associateBy { it.id } }
    val opcionesMenu = remember(comandos, modificada, hayPestana, seleccionActiva, lenguajeActivo, porId) {
        buildList {
            if (modificada) {
                add(OpcionMenuContextual("Guardar", Icons.Rounded.Save) { vm.guardar() })
            }
            porId["buscar_archivo"]?.takeIf { hayPestana && it.estaHabilitado() }?.let { c ->
                add(OpcionMenuContextual("Buscar en el archivo", Icons.Rounded.Search) { c.ejecutar() })
            }
            if (hayPestana && seleccionActiva) {
                add(
                    OpcionMenuContextual("Ampliar selección", Icons.Rounded.UnfoldMore) {
                        controlador.ampliarSeleccion(lenguajeActivo ?: Lenguaje.TEXTO)
                    }
                )
                add(
                    OpcionMenuContextual("Reducir selección", Icons.Rounded.UnfoldLess) {
                        controlador.reducirSeleccion()
                    }
                )
                add(
                    OpcionMenuContextual("Mover selección a la línea…", Icons.Rounded.SwapVert) {
                        dialogoMoverLinea = true
                    }
                )
            }
            if (hayPestana) {
                add(OpcionMenuContextual("Ocultar teclado", Icons.Rounded.KeyboardHide) { controlador.ocultarTeclado() })
            }
            add(OpcionMenuContextual("Paleta de comandos", Icons.Rounded.Terminal) { alPaleta() })
            add(OpcionMenuContextual("Panel lateral", Icons.AutoMirrored.Rounded.ViewSidebar) { alAlternarLateral() })
            porId["nuevo_archivo"]?.let { c ->
                add(OpcionMenuContextual("Nuevo archivo", Icons.AutoMirrored.Rounded.NoteAdd) { c.ejecutar() })
            }
            porId["formatear"]?.takeIf { hayPestana && it.estaHabilitado() }?.let { c ->
                add(OpcionMenuContextual("Formatear", Icons.Rounded.AutoFixHigh) { c.ejecutar() })
            }
            porId["publicar_archivo"]?.takeIf { it.estaHabilitado() }?.let { c ->
                add(OpcionMenuContextual("Publicar en GitHub", Icons.Rounded.Upload) { c.ejecutar() })
            }
            add(OpcionMenuContextual("Más herramientas…", Icons.Rounded.Build) { hojaHerramientas = true })
            porId["ajustes"]?.let { c ->
                add(OpcionMenuContextual("Abrir ajustes", Icons.Rounded.Settings, separadorAntes = true) { c.ejecutar() })
            }
        }
    }

    val tituloCentro = nombreProyecto?.takeIf { it.isNotBlank() } ?: (nombreArchivo ?: "Editor")
    val subtituloCentro = if (hayPestana && lenguajeActivo != null) lenguajeActivo.nombreVisible else null

    Column(Modifier.fillMaxWidth().background(colores.fondo)) {
        Layout(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = espacio.ocho, vertical = espacio.cuatro),
            content = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(espacio.cuatro)
                ) {
                    Row(
                        Modifier
                            .pulsable(
                                alPulsar = alVolver,
                                etiqueta = "Volver a proyectos",
                                formaFoco = Redact.formas.etiqueta
                            )
                            .padding(horizontal = espacio.cuatro, vertical = espacio.cuatro),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = rememberVectorPainter(Icons.AutoMirrored.Rounded.KeyboardArrowLeft),
                            contentDescription = null,
                            modifier = Modifier.size(24.dp),
                            colorFilter = ColorFilter.tint(colores.acento)
                        )
                        Spacer(Modifier.width(espacio.cuatro))
                        BasicText(
                            "Proyectos",
                            style = tipos.cuerpo.copy(color = colores.acento),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (mostrarBotonLateral) {
                        BotonIcono(Icons.Rounded.Folder, "Abrir panel de archivos", alAlternarLateral)
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.semantics { heading() }
                ) {
                    BasicText(
                        tituloCentro,
                        style = tipos.destacado.copy(color = colores.texto, textAlign = TextAlign.Center),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (subtituloCentro != null) {
                        BasicText(
                            subtituloCentro,
                            style = tipos.nota.copy(color = colores.textoSecundario, textAlign = TextAlign.Center),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(espacio.cuatro),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MenuContextual(
                        opciones = opcionesMenu,
                        estado = estadoMenu,
                        alPulsar = { estadoMenu.abrir() }
                    ) {
                        Box(
                            Modifier
                                .size(BotonesRedact.diametroBotonIcono)
                                .cristal(CircleShape, NivelCristal.Control, conSombra = false, recortar = false)
                                .semantics { contentDescription = "Más opciones" },
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = rememberVectorPainter(Icons.Rounded.MoreHoriz),
                                contentDescription = null,
                                modifier = Modifier.size(BotonesRedact.tamanoIconoBotonIcono),
                                colorFilter = ColorFilter.tint(colores.texto)
                            )
                        }
                    }

                    Boton(
                        texto = if (ejecutando) "Detener" else "Ejecutar",
                        alPulsar = { if (ejecutando) vm.detenerEjecucion() else vm.ejecutar() },
                        modifier = Modifier.semantics {
                            contentDescription = if (ejecutando) "Detener" else "Ejecutar"
                        },
                        estilo = if (ejecutando) EstiloBoton.Destructivo else EstiloBoton.Principal,
                        tamano = TamanoBoton.Pequeno,
                        icono = if (ejecutando) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                        habilitado = ejecutando || hayPestana
                    )
                }
            }
        ) { medibles, restricciones ->
            val anchoMax = restricciones.maxWidth
            val sueltas = restricciones.copy(minWidth = 0, minHeight = 0)
            val separacion = 8.dp.roundToPx()
            val fin = medibles[2].measure(sueltas.copy(maxWidth = anchoMax))
            val inicioNatural = medibles[0].measure(sueltas.copy(maxWidth = anchoMax))
            val centroIntrinseco = medibles[1].maxIntrinsicWidth(restricciones.maxHeight)
            val minimoCentro = minOf(centroIntrinseco, 84.dp.roundToPx())

            val cabeEnUnaFila = inicioNatural.width + separacion + minimoCentro + separacion + fin.width <= anchoMax

            if (cabeEnUnaFila) {
                val anchoLibreCentro = (anchoMax - inicioNatural.width - fin.width - separacion * 2).coerceAtLeast(0)
                val centro = medibles[1].measure(
                    Constraints(
                        minWidth = 0,
                        maxWidth = anchoLibreCentro,
                        minHeight = 0,
                        maxHeight = restricciones.maxHeight
                    )
                )
                val altoMinimo = 48.dp.roundToPx()
                val alto = maxOf(altoMinimo, inicioNatural.height, centro.height, fin.height)
                layout(anchoMax, alto) {
                    inicioNatural.placeRelative(0, (alto - inicioNatural.height) / 2)
                    fin.placeRelative(anchoMax - fin.width, (alto - fin.height) / 2)
                    val xIdeal = (anchoMax - centro.width) / 2
                    val xMin = inicioNatural.width + separacion
                    val xMax = (anchoMax - fin.width - centro.width - separacion).coerceAtLeast(xMin)
                    centro.placeRelative(xIdeal.coerceIn(xMin, xMax), (alto - centro.height) / 2)
                }
            } else if (inicioNatural.width + separacion + fin.width <= anchoMax) {
                val centro = medibles[1].measure(
                    Constraints(minWidth = 0, maxWidth = anchoMax, minHeight = 0, maxHeight = restricciones.maxHeight)
                )
                val altoFila1 = maxOf(48.dp.roundToPx(), inicioNatural.height, fin.height)
                val altoTotal = altoFila1 + 4.dp.roundToPx() + centro.height
                layout(anchoMax, altoTotal) {
                    inicioNatural.placeRelative(0, (altoFila1 - inicioNatural.height) / 2)
                    fin.placeRelative(anchoMax - fin.width, (altoFila1 - fin.height) / 2)
                    centro.placeRelative((anchoMax - centro.width) / 2, altoFila1 + 4.dp.roundToPx())
                }
            } else {
                val centro = medibles[1].measure(
                    Constraints(minWidth = 0, maxWidth = anchoMax, minHeight = 0, maxHeight = restricciones.maxHeight)
                )
                val gap = 4.dp.roundToPx()
                val altoFila1 = maxOf(48.dp.roundToPx(), inicioNatural.height)
                val altoFila2 = maxOf(48.dp.roundToPx(), fin.height)
                val altoTotal = altoFila1 + gap + altoFila2 + gap + centro.height
                layout(anchoMax, altoTotal) {
                    inicioNatural.placeRelative(0, (altoFila1 - inicioNatural.height) / 2)
                    fin.placeRelative(anchoMax - fin.width, altoFila1 + gap + (altoFila2 - fin.height) / 2)
                    centro.placeRelative((anchoMax - centro.width) / 2, altoFila1 + gap + altoFila2 + gap)
                }
            }
        }
    }

    val comandosRestantes = remember(comandos) {
        comandos.filter { it.enMenu && it.id !in ID_COMANDOS_MENU_DIRECTO }
    }
    HojaInferior(
        visible = hojaHerramientas,
        alCerrar = { hojaHerramientas = false }
    ) {
        BasicText(
            "Herramientas",
            style = tipos.titulo3.copy(color = colores.texto),
            modifier = Modifier.padding(bottom = espacio.doce).semantics { heading() }
        )
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(espacio.doce)
        ) {
            GrupoLista {
                Celda(
                    titulo = "Deshacer",
                    icono = {
                        Image(
                            rememberVectorPainter(Icons.AutoMirrored.Rounded.Undo),
                            null,
                            Modifier.size(20.dp),
                            colorFilter = ColorFilter.tint(colores.textoSecundario)
                        )
                    },
                    habilitado = hayPestana,
                    alPulsar = {
                        hojaHerramientas = false
                        controlador.deshacer()
                    }
                )
                Celda(
                    titulo = "Rehacer",
                    icono = {
                        Image(
                            rememberVectorPainter(Icons.AutoMirrored.Rounded.Redo),
                            null,
                            Modifier.size(20.dp),
                            colorFilter = ColorFilter.tint(colores.textoSecundario)
                        )
                    },
                    habilitado = hayPestana,
                    separador = false,
                    alPulsar = {
                        hojaHerramientas = false
                        controlador.rehacer()
                    }
                )
            }
            if (comandosRestantes.isNotEmpty() || porId["guardar_todo"] != null) {
                GrupoLista {
                    val lista = buildList {
                        porId["guardar_todo"]?.let(::add)
                        addAll(comandosRestantes)
                    }
                    lista.forEachIndexed { indice, comando ->
                        Celda(
                            titulo = comando.titulo,
                            subtitulo = comando.categoria,
                            final = FinalCelda.Chevron,
                            habilitado = comando.estaHabilitado(),
                            separador = indice < lista.lastIndex,
                            alPulsar = {
                                hojaHerramientas = false
                                comando.ejecutar()
                            }
                        )
                    }
                }
            }
        }
    }

    if (dialogoMoverLinea) {
        DialogoMoverSeleccionALinea(
            totalLineas = controlador.totalLineasActivas(),
            alConfirmar = { linea ->
                dialogoMoverLinea = false
                controlador.moverSeleccionALinea(linea)
            },
            alCerrar = { dialogoMoverLinea = false }
        )
    }
}

@Composable
private fun DialogoMoverSeleccionALinea(
    totalLineas: Int,
    alConfirmar: (Int) -> Unit,
    alCerrar: () -> Unit
) {
    var textoLinea by remember { mutableStateOf("") }
    val maximo = totalLineas.coerceAtLeast(1)
    val numero = textoLinea.trim().toIntOrNull()
    val error = when {
        textoLinea.isEmpty() -> null
        numero == null || numero !in 1..maximo -> "Ingresa una línea entre 1 y $maximo"
        else -> null
    }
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
                "Mover selección a la línea",
                style = tipos.titulo3.copy(color = colores.texto),
                modifier = Modifier.semantics { heading() }
            )
            CampoTexto(
                valor = textoLinea,
                alCambiar = { textoLinea = it },
                marcador = "Número de línea (1 a $maximo)",
                error = error,
                opcionesTeclado = KeyboardOptions(keyboardType = KeyboardType.Number)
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
                    texto = "Mover",
                    alPulsar = { numero?.let(alConfirmar) },
                    modifier = Modifier.weight(1f),
                    estilo = EstiloBoton.Principal,
                    tamano = TamanoBoton.Mediano,
                    habilitado = numero != null && error == null
                )
            }
        }
    }
}
