package pe.redactcode.aplicacion.funcionalidades.ajustes.apariencia

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import pe.redactcode.aplicacion.base.descripcionFrecuenciaContexto
import pe.redactcode.aplicacion.base.diseno.ColoresRedact
import pe.redactcode.aplicacion.base.diseno.NivelCristal
import pe.redactcode.aplicacion.base.diseno.PaletaRedact
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.TipoHaptica
import pe.redactcode.aplicacion.base.diseno.aparicion
import pe.redactcode.aplicacion.base.diseno.componentes.AndamioRedact
import pe.redactcode.aplicacion.base.diseno.componentes.BarraNavegacion
import pe.redactcode.aplicacion.base.diseno.componentes.Celda
import pe.redactcode.aplicacion.base.diseno.componentes.ControlSegmentado
import pe.redactcode.aplicacion.base.diseno.componentes.FinalCelda
import pe.redactcode.aplicacion.base.diseno.componentes.GrupoLista
import pe.redactcode.aplicacion.base.diseno.componentes.rememberEstadoBarraNavegacion
import pe.redactcode.aplicacion.base.diseno.cristal
import pe.redactcode.aplicacion.base.diseno.formaParaCristal
import pe.redactcode.aplicacion.base.diseno.pulsable
import pe.redactcode.aplicacion.base.preferencias.FrecuenciaPantalla
import pe.redactcode.aplicacion.base.preferencias.ModoTema
import pe.redactcode.aplicacion.base.preferencias.PreferenciasUsuario
import pe.redactcode.aplicacion.base.preferencias.RepositorioPreferencias

private val opcionesTema = listOf(
    ModoTema.CLARO to "Claro",
    ModoTema.OSCURO to "Oscuro",
    ModoTema.SISTEMA to "Automático"
)

@Composable
fun PantallaApariencia(
    preferencias: PreferenciasUsuario,
    alCambiar: (suspend RepositorioPreferencias.() -> Unit) -> Unit,
    alVolver: (() -> Unit)? = null,
    mostrarCabecera: Boolean = alVolver != null
) {
    val contexto = LocalContext.current
    val espacio = Redact.espacio
    val direccion = LocalLayoutDirection.current
    val estadoNav = rememberEstadoBarraNavegacion()
    val frecuencias = FrecuenciaPantalla.entries
    val indiceFrecuencia = frecuencias.indexOf(preferencias.frecuenciaPantalla).coerceAtLeast(0)

    AndamioRedact(
        barraSuperior = {
            if (mostrarCabecera) {
                BarraNavegacion(
                    titulo = "Apariencia",
                    estado = estadoNav,
                    tituloAnterior = "Ajustes",
                    alVolver = alVolver,
                    tituloGrande = false
                )
            }
        }
    ) { relleno ->
        LazyColumn(
            Modifier
                .fillMaxSize()
                .nestedScroll(estadoNav.conexionDesplazamiento),
            contentPadding = PaddingValues(
                start = if (mostrarCabecera) relleno.calculateStartPadding(direccion) else 0.dp,
                top = if (mostrarCabecera) relleno.calculateTopPadding() + espacio.ocho else espacio.dieciseis,
                end = relleno.calculateEndPadding(direccion),
                bottom = relleno.calculateBottomPadding() + espacio.treintaYDos
            ),
            verticalArrangement = Arrangement.spacedBy(espacio.veinte)
        ) {
            item(key = "tema_apariencia") {
                SeccionAbierta(
                    modifier = Modifier.aparicion(0),
                    encabezado = "Tema",
                    pie = "El modo oscuro es el predeterminado. «Automático» sigue el tema de Android."
                ) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(espacio.doce)
                    ) {
                        opcionesTema.forEach { (modo, etiqueta) ->
                            TarjetaTema(
                                modo = modo,
                                etiqueta = etiqueta,
                                seleccionada = preferencias.modoTema == modo,
                                alPulsar = { alCambiar { modoTema(modo) } },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                        }
                    }
                }
            }

            item(key = "efectos_apariencia") {
                GrupoLista(
                    modifier = Modifier.aparicion(1),
                    encabezado = "Efectos",
                    pie = "Sin cristal, los paneles se ven sólidos y la app gasta menos batería"
                ) {
                    Celda(
                        titulo = "Efecto cristal",
                        subtitulo = "Superficies translúcidas con borde de luz",
                        final = FinalCelda.Interruptor(
                            marcado = preferencias.efectoCristal,
                            alCambiar = { v -> alCambiar { efectoCristal(v) } }
                        ),
                        separador = true,
                        alPulsar = { alCambiar { efectoCristal(!preferencias.efectoCristal) } }
                    )
                    Celda(
                        titulo = "Luces de fondo",
                        subtitulo = "Degradados de color suaves detrás del contenido",
                        final = FinalCelda.Interruptor(
                            marcado = preferencias.lucesFondo,
                            alCambiar = { v -> alCambiar { lucesFondo(v) } }
                        ),
                        separador = false,
                        alPulsar = { alCambiar { lucesFondo(!preferencias.lucesFondo) } }
                    )
                }
            }

            item(key = "movimiento_apariencia") {
                GrupoLista(
                    modifier = Modifier.aparicion(2),
                    encabezado = "Movimiento"
                ) {
                    Celda(
                        titulo = "Animaciones",
                        subtitulo = "Transiciones de paneles, pestañas y cursor",
                        final = FinalCelda.Interruptor(
                            marcado = preferencias.animaciones,
                            alCambiar = { v -> alCambiar { animaciones(v) } }
                        ),
                        separador = true,
                        alPulsar = { alCambiar { animaciones(!preferencias.animaciones) } }
                    )
                    Celda(
                        titulo = "Reducir movimiento",
                        subtitulo = "Cambia resortes y desplazamientos por fundidos cortos",
                        final = FinalCelda.Interruptor(
                            marcado = preferencias.reducirMovimiento,
                            alCambiar = { v -> alCambiar { reducirMovimiento(v) } }
                        ),
                        separador = true,
                        alPulsar = { alCambiar { reducirMovimiento(!preferencias.reducirMovimiento) } }
                    )
                    Celda(
                        titulo = "Vibración en la interfaz",
                        subtitulo = "Respuesta táctil ligera al pulsar botones y controles",
                        final = FinalCelda.Interruptor(
                            marcado = preferencias.vibracionInterfaz,
                            alCambiar = { v -> alCambiar { vibracionInterfaz(v) } }
                        ),
                        separador = false,
                        alPulsar = { alCambiar { vibracionInterfaz(!preferencias.vibracionInterfaz) } }
                    )
                }
            }

            item(key = "frecuencia_apariencia") {
                SeccionAbierta(
                    modifier = Modifier.aparicion(3),
                    encabezado = "Frecuencia de pantalla",
                    pie = descripcionFrecuenciaContexto(contexto)
                ) {
                    ControlSegmentado(
                        opciones = frecuencias.map { it.nombreVisible },
                        seleccionada = indiceFrecuencia,
                        alSeleccionar = { indice -> alCambiar { frecuenciaPantalla(frecuencias[indice]) } }
                    )
                }
            }

            item(key = "interfaz_apariencia") {
                GrupoLista(
                    modifier = Modifier.aparicion(4),
                    encabezado = "Interfaz",
                    pie = "Temas del editor adicionales se instalan en Extensiones (se leen temas de paquetes de VS Code)."
                ) {
                    Celda(
                        titulo = "Mostrar ruta de navegación",
                        subtitulo = "Archivo y símbolo actual sobre el editor",
                        final = FinalCelda.Interruptor(
                            marcado = preferencias.mostrarMigas,
                            alCambiar = { v -> alCambiar { mostrarMigas(v) } }
                        ),
                        separador = true,
                        alPulsar = { alCambiar { mostrarMigas(!preferencias.mostrarMigas) } }
                    )
                    Celda(
                        titulo = "Mostrar barra de estado",
                        subtitulo = "Línea, lenguaje y problemas",
                        final = FinalCelda.Interruptor(
                            marcado = preferencias.mostrarBarraEstado,
                            alCambiar = { v -> alCambiar { mostrarBarraEstado(v) } }
                        ),
                        separador = true,
                        alPulsar = { alCambiar { mostrarBarraEstado(!preferencias.mostrarBarraEstado) } }
                    )
                    Celda(
                        titulo = "Barra de símbolos",
                        subtitulo = "Atajos táctiles sobre el teclado",
                        final = FinalCelda.Interruptor(
                            marcado = preferencias.barraSimbolos,
                            alCambiar = { v -> alCambiar { barraSimbolos(v) } }
                        ),
                        separador = true,
                        alPulsar = { alCambiar { barraSimbolos(!preferencias.barraSimbolos) } }
                    )
                    Celda(
                        titulo = "Alto contraste",
                        subtitulo = "Refuerza textos secundarios y bordes",
                        final = FinalCelda.Interruptor(
                            marcado = preferencias.altoContraste,
                            alCambiar = { v -> alCambiar { altoContraste(v) } }
                        ),
                        separador = false,
                        alPulsar = { alCambiar { altoContraste(!preferencias.altoContraste) } }
                    )
                }
            }
        }
    }
}

@Composable
private fun SeccionAbierta(
    encabezado: String,
    pie: String,
    modifier: Modifier = Modifier,
    contenido: @Composable () -> Unit
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val textoEncabezado = if (tipos.encabezadoSeccionEnMayusculas) encabezado.uppercase() else encabezado

    Column(modifier.fillMaxWidth().padding(horizontal = espacio.margenPantalla)) {
        BasicText(
            textoEncabezado,
            modifier = Modifier
                .padding(start = espacio.dieciseis, end = espacio.dieciseis, bottom = espacio.ocho)
                .semantics { heading() },
            style = tipos.encabezadoSeccion.copy(color = colores.textoSecundario)
        )
        contenido()
        BasicText(
            pie,
            modifier = Modifier.padding(start = espacio.dieciseis, end = espacio.dieciseis, top = espacio.ocho),
            style = tipos.nota.copy(color = colores.textoSecundario)
        )
    }
}

@Composable
private fun TarjetaTema(
    modo: ModoTema,
    etiqueta: String,
    seleccionada: Boolean,
    alPulsar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val forma = Redact.formas.tarjeta
    val formaBorde = formaParaCristal(forma)
    val contorno = if (seleccionada) Modifier.border(2.dp, colores.acento, formaBorde) else Modifier

    Column(
        modifier
            .pulsable(
                alPulsar = alPulsar,
                rol = Role.RadioButton,
                etiqueta = "Tema $etiqueta",
                haptica = TipoHaptica.Seleccion,
                formaFoco = formaBorde
            )
            .semantics {
                selected = seleccionada
                stateDescription = if (seleccionada) "Seleccionado" else "No seleccionado"
            }
            .cristal(forma, NivelCristal.Panel, conSombra = false)
            .then(contorno)
            .padding(espacio.ocho),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        VistaPreviaTema(
            modo = modo,
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .clip(Redact.formas.campo)
                .border(1.dp, colores.separador, Redact.formas.campo)
                .clearAndSetSemantics { }
        )
        Spacer(Modifier.height(espacio.ocho))
        BasicText(
            etiqueta,
            style = tipos.nota.copy(
                color = colores.texto,
                fontWeight = if (seleccionada) FontWeight.SemiBold else FontWeight.Normal,
                textAlign = TextAlign.Center
            )
        )
    }
}

@Composable
private fun VistaPreviaTema(modo: ModoTema, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        when (modo) {
            ModoTema.CLARO -> dibujarMuestraTema(PaletaRedact.Claro)
            ModoTema.OSCURO -> dibujarMuestraTema(PaletaRedact.Oscuro)
            ModoTema.SISTEMA -> {
                clipRect(right = size.width / 2f) {
                    dibujarMuestraTema(PaletaRedact.Claro)
                }
                clipRect(left = size.width / 2f) {
                    dibujarMuestraTema(PaletaRedact.Oscuro)
                }
            }
        }
    }
}

private fun DrawScope.dibujarMuestraTema(paleta: ColoresRedact) {
    drawRect(paleta.fondo)
    val margen = size.minDimension * 0.14f
    val anchoPanel = (size.width - margen * 2f).coerceAtLeast(1f)
    val altoBarra = size.height * 0.2f
    drawRoundRect(
        color = paleta.celda,
        topLeft = Offset(margen, margen),
        size = Size(anchoPanel, altoBarra),
        cornerRadius = CornerRadius(4.dp.toPx())
    )
    val yTarjeta = margen + altoBarra + margen * 0.6f
    val altoTarjeta = (size.height - yTarjeta - margen).coerceAtLeast(1f)
    drawRoundRect(
        color = paleta.celda,
        topLeft = Offset(margen, yTarjeta),
        size = Size(anchoPanel, altoTarjeta),
        cornerRadius = CornerRadius(6.dp.toPx())
    )
    val margenInterno = margen * 0.7f
    val altoLinea = 3.dp.toPx()
    drawRoundRect(
        color = paleta.acento,
        topLeft = Offset(margen + margenInterno, yTarjeta + margenInterno),
        size = Size(anchoPanel * 0.38f, altoLinea),
        cornerRadius = CornerRadius(altoLinea / 2f)
    )
    drawRoundRect(
        color = paleta.textoSecundario.copy(alpha = 0.7f),
        topLeft = Offset(margen + margenInterno, yTarjeta + margenInterno + altoLinea + 4.dp.toPx()),
        size = Size(anchoPanel * 0.62f, altoLinea),
        cornerRadius = CornerRadius(altoLinea / 2f)
    )
}
