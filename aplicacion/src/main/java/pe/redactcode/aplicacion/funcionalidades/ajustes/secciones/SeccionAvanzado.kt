package pe.redactcode.aplicacion.funcionalidades.ajustes.secciones

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.runtime.Composable
import pe.redactcode.aplicacion.base.diseno.ColoresIcono
import pe.redactcode.aplicacion.base.diseno.componentes.Celda
import pe.redactcode.aplicacion.base.diseno.componentes.FinalCelda
import pe.redactcode.aplicacion.base.diseno.componentes.GrupoLista
import pe.redactcode.aplicacion.base.diseno.componentes.IconoEnCuadro

@Composable
internal fun SeccionAvanzado(alRestablecer: () -> Unit, alBorrarTodo: () -> Unit) {
    GrupoLista(encabezado = "Restablecimiento y datos") {
        Celda(
            titulo = "Restablecer ajustes",
            subtitulo = "Vuelve a los valores iniciales sin tocar tus proyectos, PIN ni claves",
            icono = { IconoEnCuadro(Icons.Rounded.RestartAlt, ColoresIcono.naranja) },
            final = FinalCelda.Chevron,
            separador = true,
            alPulsar = alRestablecer
        )
        Celda(
            titulo = "Borrar todos los datos",
            subtitulo = "Elimina perfil, proyectos, progreso, extensiones y credenciales",
            icono = { IconoEnCuadro(Icons.Rounded.DeleteForever, ColoresIcono.rojo) },
            final = FinalCelda.Chevron,
            destructiva = true,
            separador = false,
            alPulsar = alBorrarTodo
        )
    }
}
