package pe.redactcode.aplicacion.funcionalidades.espacio

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pe.redactcode.aplicacion.base.diseno.PulsableRedact
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.TipoHaptica
import pe.redactcode.aplicacion.base.diseno.pulsable
import pe.redactcode.aplicacion.funcionalidades.editor.EditorViewModel
import pe.redactcode.nucleo.modelo.Diagnostico
import pe.redactcode.nucleo.modelo.Lenguaje
import pe.redactcode.nucleo.modelo.Severidad

@Composable
fun BarraActividad(
    seleccionado: Lateral,
    visible: Boolean,
    alElegir: (Lateral) -> Unit,
    alSalir: () -> Unit,
    alAjustes: () -> Unit,
    alPaleta: () -> Unit
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val ancho = if (Redact.objetivosGrandes) 60.dp else 52.dp
    Column(
        Modifier
            .width(ancho)
            .fillMaxHeight()
            .background(colores.celda)
            .padding(vertical = espacio.cuatro),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(espacio.cuatro)
    ) {
        BotonIcono(Icons.AutoMirrored.Rounded.ArrowBack, "Volver a proyectos", alSalir)
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(espacio.cuatro)
        ) {
            Lateral.entries.forEach { l ->
                ElementoActividad(l.icono, l.titulo, visible && seleccionado == l, false) { alElegir(l) }
            }
        }
        BotonIcono(Icons.Rounded.Search, "Paleta de comandos", alPaleta)
        BotonIcono(Icons.Rounded.Settings, "Ajustes", alAjustes)
    }
}

@Composable
fun ElementoActividad(
    icono: ImageVector,
    titulo: String,
    activo: Boolean,
    horizontal: Boolean,
    alPulsar: () -> Unit
) {
    val colores = Redact.colores
    val anim = Redact.movimiento.animaciones
    val objetivo = if (Redact.objetivosGrandes) PulsableRedact.objetivoMinimoGrande else PulsableRedact.objetivoMinimo
    val color by animateColorAsState(
        targetValue = if (activo) colores.acento else colores.textoSecundario,
        animationSpec = tween(if (anim) 150 else 0),
        label = "actividad"
    )
    Box(
        Modifier
            .size(objetivo)
            .pulsable(alPulsar = alPulsar, rol = Role.Tab, etiqueta = titulo, haptica = TipoHaptica.Seleccion)
            .semantics { selected = activo },
        contentAlignment = Alignment.Center
    ) {
        if (activo) {
            Box(
                Modifier
                    .align(if (horizontal) Alignment.BottomCenter else Alignment.CenterStart)
                    .then(if (horizontal) Modifier.width(24.dp).height(2.dp) else Modifier.width(2.dp).height(24.dp))
                    .background(colores.acento)
            )
        }
        Image(
            painter = rememberVectorPainter(icono),
            contentDescription = null,
            modifier = Modifier.size(22.dp),
            colorFilter = ColorFilter.tint(color)
        )
    }
}

@Composable
fun BarraEstadoEspacio(
    vm: EditorViewModel,
    lenguajeActivo: Lenguaje?,
    motorValidacion: String,
    ejecutando: Boolean,
    validando: Boolean,
    diagnosticosActivos: List<Diagnostico>,
    ancha: Boolean,
    alPulsarProblemas: () -> Unit
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val cursor by vm.cursor.collectAsStateWithLifecycle()
    val errores = diagnosticosActivos.count { it.severidad == Severidad.ERROR }
    val advertencias = diagnosticosActivos.count { it.severidad == Severidad.ADVERTENCIA }
    val estilo = tipos.nota.copy(color = colores.textoSecundario)

    Column(Modifier.fillMaxWidth().background(colores.celda)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(colores.separador))
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = espacio.doce, vertical = espacio.cuatro),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(espacio.doce)
        ) {
            BasicText("Ln ${cursor.linea}, Col ${cursor.columna}", style = estilo)
            if (lenguajeActivo != null) {
                BasicText(lenguajeActivo.nombreVisible, style = estilo)
            }
            if (ancha && motorValidacion.isNotEmpty()) {
                BasicText(
                    motorValidacion,
                    style = estilo,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
            }
            Spacer(Modifier.weight(1f))
            if (ejecutando) {
                BasicText("Ejecutando…", style = tipos.nota.copy(color = colores.acento))
            } else if (validando) {
                BasicText("Validando…", style = estilo)
            }
            if (advertencias > 0) {
                Box(
                    Modifier
                        .defaultMinSize(minHeight = 28.dp)
                        .clip(Redact.formas.etiqueta)
                        .border(1.dp, colores.separador, Redact.formas.etiqueta)
                        .clickable(onClick = alPulsarProblemas)
                        .semantics { contentDescription = "$errores errores y $advertencias advertencias. Abrir problemas" }
                        .padding(horizontal = espacio.ocho, vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        "$advertencias adv.",
                        style = tipos.nota.copy(color = colores.aviso, fontWeight = FontWeight.SemiBold)
                    )
                }
            }
        }
    }
}

@Composable
fun PanelLateralMovil(
    visible: Boolean,
    lateral: Lateral,
    anim: Boolean,
    alElegir: (Lateral) -> Unit,
    alCerrar: () -> Unit,
    alAbrirAjustes: () -> Unit,
    contenido: @Composable (Modifier) -> Unit
) {
    val colores = Redact.colores
    AnimatedVisibility(
        visible,
        enter = fadeIn(if (anim) tween(150) else snap()),
        exit = fadeOut(if (anim) tween(150) else snap())
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(colores.velo)
                .clickable(
                    onClick = alCerrar,
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() }
                )
        )
    }
    AnimatedVisibility(
        visible,
        enter = if (anim) slideInHorizontally(tween(200)) { -it } else fadeIn(snap()),
        exit = if (anim) slideOutHorizontally(tween(160)) { -it } else fadeOut(snap())
    ) {
        Column(
            Modifier
                .fillMaxHeight()
                .widthIn(max = 340.dp)
                .fillMaxWidth(0.9f)
                .background(colores.fondo)
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(colores.celda)
                    .padding(horizontal = Redact.espacio.cuatro, vertical = Redact.espacio.cuatro),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Lateral.entries.forEach { l ->
                        ElementoActividad(l.icono, l.titulo, lateral == l, true) { alElegir(l) }
                    }
                }
                BotonIcono(Icons.Rounded.Settings, "Ajustes", alAbrirAjustes)
                Spacer(Modifier.width(Redact.espacio.cuatro))
                BotonIcono(Icons.Rounded.Close, "Cerrar panel lateral", alCerrar)
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(colores.separador))
            contenido(Modifier.weight(1f).fillMaxWidth())
        }
    }
}
