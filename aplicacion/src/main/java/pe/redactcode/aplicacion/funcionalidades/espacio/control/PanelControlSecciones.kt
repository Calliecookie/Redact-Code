package pe.redactcode.aplicacion.funcionalidades.espacio.control

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.componentes.Boton
import pe.redactcode.aplicacion.base.diseno.componentes.EstiloBoton
import pe.redactcode.aplicacion.base.diseno.componentes.Etiqueta
import pe.redactcode.aplicacion.base.diseno.componentes.ListasRedact
import pe.redactcode.aplicacion.base.diseno.componentes.TamanoBoton
import pe.redactcode.aplicacion.base.diseno.componentes.Tarjeta
import pe.redactcode.aplicacion.base.diseno.pulsable
import pe.redactcode.aplicacion.funcionalidades.espacio.BotonIcono
import pe.redactcode.aplicacion.funcionalidades.espacio.CasillaRedact
import pe.redactcode.nucleo.control.CambioTrabajo
import pe.redactcode.nucleo.control.EstadoCambio

@Composable
internal fun SeccionGitHubPanelControl(
    estado: EstadoControl,
    vm: ControlCodigoViewModel,
    alAbrirArchivo: (String) -> Unit,
    alConectarGitHub: () -> Unit,
    alGuardarTodo: () -> Unit,
    alAbrirVinculo: () -> Unit,
    alAbrirPublicar: () -> Unit,
    alAbrirHistorialRemoto: () -> Unit
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val v = estado.vinculo
    val colorAviso = if (colores.esOscuro) colores.aviso else lerp(colores.aviso, colores.texto, 0.2f)
    Column(
        Modifier.padding(horizontal = espacio.margenPantalla),
        verticalArrangement = Arrangement.spacedBy(espacio.ocho)
    ) {
        Tarjeta {
            Column(verticalArrangement = Arrangement.spacedBy(espacio.ocho)) {
                if (estado.usuarioGitHub == null) {
                    BasicText(
                        "Conecta tu cuenta con un token para sincronizar este proyecto.",
                        style = tipos.subtitulo.copy(color = colores.textoSecundario)
                    )
                    Boton(
                        texto = "Conectar GitHub",
                        alPulsar = alConectarGitHub,
                        modifier = Modifier.fillMaxWidth(),
                        estilo = EstiloBoton.Secundario
                    )
                } else if (v == null) {
                    BasicText(
                        "Sesión: ${estado.usuarioGitHub}. Vincula el proyecto con un repositorio existente (el contenido local no se reemplaza).",
                        style = tipos.subtitulo.copy(color = colores.textoSecundario)
                    )
                    Boton(
                        texto = "Vincular con un repositorio",
                        alPulsar = alAbrirVinculo,
                        modifier = Modifier.fillMaxWidth(),
                        estilo = EstiloBoton.Secundario
                    )
                } else {
                    BasicText(
                        "${v.nombreCompleto} · ${v.rama} · ${v.shaCommit.take(7)}",
                        style = tipos.destacado.copy(color = colores.texto)
                    )
                    BasicText(
                        if (estado.pendientes == 0) "Sin commits pendientes de publicar" else "${estado.pendientes} archivo(s) pendientes de publicar",
                        style = tipos.nota.copy(color = if (estado.pendientes == 0) colores.textoSecundario else colorAviso)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(espacio.ocho)) {
                        Boton(
                            texto = "Traer",
                            alPulsar = { alGuardarTodo(); vm.traer() },
                            modifier = Modifier.weight(1f),
                            estilo = EstiloBoton.Secundario,
                            icono = Icons.Rounded.CloudDownload,
                            habilitado = estado.ocupado == null
                        )
                        Boton(
                            texto = "Publicar",
                            alPulsar = alAbrirPublicar,
                            modifier = Modifier.weight(1f),
                            estilo = EstiloBoton.Principal,
                            icono = Icons.Rounded.CloudUpload,
                            habilitado = estado.pendientes > 0 && estado.cambios.isEmpty() && estado.ocupado == null
                        )
                    }
                    if (estado.cambios.isNotEmpty() && estado.pendientes > 0) {
                        BasicText(
                            "Confirma tus cambios antes de publicar.",
                            style = tipos.nota.copy(color = colores.textoSecundario)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(espacio.ocho)) {
                        Etiqueta(
                            "Historial remoto",
                            alPulsar = alAbrirHistorialRemoto
                        )
                        Etiqueta("Desvincular", alPulsar = vm::desvincular)
                    }
                }
            }
        }

        if (estado.conflictos.isNotEmpty()) {
            val fondoConflicto = lerp(colores.celda, colores.aviso, if (colores.esOscuro) 0.14f else 0.10f)
            val textoConflicto = if (colores.esOscuro) colores.aviso else lerp(colores.aviso, colores.texto, 0.25f)
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(Redact.formas.tarjeta)
                    .background(fondoConflicto)
                    .border(1.dp, textoConflicto.copy(alpha = 0.3f), Redact.formas.tarjeta)
                    .padding(espacio.doce),
                verticalArrangement = Arrangement.spacedBy(espacio.cuatro)
            ) {
                BasicText(
                    "Conflictos: no se aplicó ningún cambio",
                    style = tipos.destacado.copy(color = textoConflicto)
                )
                BasicText(
                    "Estos archivos cambiaron en tu proyecto y en GitHub. Revisa las diferencias, ajusta tu versión, confirma y vuelve a traer.",
                    style = tipos.nota.copy(color = colores.texto)
                )
                estado.conflictos.forEach { ruta ->
                    BasicText(
                        "• $ruta",
                        style = tipos.codigo.copy(color = colores.texto),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { alAbrirArchivo(ruta) }
                            .padding(vertical = espacio.cuatro)
                    )
                }
                Boton(
                    texto = "Entendido",
                    alPulsar = vm::limpiarConflictos,
                    estilo = EstiloBoton.Texto,
                    tamano = TamanoBoton.Pequeno
                )
            }
        }
    }
}

@Composable
internal fun FilaCambio(
    cambio: CambioTrabajo,
    marcado: Boolean,
    alMarcar: (Boolean) -> Unit,
    alVer: () -> Unit,
    alSolicitarDescarte: () -> Unit,
    separador: Boolean
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val (iconoEstado, colorEstado) = when (cambio.estado) {
        EstadoCambio.AGREGADO -> Icons.Rounded.AddCircleOutline to if (colores.esOscuro) colores.exito else lerp(colores.exito, colores.texto, 0.25f)
        EstadoCambio.MODIFICADO -> Icons.Rounded.Edit to if (colores.esOscuro) colores.aviso else lerp(colores.aviso, colores.texto, 0.2f)
        EstadoCambio.ELIMINADO -> Icons.Rounded.DeleteOutline to if (colores.esOscuro) colores.error else lerp(colores.error, colores.texto, 0.25f)
    }
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = ListasRedact.altoMinimoCelda)
                .pulsable(alPulsar = alVer, formaFoco = RectangleShape)
                .padding(horizontal = espacio.ocho, vertical = espacio.ocho),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CasillaRedact(
                marcado = marcado,
                alCambiar = alMarcar,
                descripcion = "Seleccionar ${cambio.ruta}"
            )
            Spacer(Modifier.width(espacio.cuatro))
            Column(
                Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                BasicText(
                    cambio.ruta,
                    style = tipos.codigo.copy(color = colores.texto),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(espacio.cuatro),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = rememberVectorPainter(iconoEstado),
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        colorFilter = ColorFilter.tint(colorEstado)
                    )
                    BasicText(
                        cambio.estado.nombreVisible,
                        style = tipos.nota.copy(color = colorEstado, fontWeight = FontWeight.Medium)
                    )
                }
            }
            Spacer(Modifier.width(espacio.cuatro))
            BotonIcono(
                icono = Icons.AutoMirrored.Rounded.Undo,
                descripcion = "Descartar cambios de ${cambio.ruta}",
                alPulsar = alSolicitarDescarte
            )
        }
        if (separador) {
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
