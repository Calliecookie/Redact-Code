package pe.redactcode.aplicacion.catalogo

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import pe.redactcode.aplicacion.base.diseno.FormaContinua
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.componentes.AnilloProgreso
import pe.redactcode.aplicacion.base.diseno.componentes.BarraProgreso
import pe.redactcode.aplicacion.base.diseno.componentes.Boton
import pe.redactcode.aplicacion.base.diseno.componentes.BotonIcono
import pe.redactcode.aplicacion.base.diseno.componentes.CampoBusqueda
import pe.redactcode.aplicacion.base.diseno.componentes.CampoTexto
import pe.redactcode.aplicacion.base.diseno.componentes.Celda
import pe.redactcode.aplicacion.base.diseno.componentes.ControlSegmentado
import pe.redactcode.aplicacion.base.diseno.componentes.Deslizador
import pe.redactcode.aplicacion.base.diseno.componentes.Esqueleto
import pe.redactcode.aplicacion.base.diseno.componentes.EstadoVacio
import pe.redactcode.aplicacion.base.diseno.componentes.EstiloBoton
import pe.redactcode.aplicacion.base.diseno.componentes.Etiqueta
import pe.redactcode.aplicacion.base.diseno.componentes.FinalCelda
import pe.redactcode.aplicacion.base.diseno.componentes.GrupoLista
import pe.redactcode.aplicacion.base.diseno.componentes.IconoEnCuadro
import pe.redactcode.aplicacion.base.diseno.componentes.IndicadorCarga
import pe.redactcode.aplicacion.base.diseno.componentes.Insignia
import pe.redactcode.aplicacion.base.diseno.componentes.MenuContextual
import pe.redactcode.aplicacion.base.diseno.componentes.OpcionMenuContextual
import pe.redactcode.aplicacion.base.diseno.componentes.TamanoBoton
import pe.redactcode.aplicacion.base.diseno.componentes.Tarjeta
import pe.redactcode.aplicacion.base.diseno.componentes.TarjetaMarca
import pe.redactcode.aplicacion.base.diseno.componentes.TipoAviso
import pe.redactcode.aplicacion.base.diseno.componentes.rememberEstadoMenuContextual
import kotlin.math.roundToInt

private fun Color.aHex(): String {
    val argb = toArgb()
    val a = (argb ushr 24) and 0xFF
    val r = (argb ushr 16) and 0xFF
    val g = (argb ushr 8) and 0xFF
    val b = argb and 0xFF
    return if (a == 255) {
        "#%02X%02X%02X".format(r, g, b)
    } else {
        "#%02X%02X%02X%02X".format(a, r, g, b)
    }
}

@Composable
fun SeccionColor() {
    val c = Redact.colores
    val e = c.editor
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val muestras = listOf(
        "fondo" to c.fondo,
        "celda" to c.celda,
        "celdaAlta" to c.celdaAlta,
        "separador" to c.separador,
        "texto" to c.texto,
        "textoSecundario" to c.textoSecundario,
        "iconoTenue" to c.iconoTenue,
        "acento" to c.acento,
        "sobreAcento" to c.sobreAcento,
        "acentoSuave" to c.acentoSuave,
        "textoTintado" to c.textoTintado,
        "marcaInicio" to c.marcaInicio,
        "marcaFin" to c.marcaFin,
        "exito" to c.exito,
        "aviso" to c.aviso,
        "error" to c.error,
        "velo" to c.velo,
        "editor.palabraClave" to e.palabraClave,
        "editor.funcion" to e.funcion,
        "editor.cadena" to e.cadena,
        "editor.numero" to e.numero,
        "editor.comentario" to e.comentario,
        "editor.tipo" to e.tipo
    )
    GrupoLista {
        muestras.forEachIndexed { indice, (nombre, color) ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = espacio.dieciseis, vertical = espacio.ocho),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier
                        .size(28.dp)
                        .clip(Redact.formas.etiqueta)
                        .background(color)
                        .border(1.dp, c.separador, Redact.formas.etiqueta)
                )
                Spacer(Modifier.width(espacio.doce))
                BasicText(
                    nombre,
                    modifier = Modifier.weight(1f),
                    style = tipos.subtitulo.copy(color = c.texto)
                )
                BasicText(
                    color.aHex(),
                    style = tipos.nota.copy(color = c.textoSecundario)
                )
            }
            if (indice < muestras.lastIndex) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(start = espacio.dieciseis)
                        .height(1.dp)
                        .background(c.separador)
                )
            }
        }
    }
}

@Composable
fun SeccionTipografia() {
    val c = Redact.colores
    val t = Redact.tipos
    val espacio = Redact.espacio
    val estilos = listOf(
        Triple("tituloGrande", "34/41 · 800", t.tituloGrande),
        Triple("titulo1", "28/34 · 700", t.titulo1),
        Triple("titulo2", "22/28 · 700", t.titulo2),
        Triple("titulo3", "20/25 · 600", t.titulo3),
        Triple("destacado", "17/22 · 600", t.destacado),
        Triple("cuerpo", "17/22 · 400", t.cuerpo),
        Triple("llamada", "16/21 · 400", t.llamada),
        Triple("subtitulo", "15/20 · 400", t.subtitulo),
        Triple("nota", "13/18 · 400", t.nota),
        Triple("encabezadoSeccion", "13/18 · 600", t.encabezadoSeccion),
        Triple("leyenda", "11/13 · 600", t.leyenda),
        Triple("codigo", "13,5/22 · Mono", t.codigo)
    )
    Tarjeta(Modifier.padding(horizontal = espacio.margenPantalla)) {
        Column(verticalArrangement = Arrangement.spacedBy(espacio.doce)) {
            estilos.forEach { (nombre, detalle, estilo) ->
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    BasicText("$nombre ($detalle)", style = t.nota.copy(color = c.textoSecundario))
                    val textoMuestra = if (nombre == "codigo") "fun hola() = println(\"Redact\")" else "Redact Code"
                    val textoFinal = if (nombre == "encabezadoSeccion") textoMuestra.uppercase() else textoMuestra
                    BasicText(textoFinal, style = estilo.copy(color = c.texto))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SeccionFormas() {
    val c = Redact.colores
    val f = Redact.formas
    val t = Redact.tipos
    val espacio = Redact.espacio
    val lista = listOf(
        Triple("etiqueta", "8 dp", f.etiqueta),
        Triple("campo", "12 dp", f.campo),
        Triple("celda", "16 dp", f.celda),
        Triple("tarjeta", "22 dp", f.tarjeta),
        Triple("hoja", "28 dp", f.hoja),
        Triple("capsula", "cápsula", f.capsula)
    )
    FlowRow(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = espacio.margenPantalla),
        horizontalArrangement = Arrangement.spacedBy(espacio.doce),
        verticalArrangement = Arrangement.spacedBy(espacio.doce)
    ) {
        lista.forEach { (nombre, radio, forma: FormaContinua) ->
            Column(
                Modifier
                    .width(96.dp)
                    .clip(forma)
                    .background(c.celda)
                    .border(1.dp, c.separador, forma)
                    .padding(vertical = espacio.dieciseis, horizontal = espacio.ocho),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                BasicText(nombre, style = t.nota.copy(color = c.texto, fontWeight = FontWeight.SemiBold))
                BasicText(radio, style = t.leyenda.copy(color = c.textoSecundario))
            }
        }
    }
}

@Composable
fun SeccionMovimiento() {
    val c = Redact.colores
    val m = Redact.movimiento
    val t = Redact.tipos
    val espacio = Redact.espacio
    var alFinal by remember { mutableStateOf(false) }

    val posEstandar by animateFloatAsState(if (alFinal) 1f else 0f, m.estandar(), label = "estandar")
    val posSuave by animateFloatAsState(if (alFinal) 1f else 0f, m.suave(), label = "suave")
    val posRebote by animateFloatAsState(if (alFinal) 1f else 0f, m.rebote(), label = "rebote")
    val posRapido by animateFloatAsState(if (alFinal) 1f else 0f, m.rapido(), label = "rapido")

    val pistas = listOf(
        Triple("estandar (1,0 / 380)", c.acento, posEstandar),
        Triple("suave (0,86 / 260)", c.exito, posSuave),
        Triple("rebote (0,7 / 400)", c.aviso, posRebote),
        Triple("rapido (1,0 / 1400)", c.marcaFin, posRapido)
    )

    Tarjeta(Modifier.padding(horizontal = espacio.margenPantalla)) {
        Column(verticalArrangement = Arrangement.spacedBy(espacio.doce)) {
            pistas.forEach { (nombre, color, progreso) ->
                Column(verticalArrangement = Arrangement.spacedBy(espacio.cuatro)) {
                    BasicText(nombre, style = t.nota.copy(color = c.textoSecundario))
                    BoxWithConstraints(
                        Modifier
                            .fillMaxWidth()
                            .height(28.dp)
                            .clip(Redact.formas.capsula)
                            .background(c.celdaAlta)
                            .padding(horizontal = 4.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        val tamanoCirculo = 20.dp
                        val recorridoPx = with(LocalDensity.current) { (maxWidth - tamanoCirculo).toPx() }.coerceAtLeast(0f)
                        Box(
                            Modifier
                                .offset { IntOffset((recorridoPx * progreso).roundToInt(), 0) }
                                .size(tamanoCirculo)
                                .background(color, CircleShape)
                        )
                    }
                }
            }
            Boton(
                texto = "Probar",
                alPulsar = { alFinal = !alFinal },
                icono = Icons.Rounded.PlayArrow,
                estilo = EstiloBoton.Tintado
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SeccionBotones() {
    val espacio = Redact.espacio
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = espacio.margenPantalla),
        verticalArrangement = Arrangement.spacedBy(espacio.doce)
    ) {
        Boton("Principal grande", {}, estilo = EstiloBoton.Principal, tamano = TamanoBoton.Grande, icono = Icons.Rounded.PlayArrow)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(espacio.ocho),
            verticalArrangement = Arrangement.spacedBy(espacio.ocho)
        ) {
            Boton("Principal", {}, estilo = EstiloBoton.Principal)
            Boton("Tintado", {}, estilo = EstiloBoton.Tintado, icono = Icons.Rounded.Add)
            Boton("Secundario", {}, estilo = EstiloBoton.Secundario)
            Boton("Destructivo", {}, estilo = EstiloBoton.Destructivo, icono = Icons.Rounded.Delete)
            Boton("Texto", {}, estilo = EstiloBoton.Texto)
            Boton("Pequeño", {}, estilo = EstiloBoton.Tintado, tamano = TamanoBoton.Pequeno)
            Boton("Cargando", {}, estilo = EstiloBoton.Principal, cargando = true)
            Boton("Deshabilitado", {}, estilo = EstiloBoton.Principal, habilitado = false)
            BotonIcono(Icons.Rounded.Settings, "Ajustes", {})
            BotonIcono(Icons.Rounded.Code, "Código deshabilitado", {}, habilitado = false)
        }
    }
}

@Composable
fun SeccionControles() {
    val c = Redact.colores
    val t = Redact.tipos
    val espacio = Redact.espacio
    var seg2 by remember { mutableIntStateOf(0) }
    var seg3 by remember { mutableIntStateOf(1) }
    var valorDeslizador by remember { mutableFloatStateOf(0.45f) }
    var valorPasos by remember { mutableFloatStateOf(0.5f) }

    Tarjeta(Modifier.padding(horizontal = espacio.margenPantalla)) {
        Column(verticalArrangement = Arrangement.spacedBy(espacio.dieciseis)) {
            BasicText("Segmentados", style = t.nota.copy(color = c.textoSecundario))
            ControlSegmentado(listOf("Código", "Vista previa"), seg2, { seg2 = it })
            ControlSegmentado(listOf("Todo", "Python", "JS"), seg3, { seg3 = it })
            ControlSegmentado(listOf("Inactivo", "Bloqueado"), 0, {}, habilitado = false)

            BasicText("Deslizadores", style = t.nota.copy(color = c.textoSecundario))
            Deslizador(valorDeslizador, { valorDeslizador = it }, descripcion = "Deslizador continuo")
            Deslizador(valorPasos, { valorPasos = it }, pasos = 3, descripcion = "Deslizador por pasos")
            Deslizador(0.3f, {}, habilitado = false, descripcion = "Deslizador deshabilitado")
        }
    }
}

@Composable
fun SeccionCampos() {
    val espacio = Redact.espacio
    var nombre by remember { mutableStateOf("main.py") }
    var codigoCorto by remember { mutableStateOf("print('Hola')") }
    var conError by remember { mutableStateOf("123") }
    var busqueda by remember { mutableStateOf("") }

    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = espacio.margenPantalla),
        verticalArrangement = Arrangement.spacedBy(espacio.doce)
    ) {
        CampoBusqueda(valor = busqueda, alCambiar = { busqueda = it }, marcador = "Buscar archivos o símbolos")
        CampoTexto(
            valor = nombre,
            alCambiar = { nombre = it },
            etiqueta = "Nombre del archivo",
            marcador = "ej. app.py",
            ayuda = "Usa una extensión válida",
            maximoCaracteres = 24
        )
        CampoTexto(
            valor = conError,
            alCambiar = { conError = it },
            etiqueta = "PIN",
            error = "Mínimo 4 dígitos"
        )
        CampoTexto(
            valor = codigoCorto,
            alCambiar = { codigoCorto = it },
            etiqueta = "Descripción",
            multilinea = true
        )
        CampoTexto(
            valor = "Solo lectura",
            alCambiar = {},
            etiqueta = "Deshabilitado",
            habilitado = false
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SeccionEtiquetasYProgreso() {
    val c = Redact.colores
    val espacio = Redact.espacio
    var etiquetaActiva by remember { mutableStateOf(true) }

    Tarjeta(Modifier.padding(horizontal = espacio.margenPantalla)) {
        Column(verticalArrangement = Arrangement.spacedBy(espacio.dieciseis)) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(espacio.ocho),
                verticalArrangement = Arrangement.spacedBy(espacio.ocho)
            ) {
                Etiqueta("Python", activa = etiquetaActiva, icono = Icons.Rounded.Code, alPulsar = { etiquetaActiva = !etiquetaActiva })
                Etiqueta("JavaScript", activa = !etiquetaActiva, alPulsar = { etiquetaActiva = !etiquetaActiva })
                Etiqueta("Solo texto")
                Etiqueta("Inactiva", habilitado = false)
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(espacio.dieciseis),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Insignia()
                Insignia(valor = 7)
                Insignia(valor = 128)
                IconoEnCuadro(Icons.Rounded.Terminal, c.acento, descripcion = "Terminal")
                IconoEnCuadro(Icons.Rounded.Palette, c.exito, descripcion = "Tema")
                IconoEnCuadro(Icons.Rounded.Notifications, c.aviso, descripcion = "Avisos")
                IndicadorCarga()
            }
            BarraProgreso(progreso = 0.65f, descripcion = "Progreso lineal")
            BarraProgreso(progreso = 0.8f, degradado = true, descripcion = "Progreso de marca")
            Row(
                horizontalArrangement = Arrangement.spacedBy(espacio.dieciseis),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AnilloProgreso(progreso = 0.72f, tamano = 72.dp, descripcion = "Anillo de marca") {
                    BasicText("72%", style = Redact.tipos.nota.copy(color = c.texto, fontWeight = FontWeight.SemiBold))
                }
                AnilloProgreso(progreso = 0.45f, tamano = 72.dp, degradado = false, descripcion = "Anillo simple") {
                    BasicText("45%", style = Redact.tipos.nota.copy(color = c.texto, fontWeight = FontWeight.SemiBold))
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(espacio.ocho)) {
                    Esqueleto(Modifier.fillMaxWidth().height(14.dp))
                    Esqueleto(Modifier.fillMaxWidth(0.7f).height(14.dp))
                }
            }
        }
    }
}

@Composable
fun SeccionListas() {
    val c = Redact.colores
    var interruptorCelda by remember { mutableStateOf(true) }
    var marcado by remember { mutableStateOf(true) }

    GrupoLista(
        encabezado = "Preferencias de ejemplo",
        pie = "Pie informativo alineado con las celdas."
    ) {
        Celda(
            titulo = "Navegación",
            subtitulo = "Subtítulo descriptivo",
            icono = { IconoEnCuadro(Icons.Rounded.Settings, c.acento) },
            valor = "Valor",
            final = FinalCelda.Chevron,
            alPulsar = {}
        )
        Celda(
            titulo = "Opción seleccionable",
            icono = { IconoEnCuadro(Icons.Rounded.Star, c.aviso) },
            final = FinalCelda.Marca(marcado),
            alPulsar = { marcado = !marcado }
        )
        Celda(
            titulo = "Interruptor en celda",
            icono = { IconoEnCuadro(Icons.Rounded.Notifications, c.exito) },
            final = FinalCelda.Interruptor(interruptorCelda, { interruptorCelda = it })
        )
        Celda(
            titulo = "Elemento deshabilitado",
            valor = "No disponible",
            habilitado = false,
            alPulsar = {}
        )
        Celda(
            titulo = "Acción destructiva",
            destructiva = true,
            separador = false,
            alPulsar = {}
        )
    }
}

@Composable
fun SeccionTarjetas() {
    val c = Redact.colores
    val t = Redact.tipos
    val espacio = Redact.espacio

    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = espacio.margenPantalla),
        verticalArrangement = Arrangement.spacedBy(espacio.doce)
    ) {
        Tarjeta(alPulsar = {}) {
            BasicText("Tarjeta estándar pulsable", style = t.destacado.copy(color = c.texto))
            Spacer(Modifier.height(espacio.cuatro))
            BasicText("Usa el color de celda sobre el fondo de pantalla.", style = t.subtitulo.copy(color = c.textoSecundario))
        }
        TarjetaMarca(alPulsar = {}) { colorContenido ->
            BasicText("Tarjeta de marca", style = t.destacado.copy(color = colorContenido))
            Spacer(Modifier.height(espacio.cuatro))
            BasicText("Degradado reservado para momentos destacados.", style = t.subtitulo.copy(color = colorContenido))
        }
    }
}

@Composable
fun SeccionHojaInferior(
    alAbrirMedia: () -> Unit,
    alAbrirCompleta: () -> Unit
) {
    val espacio = Redact.espacio
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = espacio.margenPantalla),
        horizontalArrangement = Arrangement.spacedBy(espacio.ocho)
    ) {
        Boton("Hoja media", alAbrirMedia, Modifier.weight(1f), estilo = EstiloBoton.Tintado)
        Boton("Hoja completa", alAbrirCompleta, Modifier.weight(1f), estilo = EstiloBoton.Secundario)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SeccionAlerta(
    alAbrirDosBotones: () -> Unit,
    alAbrirDestructiva: () -> Unit,
    alAbrirTresBotones: () -> Unit
) {
    val espacio = Redact.espacio
    FlowRow(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = espacio.margenPantalla),
        horizontalArrangement = Arrangement.spacedBy(espacio.ocho),
        verticalArrangement = Arrangement.spacedBy(espacio.ocho)
    ) {
        Boton("2 botones", alAbrirDosBotones, estilo = EstiloBoton.Tintado)
        Boton("Destructiva", alAbrirDestructiva, estilo = EstiloBoton.Destructivo)
        Boton("3 botones", alAbrirTresBotones, estilo = EstiloBoton.Secundario)
    }
}

@Composable
fun SeccionMenuContextual(alElegir: (String) -> Unit) {
    val c = Redact.colores
    val t = Redact.tipos
    val espacio = Redact.espacio
    val estadoMenu = rememberEstadoMenuContextual()

    Box(Modifier.padding(horizontal = espacio.margenPantalla)) {
        MenuContextual(
            estado = estadoMenu,
            opciones = listOf(
                OpcionMenuContextual("Renombrar", Icons.Rounded.Edit) { alElegir("Renombrar") },
                OpcionMenuContextual("Duplicar", Icons.Rounded.ContentCopy) { alElegir("Duplicar") },
                OpcionMenuContextual("Eliminar", Icons.Rounded.Delete, destructiva = true, separadorAntes = true) { alElegir("Eliminar") }
            ),
            alPulsar = { estadoMenu.abrir() }
        ) {
            Tarjeta {
                BasicText("Mantén pulsado o toca aquí", style = t.destacado.copy(color = c.texto))
                Spacer(Modifier.height(espacio.cuatro))
                BasicText("Abre el menú contextual flotante.", style = t.subtitulo.copy(color = c.textoSecundario))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SeccionAvisos(
    alMostrar: (String, TipoAviso) -> Unit,
    alLimpiar: () -> Unit
) {
    val espacio = Redact.espacio
    FlowRow(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = espacio.margenPantalla),
        horizontalArrangement = Arrangement.spacedBy(espacio.ocho),
        verticalArrangement = Arrangement.spacedBy(espacio.ocho)
    ) {
        Boton("Info", { alMostrar("Aviso informativo", TipoAviso.Informativo) }, estilo = EstiloBoton.Tintado)
        Boton("Éxito", { alMostrar("Guardado correctamente", TipoAviso.Exito) }, estilo = EstiloBoton.Secundario)
        Boton("Aviso", { alMostrar("Espacio casi lleno", TipoAviso.Aviso) }, estilo = EstiloBoton.Secundario)
        Boton("Error", { alMostrar("Error al compilar", TipoAviso.Error) }, estilo = EstiloBoton.Destructivo)
        Boton("Limpiar", alLimpiar, estilo = EstiloBoton.Texto)
    }
}

@Composable
fun SeccionEstadoVacio(alPulsar: () -> Unit) {
    val espacio = Redact.espacio
    Tarjeta(Modifier.padding(horizontal = espacio.margenPantalla)) {
        EstadoVacio(
            icono = Icons.Rounded.FolderOff,
            titulo = "Sin proyectos recientes",
            descripcion = "Crea un proyecto nuevo o importa un repositorio para empezar.",
            textoAccion = "Nuevo proyecto",
            alPulsarAccion = alPulsar
        )
    }
}
