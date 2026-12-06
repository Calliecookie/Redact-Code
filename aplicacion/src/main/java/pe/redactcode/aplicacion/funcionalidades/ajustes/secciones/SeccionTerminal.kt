package pe.redactcode.aplicacion.funcionalidades.ajustes.secciones

import androidx.compose.runtime.Composable
import pe.redactcode.aplicacion.base.diseno.componentes.GrupoLista
import pe.redactcode.aplicacion.base.preferencias.PreferenciasUsuario
import pe.redactcode.aplicacion.funcionalidades.ajustes.AjustesViewModel
import pe.redactcode.aplicacion.funcionalidades.ajustes.DeslizadorAjuste

@Composable
internal fun SeccionTerminal(p: PreferenciasUsuario, vm: AjustesViewModel) {
    GrupoLista(encabezado = "Terminal") {
        DeslizadorAjuste(
            titulo = "Tiempo máximo por comando",
            valorTexto = "${p.limiteTerminalSegundos} s",
            valor = p.limiteTerminalSegundos.toFloat(),
            rango = 5f..300f,
            pasos = 58,
            separador = true
        ) { vm.cambiar { limiteTerminal(it.toInt()) } }
        DeslizadorAjuste(
            titulo = "Tamaño de fuente de la terminal",
            valorTexto = "${p.tamanoFuenteTerminal} sp",
            valor = p.tamanoFuenteTerminal.toFloat(),
            rango = 10f..22f,
            pasos = 11,
            separador = false
        ) { vm.cambiar { tamanoFuenteTerminal(it.toInt()) } }
    }

    GrupoLista(
        encabezado = "Ejecución de programas",
        pie = "La terminal es interactiva y admite varias sesiones (PTY de Termux). Los comandos python, node y pip del puente solo trabajan con archivos del proyecto. Si la biblioteca nativa no carga, se usa la terminal simple, no interactiva."
    ) {
        DeslizadorAjuste(
            titulo = "Tiempo máximo de un programa",
            valorTexto = "${p.limiteEjecucionSegundos} s",
            valor = p.limiteEjecucionSegundos.toFloat(),
            rango = 3f..60f,
            pasos = 56,
            separador = false
        ) { vm.cambiar { limiteEjecucion(it.toInt()) } }
    }
}
