package pe.redactcode.aplicacion.funcionalidades.inicio

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import pe.redactcode.aplicacion.base.base_datos.ProyectoEntidad
import pe.redactcode.aplicacion.base.diseno.ColoresRedact
import pe.redactcode.aplicacion.base.diseno.FormaContinua
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.componentes.Celda
import pe.redactcode.aplicacion.base.diseno.componentes.EtiquetasRedact
import pe.redactcode.aplicacion.base.diseno.componentes.FinalCelda
import pe.redactcode.aplicacion.base.diseno.componentes.GrupoLista
import pe.redactcode.aplicacion.base.diseno.componentes.IconoRedact
import pe.redactcode.aplicacion.base.diseno.componentes.Tarjeta
import pe.redactcode.aplicacion.base.diseno.componentes.TarjetaMarca
import pe.redactcode.aplicacion.base.diseno.componentes.TextoConteo
import pe.redactcode.aplicacion.base.diseno.componentes.rememberProgresoAnimado
import pe.redactcode.aplicacion.base.diseno.pulsable
import pe.redactcode.aplicacion.datos.ArchivoReciente
import pe.redactcode.aplicacion.datos.ResumenActividad
import pe.redactcode.nucleo.modelo.Lenguaje
import pe.redactcode.nucleo.proyectos.CatalogoProyectosGuiados
import java.time.format.TextStyle
import java.util.Locale

private val formaBarraGrafico = FormaContinua(4.dp)

internal fun siglaLenguajeInicio(lenguaje: Lenguaje): String = when (lenguaje) {
    Lenguaje.PYTHON -> "py"
    Lenguaje.JAVASCRIPT -> "js"
    Lenguaje.HTML -> "web"
    Lenguaje.CSS -> "css"
    Lenguaje.JSON -> "json"
    Lenguaje.TEXTO -> "txt"
}

internal fun colorLenguajeRedact(lenguaje: Lenguaje, colores: ColoresRedact): Color = when (lenguaje) {
    Lenguaje.PYTHON -> colores.editor.funcion
    Lenguaje.JAVASCRIPT -> colores.editor.numero
    Lenguaje.HTML -> colores.editor.palabraClave
    Lenguaje.CSS -> colores.editor.tipo
    Lenguaje.JSON -> colores.editor.cadena
    Lenguaje.TEXTO -> colores.textoSecundario
}

internal fun fondoInsigniaLenguaje(lenguaje: Lenguaje, colores: ColoresRedact, sobreMarca: Boolean): Color {
    if (sobreMarca) return colores.celda
    val tinte = colorLenguajeRedact(lenguaje, colores)
    return tinte.copy(alpha = if (colores.esOscuro) 0.16f else 0.07f)
}

@Composable
internal fun InsigniaLenguaje(lenguaje: Lenguaje, modifier: Modifier = Modifier, sobreMarca: Boolean = false) {
    val colores = Redact.colores
    val colorTexto = colorLenguajeRedact(lenguaje, colores)
    val fondo = fondoInsigniaLenguaje(lenguaje, colores, sobreMarca)
    val estilo = Redact.tipos.codigo.copy(
        fontSize = Redact.tipos.nota.fontSize,
        lineHeight = Redact.tipos.nota.lineHeight,
        fontWeight = FontWeight.Bold,
        color = colorTexto
    )
    Box(
        modifier
            .defaultMinSize(minWidth = EtiquetasRedact.tamanoCuadro, minHeight = EtiquetasRedact.tamanoCuadro)
            .clip(Redact.formas.etiqueta)
            .background(fondo, Redact.formas.etiqueta)
            .padding(horizontal = Redact.espacio.cuatro)
            .clearAndSetSemantics { contentDescription = lenguaje.nombreVisible },
        contentAlignment = Alignment.Center
    ) {
        BasicText(siglaLenguajeInicio(lenguaje), style = estilo, maxLines = 1)
    }
}

@Composable
internal fun TarjetaContinuar(
    ultimo: ArchivoReciente?,
    primerProyecto: ProyectoEntidad?,
    alAbrirArchivo: (Long, String) -> Unit,
    alAbrirProyecto: (Long) -> Unit,
    alVerProyectos: () -> Unit,
    animarProgreso: Boolean = false
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos

    if (ultimo != null || primerProyecto != null) {
        val proyecto = ultimo?.proyecto ?: primerProyecto!!
        val lenguaje = ultimo?.lenguaje ?: Lenguaje.desdeClave(proyecto.lenguajePrincipal)
        val nombreProyecto = proyecto.nombre
        val detalle = if (ultimo != null) {
            "${ultimo.rutaRelativa} · ${ultimo.lenguaje.nombreVisible}"
        } else {
            proyecto.descripcion.ifBlank { lenguaje.nombreVisible }
        }
        val abrir: () -> Unit = if (ultimo != null) {
            { alAbrirArchivo(ultimo.proyecto.id, ultimo.rutaRelativa) }
        } else {
            { alAbrirProyecto(proyecto.id) }
        }
        val guiado = remember(proyecto.proyectoGuiadoId) {
            proyecto.proyectoGuiadoId?.let { CatalogoProyectosGuiados.buscar(it) }
        }

        TarjetaMarca(alPulsar = abrir) { colorContenido ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(espacio.ocho)) {
                InsigniaLenguaje(lenguaje, sobreMarca = true)
                BasicText(
                    "CONTINUAR",
                    style = tipos.encabezadoSeccion.copy(color = colorContenido)
                )
            }
            Spacer(Modifier.height(espacio.doce))
            BasicText(
                nombreProyecto,
                style = tipos.titulo2.copy(color = colorContenido),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(espacio.cuatro))
            BasicText(
                detalle,
                style = tipos.subtitulo.copy(color = colorContenido)
            )
            if (guiado != null && guiado.pasos.isNotEmpty()) {
                val total = guiado.pasos.size
                val completados = proyecto.pasoActual.coerceIn(0, total)
                val avance = completados / total.toFloat()
                val progresoAnimado = rememberProgresoAnimado(avance, animarProgreso)
                Spacer(Modifier.height(espacio.doce))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(Redact.formas.capsula)
                        .background(colorContenido.copy(alpha = 0.25f))
                        .drawBehind {
                            val ancho = size.width * progresoAnimado.value
                            if (ancho > 0f) {
                                drawRoundRect(
                                    color = colorContenido,
                                    size = Size(ancho, size.height),
                                    cornerRadius = CornerRadius(size.height / 2f)
                                )
                            }
                        }
                )
                Spacer(Modifier.height(espacio.cuatro))
                TextoConteo(
                    valor = completados,
                    animarAlMostrar = animarProgreso,
                    style = tipos.nota.copy(color = colorContenido)
                ) { n ->
                    "Paso $n de $total"
                }
            }
            Spacer(Modifier.height(espacio.dieciseis))
            Row(
                Modifier
                    .defaultMinSize(minHeight = 44.dp)
                    .background(colores.celda, Redact.formas.capsula)
                    .padding(horizontal = espacio.dieciseis, vertical = espacio.ocho),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(espacio.ocho)
            ) {
                BasicText(
                    "Abrir proyecto",
                    style = tipos.llamada.copy(color = colores.texto, fontWeight = FontWeight.SemiBold)
                )
                IconoRedact(Icons.AutoMirrored.Rounded.ArrowForward, colores.texto, 18.dp)
            }
        }
    } else {
        TarjetaMarca(alPulsar = alVerProyectos) { colorContenido ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(espacio.ocho)) {
                IconoRedact(Icons.Rounded.Code, colorContenido, 22.dp)
                BasicText(
                    "EMPIEZA AQUÍ",
                    style = tipos.encabezadoSeccion.copy(color = colorContenido)
                )
            }
            Spacer(Modifier.height(espacio.doce))
            BasicText(
                "Crea tu primer proyecto",
                style = tipos.titulo2.copy(color = colorContenido)
            )
            Spacer(Modifier.height(espacio.cuatro))
            BasicText(
                "Python, JavaScript o una página web",
                style = tipos.subtitulo.copy(color = colorContenido)
            )
            Spacer(Modifier.height(espacio.dieciseis))
            Row(
                Modifier
                    .defaultMinSize(minHeight = 44.dp)
                    .background(colores.celda, Redact.formas.capsula)
                    .padding(horizontal = espacio.dieciseis, vertical = espacio.ocho),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(espacio.ocho)
            ) {
                IconoRedact(Icons.Rounded.Add, colores.texto, 18.dp)
                BasicText(
                    "Crear proyecto",
                    style = tipos.llamada.copy(color = colores.texto, fontWeight = FontWeight.SemiBold)
                )
            }
        }
    }
}

@Composable
internal fun AccesosRapidos(
    apilar: Boolean,
    alNuevoProyecto: () -> Unit,
    alRetoDelDia: () -> Unit,
    alAbrirMentor: () -> Unit
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val opciones = listOf(
        Triple("Nuevo proyecto", Icons.Rounded.Add, alNuevoProyecto),
        Triple("Reto del día", Icons.Rounded.Bolt, alRetoDelDia),
        Triple("Mentor", Icons.Rounded.Psychology, alAbrirMentor)
    )
    if (apilar) {
        GrupoLista(encabezado = "Accesos rápidos") {
            opciones.forEachIndexed { indice, (etiqueta, icono, accion) ->
                Celda(
                    titulo = etiqueta,
                    icono = {
                        Box(
                            Modifier
                                .size(EtiquetasRedact.tamanoCuadro)
                                .background(colores.acentoSuave, Redact.formas.etiqueta),
                            contentAlignment = Alignment.Center
                        ) {
                            IconoRedact(icono, colores.textoTintado, EtiquetasRedact.tamanoIconoCuadro)
                        }
                    },
                    final = FinalCelda.Chevron,
                    separador = indice < opciones.lastIndex,
                    alPulsar = accion
                )
            }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(espacio.ocho)) {
            CabeceraSeccion(titulo = "Accesos rápidos")
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = espacio.margenPantalla),
                horizontalArrangement = Arrangement.spacedBy(espacio.doce)
            ) {
                opciones.forEach { (etiqueta, icono, accion) ->
                    Tarjeta(
                        modifier = Modifier.weight(1f),
                        alPulsar = accion,
                        relleno = PaddingValues(horizontal = espacio.ocho, vertical = espacio.doce)
                    ) {
                        Column(
                            Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(espacio.ocho)
                        ) {
                            Box(
                                Modifier
                                    .size(EtiquetasRedact.tamanoCuadro)
                                    .background(colores.acentoSuave, Redact.formas.etiqueta),
                                contentAlignment = Alignment.Center
                            ) {
                                IconoRedact(icono, colores.textoTintado, EtiquetasRedact.tamanoIconoCuadro)
                            }
                            BasicText(
                                etiqueta,
                                style = tipos.nota.copy(
                                    color = colores.texto,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun CabeceraSeccion(
    titulo: String,
    modifier: Modifier = Modifier,
    accion: String? = null,
    alPulsarAccion: (() -> Unit)? = null
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    Row(
        modifier
            .fillMaxWidth()
            .padding(
                start = espacio.margenPantalla + espacio.dieciseis,
                end = espacio.margenPantalla + espacio.ocho,
                bottom = espacio.ocho
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val textoEncabezado = if (tipos.encabezadoSeccionEnMayusculas) titulo.uppercase() else titulo
        BasicText(
            textoEncabezado,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
            style = tipos.encabezadoSeccion.copy(color = colores.textoSecundario)
        )
        if (accion != null && alPulsarAccion != null) {
            Box(
                Modifier
                    .pulsable(alPulsar = alPulsarAccion, formaFoco = Redact.formas.etiqueta)
                    .padding(horizontal = espacio.ocho, vertical = espacio.cuatro),
                contentAlignment = Alignment.Center
            ) {
                BasicText(
                    accion,
                    style = tipos.subtitulo.copy(color = colores.acento, fontWeight = FontWeight.SemiBold)
                )
            }
        }
    }
}

@Composable
fun GraficoSemana(resumen: ResumenActividad?, animarAlMostrar: Boolean = false) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val dias = resumen?.semana.orEmpty()
    val maximo = (dias.maxOfOrNull { it.second } ?: 0).coerceAtLeast(10)
    val descripcion = dias.joinToString(", ") {
        "${it.first.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.forLanguageTag("es-PE"))}: ${it.second} minutos"
    }
    Row(
        Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 84.dp)
            .semantics { contentDescription = "Minutos de práctica de la semana: $descripcion" },
        horizontalArrangement = Arrangement.spacedBy(espacio.ocho),
        verticalAlignment = Alignment.Bottom
    ) {
        dias.forEach { (dia, minutos) ->
            val activo = minutos > 0
            val altoBarra = (56f * (minutos.toFloat() / maximo)).coerceAtLeast(3f).dp
            val progresoBarra = rememberProgresoAnimado(if (activo) 1f else 0f, animarAlMostrar)
            Column(
                Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom
            ) {
                Box(Modifier.fillMaxWidth().height(56.dp), contentAlignment = Alignment.BottomCenter) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(altoBarra)
                            .clip(formaBarraGrafico)
                            .then(if (activo) Modifier else Modifier.border(1.dp, colores.separador, formaBarraGrafico))
                            .drawBehind {
                                if (activo) {
                                    val altoLleno = size.height * progresoBarra.value
                                    if (altoLleno > 0f) {
                                        drawRect(
                                            color = colores.acento,
                                            topLeft = Offset(0f, size.height - altoLleno),
                                            size = Size(size.width, altoLleno)
                                        )
                                    }
                                } else {
                                    drawRect(colores.celdaAlta)
                                }
                            }
                    )
                }
                Spacer(Modifier.height(6.dp))
                BasicText(
                    dia.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.forLanguageTag("es-PE")).uppercase(),
                    style = tipos.leyenda.copy(color = colores.textoSecundario)
                )
            }
        }
    }
}
