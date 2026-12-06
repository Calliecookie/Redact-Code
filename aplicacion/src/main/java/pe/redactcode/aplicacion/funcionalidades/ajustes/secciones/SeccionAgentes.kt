package pe.redactcode.aplicacion.funcionalidades.ajustes.secciones

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pe.redactcode.aplicacion.base.diseno.ColoresIcono
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.componentes.Boton
import pe.redactcode.aplicacion.base.diseno.componentes.Celda
import pe.redactcode.aplicacion.base.diseno.componentes.ControlSegmentado
import pe.redactcode.aplicacion.base.diseno.componentes.EstiloBoton
import pe.redactcode.aplicacion.base.diseno.componentes.FinalCelda
import pe.redactcode.aplicacion.base.diseno.componentes.GrupoLista
import pe.redactcode.aplicacion.base.diseno.componentes.IconoEnCuadro
import pe.redactcode.aplicacion.base.diseno.componentes.TamanoBoton
import pe.redactcode.aplicacion.base.preferencias.PreferenciasUsuario
import pe.redactcode.aplicacion.base.preferencias.ProveedorAgenteTipo
import pe.redactcode.aplicacion.funcionalidades.ajustes.AjustesViewModel
import pe.redactcode.aplicacion.funcionalidades.ajustes.DeslizadorAjuste
import pe.redactcode.aplicacion.funcionalidades.ajustes.EdicionTexto
import pe.redactcode.aplicacion.funcionalidades.ajustes.NotaAjuste
import pe.redactcode.aplicacion.funcionalidades.ajustes.SeccionAbierta
import pe.redactcode.aplicacion.funcionalidades.ajustes.abrirEnNavegador
import pe.redactcode.nucleo.agentes.PanelAntigravity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun SeccionAgentes(p: PreferenciasUsuario, vm: AjustesViewModel, alEditar: (EdicionTexto) -> Unit) {
    val contexto = LocalContext.current
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val proveedores = ProveedorAgenteTipo.entries
    val indiceProveedor = proveedores.indexOf(p.proveedorAgente).coerceAtLeast(0)
    val registro by vm.registroComandos.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { vm.cargarRegistro() }

    NotaAjuste("El agente propone cambios en varios archivos y tú los revisas antes de aplicarlos. Estos permisos limitan lo que puede proponer; nada se guarda sin tu aceptación.")

    SeccionAbierta(
        encabezado = "Proveedor",
        pie = if (p.consentimientoIA) "El consentimiento para enviar código está activo." else "Activa el consentimiento en Inteligencia artificial para usar el agente."
    ) {
        ControlSegmentado(
            opciones = proveedores.map { it.nombreVisible },
            seleccionada = indiceProveedor,
            alSeleccionar = { indice -> vm.cambiar { proveedorAgente(proveedores[indice]) } }
        )
    }

    GrupoLista(encabezado = "Permisos") {
        Celda(
            titulo = "Leer el proyecto",
            subtitulo = "Envía el contenido de varios archivos como contexto. Si se desactiva, solo el archivo activo.",
            final = FinalCelda.Interruptor(
                marcado = p.agenteLeerProyecto,
                alCambiar = { v -> vm.cambiar { agenteLeerProyecto(v) } }
            ),
            separador = true,
            alPulsar = { vm.cambiar { agenteLeerProyecto(!p.agenteLeerProyecto) } }
        )
        Celda(
            titulo = "Crear archivos",
            final = FinalCelda.Interruptor(
                marcado = p.agenteCrear,
                alCambiar = { v -> vm.cambiar { agenteCrear(v) } }
            ),
            separador = true,
            alPulsar = { vm.cambiar { agenteCrear(!p.agenteCrear) } }
        )
        Celda(
            titulo = "Modificar archivos",
            final = FinalCelda.Interruptor(
                marcado = p.agenteModificar,
                alCambiar = { v -> vm.cambiar { agenteModificar(v) } }
            ),
            separador = true,
            alPulsar = { vm.cambiar { agenteModificar(!p.agenteModificar) } }
        )
        Celda(
            titulo = "Eliminar archivos",
            subtitulo = "Desactivado por seguridad",
            final = FinalCelda.Interruptor(
                marcado = p.agenteEliminar,
                alCambiar = { v -> vm.cambiar { agenteEliminar(v) } }
            ),
            separador = true,
            alPulsar = { vm.cambiar { agenteEliminar(!p.agenteEliminar) } }
        )
        Celda(
            titulo = "Proponer comandos de terminal",
            subtitulo = "Cada comando pide tu aprobación; los destructivos se bloquean",
            final = FinalCelda.Interruptor(
                marcado = p.agenteEjecutarComandos,
                alCambiar = { v -> vm.cambiar { agenteEjecutarComandos(v) } }
            ),
            separador = true,
            alPulsar = { vm.cambiar { agenteEjecutarComandos(!p.agenteEjecutarComandos) } }
        )
        DeslizadorAjuste(
            titulo = "Máximo de archivos de contexto",
            valorTexto = "${p.agenteMaxArchivos}",
            valor = p.agenteMaxArchivos.toFloat(),
            rango = 1f..100f,
            pasos = 98,
            separador = false
        ) { vm.cambiar { agenteMaxArchivos(it.toInt()) } }
    }

    GrupoLista(
        encabezado = "Registro de comandos",
        pie = "Comandos ejecutados desde el agente o la terminal asistida, con los secretos censurados. Se guarda solo en este teléfono."
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(espacio.dieciseis),
            verticalArrangement = Arrangement.spacedBy(espacio.ocho)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(espacio.ocho)) {
                Boton(
                    texto = "Actualizar",
                    alPulsar = vm::cargarRegistro,
                    modifier = Modifier.weight(1f),
                    estilo = EstiloBoton.Secundario,
                    tamano = TamanoBoton.Pequeno
                )
                Boton(
                    texto = "Borrar registro",
                    alPulsar = vm::borrarRegistro,
                    modifier = Modifier.weight(1f),
                    estilo = EstiloBoton.Secundario,
                    tamano = TamanoBoton.Pequeno,
                    habilitado = registro.isNotEmpty()
                )
            }
            if (registro.isEmpty()) {
                BasicText(
                    "Sin comandos registrados.",
                    style = tipos.nota.copy(color = colores.textoSecundario)
                )
            }
        }
        registro.forEachIndexed { indice, r ->
            val fecha = remember(r.fecha) {
                SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(Date(r.fecha))
            }
            val detalle = "$fecha · ${r.origen} · riesgo ${r.riesgo.lowercase()} · código ${r.codigo}" +
                if (r.salida.isNotBlank()) "\n${r.salida.take(300)}" else ""
            Celda(
                titulo = "$ ${r.comando}",
                subtitulo = detalle,
                separador = indice < registro.lastIndex
            )
        }
    }

    GrupoLista(
        encabezado = "Google Antigravity",
        pie = "Redact Code no intercambia datos con Antigravity. Este acceso abre en el navegador del teléfono el panel de control remoto de Antigravity, donde ves y diriges los agentes que corren en tu PC. Requisitos: en la PC, activa el control remoto (en la app: Ajustes › App; en la CLI: /remote-control o agy --remote-control) y en el teléfono inicia sesión con la misma cuenta de Google. La PC debe estar encendida."
    ) {
        Celda(
            titulo = "Dirección del panel",
            subtitulo = p.urlAntigravity,
            final = FinalCelda.Chevron,
            separador = true,
            alPulsar = {
                alEditar(
                    EdicionTexto(
                        titulo = "Dirección del panel de Antigravity",
                        etiqueta = "Pega la dirección que muestra tu PC o deja la predeterminada",
                        valor = p.urlAntigravity,
                        validar = { PanelAntigravity.validar(it) }
                    ) { v -> vm.cambiar { urlAntigravity(v) } }
                )
            }
        )
        Celda(
            titulo = "Abrir el panel en el navegador",
            subtitulo = "Se abre fuera de Redact Code",
            icono = { IconoEnCuadro(Icons.AutoMirrored.Rounded.OpenInNew, ColoresIcono.azul) },
            final = FinalCelda.Chevron,
            separador = false,
            alPulsar = { abrirEnNavegador(contexto, p.urlAntigravity) { vm.mensaje.value = it } }
        )
    }
}
