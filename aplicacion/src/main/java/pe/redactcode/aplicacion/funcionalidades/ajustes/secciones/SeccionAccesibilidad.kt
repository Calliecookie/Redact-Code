package pe.redactcode.aplicacion.funcionalidades.ajustes.secciones

import androidx.compose.runtime.Composable
import pe.redactcode.aplicacion.base.diseno.componentes.Celda
import pe.redactcode.aplicacion.base.diseno.componentes.FinalCelda
import pe.redactcode.aplicacion.base.diseno.componentes.GrupoLista
import pe.redactcode.aplicacion.base.preferencias.PreferenciasUsuario
import pe.redactcode.aplicacion.funcionalidades.ajustes.AjustesViewModel
import pe.redactcode.aplicacion.funcionalidades.ajustes.DeslizadorAjuste

@Composable
internal fun SeccionAccesibilidad(p: PreferenciasUsuario, vm: AjustesViewModel) {
    GrupoLista(
        encabezado = "Lectura e interacción",
        pie = "Los colores cumplen contraste WCAG 2.2 AA verificado con pruebas automáticas. Los controles tienen descripciones para TalkBack; la verificación con TalkBack en un dispositivo real queda pendiente."
    ) {
        DeslizadorAjuste(
            titulo = "Escala del texto de la interfaz",
            valorTexto = "${(p.escalaTexto * 100).toInt()} %",
            valor = p.escalaTexto,
            rango = 0.85f..1.5f,
            pasos = 12,
            separador = true
        ) { vm.cambiar { escalaTexto(it) } }
        Celda(
            titulo = "Alto contraste",
            subtitulo = "Refuerza textos secundarios y bordes",
            final = FinalCelda.Interruptor(
                marcado = p.altoContraste,
                alCambiar = { v -> vm.cambiar { altoContraste(v) } }
            ),
            separador = true,
            alPulsar = { vm.cambiar { altoContraste(!p.altoContraste) } }
        )
        Celda(
            titulo = "Objetivos táctiles grandes",
            subtitulo = "Filas y botones más altos en el IDE",
            final = FinalCelda.Interruptor(
                marcado = p.objetivosGrandes,
                alCambiar = { v -> vm.cambiar { objetivosGrandes(v) } }
            ),
            separador = true,
            alPulsar = { vm.cambiar { objetivosGrandes(!p.objetivosGrandes) } }
        )
        Celda(
            titulo = "Animaciones",
            subtitulo = "Desactívalas para reducir el movimiento",
            final = FinalCelda.Interruptor(
                marcado = p.animaciones,
                alCambiar = { v -> vm.cambiar { animaciones(v) } }
            ),
            separador = false,
            alPulsar = { vm.cambiar { animaciones(!p.animaciones) } }
        )
    }
}
