package pe.redactcode.aplicacion.funcionalidades.espacio.control

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.componentes.Boton
import pe.redactcode.aplicacion.base.diseno.componentes.CampoTexto
import pe.redactcode.aplicacion.base.diseno.componentes.Celda
import pe.redactcode.aplicacion.base.diseno.componentes.EstadoVacio
import pe.redactcode.aplicacion.base.diseno.componentes.EstiloBoton
import pe.redactcode.aplicacion.base.diseno.componentes.FinalCelda
import pe.redactcode.aplicacion.base.diseno.componentes.GrupoLista
import pe.redactcode.aplicacion.funcionalidades.espacio.DialogoPantallaCompleta
import pe.redactcode.nucleo.control.ControlVersiones
import pe.redactcode.nucleo.github.ResumenCommitGitHub

@Composable
internal fun DialogoHistorialRemoto(
    historialRemoto: List<ResumenCommitGitHub>,
    alCerrar: () -> Unit
) {
    val espacio = Redact.espacio
    DialogoPantallaCompleta("Historial remoto", alCerrar) {
        if (historialRemoto.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                EstadoVacio(
                    icono = Icons.Rounded.CloudDownload,
                    titulo = "Sin commits remotos",
                    descripcion = "Aún no hay commits publicados en esta rama."
                )
            }
        } else {
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(vertical = espacio.dieciseis)
            ) {
                item {
                    GrupoLista {
                        historialRemoto.forEachIndexed { indice, c ->
                            val autor = c.commit.author?.name.orEmpty()
                            val fecha = c.commit.author?.date.orEmpty().take(10)
                            Celda(
                                titulo = c.commit.message.lineSequence().first(),
                                subtitulo = "${c.sha.take(7)} · $autor · $fecha",
                                separador = indice < historialRemoto.lastIndex
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun DialogoNuevaRama(
    alConfirmar: (String) -> Unit,
    alCerrar: () -> Unit
) {
    var nombre by remember { mutableStateOf("") }
    val error = if (nombre.isEmpty()) null else ControlVersiones.validarRama(nombre)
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
                "Nueva rama",
                style = tipos.titulo3.copy(color = colores.texto),
                modifier = Modifier.semantics { heading() }
            )
            CampoTexto(
                valor = nombre,
                alCambiar = { nombre = it },
                marcador = "Nombre de la rama",
                error = error
            )
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(espacio.ocho)
            ) {
                Boton(
                    texto = "Cancelar",
                    alPulsar = alCerrar,
                    modifier = Modifier.weight(1f),
                    estilo = EstiloBoton.Secundario
                )
                Boton(
                    texto = "Crear",
                    alPulsar = { alConfirmar(nombre.trim()) },
                    modifier = Modifier.weight(1f),
                    estilo = EstiloBoton.Principal,
                    habilitado = nombre.isNotBlank() && error == null
                )
            }
        }
    }
}

@Composable
internal fun DialogoVinculo(
    ramaActual: String,
    alConfirmar: (String, String) -> Unit,
    alCerrar: () -> Unit
) {
    var repo by remember { mutableStateOf("") }
    var rama by remember { mutableStateOf(ramaActual.ifBlank { "main" }) }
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
                "Vincular con GitHub",
                style = tipos.titulo3.copy(color = colores.texto),
                modifier = Modifier.semantics { heading() }
            )
            CampoTexto(
                valor = repo,
                alCambiar = { repo = it },
                marcador = "Repositorio (dueño/nombre)"
            )
            CampoTexto(
                valor = rama,
                alCambiar = { rama = it },
                marcador = "Rama remota"
            )
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(espacio.ocho)
            ) {
                Boton(
                    texto = "Cancelar",
                    alPulsar = alCerrar,
                    modifier = Modifier.weight(1f),
                    estilo = EstiloBoton.Secundario
                )
                Boton(
                    texto = "Vincular",
                    alPulsar = { alConfirmar(repo, rama) },
                    modifier = Modifier.weight(1f),
                    estilo = EstiloBoton.Principal,
                    habilitado = repo.contains('/') && rama.isNotBlank()
                )
            }
        }
    }
}

@Composable
internal fun DialogoPublicar(
    pedirConfirmacion: Boolean,
    mensajeSugerido: String,
    rama: String,
    alConfirmar: (String, String?) -> Unit,
    alCerrar: () -> Unit
) {
    var mensaje by remember { mutableStateOf(mensajeSugerido) }
    var nuevaRama by remember { mutableStateOf("") }
    var usarNueva by remember { mutableStateOf(false) }
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val forma = Redact.formas.tarjeta
    val errorRama = nuevaRama.takeIf { it.isNotEmpty() }?.let { ControlVersiones.validarRama(it) }
    val colorAviso = if (colores.esOscuro) colores.aviso else lerp(colores.aviso, colores.texto, 0.25f)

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
                "Publicar en GitHub",
                style = tipos.titulo3.copy(color = colores.texto),
                modifier = Modifier.semantics { heading() }
            )
            BasicText(
                if (usarNueva) "Se creará la rama nueva y se publicará allí." else "Se publicará en la rama $rama como un único commit con todos los archivos modificados.",
                style = tipos.nota.copy(color = colores.textoSecundario)
            )
            CampoTexto(
                valor = mensaje,
                alCambiar = { mensaje = it },
                marcador = "Mensaje del commit en GitHub"
            )
            Celda(
                titulo = "Publicar en una rama nueva",
                final = FinalCelda.Interruptor(marcado = usarNueva, alCambiar = { usarNueva = it }),
                separador = false,
                alPulsar = { usarNueva = !usarNueva }
            )
            if (usarNueva) {
                CampoTexto(
                    valor = nuevaRama,
                    alCambiar = { nuevaRama = it },
                    marcador = "Nombre de la rama nueva",
                    error = errorRama
                )
            }
            if (pedirConfirmacion) {
                BasicText(
                    "Este contenido saldrá del dispositivo hacia GitHub.",
                    style = tipos.nota.copy(color = colorAviso, fontWeight = FontWeight.Medium)
                )
            }
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(espacio.ocho)
            ) {
                Boton(
                    texto = "Cancelar",
                    alPulsar = alCerrar,
                    modifier = Modifier.weight(1f),
                    estilo = EstiloBoton.Secundario
                )
                Boton(
                    texto = "Publicar",
                    alPulsar = { alConfirmar(mensaje, if (usarNueva) nuevaRama else null) },
                    modifier = Modifier.weight(1f),
                    estilo = EstiloBoton.Principal,
                    habilitado = mensaje.isNotBlank() && (!usarNueva || (nuevaRama.isNotBlank() && errorRama == null))
                )
            }
        }
    }
}
