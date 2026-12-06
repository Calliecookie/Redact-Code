package pe.redactcode.aplicacion.funcionalidades.ajustes.secciones

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import pe.redactcode.aplicacion.BuildConfig
import pe.redactcode.aplicacion.base.PerfilDispositivo
import pe.redactcode.aplicacion.base.diseno.ColoresIcono
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.componentes.BotonIcono
import pe.redactcode.aplicacion.base.diseno.componentes.Celda
import pe.redactcode.aplicacion.base.diseno.componentes.Etiqueta
import pe.redactcode.aplicacion.base.diseno.componentes.FinalCelda
import pe.redactcode.aplicacion.base.diseno.componentes.GrupoLista
import pe.redactcode.aplicacion.base.diseno.componentes.HojaInferior
import pe.redactcode.aplicacion.base.diseno.componentes.IconoEnCuadro
import pe.redactcode.aplicacion.base.diseno.componentes.PosicionHoja
import pe.redactcode.aplicacion.funcionalidades.ajustes.AjustesViewModel

private enum class DocumentoLicencia(val etiqueta: String, val ruta: String) {
    AVISOS("Avisos", "licencias/NOTICE.txt"),
    APACHE("Apache-2.0", "licencias/APACHE-2.0.txt"),
    MIT("MIT", "licencias/MIT.txt"),
    LGPL("LGPL-2.1", "licencias/LGPL-2.1.txt"),
    MPL("MPL-2.0", "licencias/MPL-2.0.txt"),
    OFL("OFL-1.1", "licencias/OFL-1.1.txt"),
    PSF("PSF", "licencias/PSF-2.0.txt")
}

@Composable
internal fun SeccionAcerca(vm: AjustesViewModel, versionPython: String) {
    val dispositivo = PerfilDispositivo.obtener(LocalContext.current)
    var mostrarLicencias by remember { mutableStateOf(false) }

    GrupoLista(encabezado = "Aplicación") {
        Celda(
            titulo = "Redact Code ${BuildConfig.VERSION_NAME}",
            subtitulo = "Compilación ${BuildConfig.VERSION_CODE} · ${BuildConfig.BUILD_TYPE}",
            icono = { IconoEnCuadro(Icons.Rounded.Info, ColoresIcono.gris) },
            separador = true
        )
        Celda(
            titulo = "Dispositivo",
            subtitulo = dispositivo.resumen(),
            separador = false
        )
    }

    GrupoLista(encabezado = "Motores") {
        Celda(
            titulo = "Python",
            subtitulo = "CPython $versionPython vía Chaquopy",
            separador = true
        )
        Celda(
            titulo = "JavaScript",
            subtitulo = vm.motorJavaScript,
            separador = false
        )
    }

    GrupoLista(encabezado = "Licencias") {
        Celda(
            titulo = "Licencia",
            subtitulo = "Copyright (c) 2026 Calliecookie. Todos los derechos reservados. Uso personal según la licencia de Redact Code",
            separador = true
        )
        Celda(
            titulo = "Licencias de terceros",
            subtitulo = "Sora Editor (LGPL-2.1), Acorn (MIT), Rhino (MPL-2.0), jsoup (MIT), Chaquopy (MIT), Python (PSF), llama.cpp (MIT), llamacpp-kotlin (Apache-2.0), Termux terminal-emulator y terminal-view (Apache-2.0), Dagger/Hilt (Apache-2.0), Material Icons (Apache-2.0), OkHttp, Retrofit, kotlinx, AndroidX y Kotlin (Apache-2.0), SDK de Anthropic (MIT), JetBrains Mono (OFL-1.1), Inter (OFL-1.1)",
            final = FinalCelda.Chevron,
            separador = false,
            alPulsar = { mostrarLicencias = true }
        )
    }

    if (mostrarLicencias) {
        DialogoLicenciasTerceros(alCerrar = { mostrarLicencias = false })
    }
}

@Composable
private fun DialogoLicenciasTerceros(alCerrar: () -> Unit) {
    val contexto = LocalContext.current
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    var seleccionado by remember { mutableStateOf(DocumentoLicencia.AVISOS) }
    val desplazamientoTexto = rememberScrollState()
    val texto = remember(seleccionado) {
        runCatching {
            contexto.assets.open(seleccionado.ruta).bufferedReader(Charsets.UTF_8).use { it.readText() }
        }.getOrDefault("")
    }

    LaunchedEffect(seleccionado) {
        desplazamientoTexto.scrollTo(0)
    }

    Dialog(
        onDismissRequest = alCerrar,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        HojaInferior(
            visible = true,
            alCerrar = alCerrar,
            posicionInicial = PosicionHoja.Completa,
            permitirCompleta = true
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                BasicText(
                    "Licencias de terceros",
                    style = tipos.titulo3.copy(color = colores.texto),
                    modifier = Modifier.weight(1f).semantics { heading() }
                )
                BotonIcono(Icons.Rounded.Close, "Cerrar", alCerrar)
            }
            Spacer(Modifier.height(espacio.doce))
            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(espacio.ocho)
            ) {
                DocumentoLicencia.entries.forEach { documento ->
                    Etiqueta(
                        texto = documento.etiqueta,
                        activa = documento == seleccionado,
                        alPulsar = { seleccionado = documento }
                    )
                }
            }
            Spacer(Modifier.height(espacio.doce))
            Column(
                Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(desplazamientoTexto)
            ) {
                BasicText(
                    texto,
                    style = tipos.nota.copy(color = colores.texto),
                    modifier = Modifier.fillMaxWidth().testTag("textoLicenciasTerceros")
                )
            }
        }
    }
}
