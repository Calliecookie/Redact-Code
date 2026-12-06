package pe.redactcode.aplicacion.funcionalidades.ajustes

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.componentes.Alerta
import pe.redactcode.aplicacion.base.diseno.componentes.BotonAlerta
import pe.redactcode.aplicacion.base.diseno.componentes.EstiloBotonAlerta
import pe.redactcode.aplicacion.base.preferencias.PreferenciasUsuario
import pe.redactcode.aplicacion.funcionalidades.ajustes.secciones.SeccionAccesibilidad
import pe.redactcode.aplicacion.funcionalidades.ajustes.secciones.SeccionAcerca
import pe.redactcode.aplicacion.funcionalidades.ajustes.secciones.SeccionAgentes
import pe.redactcode.aplicacion.funcionalidades.ajustes.secciones.SeccionApariencia
import pe.redactcode.aplicacion.funcionalidades.ajustes.secciones.SeccionArchivos
import pe.redactcode.aplicacion.funcionalidades.ajustes.secciones.SeccionAvanzado
import pe.redactcode.aplicacion.funcionalidades.ajustes.secciones.SeccionEditor
import pe.redactcode.aplicacion.funcionalidades.ajustes.secciones.SeccionExtensiones
import pe.redactcode.aplicacion.funcionalidades.ajustes.secciones.SeccionGeneral
import pe.redactcode.aplicacion.funcionalidades.ajustes.secciones.SeccionGit
import pe.redactcode.aplicacion.funcionalidades.ajustes.secciones.SeccionInteligenciaArtificial
import pe.redactcode.aplicacion.funcionalidades.ajustes.secciones.SeccionLenguajes
import pe.redactcode.aplicacion.funcionalidades.ajustes.secciones.SeccionNotificaciones
import pe.redactcode.aplicacion.funcionalidades.ajustes.secciones.SeccionPrivacidad
import pe.redactcode.aplicacion.funcionalidades.ajustes.secciones.SeccionRedactAI
import pe.redactcode.aplicacion.funcionalidades.ajustes.secciones.SeccionTecladoGestos
import pe.redactcode.aplicacion.funcionalidades.ajustes.secciones.SeccionTerminal
import pe.redactcode.aplicacion.funcionalidades.ajustes.secciones.SeccionTipografia
import pe.redactcode.aplicacion.funcionalidades.espacio.extensiones.ExtensionesViewModel

@Composable
internal fun ContenidoSeccion(
    seccion: SeccionAjustes,
    p: PreferenciasUsuario,
    vm: AjustesViewModel,
    alAbrirGitHub: () -> Unit,
    alReiniciar: () -> Unit,
    relleno: PaddingValues = PaddingValues(),
    extensionesVm: ExtensionesViewModel? = null,
    conexionDesplazamiento: NestedScrollConnection? = null,
    mostrarEncabezadoSeccion: Boolean = false
) {
    var edicion by remember { mutableStateOf<EdicionTexto?>(null) }
    var dialogoPin by remember { mutableStateOf(false) }
    var dialogoQuitarPin by remember { mutableStateOf(false) }
    var confirmarBorrado by remember { mutableStateOf(false) }
    var confirmarRestablecer by remember { mutableStateOf(false) }
    var confirmarIA by remember { mutableStateOf(false) }
    val exportador = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { it?.let(vm::exportar) }
    val importador = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { it?.let(vm::importar) }
    val perfil by vm.perfil.collectAsStateWithLifecycle()
    val tieneClave by vm.tieneClaveIA.collectAsStateWithLifecycle()
    val tieneClaveCompatible by vm.tieneClaveCompatible.collectAsStateWithLifecycle()
    val versionPython by vm.versionPython.collectAsStateWithLifecycle()
    val alEditar: (EdicionTexto) -> Unit = { edicion = it }

    if (seccion == SeccionAjustes.EXTENSIONES) {
        SeccionExtensiones(relleno = relleno, vm = extensionesVm)
        return
    }
    if (seccion == SeccionAjustes.APARIENCIA) {
        SeccionApariencia(p, vm)
        return
    }

    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val direccion = LocalLayoutDirection.current
    val modScroll = if (conexionDesplazamiento != null) Modifier.nestedScroll(conexionDesplazamiento) else Modifier

    Column(
        Modifier
            .fillMaxSize()
            .then(modScroll)
            .verticalScroll(rememberScrollState())
            .padding(
                start = relleno.calculateStartPadding(direccion),
                end = relleno.calculateEndPadding(direccion)
            ),
        verticalArrangement = Arrangement.spacedBy(espacio.veinte)
    ) {
        Spacer(Modifier.height(relleno.calculateTopPadding() + espacio.ocho))
        if (mostrarEncabezadoSeccion) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = espacio.margenTituloGrande),
                verticalArrangement = Arrangement.spacedBy(espacio.cuatro)
            ) {
                BasicText(
                    seccion.titulo,
                    style = tipos.titulo1.copy(color = colores.texto),
                    modifier = Modifier.semantics { heading() }
                )
                BasicText(
                    seccion.descripcion,
                    style = tipos.subtitulo.copy(color = colores.textoSecundario)
                )
            }
        }
        when (seccion) {
            SeccionAjustes.GENERAL -> SeccionGeneral(p, perfil, vm, alEditar)
            SeccionAjustes.APARIENCIA -> Unit
            SeccionAjustes.EDITOR -> SeccionEditor(p, vm)
            SeccionAjustes.TECLADO_GESTOS -> SeccionTecladoGestos(p, vm)
            SeccionAjustes.TIPOGRAFIA -> SeccionTipografia(p, vm)
            SeccionAjustes.ARCHIVOS -> SeccionArchivos(p, vm, alEditar, exportador, importador)
            SeccionAjustes.TERMINAL -> SeccionTerminal(p, vm)
            SeccionAjustes.LENGUAJES -> SeccionLenguajes(p, vm, versionPython)
            SeccionAjustes.IA -> SeccionInteligenciaArtificial(p, vm, tieneClave, tieneClaveCompatible, alEditar) { confirmarIA = true }
            SeccionAjustes.REDACT_AI -> SeccionRedactAI()
            SeccionAjustes.AGENTES -> SeccionAgentes(p, vm, alEditar)
            SeccionAjustes.EXTENSIONES -> Unit
            SeccionAjustes.GIT -> SeccionGit(p, vm, alEditar, alAbrirGitHub)
            SeccionAjustes.NOTIFICACIONES -> SeccionNotificaciones(p, vm)
            SeccionAjustes.PRIVACIDAD -> SeccionPrivacidad(p, vm, { dialogoPin = true }, { dialogoQuitarPin = true })
            SeccionAjustes.ACCESIBILIDAD -> SeccionAccesibilidad(p, vm)
            SeccionAjustes.AVANZADO -> SeccionAvanzado({ confirmarRestablecer = true }, { confirmarBorrado = true })
            SeccionAjustes.ACERCA -> SeccionAcerca(vm, versionPython)
        }
        Spacer(Modifier.height(relleno.calculateBottomPadding() + espacio.veinticuatro))
    }

    edicion?.let { e -> DialogoEdicion(e) { edicion = null } }
    if (confirmarIA) {
        Dialog(
            onDismissRequest = { confirmarIA = false },
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
        ) {
            Alerta(
                visible = true,
                titulo = "Enviar código a un servicio externo",
                mensaje = "Al activar esta opción, el código y los errores que consultes en el mentor o el agente se enviarán al proveedor que elijas. No se envía nada de forma automática ni sin una consulta tuya. ¿Aceptas?",
                alCerrar = { confirmarIA = false },
                botones = listOf(
                    BotonAlerta("Cancelar", { confirmarIA = false }),
                    BotonAlerta(
                        "Acepto",
                        {
                            vm.cambiar { consentimientoIA(true) }
                            confirmarIA = false
                        },
                        EstiloBotonAlerta.Principal
                    )
                )
            )
        }
    }
    if (dialogoPin) DialogoPin(vm) { dialogoPin = false }
    if (dialogoQuitarPin) DialogoQuitarPin(vm) { dialogoQuitarPin = false }
    if (confirmarRestablecer) {
        Dialog(
            onDismissRequest = { confirmarRestablecer = false },
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
        ) {
            Alerta(
                visible = true,
                titulo = "Restablecer ajustes",
                mensaje = "Todas las opciones volverán a sus valores iniciales. Tus proyectos, el PIN y las claves no se modifican.",
                alCerrar = { confirmarRestablecer = false },
                botones = listOf(
                    BotonAlerta("Cancelar", { confirmarRestablecer = false }),
                    BotonAlerta(
                        "Restablecer",
                        {
                            confirmarRestablecer = false
                            vm.restablecerAjustes()
                        },
                        EstiloBotonAlerta.Destructivo
                    )
                )
            )
        }
    }
    if (confirmarBorrado) {
        Dialog(
            onDismissRequest = { confirmarBorrado = false },
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
        ) {
            Alerta(
                visible = true,
                titulo = "Borrar todos los datos",
                mensaje = "Se eliminarán de forma permanente tu perfil, proyectos, archivos, progreso, fragmentos y credenciales guardadas. Esta acción no se puede deshacer.",
                alCerrar = { confirmarBorrado = false },
                botones = listOf(
                    BotonAlerta("Cancelar", { confirmarBorrado = false }),
                    BotonAlerta(
                        "Borrar todo",
                        {
                            confirmarBorrado = false
                            vm.borrarTodo(alReiniciar)
                        },
                        EstiloBotonAlerta.Destructivo
                    )
                )
            )
        }
    }
}
