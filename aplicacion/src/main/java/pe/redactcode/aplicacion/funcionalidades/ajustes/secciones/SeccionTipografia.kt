package pe.redactcode.aplicacion.funcionalidades.ajustes.secciones

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp
import pe.redactcode.aplicacion.base.diseno.FuenteMonoJetBrains
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.componentes.Celda
import pe.redactcode.aplicacion.base.diseno.componentes.ControlSegmentado
import pe.redactcode.aplicacion.base.diseno.componentes.FinalCelda
import pe.redactcode.aplicacion.base.diseno.componentes.GrupoLista
import pe.redactcode.aplicacion.base.preferencias.FuenteEditor
import pe.redactcode.aplicacion.base.preferencias.PreferenciasUsuario
import pe.redactcode.aplicacion.funcionalidades.ajustes.AjustesViewModel
import pe.redactcode.aplicacion.funcionalidades.ajustes.DeslizadorAjuste
import pe.redactcode.aplicacion.funcionalidades.ajustes.SeccionAbierta

@Composable
internal fun SeccionTipografia(p: PreferenciasUsuario, vm: AjustesViewModel) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val fuentes = FuenteEditor.entries
    val indiceFuente = fuentes.indexOf(p.fuenteEditor).coerceAtLeast(0)

    GrupoLista(
        encabezado = "Interfaz",
        pie = "Se suma al tamaño de fuente configurado en Android (Ajustes › Pantalla › Tamaño de fuente)."
    ) {
        DeslizadorAjuste(
            titulo = "Escala del texto de la interfaz",
            valorTexto = "${(p.escalaTexto * 100).toInt()} %",
            valor = p.escalaTexto,
            rango = 0.85f..1.5f,
            pasos = 12,
            separador = false
        ) { vm.cambiar { escalaTexto(it) } }
    }

    SeccionAbierta(encabezado = "Fuente del código") {
        ControlSegmentado(
            opciones = fuentes.map { it.nombreVisible },
            seleccionada = indiceFuente,
            alSeleccionar = { indice -> vm.cambiar { fuenteEditor(fuentes[indice]) } }
        )
    }

    GrupoLista(encabezado = "Código") {
        DeslizadorAjuste(
            titulo = "Tamaño de fuente del editor",
            valorTexto = "${p.tamanoFuenteEditor} sp",
            valor = p.tamanoFuenteEditor.toFloat(),
            rango = 10f..28f,
            pasos = 17,
            separador = true
        ) { vm.cambiar { tamanoFuenteEditor(it.toInt()) } }
        DeslizadorAjuste(
            titulo = "Interlineado",
            valorTexto = "%.1f×".format(p.interlineadoEditor),
            valor = p.interlineadoEditor,
            rango = 1f..2f,
            pasos = 9,
            separador = true
        ) { vm.cambiar { interlineadoEditor(it) } }
        Celda(
            titulo = "Ligaduras de fuente",
            subtitulo = "Combina símbolos como => y != si la fuente lo permite",
            final = FinalCelda.Interruptor(
                marcado = p.ligaduras,
                alCambiar = { v -> vm.cambiar { ligaduras(v) } }
            ),
            separador = false,
            alPulsar = { vm.cambiar { ligaduras(!p.ligaduras) } }
        )
    }

    GrupoLista(encabezado = "Vista previa") {
        BasicText(
            "def saludar(nombre):\n    return f\"Hola, {nombre}\"  # != =>",
            style = tipos.codigo.copy(
                color = colores.texto,
                fontFamily = if (p.fuenteEditor == FuenteEditor.JETBRAINS_MONO) FuenteMonoJetBrains else FontFamily.Monospace,
                fontSize = p.tamanoFuenteEditor.sp,
                lineHeight = (p.tamanoFuenteEditor * p.interlineadoEditor * 1.15f).sp
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(espacio.dieciseis)
        )
    }
}
