package pe.redactcode.aplicacion.funcionalidades.ajustes.secciones

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import pe.redactcode.aplicacion.funcionalidades.espacio.extensiones.ExtensionesViewModel
import pe.redactcode.aplicacion.funcionalidades.espacio.extensiones.PanelExtensiones

@Composable
internal fun SeccionExtensiones(
    relleno: PaddingValues = PaddingValues(),
    vm: ExtensionesViewModel? = null
) {
    val extVm = vm ?: hiltViewModel()
    Box(Modifier.fillMaxSize().padding(relleno)) {
        PanelExtensiones(extVm, conFondo = false)
    }
}
