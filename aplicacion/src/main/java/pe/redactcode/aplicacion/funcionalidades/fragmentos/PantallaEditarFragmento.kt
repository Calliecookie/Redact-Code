package pe.redactcode.aplicacion.funcionalidades.fragmentos

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Error
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.anilloFoco
import pe.redactcode.aplicacion.base.diseno.componentes.AndamioRedact
import pe.redactcode.aplicacion.base.diseno.componentes.BarraNavegacion
import pe.redactcode.aplicacion.base.diseno.componentes.Boton
import pe.redactcode.aplicacion.base.diseno.componentes.CampoTexto
import pe.redactcode.aplicacion.base.diseno.componentes.Celda
import pe.redactcode.aplicacion.base.diseno.componentes.EstiloBoton
import pe.redactcode.aplicacion.base.diseno.componentes.Etiqueta
import pe.redactcode.aplicacion.base.diseno.componentes.FinalCelda
import pe.redactcode.aplicacion.base.diseno.componentes.GrupoLista
import pe.redactcode.aplicacion.base.diseno.componentes.IconoRedact
import pe.redactcode.aplicacion.base.diseno.componentes.TamanoBoton
import pe.redactcode.aplicacion.base.diseno.componentes.Tarjeta
import pe.redactcode.aplicacion.base.diseno.componentes.rememberEstadoBarraNavegacion
import pe.redactcode.aplicacion.datos.comoFecha
import pe.redactcode.nucleo.modelo.Lenguaje
import java.time.format.DateTimeFormatter

@Composable
fun PantallaEditarFragmento(alVolver: () -> Unit, vm: EditarFragmentoViewModel = hiltViewModel()) {
    val titulo by vm.titulo.collectAsStateWithLifecycle()
    val descripcion by vm.descripcion.collectAsStateWithLifecycle()
    val codigo by vm.codigo.collectAsStateWithLifecycle()
    val etiquetas by vm.etiquetas.collectAsStateWithLifecycle()
    val lenguaje by vm.lenguaje.collectAsStateWithLifecycle()
    val repaso by vm.repaso.collectAsStateWithLifecycle()
    val historial by vm.historial.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()

    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val direccion = LocalLayoutDirection.current
    val estadoNav = rememberEstadoBarraNavegacion()

    AndamioRedact(
        barraSuperior = {
            BarraNavegacion(
                titulo = if (vm.id == null) "Nuevo fragmento" else "Editar fragmento",
                tituloGrande = false,
                tituloAnterior = "Fragmentos",
                alVolver = alVolver,
                estado = estadoNav
            )
        }
    ) { relleno ->
        LazyColumn(
            Modifier
                .fillMaxSize()
                .nestedScroll(estadoNav.conexionDesplazamiento),
            contentPadding = PaddingValues(
                start = relleno.calculateStartPadding(direccion),
                top = relleno.calculateTopPadding() + espacio.ocho,
                end = relleno.calculateEndPadding(direccion),
                bottom = relleno.calculateBottomPadding() + espacio.treintaYDos
            ),
            verticalArrangement = Arrangement.spacedBy(espacio.dieciseis)
        ) {
            item(key = "titulo_fragmento") {
                CampoTexto(
                    valor = titulo,
                    alCambiar = { vm.titulo.value = it.take(80) },
                    modifier = Modifier.padding(horizontal = espacio.margenPantalla),
                    etiqueta = "Título",
                    marcador = "Nombre del fragmento",
                    maximoCaracteres = 80
                )
            }

            item(key = "descripcion_fragmento") {
                CampoTexto(
                    valor = descripcion,
                    alCambiar = { vm.descripcion.value = it.take(300) },
                    modifier = Modifier.padding(horizontal = espacio.margenPantalla),
                    etiqueta = "Descripción",
                    marcador = "Para qué sirve este fragmento",
                    multilinea = true,
                    maximoCaracteres = 300
                )
            }

            item(key = "lenguaje_fragmento") {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = espacio.margenPantalla),
                    horizontalArrangement = Arrangement.spacedBy(espacio.ocho)
                ) {
                    Lenguaje.entries.forEach { l ->
                        Etiqueta(
                            texto = l.nombreVisible,
                            activa = lenguaje == l,
                            alPulsar = { vm.lenguaje.value = l }
                        )
                    }
                }
            }

            item(key = "codigo_fragmento") {
                CampoCodigoFragmento(
                    valor = codigo,
                    alCambiar = { vm.codigo.value = it },
                    modifier = Modifier.padding(horizontal = espacio.margenPantalla)
                )
            }

            item(key = "etiquetas_fragmento") {
                CampoTexto(
                    valor = etiquetas,
                    alCambiar = { vm.etiquetas.value = it },
                    modifier = Modifier.padding(horizontal = espacio.margenPantalla),
                    etiqueta = "Etiquetas separadas por comas",
                    marcador = "listas, algoritmo"
                )
            }

            item(key = "repaso_fragmento") {
                GrupoLista {
                    Celda(
                        titulo = "Incluir en repasos",
                        subtitulo = "Programar repasos con repetición espaciada",
                        final = FinalCelda.Interruptor(
                            marcado = repaso,
                            alCambiar = { vm.repaso.value = it }
                        ),
                        separador = false,
                        alPulsar = { vm.repaso.value = !repaso }
                    )
                }
            }

            if (historial.isNotEmpty()) {
                item(key = "historial_fragmento") {
                    val formato = DateTimeFormatter.ofPattern("d/M/yyyy")
                    val recientes = historial.take(10)
                    GrupoLista(encabezado = "Historial de repaso") {
                        recientes.forEachIndexed { indice, h ->
                            Celda(
                                titulo = h.fecha.comoFecha().format(formato),
                                subtitulo = "Calidad ${h.calidad}/5 · siguiente en ${h.intervaloResultante} día(s)",
                                separador = indice < recientes.lastIndex
                            )
                        }
                    }
                }
            }

            error?.let { mensajeError ->
                item(key = "error_fragmento") {
                    Tarjeta(Modifier.padding(horizontal = espacio.margenPantalla)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(espacio.ocho)
                        ) {
                            IconoRedact(Icons.Rounded.Error, colores.error, 20.dp)
                            BasicText(
                                mensajeError,
                                style = tipos.subtitulo.copy(color = colores.error)
                            )
                        }
                    }
                }
            }

            item(key = "guardar_fragmento") {
                Box(Modifier.padding(horizontal = espacio.margenPantalla)) {
                    Boton(
                        texto = "Guardar",
                        alPulsar = { vm.guardar(alVolver) },
                        modifier = Modifier.fillMaxWidth(),
                        estilo = EstiloBoton.Principal,
                        tamano = TamanoBoton.Grande,
                        habilitado = titulo.isNotBlank() && codigo.isNotBlank()
                    )
                }
            }
        }
    }
}

@Composable
private fun CampoCodigoFragmento(
    valor: String,
    alCambiar: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val forma = Redact.formas.campo
    val estiloCodigo = tipos.codigo.copy(color = colores.texto)

    Column(modifier) {
        BasicText(
            "Código",
            modifier = Modifier.padding(start = espacio.cuatro, bottom = espacio.cuatro),
            style = tipos.nota.copy(color = colores.textoSecundario, fontWeight = FontWeight.SemiBold)
        )
        BasicTextField(
            value = valor,
            onValueChange = alCambiar,
            modifier = Modifier
                .fillMaxWidth()
                .anilloFoco(forma)
                .background(colores.celdaAlta, forma)
                .semantics { contentDescription = "Código" },
            textStyle = estiloCodigo,
            cursorBrush = SolidColor(colores.acento),
            singleLine = false,
            minLines = 8,
            decorationBox = { campoInterno ->
                Box(
                    Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 160.dp)
                        .padding(horizontal = espacio.doce, vertical = espacio.ocho),
                    contentAlignment = Alignment.TopStart
                ) {
                    if (valor.isEmpty()) {
                        BasicText(
                            "Pega o escribe el fragmento aquí",
                            style = estiloCodigo.copy(color = colores.textoSecundario)
                        )
                    }
                    campoInterno()
                }
            }
        )
    }
}
