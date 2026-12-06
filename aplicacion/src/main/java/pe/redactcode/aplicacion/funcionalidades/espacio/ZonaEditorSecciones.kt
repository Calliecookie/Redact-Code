package pe.redactcode.aplicacion.funcionalidades.espacio

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.TipoHaptica
import pe.redactcode.aplicacion.base.diseno.componentes.Boton
import pe.redactcode.aplicacion.base.diseno.componentes.BotonIcono
import pe.redactcode.aplicacion.base.diseno.componentes.CampoTexto
import pe.redactcode.aplicacion.base.diseno.componentes.EstiloBoton
import pe.redactcode.aplicacion.base.diseno.componentes.Etiqueta
import pe.redactcode.aplicacion.base.diseno.componentes.MenuContextual
import pe.redactcode.aplicacion.base.diseno.componentes.OpcionMenuContextual
import pe.redactcode.aplicacion.base.diseno.componentes.TamanoBoton
import pe.redactcode.aplicacion.base.diseno.pulsable
import pe.redactcode.aplicacion.funcionalidades.editor.ControladorEditores
import pe.redactcode.aplicacion.funcionalidades.editor.EditorViewModel
import pe.redactcode.aplicacion.funcionalidades.editor.Pestana

private object ZonaEditorConstantes {
    val altoCapsula = 32.dp
    val anchoDegradadoBorde = 24.dp
    val tamanoPuntoModificado = 6.dp
    val tamanoIconoInsignia = 14.dp
    const val FACTOR_TAMANO_PESTANA = 13f / 13.5f
}

@Composable
fun BarraPestanasYEstado(
    pestanas: List<Pestana>,
    activa: String?,
    erroresActivos: Int,
    vm: EditorViewModel,
    alActivar: (String) -> Unit,
    alCerrar: (String) -> Unit,
    alAbrirProblemas: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val scroll = rememberScrollState()
    Row(
        modifier
            .fillMaxWidth()
            .background(colores.fondo)
            .padding(horizontal = espacio.doce),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            Modifier
                .weight(1f)
                .drawWithContent {
                    drawContent()
                    val anchoDegradado = minOf(ZonaEditorConstantes.anchoDegradadoBorde.toPx(), size.width / 3f)
                    if (scroll.canScrollBackward && anchoDegradado > 0f) {
                        drawRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(colores.fondo, Color.Transparent),
                                startX = 0f,
                                endX = anchoDegradado
                            ),
                            topLeft = Offset.Zero,
                            size = Size(anchoDegradado, size.height)
                        )
                    }
                    if (scroll.canScrollForward && anchoDegradado > 0f) {
                        drawRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(Color.Transparent, colores.fondo),
                                startX = size.width - anchoDegradado,
                                endX = size.width
                            ),
                            topLeft = Offset(size.width - anchoDegradado, 0f),
                            size = Size(anchoDegradado, size.height)
                        )
                    }
                }
                .horizontalScroll(scroll),
            horizontalArrangement = Arrangement.spacedBy(espacio.cuatro),
            verticalAlignment = Alignment.CenterVertically
        ) {
            pestanas.forEach { p ->
                val ep = remember(p.ruta) { vm.estadoPestana(p.ruta) }
                val modificada by ep?.modificada?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(false) }
                PestanaBarra(
                    nombre = p.nombre,
                    activa = p.ruta == activa,
                    modificada = modificada,
                    totalPestanas = pestanas.size,
                    alActivar = { alActivar(p.ruta) },
                    alCerrar = { alCerrar(p.ruta) },
                    alCerrarOtras = {
                        pestanas.filter { it.ruta != p.ruta }.forEach { alCerrar(it.ruta) }
                    }
                )
            }
        }
        Spacer(Modifier.width(espacio.ocho))
        InsigniaEstado(errores = erroresActivos, alPulsar = alAbrirProblemas)
    }
}

@Composable
fun PestanaBarra(
    nombre: String,
    activa: Boolean,
    modificada: Boolean,
    totalPestanas: Int = 1,
    alActivar: () -> Unit,
    alCerrar: () -> Unit,
    alCerrarOtras: () -> Unit = {}
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val anim = Redact.movimiento.animaciones
    val forma = Redact.formas.capsula
    val fondo by animateColorAsState(
        targetValue = if (activa) colores.celdaAlta else Color.Transparent,
        animationSpec = if (anim) tween(150) else snap(),
        label = "pestana"
    )
    val estiloTexto = tipos.codigo.copy(
        fontSize = tipos.codigo.fontSize * ZonaEditorConstantes.FACTOR_TAMANO_PESTANA,
        lineHeight = tipos.codigo.lineHeight * ZonaEditorConstantes.FACTOR_TAMANO_PESTANA,
        fontWeight = if (activa) FontWeight.SemiBold else FontWeight.Normal,
        color = if (activa) colores.texto else colores.textoSecundario
    )
    val opciones = remember(nombre, totalPestanas) {
        buildList {
            add(OpcionMenuContextual("Cerrar $nombre", Icons.Rounded.Close) { alCerrar() })
            if (totalPestanas > 1) {
                add(OpcionMenuContextual("Cerrar otras") { alCerrarOtras() })
            }
        }
    }
    MenuContextual(
        opciones = opciones,
        alPulsar = alActivar
    ) {
        Row(
            Modifier
                .defaultMinSize(minHeight = ZonaEditorConstantes.altoCapsula)
                .background(fondo, forma)
                .semantics {
                    contentDescription = "Pestaña $nombre" + if (modificada) ", modificada" else ""
                    selected = activa
                    role = Role.Tab
                    customActions = listOf(
                        CustomAccessibilityAction("Cerrar $nombre") {
                            alCerrar()
                            true
                        }
                    )
                }
                .padding(horizontal = espacio.doce, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            BasicText(
                nombre,
                style = estiloTexto,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 180.dp)
            )
            if (modificada) {
                Box(
                    Modifier
                        .size(ZonaEditorConstantes.tamanoPuntoModificado)
                        .background(colores.acento, CircleShape)
                )
            }
        }
    }
}

@Composable
fun InsigniaEstado(
    errores: Int,
    alPulsar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val forma = Redact.formas.capsula
    val sinErrores = errores == 0
    val icono = if (sinErrores) Icons.Rounded.Check else Icons.Rounded.ErrorOutline
    val colorEstado = if (sinErrores) colores.exito else colores.error
    val texto = when {
        sinErrores -> "Sin errores"
        errores == 1 -> "1 error"
        else -> "$errores errores"
    }
    val descripcion = "$texto. Abrir problemas"
    Box(
        modifier.pulsable(
            alPulsar = alPulsar,
            etiqueta = descripcion,
            haptica = TipoHaptica.Suave,
            formaFoco = forma
        ),
        contentAlignment = Alignment.Center
    ) {
        Row(
            Modifier
                .defaultMinSize(minHeight = ZonaEditorConstantes.altoCapsula)
                .background(colores.celda, forma)
                .border(1.dp, colores.separador, forma)
                .padding(horizontal = espacio.doce, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(espacio.cuatro)
        ) {
            Image(
                painter = rememberVectorPainter(icono),
                contentDescription = null,
                modifier = Modifier.size(ZonaEditorConstantes.tamanoIconoInsignia),
                colorFilter = ColorFilter.tint(colorEstado)
            )
            BasicText(
                texto,
                style = tipos.nota.copy(color = colorEstado, fontWeight = FontWeight.SemiBold)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BarraBusquedaArchivo(
    controlador: ControladorEditores,
    alCerrar: () -> Unit
) {
    var consulta by remember { mutableStateOf("") }
    var reemplazo by remember { mutableStateOf("") }
    var mayusculas by remember { mutableStateOf(false) }
    var palabra by remember { mutableStateOf(false) }
    var total by remember { mutableIntStateOf(0) }
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    LaunchedEffect(consulta, mayusculas, palabra) {
        controlador.buscar(consulta, mayusculas, palabra)
        delay(250)
        total = controlador.coincidencias()
    }
    Column(
        Modifier
            .fillMaxWidth()
            .background(colores.celda)
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = espacio.doce, vertical = espacio.ocho),
            verticalArrangement = Arrangement.spacedBy(espacio.ocho)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(espacio.cuatro)
            ) {
                CampoTexto(
                    valor = consulta,
                    alCambiar = { consulta = it },
                    modifier = Modifier.weight(1f),
                    marcador = "Buscar"
                )
                BotonIcono(Icons.Rounded.KeyboardArrowUp, "Anterior", { controlador.anterior() })
                BotonIcono(Icons.Rounded.KeyboardArrowDown, "Siguiente", { controlador.siguiente() })
                BotonIcono(Icons.Rounded.Close, "Cerrar búsqueda", alCerrar)
            }
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(espacio.ocho)
            ) {
                CampoTexto(
                    valor = reemplazo,
                    alCambiar = { reemplazo = it },
                    modifier = Modifier.weight(1f),
                    marcador = "Reemplazar con"
                )
                Boton(
                    texto = "Uno",
                    alPulsar = { controlador.reemplazarActual(reemplazo) },
                    estilo = EstiloBoton.Secundario,
                    tamano = TamanoBoton.Pequeno,
                    habilitado = consulta.isNotEmpty()
                )
                Boton(
                    texto = "Todos",
                    alPulsar = { controlador.reemplazarTodo(reemplazo) },
                    estilo = EstiloBoton.Tintado,
                    tamano = TamanoBoton.Pequeno,
                    habilitado = consulta.isNotEmpty()
                )
            }
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(espacio.ocho),
                verticalArrangement = Arrangement.spacedBy(espacio.cuatro)
            ) {
                Etiqueta("Aa", activa = mayusculas, alPulsar = { mayusculas = !mayusculas })
                Etiqueta("Palabra completa", activa = palabra, alPulsar = { palabra = !palabra })
                if (consulta.isNotEmpty()) {
                    BasicText(
                        "$total coincidencias",
                        style = tipos.nota.copy(color = colores.textoSecundario),
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(colores.separador))
    }
}
