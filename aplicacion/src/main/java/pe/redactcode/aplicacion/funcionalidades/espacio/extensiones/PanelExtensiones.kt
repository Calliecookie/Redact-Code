package pe.redactcode.aplicacion.funcionalidades.espacio.extensiones

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Extension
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.componentes.Alerta
import pe.redactcode.aplicacion.base.diseno.componentes.Boton
import pe.redactcode.aplicacion.base.diseno.componentes.BotonAlerta
import pe.redactcode.aplicacion.base.diseno.componentes.CampoTexto
import pe.redactcode.aplicacion.base.diseno.componentes.Celda
import pe.redactcode.aplicacion.base.diseno.componentes.EstiloBoton
import pe.redactcode.aplicacion.base.diseno.componentes.EstiloBotonAlerta
import pe.redactcode.aplicacion.base.diseno.componentes.Etiqueta
import pe.redactcode.aplicacion.base.diseno.componentes.FinalCelda
import pe.redactcode.aplicacion.base.diseno.componentes.GrupoLista
import pe.redactcode.aplicacion.base.diseno.componentes.IndicadorCarga
import pe.redactcode.aplicacion.base.diseno.componentes.TamanoBoton
import pe.redactcode.aplicacion.base.preferencias.PreferenciasUsuario
import pe.redactcode.aplicacion.funcionalidades.espacio.BotonIcono
import pe.redactcode.aplicacion.funcionalidades.espacio.EncabezadoPanel
import pe.redactcode.aplicacion.funcionalidades.espacio.paletaDiferencia
import pe.redactcode.nucleo.extensiones.FragmentosBase
import pe.redactcode.nucleo.extensiones.ManifiestoExtension

@Composable
fun PanelExtensiones(
    vm: ExtensionesViewModel,
    modifier: Modifier = Modifier,
    conFondo: Boolean = true
) {
    val lista by vm.extensiones.collectAsStateWithLifecycle()
    val prefs by vm.preferencias.collectAsStateWithLifecycle()
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    var detalle by remember { mutableStateOf<ManifiestoExtension?>(null) }
    var quitar by remember { mutableStateOf<String?>(null) }
    val selector = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { it?.let(vm::instalar) }
    val tiposArchivo = remember { arrayOf("application/zip", "application/json", "application/octet-stream", "text/plain") }
    val modFondo = if (conFondo) Modifier.background(colores.fondo) else Modifier

    Column(modifier.fillMaxSize().then(modFondo).verticalScroll(rememberScrollState())) {
        EncabezadoPanel("Extensiones") {
            BotonIcono(Icons.Rounded.Add, "Instalar desde archivo", { selector.launch(tiposArchivo) })
        }
        Column(
            Modifier.padding(horizontal = espacio.margenPantalla),
            verticalArrangement = Arrangement.spacedBy(espacio.ocho)
        ) {
            BasicText(
                "Redact Code instala extensiones declarativas: fragmentos y temas de color. Acepta un manifiesto .json propio o un paquete .vsix de VS Code, del que solo se leen sus fragmentos y temas. El código de las extensiones nunca se ejecuta.",
                style = tipos.nota.copy(color = colores.textoSecundario)
            )
            Boton(
                texto = "Instalar desde archivo",
                alPulsar = { selector.launch(tiposArchivo) },
                modifier = Modifier.fillMaxWidth(),
                estilo = EstiloBoton.Secundario,
                icono = Icons.Rounded.Extension
            )
        }
        Spacer(Modifier.height(espacio.doce))

        if (lista.isNotEmpty()) {
            GrupoLista(encabezado = "Instaladas (${lista.size})") {
                lista.forEachIndexed { indice, e ->
                    val m = e.manifiesto
                    val autor = if (m.autor.isNotBlank()) " · ${m.autor}" else ""
                    Celda(
                        titulo = m.nombre,
                        subtitulo = "v${m.version}$autor · ${m.fragmentos.size} fragmentos · ${m.temas.size} temas",
                        final = FinalCelda.Interruptor(
                            marcado = e.activa,
                            alCambiar = { vm.activar(m.id, it) }
                        ),
                        separador = indice < lista.lastIndex,
                        alPulsar = { detalle = m }
                    )
                }
            }
            Spacer(Modifier.height(espacio.doce))
        }

        CatalogoOpenVsx(vm)

        val temas = vm.temas()
        if (temas.isNotEmpty()) {
            Spacer(Modifier.height(espacio.ocho))
            EncabezadoPanel("Tema del editor")
            Row(
                Modifier
                    .padding(horizontal = espacio.margenPantalla)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(espacio.ocho)
            ) {
                Etiqueta(
                    texto = "Predeterminado",
                    activa = prefs.temaEditor == PreferenciasUsuario.TEMA_EDITOR_PREDETERMINADO,
                    alPulsar = { vm.elegirTema(PreferenciasUsuario.TEMA_EDITOR_PREDETERMINADO) }
                )
                temas.forEach { (clave, tema) ->
                    Etiqueta(
                        texto = tema.nombre,
                        activa = prefs.temaEditor == clave,
                        alPulsar = { vm.elegirTema(clave) }
                    )
                }
            }
        }
        Spacer(Modifier.height(espacio.veinticuatro))
    }

    detalle?.let { m ->
        DialogoDetalleExtension(
            manifiesto = m,
            alDesinstalar = { quitar = m.id; detalle = null },
            alCerrar = { detalle = null }
        )
    }
    quitar?.let { id ->
        Dialog(
            onDismissRequest = { quitar = null },
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
        ) {
            Alerta(
                visible = true,
                titulo = "Desinstalar extensión",
                mensaje = "Se eliminarán sus fragmentos y temas. Puedes volver a instalarla desde el archivo.",
                alCerrar = { quitar = null },
                botones = listOf(
                    BotonAlerta("Cancelar", { quitar = null }),
                    BotonAlerta("Desinstalar", { vm.desinstalar(id); quitar = null }, EstiloBotonAlerta.Destructivo)
                )
            )
        }
    }
}

@Composable
private fun DialogoDetalleExtension(
    manifiesto: ManifiestoExtension,
    alDesinstalar: () -> Unit,
    alCerrar: () -> Unit
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val forma = Redact.formas.tarjeta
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
                manifiesto.nombre,
                style = tipos.titulo3.copy(color = colores.texto),
                modifier = Modifier.semantics { heading() }
            )
            if (manifiesto.descripcion.isNotBlank()) {
                BasicText(manifiesto.descripcion, style = tipos.subtitulo.copy(color = colores.textoSecundario))
            }
            BasicText(
                "Identificador: ${manifiesto.id}\nVersión: ${manifiesto.version}\nOrigen: ${if (manifiesto.origen == ManifiestoExtension.ORIGEN_VSCODE) "paquete de VS Code (.vsix)" else "Redact Code"}\nLicencia: ${manifiesto.licencia.ifBlank { "no indicada" }}",
                style = tipos.nota.copy(color = colores.texto)
            )
            if (manifiesto.omitido.isNotEmpty()) {
                BasicText(
                    "No compatible (se omitió):",
                    style = tipos.nota.copy(color = colorAviso, fontWeight = FontWeight.SemiBold)
                )
                manifiesto.omitido.forEach {
                    BasicText("• $it", style = tipos.nota.copy(color = colores.textoSecundario))
                }
            }
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(espacio.ocho)
            ) {
                if (manifiesto.id != FragmentosBase.ID) {
                    Boton(
                        texto = "Desinstalar",
                        alPulsar = alDesinstalar,
                        modifier = Modifier.weight(1f),
                        estilo = EstiloBoton.Destructivo
                    )
                }
                Boton(
                    texto = "Cerrar",
                    alPulsar = alCerrar,
                    modifier = Modifier.weight(1f),
                    estilo = EstiloBoton.Principal
                )
            }
        }
    }
}

@Composable
private fun CatalogoOpenVsx(vm: ExtensionesViewModel) {
    val estado by vm.catalogo.collectAsStateWithLifecycle()
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val paleta = remember(colores) { paletaDiferencia(colores) }
    var consulta by remember { mutableStateOf(estado.consulta) }
    var categoria by remember { mutableStateOf<String?>(null) }

    EncabezadoPanel("Catálogo Open VSX")
    Column(
        Modifier.padding(horizontal = espacio.margenPantalla),
        verticalArrangement = Arrangement.spacedBy(espacio.ocho)
    ) {
        BasicText(
            "Busca temas y fragmentos en el registro abierto open-vsx.org. Solo se instalan esos dos tipos de contenido; el código de las extensiones nunca se ejecuta. Cada autor define su licencia.",
            style = tipos.nota.copy(color = colores.textoSecundario)
        )
        CampoTexto(
            valor = consulta,
            alCambiar = { consulta = it },
            marcador = "Buscar extensiones"
        )
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(espacio.ocho),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Etiqueta("Todo", activa = categoria == null, alPulsar = { categoria = null })
            Etiqueta("Temas", activa = categoria == "Themes", alPulsar = { categoria = "Themes" })
            Etiqueta("Fragmentos", activa = categoria == "Snippets", alPulsar = { categoria = "Snippets" })
        }
        Boton(
            texto = "Buscar",
            alPulsar = { vm.buscarCatalogo(consulta, categoria) },
            modifier = Modifier.fillMaxWidth(),
            estilo = EstiloBoton.Secundario,
            tamano = TamanoBoton.Pequeno,
            habilitado = consulta.isNotBlank() && !estado.buscando
        )
        if (estado.buscando) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(espacio.ocho)
            ) {
                IndicadorCarga()
                BasicText("Buscando en Open VSX…", style = tipos.nota.copy(color = colores.textoSecundario))
            }
        }
        estado.error?.let {
            BasicText(it, style = tipos.nota.copy(color = paleta.textoEliminado))
        }
        if (!estado.buscando && estado.error == null && estado.consulta.isNotBlank() && estado.resultados.isEmpty()) {
            BasicText("Sin resultados", style = tipos.nota.copy(color = colores.textoSecundario))
        }
    }
    if (estado.resultados.isNotEmpty()) {
        Spacer(Modifier.height(espacio.ocho))
        GrupoLista {
            estado.resultados.forEachIndexed { indice, e ->
                Column(Modifier.fillMaxWidth()) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = espacio.dieciseis, vertical = espacio.doce),
                        horizontalArrangement = Arrangement.spacedBy(espacio.ocho),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            BasicText(
                                e.titulo,
                                style = tipos.cuerpo.copy(color = colores.texto),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            BasicText(
                                "${e.identificador} · v${e.version} · ${e.downloadCount} descargas" + (e.license?.let { " · $it" } ?: ""),
                                style = tipos.nota.copy(color = colores.textoSecundario),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            e.description?.takeIf { it.isNotBlank() }?.let { desc ->
                                BasicText(
                                    desc,
                                    style = tipos.nota.copy(color = colores.textoSecundario),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Boton(
                            texto = if (estado.instalando == e.identificador) "Instalando…" else "Instalar",
                            alPulsar = { vm.instalarDelCatalogo(e) },
                            estilo = EstiloBoton.Secundario,
                            tamano = TamanoBoton.Pequeno,
                            habilitado = estado.instalando == null && e.files.download != null
                        )
                    }
                    if (indice < estado.resultados.lastIndex) {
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
        }
    }
}
