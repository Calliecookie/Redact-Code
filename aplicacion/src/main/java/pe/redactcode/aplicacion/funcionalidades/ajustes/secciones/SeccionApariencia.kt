package pe.redactcode.aplicacion.funcionalidades.ajustes.secciones

import androidx.compose.runtime.Composable
import pe.redactcode.aplicacion.base.preferencias.PreferenciasUsuario
import pe.redactcode.aplicacion.funcionalidades.ajustes.AjustesViewModel
import pe.redactcode.aplicacion.funcionalidades.ajustes.apariencia.PantallaApariencia

@Composable
internal fun SeccionApariencia(p: PreferenciasUsuario, vm: AjustesViewModel) {
    PantallaApariencia(
        preferencias = p,
        alCambiar = { vm.cambiar(it) },
        alVolver = null,
        mostrarCabecera = false
    )
}
