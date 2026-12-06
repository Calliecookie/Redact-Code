package pe.redactcode.aplicacion.funcionalidades.espacio

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import pe.redactcode.aplicacion.base.diseno.NivelCristal
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.componentes.BarraNavegacionRedact
import pe.redactcode.aplicacion.base.diseno.componentes.BotonesRedact
import pe.redactcode.aplicacion.base.diseno.componentes.ListasRedact
import pe.redactcode.aplicacion.base.diseno.cristal
import pe.redactcode.aplicacion.base.diseno.pulsable
import pe.redactcode.nucleo.modelo.Lenguaje

@Composable
fun EncabezadoPanel(
    titulo: String,
    modifier: Modifier = Modifier,
    acciones: @Composable () -> Unit = {}
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val textoTitulo = if (tipos.encabezadoSeccionEnMayusculas) titulo.uppercase() else titulo

    Layout(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = ListasRedact.altoMinimoCelda)
            .padding(start = espacio.dieciseis, end = espacio.ocho, top = espacio.cuatro, bottom = espacio.cuatro),
        content = {
            BasicText(
                textoTitulo,
                style = tipos.encabezadoSeccion.copy(color = colores.textoSecundario),
                modifier = Modifier.semantics {
                    heading()
                    contentDescription = titulo
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(espacio.cuatro),
                verticalAlignment = Alignment.CenterVertically
            ) {
                acciones()
            }
        }
    ) { medibles, restricciones ->
        val anchoMax = restricciones.maxWidth
        val sueltas = restricciones.copy(minWidth = 0, minHeight = 0)
        val accionesColocable = medibles[1].measure(sueltas.copy(maxWidth = anchoMax))
        val separacion = 8.dp.roundToPx()
        val tituloIntrinseco = medibles[0].maxIntrinsicWidth(restricciones.maxHeight)
        val minimoTitulo = minOf(tituloIntrinseco, 88.dp.roundToPx())

        if (accionesColocable.width == 0 || minimoTitulo + separacion + accionesColocable.width <= anchoMax) {
            val anchoTitulo = if (accionesColocable.width == 0) {
                anchoMax
            } else {
                (anchoMax - accionesColocable.width - separacion).coerceAtLeast(0)
            }
            val tituloColocable = medibles[0].measure(
                Constraints(minWidth = 0, maxWidth = anchoTitulo, minHeight = 0, maxHeight = restricciones.maxHeight)
            )
            val alto = maxOf(40.dp.roundToPx(), tituloColocable.height, accionesColocable.height)
            layout(anchoMax, alto) {
                tituloColocable.placeRelative(0, (alto - tituloColocable.height) / 2)
                accionesColocable.placeRelative(anchoMax - accionesColocable.width, (alto - accionesColocable.height) / 2)
            }
        } else {
            val tituloColocable = medibles[0].measure(
                Constraints(minWidth = 0, maxWidth = anchoMax, minHeight = 0, maxHeight = restricciones.maxHeight)
            )
            val gap = 4.dp.roundToPx()
            val alto = tituloColocable.height + gap + accionesColocable.height
            layout(anchoMax, alto) {
                tituloColocable.placeRelative(0, 0)
                accionesColocable.placeRelative(0, tituloColocable.height + gap)
            }
        }
    }
}

@Composable
fun BotonIcono(
    icono: ImageVector,
    descripcion: String,
    alPulsar: () -> Unit,
    habilitado: Boolean = true,
    tinte: Color = Redact.colores.textoSecundario
) {
    val colores = Redact.colores
    val colorEfectivo = if (habilitado) tinte else colores.iconoTenue
    Box(
        Modifier.pulsable(
            alPulsar = alPulsar,
            habilitado = habilitado,
            etiqueta = descripcion,
            formaFoco = CircleShape
        ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .size(BotonesRedact.diametroBotonIcono)
                .cristal(CircleShape, NivelCristal.Control, conSombra = false, recortar = false),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = rememberVectorPainter(icono),
                contentDescription = null,
                modifier = Modifier.size(BotonesRedact.tamanoIconoBotonIcono),
                colorFilter = ColorFilter.tint(colorEfectivo)
            )
        }
    }
}

@Composable
fun DialogoPantallaCompleta(
    titulo: String,
    alCerrar: () -> Unit,
    contenido: @Composable () -> Unit
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    Dialog(
        onDismissRequest = alCerrar,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .background(colores.fondo)
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = BarraNavegacionRedact.altoFilaSuperior)
                    .padding(start = espacio.dieciseis, end = espacio.ocho, top = espacio.cuatro, bottom = espacio.cuatro),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicText(
                    titulo,
                    style = tipos.destacado.copy(color = colores.texto),
                    modifier = Modifier
                        .weight(1f)
                        .semantics { heading() },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.width(espacio.ocho))
                BotonIcono(Icons.Rounded.Close, "Cerrar", alCerrar)
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(colores.separador))
            Box(Modifier.weight(1f).fillMaxWidth()) { contenido() }
        }
    }
}

@Composable
fun colorLenguajeArchivo(nombre: String): Color {
    val e = Redact.colores.editor
    return when (Lenguaje.desdeNombreArchivo(nombre)) {
        Lenguaje.PYTHON -> e.funcion
        Lenguaje.JAVASCRIPT -> e.numero
        Lenguaje.HTML -> e.palabraClave
        Lenguaje.CSS -> e.tipo
        Lenguaje.JSON -> e.cadena
        Lenguaje.TEXTO -> e.comentario
    }
}
