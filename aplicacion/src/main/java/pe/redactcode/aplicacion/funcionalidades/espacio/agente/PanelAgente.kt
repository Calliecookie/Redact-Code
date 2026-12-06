package pe.redactcode.aplicacion.funcionalidades.espacio.agente

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.componentes.Alerta
import pe.redactcode.aplicacion.base.diseno.componentes.Boton
import pe.redactcode.aplicacion.base.diseno.componentes.BotonAlerta
import pe.redactcode.aplicacion.base.diseno.componentes.CampoTexto
import pe.redactcode.aplicacion.base.diseno.componentes.EstiloBoton
import pe.redactcode.aplicacion.base.diseno.componentes.EstiloBotonAlerta
import pe.redactcode.aplicacion.base.diseno.componentes.Etiqueta
import pe.redactcode.aplicacion.base.diseno.componentes.IndicadorCarga
import pe.redactcode.aplicacion.datos.asistente.local.EstadoModeloLocal
import pe.redactcode.aplicacion.funcionalidades.espacio.BotonIcono
import pe.redactcode.aplicacion.funcionalidades.espacio.DialogoPantallaCompleta
import pe.redactcode.aplicacion.funcionalidades.espacio.EncabezadoPanel
import pe.redactcode.aplicacion.funcionalidades.espacio.VisorDiferencias
import pe.redactcode.aplicacion.funcionalidades.espacio.paletaDiferencia
import pe.redactcode.nucleo.agentes.AccionCambio
import pe.redactcode.nucleo.agentes.MensajeAgente

@Composable
fun PanelAgente(
    vm: AgenteViewModel,
    archivoActivo: String?,
    textosAbiertos: () -> Map<String, String>,
    alAbrirAjustes: () -> Unit,
    alGuardarTodo: () -> Unit,
    modifier: Modifier = Modifier,
    alEscribirEnEditor: (String) -> Boolean = { false },
    alDeshacerEscritura: () -> Unit = {}
) {
    val estado by vm.estado.collectAsStateWithLifecycle()
    val estadoModeloLocal by vm.estadoModeloLocal.collectAsStateWithLifecycle()
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val paleta = remember(colores) { paletaDiferencia(colores) }
    var instruccion by remember { mutableStateOf("") }
    val bloques = remember { mutableStateMapOf<String, Set<Int>>() }
    var dialogoDiff by remember { mutableStateOf<String?>(null) }
    var avisoPermisos by remember { mutableStateOf(false) }
    var confirmarNuevaConversacion by remember { mutableStateOf(false) }
    val archivoActual by rememberUpdatedState(archivoActivo)
    val escribirActual by rememberUpdatedState(alEscribirEnEditor)

    LaunchedEffect(Unit) { vm.refrescarProveedor() }
    LaunchedEffect(estado.escrituraPendiente) {
        val codigo = estado.escrituraPendiente ?: return@LaunchedEffect
        val escrito = escribirActual(codigo)
        vm.confirmarEscritura(escrito, archivoActual?.substringAfterLast('/'))
    }

    Column(modifier.fillMaxSize().background(colores.fondo).verticalScroll(rememberScrollState())) {
        EncabezadoPanel("Agente de código") {
            if (estado.conversacion.isNotEmpty() || estado.propuesta != null || estado.resumenLocal.isNotBlank()) {
                BotonIcono(
                    icono = Icons.Rounded.Refresh,
                    descripcion = "Nueva conversación",
                    alPulsar = {
                        if (estado.modoLocal) {
                            confirmarNuevaConversacion = true
                        } else {
                            vm.nuevaConversacion()
                        }
                    }
                )
            }
        }
        estado.proveedor?.takeIf { it.isNotBlank() }?.let { nombreProveedor ->
            BasicText(
                nombreProveedor,
                style = tipos.nota.copy(color = colores.textoSecundario),
                modifier = Modifier.padding(start = espacio.dieciseis, end = espacio.dieciseis, bottom = espacio.ocho),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Column(
            Modifier.padding(horizontal = espacio.margenPantalla),
            verticalArrangement = Arrangement.spacedBy(espacio.doce)
        ) {
            if (estado.modoLocal) {
                IndicadorContextoLocal(
                    estado = estado,
                    alCompactar = vm::compactarManual
                )
            }
            if (estado.conversacion.isEmpty() && estado.respuestaParcial.isEmpty()) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(Redact.formas.tarjeta)
                        .background(colores.celda)
                        .border(1.dp, colores.separador, Redact.formas.tarjeta)
                        .padding(espacio.doce)
                ) {
                    BasicText(
                        if (estado.modoLocal) {
                            "Modo conversación sin internet. Pregunta sobre tu código o pide ejemplos cortos."
                        } else {
                            "El agente propone cambios en varios archivos. Tú revisas cada diferencia y decides qué se aplica. Nada se guarda sin tu aceptación."
                        },
                        style = tipos.subtitulo.copy(color = colores.textoSecundario)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(espacio.ocho)) {
                    estado.conversacion.forEachIndexed { indice, msg ->
                        val esUsuario = msg.rol == MensajeAgente.USUARIO
                        val esRespuestaLocal = !esUsuario && indice in estado.mensajesLocales
                        BurbujaMensaje(
                            esUsuario = esUsuario,
                            emisor = when {
                                esUsuario -> "Tú"
                                esRespuestaLocal -> "Redact AI"
                                else -> "Agente"
                            },
                            texto = msg.texto,
                            avisoLocal = if (esRespuestaLocal) "Puede equivocarse; verifícalo" else null,
                            estadoEscritura = if (esRespuestaLocal) estado.escriturasLocales[indice] else null,
                            alDeshacerEscritura = {
                                alDeshacerEscritura()
                                vm.marcarEscrituraDeshecha(indice)
                            }
                        )
                    }
                    if (estado.respuestaParcial.isNotEmpty()) {
                        BurbujaMensaje(
                            esUsuario = false,
                            emisor = "Redact AI",
                            texto = estado.respuestaParcial,
                            avisoLocal = null
                        )
                    }
                }
            }

            CampoTexto(
                valor = instruccion,
                alCambiar = { instruccion = it },
                marcador = if (estado.modoLocal) "Pregunta sobre programación" else "¿Qué quieres cambiar?",
                multilinea = true
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(espacio.ocho),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (estado.trabajando) {
                    Boton(
                        texto = if (estado.modoLocal) "Detener" else "Cancelar",
                        alPulsar = vm::cancelar,
                        modifier = Modifier.weight(1f),
                        estilo = EstiloBoton.Secundario
                    )
                } else {
                    Boton(
                        texto = "Enviar al agente",
                        alPulsar = {
                            alGuardarTodo()
                            val texto = instruccion
                            instruccion = ""
                            vm.enviar(texto, archivoActivo, textosAbiertos())
                        },
                        modifier = Modifier.weight(1f),
                        estilo = EstiloBoton.Principal,
                        icono = Icons.AutoMirrored.Rounded.Send,
                        habilitado = instruccion.isNotBlank()
                    )
                }
                Boton(
                    texto = "Permisos",
                    alPulsar = { avisoPermisos = true },
                    estilo = EstiloBoton.Secundario
                )
            }

            val cargandoModelo = estado.modoLocal && estadoModeloLocal is EstadoModeloLocal.Cargando
            if (estado.trabajando || cargandoModelo) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(espacio.ocho)
                ) {
                    IndicadorCarga()
                    BasicText(
                        if (cargandoModelo) {
                            "Cargando el modelo…"
                        } else {
                            "Esperando a ${estado.proveedor ?: "el proveedor"}…"
                        },
                        style = tipos.nota.copy(color = colores.textoSecundario)
                    )
                }
            }

            estado.error?.let { err ->
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(Redact.formas.tarjeta)
                        .background(paleta.fondoEliminado)
                        .border(1.dp, paleta.textoEliminado.copy(alpha = 0.3f), Redact.formas.tarjeta)
                        .padding(espacio.doce)
                ) {
                    BasicText(err, style = tipos.subtitulo.copy(color = paleta.textoEliminado))
                }
            }

            estado.propuesta?.let { p ->
                SeccionPropuestaAgente(
                    propuesta = p,
                    estado = estado,
                    bloques = bloques,
                    vm = vm,
                    alAbrirDiff = { dialogoDiff = it }
                )
            }
        }
        Spacer(Modifier.height(espacio.veinticuatro))
    }

    if (confirmarNuevaConversacion) {
        Dialog(
            onDismissRequest = { confirmarNuevaConversacion = false },
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
        ) {
            Alerta(
                visible = true,
                titulo = "Nueva conversación",
                mensaje = "Se borrará la conversación guardada de este proyecto en el teléfono.",
                alCerrar = { confirmarNuevaConversacion = false },
                botones = listOf(
                    BotonAlerta("Cancelar", { confirmarNuevaConversacion = false }),
                    BotonAlerta(
                        "Borrar",
                        {
                            confirmarNuevaConversacion = false
                            vm.nuevaConversacion()
                        },
                        EstiloBotonAlerta.Destructivo
                    )
                )
            )
        }
    }

    if (avisoPermisos) {
        Dialog(
            onDismissRequest = { avisoPermisos = false },
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
        ) {
            Alerta(
                visible = true,
                titulo = "Permisos del agente",
                mensaje = "Desde Ajustes puedes controlar si el agente lee todo el proyecto, crea, modifica o elimina archivos y si puede proponer comandos de terminal. Ningún cambio se aplica sin tu confirmación.",
                alCerrar = { avisoPermisos = false },
                botones = listOf(
                    BotonAlerta("Cancelar", { avisoPermisos = false }),
                    BotonAlerta("Abrir ajustes", { avisoPermisos = false; alAbrirAjustes() }, EstiloBotonAlerta.Principal)
                )
            )
        }
    }

    dialogoDiff?.let { ruta ->
        val c = estado.propuesta?.cambios?.firstOrNull { it.ruta == ruta }
        if (c == null) {
            dialogoDiff = null
        } else {
            DialogoPantallaCompleta("${c.accion.nombreVisible} · $ruta", { dialogoDiff = null }) {
                Column(Modifier.fillMaxSize()) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = espacio.doce, vertical = espacio.ocho),
                        horizontalArrangement = Arrangement.spacedBy(espacio.ocho),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BasicText(
                            if (c.accion == AccionCambio.MODIFICAR) "Marca los bloques que quieres aceptar." else "Se aplicará completo.",
                            style = tipos.nota.copy(color = colores.textoSecundario),
                            modifier = Modifier.weight(1f)
                        )
                        Etiqueta(
                            texto = if (estado.decisiones[ruta] == true) "Aceptado" else "Rechazado",
                            activa = estado.decisiones[ruta] == true,
                            alPulsar = { vm.decidir(ruta, estado.decisiones[ruta] != true) }
                        )
                    }
                    VisorDiferencias(
                        resultado = c.diferencias,
                        modifier = Modifier.weight(1f),
                        bloquesAceptados = if (c.accion == AccionCambio.MODIFICAR) bloques[ruta].orEmpty() else null,
                        alAlternarBloque = if (c.accion == AccionCambio.MODIFICAR) {
                            { i ->
                                val actual = bloques[ruta].orEmpty()
                                bloques[ruta] = if (i in actual) actual - i else actual + i
                            }
                        } else null
                    )
                }
            }
        }
    }
}
