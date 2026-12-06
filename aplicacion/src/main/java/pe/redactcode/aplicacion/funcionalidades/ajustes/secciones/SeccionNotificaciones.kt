package pe.redactcode.aplicacion.funcionalidades.ajustes.secciones

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.runtime.Composable
import pe.redactcode.aplicacion.base.diseno.ColoresIcono
import pe.redactcode.aplicacion.base.diseno.componentes.Celda
import pe.redactcode.aplicacion.base.diseno.componentes.FinalCelda
import pe.redactcode.aplicacion.base.diseno.componentes.GrupoLista
import pe.redactcode.aplicacion.base.diseno.componentes.IconoEnCuadro
import pe.redactcode.aplicacion.base.preferencias.PreferenciasUsuario
import pe.redactcode.aplicacion.funcionalidades.ajustes.AjustesViewModel
import pe.redactcode.aplicacion.funcionalidades.ajustes.DeslizadorAjuste

@Composable
internal fun SeccionNotificaciones(p: PreferenciasUsuario, vm: AjustesViewModel) {
    GrupoLista(
        encabezado = "Repasos",
        pie = "Solo se notifican repasos pendientes de tu biblioteca de fragmentos. No se envía información a ningún servidor."
    ) {
        Celda(
            titulo = "Recordatorio diario de repaso",
            subtitulo = "A las ${p.horaRecordatorio}:00",
            icono = { IconoEnCuadro(Icons.Rounded.Notifications, ColoresIcono.rojo) },
            final = FinalCelda.Interruptor(
                marcado = p.recordatoriosRepaso,
                alCambiar = { v -> vm.recordatorios(v, p.horaRecordatorio) }
            ),
            separador = p.recordatoriosRepaso,
            alPulsar = { vm.recordatorios(!p.recordatoriosRepaso, p.horaRecordatorio) }
        )
        if (p.recordatoriosRepaso) {
            DeslizadorAjuste(
                titulo = "Hora del recordatorio",
                valorTexto = "${p.horaRecordatorio}:00",
                valor = p.horaRecordatorio.toFloat(),
                rango = 0f..23f,
                pasos = 22,
                separador = false
            ) { vm.recordatorios(true, it.toInt()) }
        }
    }
}
