package pe.redactcode.aplicacion.funcionalidades.ajustes.secciones

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Person
import androidx.compose.runtime.Composable
import pe.redactcode.aplicacion.base.base_datos.PerfilEntidad
import pe.redactcode.aplicacion.base.diseno.ColoresIcono
import pe.redactcode.aplicacion.base.diseno.componentes.Celda
import pe.redactcode.aplicacion.base.diseno.componentes.ControlSegmentado
import pe.redactcode.aplicacion.base.diseno.componentes.FinalCelda
import pe.redactcode.aplicacion.base.diseno.componentes.GrupoLista
import pe.redactcode.aplicacion.base.diseno.componentes.IconoEnCuadro
import pe.redactcode.aplicacion.base.preferencias.PreferenciasUsuario
import pe.redactcode.aplicacion.funcionalidades.ajustes.AjustesViewModel
import pe.redactcode.aplicacion.funcionalidades.ajustes.EdicionTexto
import pe.redactcode.aplicacion.funcionalidades.ajustes.SeccionAbierta
import pe.redactcode.nucleo.modelo.NivelExperiencia

@Composable
internal fun SeccionGeneral(p: PreferenciasUsuario, perfil: PerfilEntidad?, vm: AjustesViewModel, alEditar: (EdicionTexto) -> Unit) {
    val niveles = NivelExperiencia.entries
    val indiceNivel = niveles.indexOfFirst { it.name == perfil?.nivel }.coerceAtLeast(0)

    GrupoLista(encabezado = "Perfil") {
        Celda(
            titulo = "Nombre",
            valor = perfil?.nombre?.ifBlank { "Sin nombre" } ?: "",
            icono = { IconoEnCuadro(Icons.Rounded.Person, ColoresIcono.azul) },
            final = FinalCelda.Chevron,
            separador = false,
            alPulsar = {
                alEditar(
                    EdicionTexto("Nombre", "¿Cómo te llamamos?", perfil?.nombre ?: "") {
                        vm.actualizarPerfil(nombre = it)
                    }
                )
            }
        )
    }

    SeccionAbierta(encabezado = "Nivel de experiencia") {
        ControlSegmentado(
            opciones = niveles.map { it.nombreVisible },
            seleccionada = indiceNivel,
            alSeleccionar = { indice -> vm.actualizarPerfil(nivel = niveles[indice]) }
        )
    }

    GrupoLista(encabezado = "Arranque") {
        Celda(
            titulo = "Abrir el último proyecto al iniciar",
            subtitulo = "Entra directo al editor del último proyecto que usaste",
            final = FinalCelda.Interruptor(
                marcado = p.abrirUltimoProyecto,
                alCambiar = { v -> vm.cambiar { abrirUltimoProyecto(v) } }
            ),
            separador = false,
            alPulsar = { vm.cambiar { abrirUltimoProyecto(!p.abrirUltimoProyecto) } }
        )
    }
}
