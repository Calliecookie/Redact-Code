package pe.redactcode.aplicacion.funcionalidades.ajustes.secciones

import androidx.compose.runtime.Composable
import pe.redactcode.aplicacion.base.diseno.componentes.Celda
import pe.redactcode.aplicacion.base.diseno.componentes.FinalCelda
import pe.redactcode.aplicacion.base.diseno.componentes.GrupoLista
import pe.redactcode.aplicacion.base.preferencias.PreferenciasUsuario
import pe.redactcode.aplicacion.funcionalidades.ajustes.AjustesViewModel
import pe.redactcode.aplicacion.funcionalidades.ajustes.DeslizadorAjuste
import pe.redactcode.nucleo.modelo.Lenguaje

@Composable
internal fun SeccionLenguajes(p: PreferenciasUsuario, vm: AjustesViewModel, versionPython: String) {
    val lenguajes = Lenguaje.entries.filter { it != Lenguaje.TEXTO }

    GrupoLista(encabezado = "Validación por lenguaje") {
        lenguajes.forEachIndexed { indice, l ->
            val activo = l.name !in p.lenguajesSinValidacion
            Celda(
                titulo = l.nombreVisible,
                subtitulo = "Subraya errores y llena el panel Problemas",
                final = FinalCelda.Interruptor(
                    marcado = activo,
                    alCambiar = { v -> vm.cambiar { validacionLenguaje(l.name, v) } }
                ),
                separador = indice < lenguajes.lastIndex,
                alPulsar = { vm.cambiar { validacionLenguaje(l.name, !activo) } }
            )
        }
    }

    GrupoLista(encabezado = "Motores") {
        Celda("Python", subtitulo = "CPython $versionPython vía Chaquopy", separador = true)
        Celda("JavaScript", subtitulo = vm.motorJavaScript, separador = true)
        Celda("HTML, CSS y JSON", subtitulo = "Analizadores integrados (jsoup y analizadores propios)", separador = false)
    }

    GrupoLista(encabezado = "Retraso de validación") {
        DeslizadorAjuste(
            titulo = "Pausa antes de validar",
            valorTexto = "${p.retrasoValidacionMs} ms",
            valor = p.retrasoValidacionMs.toFloat(),
            rango = 150f..2000f,
            pasos = 36,
            separador = false
        ) { vm.cambiar { retrasoValidacion((it / 50).toInt() * 50) } }
    }
}
