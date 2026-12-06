package pe.redactcode.aplicacion.funcionalidades.espacio

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.rounded.Check
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pe.redactcode.aplicacion.base.diseno.ColoresRedact
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.TipoHaptica
import pe.redactcode.aplicacion.base.diseno.componentes.EstadoVacio
import pe.redactcode.aplicacion.base.diseno.pulsable
import pe.redactcode.nucleo.ide.BloqueDiferencia
import pe.redactcode.nucleo.ide.LineaDiferencia
import pe.redactcode.nucleo.ide.ResultadoDiferencias
import pe.redactcode.nucleo.ide.TipoCambioLinea

private sealed interface ElementoDiferencia {
    data class Encabezado(val indice: Int, val bloque: BloqueDiferencia) : ElementoDiferencia
    data class Linea(val linea: LineaDiferencia) : ElementoDiferencia
}

internal data class PaletaDiferencia(
    val fondoAgregado: Color,
    val textoAgregado: Color,
    val fondoEliminado: Color,
    val textoEliminado: Color
)

internal fun paletaDiferencia(colores: ColoresRedact): PaletaDiferencia = if (colores.esOscuro) {
    PaletaDiferencia(
        fondoAgregado = lerp(colores.celda, colores.exito, 0.14f),
        textoAgregado = colores.exito,
        fondoEliminado = lerp(colores.celda, colores.error, 0.14f),
        textoEliminado = colores.error
    )
} else {
    PaletaDiferencia(
        fondoAgregado = lerp(colores.celda, colores.exito, 0.12f),
        textoAgregado = lerp(colores.exito, colores.texto, 0.25f),
        fondoEliminado = lerp(colores.celda, colores.error, 0.12f),
        textoEliminado = lerp(colores.error, colores.texto, 0.25f)
    )
}

@Composable
internal fun CasillaRedact(
    marcado: Boolean,
    alCambiar: (Boolean) -> Unit,
    descripcion: String,
    modifier: Modifier = Modifier
) {
    val colores = Redact.colores
    val forma = RoundedCornerShape(6.dp)
    Box(
        modifier
            .pulsable(
                alPulsar = { alCambiar(!marcado) },
                rol = Role.Checkbox,
                etiqueta = descripcion,
                haptica = TipoHaptica.Seleccion,
                formaFoco = forma
            )
            .semantics { toggleableState = ToggleableState(marcado) },
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .size(22.dp)
                .clip(forma)
                .background(if (marcado) colores.acento else Color.Transparent, forma)
                .then(
                    if (marcado) Modifier
                    else Modifier.border(1.5.dp, colores.textoSecundario, forma)
                ),
            contentAlignment = Alignment.Center
        ) {
            if (marcado) {
                Image(
                    painter = rememberVectorPainter(Icons.Rounded.Check),
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    colorFilter = ColorFilter.tint(colores.sobreAcento)
                )
            }
        }
    }
}

@Composable
fun VisorDiferencias(
    resultado: ResultadoDiferencias,
    modifier: Modifier = Modifier,
    bloquesAceptados: Set<Int>? = null,
    alAlternarBloque: ((Int) -> Unit)? = null
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val paleta = remember(colores) { paletaDiferencia(colores) }

    val elementos = remember(resultado) {
        buildList {
            resultado.bloques.forEachIndexed { i, b ->
                add(ElementoDiferencia.Encabezado(i, b))
                b.lineas.forEach { add(ElementoDiferencia.Linea(it)) }
            }
        }
    }
    if (resultado.sinCambios) {
        Box(modifier.fillMaxWidth().padding(espacio.veinticuatro), contentAlignment = Alignment.Center) {
            EstadoVacio(
                icono = Icons.AutoMirrored.Rounded.CompareArrows,
                titulo = "Sin diferencias",
                descripcion = "No se encontraron cambios entre ambas versiones."
            )
        }
        return
    }
    val estiloNumero = tipos.codigo.copy(fontSize = (tipos.codigo.fontSize.value * 0.85f).sp, lineHeight = 18.sp)
    val estiloCodigo = tipos.codigo.copy(fontSize = (tipos.codigo.fontSize.value * 0.92f).sp, lineHeight = 18.sp)
    val desplazamiento = rememberScrollState()

    LazyColumn(modifier.fillMaxWidth().background(colores.celda)) {
        itemsIndexed(elementos) { _, e ->
            when (e) {
                is ElementoDiferencia.Encabezado -> Row(
                    Modifier
                        .fillMaxWidth()
                        .background(colores.acentoSuave)
                        .then(if (alAlternarBloque != null) Modifier.clickable { alAlternarBloque(e.indice) } else Modifier)
                        .padding(horizontal = espacio.ocho, vertical = espacio.cuatro),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (bloquesAceptados != null && alAlternarBloque != null) {
                        CasillaRedact(
                            marcado = e.indice in bloquesAceptados,
                            alCambiar = { alAlternarBloque(e.indice) },
                            descripcion = "Aceptar bloque ${e.indice + 1}"
                        )
                        Spacer(Modifier.width(espacio.cuatro))
                    }
                    BasicText(
                        e.bloque.encabezado,
                        style = tipos.codigo.copy(
                            fontSize = (tipos.codigo.fontSize.value * 0.88f).sp,
                            lineHeight = 18.sp,
                            color = colores.textoTintado,
                            fontWeight = FontWeight.Medium
                        )
                    )
                }
                is ElementoDiferencia.Linea -> {
                    val l = e.linea
                    val (fondo, marca, colorLinea) = when (l.tipo) {
                        TipoCambioLinea.AGREGADA -> Triple(paleta.fondoAgregado, "+", paleta.textoAgregado)
                        TipoCambioLinea.ELIMINADA -> Triple(paleta.fondoEliminado, "-", paleta.textoEliminado)
                        TipoCambioLinea.IGUAL -> Triple(Color.Transparent, " ", colores.textoSecundario)
                    }
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .background(fondo)
                            .padding(vertical = 1.dp)
                            .semantics {
                                contentDescription = when (l.tipo) {
                                    TipoCambioLinea.AGREGADA -> "Línea agregada: ${l.texto}"
                                    TipoCambioLinea.ELIMINADA -> "Línea eliminada: ${l.texto}"
                                    TipoCambioLinea.IGUAL -> "Línea sin cambios: ${l.texto}"
                                }
                            },
                        verticalAlignment = Alignment.Top
                    ) {
                        BasicText(
                            l.lineaAnterior?.toString().orEmpty(),
                            style = estiloNumero.copy(color = colores.textoSecundario),
                            modifier = Modifier.width(36.dp).padding(start = espacio.cuatro, end = espacio.cuatro),
                            maxLines = 1
                        )
                        BasicText(
                            l.lineaNueva?.toString().orEmpty(),
                            style = estiloNumero.copy(color = colores.textoSecundario),
                            modifier = Modifier.width(36.dp).padding(end = espacio.cuatro),
                            maxLines = 1
                        )
                        BasicText(
                            marca,
                            style = estiloNumero.copy(
                                color = colorLinea,
                                fontWeight = if (l.tipo == TipoCambioLinea.IGUAL) FontWeight.Normal else FontWeight.Bold
                            ),
                            modifier = Modifier.width(14.dp)
                        )
                        Box(Modifier.weight(1f).horizontalScroll(desplazamiento)) {
                            BasicText(
                                l.texto.ifEmpty { " " },
                                style = estiloCodigo.copy(color = if (l.tipo == TipoCambioLinea.IGUAL) colores.texto else colorLinea),
                                softWrap = false,
                                overflow = TextOverflow.Clip
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ResumenDiferencia(agregadas: Int, eliminadas: Int) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val paleta = remember(colores) { paletaDiferencia(colores) }
    Row(horizontalArrangement = Arrangement.spacedBy(espacio.ocho), verticalAlignment = Alignment.CenterVertically) {
        BasicText("+$agregadas", style = tipos.nota.copy(color = paleta.textoAgregado, fontWeight = FontWeight.SemiBold))
        BasicText("−$eliminadas", style = tipos.nota.copy(color = paleta.textoEliminado, fontWeight = FontWeight.SemiBold))
    }
}
