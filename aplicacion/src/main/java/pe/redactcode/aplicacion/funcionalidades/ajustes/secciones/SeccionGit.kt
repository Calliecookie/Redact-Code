package pe.redactcode.aplicacion.funcionalidades.ajustes.secciones

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.runtime.Composable
import pe.redactcode.aplicacion.base.diseno.ColoresIcono
import pe.redactcode.aplicacion.base.diseno.componentes.Celda
import pe.redactcode.aplicacion.base.diseno.componentes.FinalCelda
import pe.redactcode.aplicacion.base.diseno.componentes.GrupoLista
import pe.redactcode.aplicacion.base.diseno.componentes.IconoEnCuadro
import pe.redactcode.aplicacion.base.preferencias.PreferenciasUsuario
import pe.redactcode.aplicacion.funcionalidades.ajustes.AjustesViewModel
import pe.redactcode.aplicacion.funcionalidades.ajustes.EdicionTexto
import pe.redactcode.nucleo.control.ControlVersiones

@Composable
internal fun SeccionGit(p: PreferenciasUsuario, vm: AjustesViewModel, alEditar: (EdicionTexto) -> Unit, alAbrirGitHub: () -> Unit) {
    GrupoLista(encabezado = "Identidad de los commits") {
        Celda(
            titulo = "Nombre del autor",
            subtitulo = p.gitAutor.ifBlank { "Se usa tu usuario de GitHub" },
            final = FinalCelda.Chevron,
            separador = true,
            alPulsar = {
                alEditar(
                    EdicionTexto("Nombre del autor", "Nombre", p.gitAutor) { v ->
                        vm.cambiar { gitAutor(v) }
                    }
                )
            }
        )
        Celda(
            titulo = "Correo del autor",
            subtitulo = p.gitCorreo.ifBlank { "Sin correo (GitHub usará el de tu cuenta)" },
            final = FinalCelda.Chevron,
            separador = false,
            alPulsar = {
                alEditar(
                    EdicionTexto("Correo del autor", "Correo", p.gitCorreo) { v ->
                        vm.cambiar { gitCorreo(v) }
                    }
                )
            }
        )
    }

    GrupoLista(encabezado = "Ramas") {
        Celda(
            titulo = "Rama inicial",
            valor = p.ramaPredeterminada,
            final = FinalCelda.Chevron,
            separador = false,
            alPulsar = {
                alEditar(
                    EdicionTexto(
                        titulo = "Rama inicial",
                        etiqueta = "Nombre de la rama",
                        valor = p.ramaPredeterminada,
                        validar = { ControlVersiones.validarRama(it) }
                    ) { v -> vm.cambiar { ramaPredeterminada(v) } }
                )
            }
        )
    }

    GrupoLista(encabezado = "Publicación") {
        Celda(
            titulo = "Avisar que el contenido saldrá del dispositivo",
            subtitulo = "Muestra un recordatorio al publicar",
            final = FinalCelda.Interruptor(
                marcado = p.confirmarPublicacion,
                alCambiar = { v -> vm.cambiar { confirmarPublicacion(v) } }
            ),
            separador = true,
            alPulsar = { vm.cambiar { confirmarPublicacion(!p.confirmarPublicacion) } }
        )
        Celda(
            titulo = "Cuenta de GitHub",
            subtitulo = "Token, repositorios y descarga de archivos",
            icono = { IconoEnCuadro(Icons.Rounded.Cloud, ColoresIcono.azul) },
            final = FinalCelda.Chevron,
            separador = false,
            alPulsar = alAbrirGitHub
        )
    }
}
