package pe.redactcode.aplicacion.funcionalidades.ajustes.secciones

import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.OfflineBolt
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.dialog
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import dagger.hilt.internal.GeneratedComponentManager
import pe.redactcode.aplicacion.base.diseno.ColoresIcono
import pe.redactcode.aplicacion.base.diseno.MaterialCristalConstantes
import pe.redactcode.aplicacion.base.diseno.NivelCristal
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.componentes.Alerta
import pe.redactcode.aplicacion.base.diseno.componentes.BarraProgreso
import pe.redactcode.aplicacion.base.diseno.componentes.Boton
import pe.redactcode.aplicacion.base.diseno.componentes.BotonAlerta
import pe.redactcode.aplicacion.base.diseno.componentes.Celda
import pe.redactcode.aplicacion.base.diseno.componentes.EstiloBoton
import pe.redactcode.aplicacion.base.diseno.componentes.EstiloBotonAlerta
import pe.redactcode.aplicacion.base.diseno.componentes.FinalCelda
import pe.redactcode.aplicacion.base.diseno.componentes.GrupoLista
import pe.redactcode.aplicacion.base.diseno.componentes.IconoEnCuadro
import pe.redactcode.aplicacion.base.diseno.componentes.TamanoBoton
import pe.redactcode.aplicacion.base.diseno.cristal
import pe.redactcode.aplicacion.datos.asistente.local.AlmacenModeloLocal
import pe.redactcode.aplicacion.datos.asistente.local.MedidorMemoriaAndroid
import pe.redactcode.aplicacion.funcionalidades.ajustes.NotaAjuste
import pe.redactcode.aplicacion.funcionalidades.ajustes.RedactAIViewModel
import kotlin.math.roundToInt

@Composable
private fun obtenerRedactAIViewModel(): RedactAIViewModel {
    val dueno = LocalViewModelStoreOwner.current
    val contexto = LocalContext.current
    var actual: Context? = contexto
    var soportaHilt = false
    while (actual != null) {
        if (actual is GeneratedComponentManager<*>) {
            soportaHilt = true
            break
        }
        actual = (actual as? ContextWrapper)?.baseContext
    }
    if (soportaHilt && dueno != null) {
        return hiltViewModel()
    }
    return remember(contexto) {
        val app = contexto.applicationContext
        RedactAIViewModel(
            AlmacenModeloLocal(app),
            MedidorMemoriaAndroid(app),
            app
        )
    }
}

@Composable
internal fun SeccionRedactAI(vm: RedactAIViewModel? = null) {
    val vistaModelo = vm ?: obtenerRedactAIViewModel()
    val estado by vistaModelo.estado.collectAsStateWithLifecycle()
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    var confirmarEliminar by remember { mutableStateOf(false) }
    var confirmarBorrarConversaciones by remember { mutableStateOf(false) }
    val selector = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(vistaModelo::importar)
    }

    LaunchedEffect(Unit) { vistaModelo.refrescarEstado() }
    BackHandler(enabled = estado.importando) { }

    NotaAjuste("Funciona sin internet: tu código no sale del teléfono. Solo ayuda con programación.")

    GrupoLista(
        encabezado = "Modelo",
        pie = "Recomendado: Qwen2.5-Coder 1,5 B Instruct Q4_K_M (≈1,1 GB). El de 0,5 B solo para completar código."
    ) {
        Celda(
            titulo = "Estado del modelo",
            subtitulo = vistaModelo.estadoModeloTexto(estado.modelo),
            icono = { IconoEnCuadro(Icons.Rounded.OfflineBolt, ColoresIcono.magenta) },
            separador = true
        )
        estado.errorImportacion?.let { error ->
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = espacio.dieciseis, vertical = espacio.ocho)
                    .cristal(
                        forma = Redact.formas.tarjeta,
                        nivel = NivelCristal.Panel,
                        conSombra = false,
                        alfaMinimaSinDesenfoque = MaterialCristalConstantes.ALFA_RESPALDO_FLOTANTE
                    )
                    .padding(espacio.doce)
            ) {
                BasicText(
                    error,
                    style = tipos.nota.copy(color = colores.error)
                )
            }
        }
        Box(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = espacio.dieciseis, vertical = espacio.doce)
        ) {
            Boton(
                texto = "Importar modelo",
                alPulsar = { selector.launch(arrayOf("*/*")) },
                estilo = EstiloBoton.Principal,
                tamano = TamanoBoton.Grande,
                habilitado = !estado.importando
            )
        }
    }

    GrupoLista(encabezado = "Asistente") {
        val puedeActivar = estado.modelo != null && !estado.importando
        Celda(
            titulo = "Usar Redact AI en el asistente",
            subtitulo = when {
                estado.modelo == null -> "Importa primero un modelo GGUF"
                estado.activo -> "Activo en el panel del asistente"
                else -> "Desactivado"
            },
            final = FinalCelda.Interruptor(
                marcado = estado.activo,
                alCambiar = vistaModelo::cambiarActivo,
                habilitado = puedeActivar
            ),
            habilitado = puedeActivar,
            separador = true,
            alPulsar = if (puedeActivar) {
                { vistaModelo.cambiarActivo(!estado.activo) }
            } else {
                null
            }
        )
        val puedeEscribirDirecto = !estado.importando
        Celda(
            titulo = "Escribir el código directo en el archivo",
            subtitulo = "Cuando preguntes con un archivo abierto, el código de la respuesta se escribe en el editor. Puedes deshacerlo.",
            final = FinalCelda.Interruptor(
                marcado = estado.escribirDirecto,
                alCambiar = vistaModelo::cambiarEscribirDirecto,
                habilitado = puedeEscribirDirecto
            ),
            habilitado = puedeEscribirDirecto,
            separador = false,
            alPulsar = if (puedeEscribirDirecto) {
                { vistaModelo.cambiarEscribirDirecto(!estado.escribirDirecto) }
            } else {
                null
            }
        )
    }

    GrupoLista(encabezado = "Memoria del teléfono") {
        Celda(
            titulo = "Dispositivo",
            subtitulo = estado.resumenDispositivo,
            separador = true
        )
        Celda(
            titulo = "Memoria libre ahora",
            subtitulo = estado.memoriaLibreTexto,
            separador = false
        )
    }

    Box(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = espacio.margenPantalla)
    ) {
        Boton(
            texto = "Eliminar modelo",
            alPulsar = { confirmarEliminar = true },
            estilo = EstiloBoton.Secundario,
            tamano = TamanoBoton.Grande,
            habilitado = estado.modelo != null && !estado.importando
        )
    }

    Box(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = espacio.margenPantalla)
    ) {
        Boton(
            texto = "Borrar todas las conversaciones",
            alPulsar = { confirmarBorrarConversaciones = true },
            estilo = EstiloBoton.Secundario,
            tamano = TamanoBoton.Grande,
            habilitado = !estado.importando
        )
    }

    if (estado.conversacionesBorradas) {
        NotaAjuste("Conversaciones borradas del teléfono.")
    }

    NotaAjuste("Basado en Qwen2.5-Coder (Apache 2.0). Motor: llama.cpp (MIT).")

    if (estado.importando) {
        val porcentaje = (estado.progresoImportacion * 100f).roundToInt().coerceIn(0, 100)
        Dialog(
            onDismissRequest = { },
            properties = DialogProperties(
                dismissOnBackPress = false,
                dismissOnClickOutside = false,
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(colores.velo),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    Modifier
                        .widthIn(min = 280.dp, max = 340.dp)
                        .fillMaxWidth(0.86f)
                        .cristal(
                            forma = Redact.formas.alerta,
                            nivel = NivelCristal.Panel,
                            conSombra = true,
                            alfaMinimaSinDesenfoque = MaterialCristalConstantes.ALFA_RESPALDO_FLOTANTE
                        )
                        .semantics { dialog() }
                        .padding(espacio.veinte),
                    verticalArrangement = Arrangement.spacedBy(espacio.doce)
                ) {
                    BasicText(
                        "Importando modelo",
                        style = tipos.destacado.copy(color = colores.texto),
                        modifier = Modifier.semantics { heading() }
                    )
                    BarraProgreso(
                        progreso = estado.progresoImportacion,
                        descripcion = "Progreso de importación"
                    )
                    BasicText(
                        "$porcentaje %",
                        style = tipos.cuerpo.copy(color = colores.texto)
                    )
                    BasicText(
                        "No salgas de la sección hasta terminar o cancelar.",
                        style = tipos.nota.copy(color = colores.textoSecundario)
                    )
                    Boton(
                        texto = "Cancelar",
                        alPulsar = vistaModelo::cancelarImportacion,
                        estilo = EstiloBoton.Secundario,
                        tamano = TamanoBoton.Grande
                    )
                }
            }
        }
    }

    if (confirmarEliminar) {
        Dialog(
            onDismissRequest = { confirmarEliminar = false },
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
        ) {
            Alerta(
                visible = true,
                titulo = "Eliminar modelo",
                mensaje = "Se eliminará el modelo local guardado en este teléfono. Podrás importarlo de nuevo cuando quieras.",
                alCerrar = { confirmarEliminar = false },
                botones = listOf(
                    BotonAlerta("Cancelar", { confirmarEliminar = false }),
                    BotonAlerta(
                        "Eliminar",
                        {
                            confirmarEliminar = false
                            vistaModelo.eliminarModelo()
                        },
                        EstiloBotonAlerta.Destructivo
                    )
                )
            )
        }
    }

    if (confirmarBorrarConversaciones) {
        Dialog(
            onDismissRequest = { confirmarBorrarConversaciones = false },
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
        ) {
            Alerta(
                visible = true,
                titulo = "Borrar todas las conversaciones",
                mensaje = "Se eliminarán todos los chats guardados de Redact AI en este teléfono.",
                alCerrar = { confirmarBorrarConversaciones = false },
                botones = listOf(
                    BotonAlerta("Cancelar", { confirmarBorrarConversaciones = false }),
                    BotonAlerta(
                        "Borrar",
                        {
                            confirmarBorrarConversaciones = false
                            vistaModelo.borrarTodasLasConversaciones()
                        },
                        EstiloBotonAlerta.Destructivo
                    )
                )
            )
        }
    }
}
