package pe.redactcode.aplicacion.funcionalidades.ajustes.secciones

import androidx.compose.runtime.Composable
import pe.redactcode.aplicacion.base.diseno.componentes.Celda
import pe.redactcode.aplicacion.base.diseno.componentes.ControlSegmentado
import pe.redactcode.aplicacion.base.diseno.componentes.FinalCelda
import pe.redactcode.aplicacion.base.diseno.componentes.GrupoLista
import pe.redactcode.aplicacion.base.preferencias.PreferenciasUsuario
import pe.redactcode.aplicacion.funcionalidades.ajustes.AjustesViewModel
import pe.redactcode.aplicacion.funcionalidades.ajustes.SeccionAbierta

@Composable
internal fun SeccionEditor(p: PreferenciasUsuario, vm: AjustesViewModel) {
    val sangrias = listOf(2, 4, 8)
    val indiceSangria = sangrias.indexOf(p.sangriaEspacios).coerceAtLeast(0)

    SeccionAbierta(encabezado = "Sangría") {
        ControlSegmentado(
            opciones = sangrias.map { "$it espacios" },
            seleccionada = indiceSangria,
            alSeleccionar = { indice -> vm.cambiar { sangriaEspacios(sangrias[indice]) } }
        )
    }

    GrupoLista(encabezado = "Escritura") {
        Celda(
            titulo = "Cierre automático",
            subtitulo = "Cierra paréntesis, llaves, corchetes y comillas",
            final = FinalCelda.Interruptor(
                marcado = p.autocierre,
                alCambiar = { v -> vm.cambiar { autocierre(v) } }
            ),
            separador = true,
            alPulsar = { vm.cambiar { autocierre(!p.autocierre) } }
        )
        Celda(
            titulo = "Autocompletado",
            subtitulo = "Palabras clave, identificadores y fragmentos",
            final = FinalCelda.Interruptor(
                marcado = p.autocompletado,
                alCambiar = { v -> vm.cambiar { autocompletado(v) } }
            ),
            separador = true,
            alPulsar = { vm.cambiar { autocompletado(!p.autocompletado) } }
        )
        Celda(
            titulo = "Ajuste de línea",
            subtitulo = "Divide las líneas largas en lugar de desplazar",
            final = FinalCelda.Interruptor(
                marcado = p.ajusteLinea,
                alCambiar = { v -> vm.cambiar { ajusteLinea(v) } }
            ),
            separador = true,
            alPulsar = { vm.cambiar { ajusteLinea(!p.ajusteLinea) } }
        )
        Celda(
            titulo = "Formatear al guardar",
            subtitulo = "Solo JSON, CSS y HTML (los demás lenguajes no se reformatean)",
            final = FinalCelda.Interruptor(
                marcado = p.formatearAlGuardar,
                alCambiar = { v -> vm.cambiar { formatearAlGuardar(v) } }
            ),
            separador = false,
            alPulsar = { vm.cambiar { formatearAlGuardar(!p.formatearAlGuardar) } }
        )
    }

    GrupoLista(encabezado = "Vista") {
        Celda(
            titulo = "Números de línea",
            final = FinalCelda.Interruptor(
                marcado = p.numerosLinea,
                alCambiar = { v -> vm.cambiar { numerosLinea(v) } }
            ),
            separador = true,
            alPulsar = { vm.cambiar { numerosLinea(!p.numerosLinea) } }
        )
        Celda(
            titulo = "Resaltar línea actual",
            final = FinalCelda.Interruptor(
                marcado = p.resaltarLineaActual,
                alCambiar = { v -> vm.cambiar { resaltarLineaActual(v) } }
            ),
            separador = true,
            alPulsar = { vm.cambiar { resaltarLineaActual(!p.resaltarLineaActual) } }
        )
        Celda(
            titulo = "Mostrar espacios",
            subtitulo = "Marca espacios y tabulaciones",
            final = FinalCelda.Interruptor(
                marcado = p.mostrarInvisibles,
                alCambiar = { v -> vm.cambiar { mostrarInvisibles(v) } }
            ),
            separador = true,
            alPulsar = { vm.cambiar { mostrarInvisibles(!p.mostrarInvisibles) } }
        )
        Celda(
            titulo = "Encabezado fijo",
            subtitulo = "Mantiene visible la función o clase actual (Python y JavaScript)",
            final = FinalCelda.Interruptor(
                marcado = p.stickyScroll,
                alCambiar = { v -> vm.cambiar { stickyScroll(v) } }
            ),
            separador = false,
            alPulsar = { vm.cambiar { stickyScroll(!p.stickyScroll) } }
        )
    }

    GrupoLista(encabezado = "Validación") {
        Celda(
            titulo = "Validar mientras escribes",
            subtitulo = "Analiza el código tras una pausa",
            final = FinalCelda.Interruptor(
                marcado = p.validacionEnVivo,
                alCambiar = { v -> vm.cambiar { validacionEnVivo(v) } }
            ),
            separador = false,
            alPulsar = { vm.cambiar { validacionEnVivo(!p.validacionEnVivo) } }
        )
    }
}
