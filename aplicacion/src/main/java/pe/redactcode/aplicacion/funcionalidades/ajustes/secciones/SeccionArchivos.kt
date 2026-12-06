package pe.redactcode.aplicacion.funcionalidades.ajustes.secciones

import androidx.activity.result.ActivityResultLauncher
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import pe.redactcode.aplicacion.base.diseno.ColoresIcono
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.componentes.BotonIcono
import pe.redactcode.aplicacion.base.diseno.componentes.Celda
import pe.redactcode.aplicacion.base.diseno.componentes.FinalCelda
import pe.redactcode.aplicacion.base.diseno.componentes.GrupoLista
import pe.redactcode.aplicacion.base.diseno.componentes.HojaInferior
import pe.redactcode.aplicacion.base.diseno.componentes.IconoEnCuadro
import pe.redactcode.aplicacion.base.diseno.componentes.PosicionHoja
import pe.redactcode.aplicacion.base.preferencias.GuardadoAutomatico
import pe.redactcode.aplicacion.base.preferencias.OrdenArchivos
import pe.redactcode.aplicacion.base.preferencias.PreferenciasUsuario
import pe.redactcode.aplicacion.funcionalidades.ajustes.AjustesViewModel
import pe.redactcode.aplicacion.funcionalidades.ajustes.EdicionTexto
import java.time.LocalDate

@Composable
internal fun SeccionArchivos(
    p: PreferenciasUsuario,
    vm: AjustesViewModel,
    alEditar: (EdicionTexto) -> Unit,
    exportador: ActivityResultLauncher<String>,
    importador: ActivityResultLauncher<Array<String>>
) {
    var mostrarOrden by remember { mutableStateOf(false) }

    GrupoLista(encabezado = "Explorador") {
        Celda(
            titulo = "Orden del explorador",
            valor = p.ordenArchivos.nombreVisible,
            final = FinalCelda.Chevron,
            separador = true,
            alPulsar = { mostrarOrden = true }
        )
        Celda(
            titulo = "Mostrar extensiones",
            subtitulo = "En el explorador de archivos",
            final = FinalCelda.Interruptor(
                marcado = p.mostrarExtensiones,
                alCambiar = { v -> vm.cambiar { mostrarExtensiones(v) } }
            ),
            separador = true,
            alPulsar = { vm.cambiar { mostrarExtensiones(!p.mostrarExtensiones) } }
        )
        Celda(
            titulo = "Confirmar antes de eliminar",
            subtitulo = "Pide confirmación al borrar archivos o carpetas",
            final = FinalCelda.Interruptor(
                marcado = p.confirmarEliminar,
                alCambiar = { v -> vm.cambiar { confirmarEliminar(v) } }
            ),
            separador = false,
            alPulsar = { vm.cambiar { confirmarEliminar(!p.confirmarEliminar) } }
        )
    }

    GrupoLista(encabezado = "Guardado") {
        val opcionesGuardado = GuardadoAutomatico.entries
        opcionesGuardado.forEachIndexed { indice, g ->
            Celda(
                titulo = g.nombreVisible,
                subtitulo = g.descripcion,
                final = FinalCelda.Marca(p.guardadoAutomatico == g),
                separador = indice < opcionesGuardado.lastIndex,
                alPulsar = { vm.cambiar { guardadoAutomatico(g) } }
            )
        }
    }

    GrupoLista(encabezado = "Búsqueda") {
        Celda(
            titulo = "Excluir de la búsqueda",
            subtitulo = p.excluirBusqueda.ifBlank { "Nada excluido (ejemplo: *.json, node_modules/**)" },
            final = FinalCelda.Chevron,
            separador = false,
            alPulsar = {
                alEditar(
                    EdicionTexto("Excluir de la búsqueda", "Patrones separados por comas", p.excluirBusqueda) { v ->
                        vm.cambiar { excluirBusqueda(v) }
                    }
                )
            }
        )
    }

    GrupoLista(encabezado = "Copias de seguridad") {
        Celda(
            titulo = "Exportar copia",
            subtitulo = "Proyectos y fragmentos en un archivo .zip (sin cifrar)",
            icono = { IconoEnCuadro(Icons.Rounded.Backup, ColoresIcono.azul) },
            final = FinalCelda.Chevron,
            separador = true,
            alPulsar = { exportador.launch("redact_code_copia_${LocalDate.now()}.zip") }
        )
        Celda(
            titulo = "Restaurar copia",
            subtitulo = "Importa un archivo .zip creado por Redact Code",
            icono = { IconoEnCuadro(Icons.Rounded.Restore, ColoresIcono.verde) },
            final = FinalCelda.Chevron,
            separador = false,
            alPulsar = { importador.launch(arrayOf("application/zip", "application/octet-stream")) }
        )
    }

    if (mostrarOrden) {
        val colores = Redact.colores
        val espacio = Redact.espacio
        val tipos = Redact.tipos
        val ordenes = OrdenArchivos.entries
        Dialog(
            onDismissRequest = { mostrarOrden = false },
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
        ) {
            HojaInferior(
                visible = true,
                alCerrar = { mostrarOrden = false },
                posicionInicial = PosicionHoja.Media,
                permitirCompleta = false
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    BasicText(
                        "Orden del explorador",
                        style = tipos.titulo3.copy(color = colores.texto),
                        modifier = Modifier.weight(1f).semantics { heading() }
                    )
                    BotonIcono(Icons.Rounded.Close, "Cerrar", { mostrarOrden = false })
                }
                Spacer(Modifier.height(espacio.doce))
                GrupoLista(Modifier.verticalScroll(rememberScrollState())) {
                    ordenes.forEachIndexed { indice, orden ->
                        Celda(
                            titulo = orden.nombreVisible,
                            final = FinalCelda.Marca(p.ordenArchivos == orden),
                            separador = indice < ordenes.lastIndex,
                            alPulsar = {
                                vm.cambiar { ordenArchivos(orden) }
                                mostrarOrden = false
                            }
                        )
                    }
                }
            }
        }
    }
}
