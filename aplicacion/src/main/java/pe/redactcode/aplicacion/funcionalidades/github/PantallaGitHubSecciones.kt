package pe.redactcode.aplicacion.funcionalidades.github

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import pe.redactcode.aplicacion.base.diseno.PulsableRedact
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.anilloFoco
import pe.redactcode.aplicacion.base.diseno.componentes.Boton
import pe.redactcode.aplicacion.base.diseno.componentes.BotonIcono
import pe.redactcode.aplicacion.base.diseno.componentes.EstiloBoton
import pe.redactcode.aplicacion.base.diseno.componentes.Etiqueta
import pe.redactcode.aplicacion.base.diseno.componentes.IconoRedact
import pe.redactcode.aplicacion.base.diseno.componentes.ListasRedact
import pe.redactcode.aplicacion.base.diseno.componentes.TamanoBoton
import pe.redactcode.aplicacion.base.diseno.componentes.Tarjeta
import pe.redactcode.aplicacion.base.diseno.pulsable
import pe.redactcode.nucleo.github.RepositorioGitHub as RepoGitHub

@Composable
internal fun TarjetaEstadoGitHub(texto: String, esError: Boolean) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    Tarjeta(Modifier.padding(horizontal = espacio.margenPantalla)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(espacio.ocho)
        ) {
            IconoRedact(
                if (esError) Icons.Rounded.Error else Icons.Rounded.CheckCircle,
                if (esError) colores.error else colores.exito,
                20.dp
            )
            BasicText(
                texto,
                style = tipos.subtitulo.copy(color = if (esError) colores.error else colores.exito)
            )
        }
    }
}

@Composable
internal fun ConexionGitHub(
    alConectar: (String) -> Unit,
    cargando: Boolean
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    var token by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = espacio.margenPantalla),
        verticalArrangement = Arrangement.spacedBy(espacio.dieciseis)
    ) {
        Tarjeta {
            BasicText(
                "Conecta tu cuenta con un token personal",
                modifier = Modifier.semantics { heading() },
                style = tipos.destacado.copy(color = colores.texto)
            )
            Spacer(Modifier.height(espacio.ocho))
            BasicText(
                "1. En github.com abre Settings › Developer settings › Personal access tokens › Fine-grained tokens.\n" +
                    "2. Crea un token con acceso a los repositorios que quieras usar y el permiso «Contents: Read and write».\n" +
                    "3. Pégalo aquí. Se guarda cifrado con Android Keystore y solo se envía a api.github.com.",
                style = tipos.subtitulo.copy(color = colores.textoSecundario)
            )
        }

        CampoTokenGitHub(
            valor = token,
            alCambiar = { token = it.trim() },
            visible = visible,
            alAlternarVisible = { visible = !visible },
            habilitado = !cargando
        )

        Boton(
            texto = if (cargando) "Verificando…" else "Conectar",
            alPulsar = { alConectar(token) },
            modifier = Modifier.fillMaxWidth(),
            estilo = EstiloBoton.Principal,
            tamano = TamanoBoton.Grande,
            habilitado = token.length >= 20 && !cargando,
            cargando = cargando
        )
    }
}

@Composable
private fun CampoTokenGitHub(
    valor: String,
    alCambiar: (String) -> Unit,
    visible: Boolean,
    alAlternarVisible: () -> Unit,
    habilitado: Boolean
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val forma = Redact.formas.campo
    val estiloTexto = tipos.cuerpo.copy(color = colores.texto)

    Column(Modifier.fillMaxWidth()) {
        BasicText(
            "Token de GitHub",
            modifier = Modifier.padding(start = espacio.cuatro, bottom = espacio.cuatro),
            style = tipos.nota.copy(color = colores.textoSecundario, fontWeight = FontWeight.SemiBold)
        )
        Row(
            Modifier
                .fillMaxWidth()
                .anilloFoco(forma)
                .background(colores.celdaAlta, forma)
                .defaultMinSize(minHeight = 48.dp)
                .padding(start = espacio.doce, end = espacio.cuatro),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicTextField(
                value = valor,
                onValueChange = alCambiar,
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = espacio.ocho)
                    .semantics { contentDescription = "Token de GitHub" },
                enabled = habilitado,
                textStyle = estiloTexto,
                cursorBrush = SolidColor(colores.acento),
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    autoCorrectEnabled = false
                ),
                visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
                decorationBox = { campoInterno ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (valor.isEmpty()) {
                            BasicText(
                                "github_pat_…",
                                style = estiloTexto.copy(color = colores.textoSecundario)
                            )
                        }
                        campoInterno()
                    }
                }
            )
            BotonIcono(
                icono = if (visible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                descripcion = if (visible) "Ocultar token" else "Mostrar token",
                alPulsar = alAlternarVisible
            )
        }
    }
}

@Composable
internal fun FilaRepositorio(
    repo: RepoGitHub,
    separador: Boolean,
    alPulsar: () -> Unit
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val minimo = if (Redact.objetivosGrandes) PulsableRedact.objetivoMinimoGrande else ListasRedact.altoMinimoCelda

    Row(
        Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = minimo)
            .pulsable(alPulsar = alPulsar, rol = Role.Button, formaFoco = Redact.formas.celda)
            .drawBehind {
                if (separador) {
                    val grosor = maxOf(1f, 0.5.dp.toPx())
                    val inicioPx = espacio.dieciseis.toPx()
                    val x = if (layoutDirection == LayoutDirection.Ltr) inicioPx else 0f
                    val ancho = (size.width - inicioPx).coerceAtLeast(0f)
                    drawRect(
                        color = colores.separador,
                        topLeft = Offset(x, size.height - grosor),
                        size = Size(ancho, grosor)
                    )
                }
            }
            .padding(horizontal = espacio.dieciseis, vertical = espacio.doce),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(espacio.cuatro)
        ) {
            BasicText(
                repo.nombreCompleto,
                style = tipos.destacado.copy(color = colores.texto)
            )
            BasicText(
                repo.description ?: "Sin descripción",
                style = tipos.nota.copy(color = colores.textoSecundario),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (repo.private) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(espacio.ocho),
                    verticalArrangement = Arrangement.spacedBy(espacio.cuatro)
                ) {
                    Etiqueta(
                        texto = "Privado",
                        icono = Icons.Rounded.Lock
                    )
                }
            }
        }
        Spacer(Modifier.width(espacio.ocho))
        IconoRedact(
            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            colores.iconoTenue,
            ListasRedact.tamanoChevron
        )
    }
}

@Composable
internal fun FilaEntradaGitHub(
    titulo: String,
    esCarpeta: Boolean,
    esArchivo: Boolean,
    seleccionado: Boolean,
    separador: Boolean,
    alPulsar: () -> Unit
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val minimo = if (Redact.objetivosGrandes) PulsableRedact.objetivoMinimoGrande else ListasRedact.altoMinimoCelda

    Row(
        Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = minimo)
            .pulsable(
                alPulsar = alPulsar,
                rol = Role.Button,
                etiqueta = if (esArchivo) "Seleccionar $titulo" else titulo,
                formaFoco = Redact.formas.celda
            )
            .drawBehind {
                if (separador) {
                    val grosor = maxOf(1f, 0.5.dp.toPx())
                    val inicioPx = (espacio.dieciseis + 20.dp + espacio.doce).toPx()
                    val x = if (layoutDirection == LayoutDirection.Ltr) inicioPx else 0f
                    val ancho = (size.width - inicioPx).coerceAtLeast(0f)
                    drawRect(
                        color = colores.separador,
                        topLeft = Offset(x, size.height - grosor),
                        size = Size(ancho, grosor)
                    )
                }
            }
            .padding(horizontal = espacio.dieciseis, vertical = espacio.doce),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconoRedact(
            if (esCarpeta) Icons.Rounded.Folder else Icons.Rounded.Description,
            colores.textoSecundario,
            20.dp
        )
        Spacer(Modifier.width(espacio.doce))
        BasicText(
            titulo,
            modifier = Modifier.weight(1f),
            style = tipos.cuerpo.copy(color = colores.texto)
        )
        if (esArchivo) {
            Spacer(Modifier.width(espacio.ocho))
            IconoRedact(
                if (seleccionado) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                if (seleccionado) colores.acento else colores.iconoTenue,
                22.dp
            )
        }
    }
}
