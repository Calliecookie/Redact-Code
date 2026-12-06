package pe.redactcode.aplicacion.funcionalidades.ajustes.secciones

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.runtime.Composable
import pe.redactcode.aplicacion.base.diseno.ColoresIcono
import pe.redactcode.aplicacion.base.diseno.componentes.Celda
import pe.redactcode.aplicacion.base.diseno.componentes.FinalCelda
import pe.redactcode.aplicacion.base.diseno.componentes.GrupoLista
import pe.redactcode.aplicacion.base.diseno.componentes.IconoEnCuadro
import pe.redactcode.aplicacion.base.preferencias.PreferenciasUsuario
import pe.redactcode.aplicacion.funcionalidades.ajustes.AjustesViewModel
import pe.redactcode.aplicacion.funcionalidades.ajustes.NotaAjuste
import pe.redactcode.aplicacion.funcionalidades.ajustes.SeccionAbierta

@Composable
internal fun SeccionPrivacidad(
    p: PreferenciasUsuario,
    vm: AjustesViewModel,
    alAbrirDialogoPin: () -> Unit,
    alAbrirDialogoQuitarPin: () -> Unit
) {
    val biometriaDisponible = vm.biometria.disponible()

    GrupoLista(encabezado = "Bloqueo") {
        Celda(
            titulo = "Bloqueo con PIN",
            subtitulo = if (p.bloqueoPin) "Activo" else "Desactivado",
            icono = { IconoEnCuadro(Icons.Rounded.Lock, ColoresIcono.azul) },
            final = FinalCelda.Interruptor(
                marcado = p.bloqueoPin,
                alCambiar = { activo -> if (activo) alAbrirDialogoPin() else alAbrirDialogoQuitarPin() }
            ),
            separador = p.bloqueoPin,
            alPulsar = { if (!p.bloqueoPin) alAbrirDialogoPin() else alAbrirDialogoQuitarPin() }
        )
        if (p.bloqueoPin) {
            Celda(
                titulo = "Cambiar PIN",
                final = FinalCelda.Chevron,
                separador = true,
                alPulsar = alAbrirDialogoPin
            )
            Celda(
                titulo = "Desbloqueo biométrico",
                subtitulo = if (biometriaDisponible) "Huella o rostro" else "No disponible en este dispositivo",
                icono = { IconoEnCuadro(Icons.Rounded.Fingerprint, ColoresIcono.verde) },
                final = FinalCelda.Interruptor(
                    marcado = p.bloqueoBiometrico && biometriaDisponible,
                    alCambiar = { v -> vm.cambiar { bloqueoBiometrico(v) } },
                    habilitado = biometriaDisponible
                ),
                habilitado = biometriaDisponible,
                separador = true,
                alPulsar = if (biometriaDisponible) {
                    { vm.cambiar { bloqueoBiometrico(!p.bloqueoBiometrico) } }
                } else {
                    null
                }
            )
            Celda(
                titulo = "Bloquear al volver de segundo plano",
                subtitulo = "Pide el PIN si estuviste más de 30 s fuera de la aplicación",
                final = FinalCelda.Interruptor(
                    marcado = p.bloquearAlSalir,
                    alCambiar = { v -> vm.cambiar { bloquearAlSalir(v) } }
                ),
                separador = false,
                alPulsar = { vm.cambiar { bloquearAlSalir(!p.bloquearAlSalir) } }
            )
        }
    }

    SeccionAbierta(encabezado = "Tus datos") {
        NotaAjuste("Tus proyectos, progreso y fragmentos se guardan en el almacenamiento privado de la aplicación. Nada se envía a internet salvo que conectes GitHub o actives un proveedor de IA. Las claves se cifran con Android Keystore. Las extensiones nunca ejecutan código.")
    }
}
