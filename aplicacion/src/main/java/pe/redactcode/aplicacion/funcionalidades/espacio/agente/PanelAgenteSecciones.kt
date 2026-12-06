package pe.redactcode.aplicacion.funcionalidades.espacio.agente

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.componentes.Boton
import pe.redactcode.aplicacion.base.diseno.componentes.EstiloBoton
import pe.redactcode.aplicacion.base.diseno.componentes.Etiqueta
import pe.redactcode.aplicacion.base.diseno.componentes.TamanoBoton
import pe.redactcode.aplicacion.datos.asistente.local.ContadorContexto
import pe.redactcode.aplicacion.datos.asistente.local.NivelContexto
import pe.redactcode.aplicacion.funcionalidades.espacio.CasillaRedact
import pe.redactcode.aplicacion.funcionalidades.espacio.ResumenDiferencia
import pe.redactcode.aplicacion.funcionalidades.espacio.inferior.Consola
import pe.redactcode.nucleo.agentes.AccionCambio
import pe.redactcode.nucleo.agentes.MensajeAgente
import pe.redactcode.nucleo.agentes.PropuestaAgente
import pe.redactcode.nucleo.terminal.NivelRiesgo

@Composable
internal fun SeccionPropuestaAgente(
    propuesta: PropuestaAgente,
    estado: EstadoAgente,
    bloques: MutableMap<String, Set<Int>>,
    vm: AgenteViewModel,
    alAbrirDiff: (String) -> Unit
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val colorAviso = if (colores.esOscuro) colores.aviso else lerp(colores.aviso, colores.texto, 0.25f)
    if (estado.conversacion.none { it.rol == MensajeAgente.ASISTENTE && it.texto == propuesta.resumen }) {
        BasicText(propuesta.resumen, style = tipos.cuerpo.copy(color = colores.texto))
    }
    if (estado.omitidos.isNotEmpty()) {
        BasicText(
            "No se enviaron por límite de contexto: ${estado.omitidos.take(5).joinToString()}${if (estado.omitidos.size > 5) "…" else ""}",
            style = tipos.nota.copy(color = colores.textoSecundario)
        )
    }
    propuesta.rechazados.forEach { rechazado ->
        BasicText(
            "Rechazado: $rechazado",
            style = tipos.nota.copy(color = colorAviso)
        )
    }
    propuesta.cambios.forEach { c ->
        val aceptado = estado.decisiones[c.ruta] == true
        Column(
            Modifier
                .fillMaxWidth()
                .clip(Redact.formas.tarjeta)
                .background(colores.celda)
                .border(1.dp, colores.separador, Redact.formas.tarjeta)
                .padding(espacio.doce),
            verticalArrangement = Arrangement.spacedBy(espacio.ocho)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CasillaRedact(
                    marcado = aceptado,
                    alCambiar = { vm.decidir(c.ruta, it) },
                    descripcion = "Aceptar cambio en ${c.ruta}"
                )
                Spacer(Modifier.width(espacio.cuatro))
                Column(Modifier.weight(1f)) {
                    BasicText(
                        c.ruta,
                        style = tipos.codigo.copy(color = colores.texto, fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    BasicText(
                        c.accion.nombreVisible + if (c.motivo.isNotBlank()) " · ${c.motivo}" else "",
                        style = tipos.nota.copy(color = colores.textoSecundario)
                    )
                }
                Spacer(Modifier.width(espacio.ocho))
                ResumenDiferencia(c.diferencias.agregadas, c.diferencias.eliminadas)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(espacio.ocho)) {
                Etiqueta(
                    "Revisar diferencias",
                    alPulsar = {
                        alAbrirDiff(c.ruta)
                        if (c.ruta !in bloques) bloques[c.ruta] = c.diferencias.bloques.indices.toSet()
                    }
                )
                if (c.accion == AccionCambio.MODIFICAR && c.ruta in bloques && bloques.getValue(c.ruta).size != c.diferencias.bloques.size) {
                    Etiqueta("Parcial: ${bloques.getValue(c.ruta).size}/${c.diferencias.bloques.size} bloques")
                }
            }
        }
    }
    propuesta.comandos.filter { it.comando !in estado.comandosDescartados }.forEach { c ->
        val resultado = estado.resultadosComandos[c.comando]
        val colorRiesgo = when (c.riesgo.nivel) {
            NivelRiesgo.BAJO -> if (colores.esOscuro) colores.exito else lerp(colores.exito, colores.texto, 0.25f)
            NivelRiesgo.MEDIO -> colores.textoTintado
            else -> colorAviso
        }
        Column(
            Modifier
                .fillMaxWidth()
                .clip(Redact.formas.tarjeta)
                .background(colores.celda)
                .border(1.dp, colores.separador, Redact.formas.tarjeta)
                .padding(espacio.doce),
            verticalArrangement = Arrangement.spacedBy(espacio.ocho)
        ) {
            BasicText(
                "$ ${c.comando}",
                style = tipos.codigo.copy(color = colores.texto, fontWeight = FontWeight.SemiBold)
            )
            BasicText(
                "Riesgo ${c.riesgo.nivel.name.lowercase()}: ${c.riesgo.motivo}",
                style = tipos.nota.copy(color = colorRiesgo)
            )
            if (c.motivo.isNotBlank()) {
                BasicText(c.motivo, style = tipos.nota.copy(color = colores.textoSecundario))
            }
            if (resultado == null) {
                Row(horizontalArrangement = Arrangement.spacedBy(espacio.ocho)) {
                    if (estado.comandoEnCurso == c.comando) {
                        Boton(
                            texto = "Detener",
                            alPulsar = vm::cancelarComando,
                            modifier = Modifier.weight(1f),
                            estilo = EstiloBoton.Secundario
                        )
                    } else {
                        Boton(
                            texto = "Ejecutar",
                            alPulsar = { vm.ejecutarComando(c.comando) },
                            modifier = Modifier.weight(1f),
                            estilo = EstiloBoton.Principal,
                            icono = Icons.Rounded.PlayArrow,
                            habilitado = estado.comandoEnCurso == null
                        )
                    }
                    Boton(
                        texto = "Descartar",
                        alPulsar = { vm.descartarComando(c.comando) },
                        modifier = Modifier.weight(1f),
                        estilo = EstiloBoton.Secundario
                    )
                }
            } else {
                val colorCodigo = if (resultado.codigo == 0) {
                    if (colores.esOscuro) colores.exito else lerp(colores.exito, colores.texto, 0.25f)
                } else {
                    if (colores.esOscuro) colores.error else lerp(colores.error, colores.texto, 0.25f)
                }
                BasicText(
                    "Código de salida ${resultado.codigo}",
                    style = tipos.nota.copy(color = colorCodigo, fontWeight = FontWeight.SemiBold)
                )
                Consola(resultado.salida.take(2000), color = colores.texto)
            }
        }
    }
    if (propuesta.cambios.isNotEmpty()) {
        Row(horizontalArrangement = Arrangement.spacedBy(espacio.ocho)) {
            Boton(
                texto = "Aplicar ${estado.decisiones.count { it.value }}",
                alPulsar = { vm.aplicar(bloques.toMap()); bloques.clear() },
                modifier = Modifier.weight(1f),
                estilo = EstiloBoton.Principal,
                icono = Icons.Rounded.Check,
                habilitado = estado.decisiones.any { it.value }
            )
            Boton(
                texto = "Rechazar todo",
                alPulsar = { vm.descartarPropuesta(); bloques.clear() },
                modifier = Modifier.weight(1f),
                estilo = EstiloBoton.Secundario
            )
        }
    }
}

@Composable
internal fun BurbujaMensaje(
    esUsuario: Boolean,
    emisor: String,
    texto: String,
    avisoLocal: String?,
    estadoEscritura: EstadoEscrituraLocal? = null,
    alDeshacerEscritura: () -> Unit = {}
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val formaBurbuja = if (esUsuario) {
        RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 4.dp)
    } else {
        RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 4.dp, bottomEnd = 16.dp)
    }
    Box(
        Modifier.fillMaxWidth(),
        contentAlignment = if (esUsuario) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Column(
            Modifier
                .widthIn(max = 280.dp)
                .fillMaxWidth(if (esUsuario) 0.88f else 0.92f)
                .clip(formaBurbuja)
                .background(if (esUsuario) colores.acentoSuave else colores.celda)
                .then(
                    if (esUsuario) Modifier
                    else Modifier.border(1.dp, colores.separador, formaBurbuja)
                )
                .padding(espacio.doce),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            BasicText(
                emisor,
                style = tipos.nota.copy(
                    color = if (esUsuario) colores.textoTintado else colores.textoSecundario,
                    fontWeight = FontWeight.SemiBold
                )
            )
            BasicText(
                texto,
                style = tipos.subtitulo.copy(color = colores.texto)
            )
            estadoEscritura?.let { estado ->
                when (estado) {
                    is EstadoEscrituraLocal.Escrito -> {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(top = espacio.cuatro),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(espacio.ocho)
                        ) {
                            BasicText(
                                "Código escrito en ${estado.archivo}",
                                style = tipos.nota.copy(color = colores.texto, fontWeight = FontWeight.Medium),
                                modifier = Modifier.weight(1f)
                            )
                            Boton(
                                texto = "Deshacer",
                                alPulsar = alDeshacerEscritura,
                                estilo = EstiloBoton.Tintado,
                                tamano = TamanoBoton.Pequeno
                            )
                        }
                    }
                    EstadoEscrituraLocal.Deshecho -> {
                        BasicText(
                            "Cambio deshecho",
                            style = tipos.nota.copy(color = colores.textoSecundario),
                            modifier = Modifier.padding(top = espacio.cuatro)
                        )
                    }
                    EstadoEscrituraLocal.SinArchivo -> {
                        BasicText(
                            "No hay un archivo abierto: el código queda solo en el chat.",
                            style = tipos.nota.copy(color = colores.textoSecundario),
                            modifier = Modifier.padding(top = espacio.cuatro)
                        )
                    }
                }
            }
            avisoLocal?.let { aviso ->
                BasicText(
                    aviso,
                    style = tipos.nota.copy(color = colores.textoSecundario),
                    modifier = Modifier.padding(top = espacio.cuatro)
                )
            }
        }
    }
}

@Composable
internal fun IndicadorContextoLocal(
    estado: EstadoAgente,
    alCompactar: () -> Unit
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val ctx = estado.contadorContexto
    val colorBarra = when (ctx.nivel) {
        NivelContexto.Normal -> colores.acento
        NivelContexto.Cerca -> colores.aviso
        NivelContexto.Lleno -> colores.error
    }
    val fraccion = (ctx.porcentaje / 100f).coerceIn(0f, 1f)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(Redact.formas.tarjeta)
            .background(colores.celda)
            .border(1.dp, colores.separador, Redact.formas.tarjeta)
            .padding(espacio.doce),
        verticalArrangement = Arrangement.spacedBy(espacio.ocho)
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(Redact.formas.capsula)
                .background(colores.celdaAlta)
                .semantics {
                    contentDescription = ContadorContexto.descripcionAccesible(ctx)
                }
        ) {
            if (fraccion > 0f) {
                Box(
                    Modifier
                        .fillMaxWidth(fraccion)
                        .fillMaxHeight()
                        .clip(Redact.formas.capsula)
                        .background(colorBarra)
                )
            }
        }
        BasicText(
            ContadorContexto.formatearTexto(ctx),
            style = tipos.nota.copy(
                color = if (ctx.nivel == NivelContexto.Lleno) colores.error else colores.textoSecundario,
                fontWeight = if (ctx.nivel == NivelContexto.Lleno) FontWeight.SemiBold else FontWeight.Normal
            )
        )
        when (ctx.nivel) {
            NivelContexto.Normal -> Unit
            NivelContexto.Cerca -> {
                BasicText(
                    "Cerca del límite",
                    style = tipos.nota.copy(color = colores.aviso, fontWeight = FontWeight.Medium)
                )
            }
            NivelContexto.Lleno -> {
                BasicText(
                    "Compacta para liberar espacio",
                    style = tipos.nota.copy(color = colores.error, fontWeight = FontWeight.SemiBold)
                )
                Boton(
                    texto = "Compactar",
                    alPulsar = alCompactar,
                    modifier = Modifier.heightIn(min = 48.dp),
                    estilo = EstiloBoton.Tintado,
                    tamano = TamanoBoton.Grande,
                    habilitado = !estado.trabajando
                )
            }
        }
        estado.avisoCompactacion?.let { aviso ->
            BasicText(
                aviso,
                style = tipos.nota.copy(color = colores.texto)
            )
        }
    }
}
