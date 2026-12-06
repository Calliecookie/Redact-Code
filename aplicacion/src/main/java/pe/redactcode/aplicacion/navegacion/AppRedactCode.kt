package pe.redactcode.aplicacion.navegacion

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pe.redactcode.aplicacion.base.AplicarFrecuenciaPantalla
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.componentes.IndicadorCarga
import pe.redactcode.aplicacion.funcionalidades.bienvenida.PantallaBienvenida
import pe.redactcode.aplicacion.navegacion.acceso.AccesoViewModel
import pe.redactcode.aplicacion.navegacion.acceso.EstadoAcceso
import pe.redactcode.aplicacion.navegacion.acceso.PantallaBloqueo

@Composable
fun AppRedactCode(destinoInicial: String?, alConsumirDestino: () -> Unit, vm: AccesoViewModel = hiltViewModel()) {
    AplicarFrecuenciaPantalla()
    val acceso by vm.estado.collectAsStateWithLifecycle()
    val foco = LocalFocusManager.current
    val vista = LocalView.current
    var accesoAnterior by remember { mutableStateOf(acceso) }
    LaunchedEffect(acceso) {
        if (acceso != accesoAnterior) {
            accesoAnterior = acceso
            ocultarTecladoVentana(vista, foco)
        }
    }
    when (val a = acceso) {
        EstadoAcceso.Cargando -> Box(
            Modifier.fillMaxSize().background(Redact.colores.fondo),
            contentAlignment = Alignment.Center
        ) {
            IndicadorCarga()
        }
        EstadoAcceso.Bienvenida -> PantallaBienvenida(alTerminar = vm::desbloquear)
        is EstadoAcceso.Bloqueado -> PantallaBloqueo(a.biometria, vm::desbloquear)
        EstadoAcceso.Libre -> NavegacionPrincipal(destinoInicial, alConsumirDestino)
    }
}
