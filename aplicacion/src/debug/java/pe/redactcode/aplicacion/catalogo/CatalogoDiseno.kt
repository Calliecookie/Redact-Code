package pe.redactcode.aplicacion.catalogo

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.School
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.launch
import pe.redactcode.aplicacion.R
import pe.redactcode.aplicacion.base.diseno.PaletaRedact
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.TemaRedact
import pe.redactcode.aplicacion.base.diseno.componentes.Alerta
import pe.redactcode.aplicacion.base.diseno.componentes.AndamioRedact
import pe.redactcode.aplicacion.base.diseno.componentes.BarraNavegacion
import pe.redactcode.aplicacion.base.diseno.componentes.BarraPestanas
import pe.redactcode.aplicacion.base.diseno.componentes.Boton
import pe.redactcode.aplicacion.base.diseno.componentes.BotonAlerta
import pe.redactcode.aplicacion.base.diseno.componentes.Celda
import pe.redactcode.aplicacion.base.diseno.componentes.ContenedorAvisos
import pe.redactcode.aplicacion.base.diseno.componentes.ControlSegmentado
import pe.redactcode.aplicacion.base.diseno.componentes.Deslizador
import pe.redactcode.aplicacion.base.diseno.componentes.EstiloBoton
import pe.redactcode.aplicacion.base.diseno.componentes.EstiloBotonAlerta
import pe.redactcode.aplicacion.base.diseno.componentes.Etiqueta
import pe.redactcode.aplicacion.base.diseno.componentes.FinalCelda
import pe.redactcode.aplicacion.base.diseno.componentes.GrupoLista
import pe.redactcode.aplicacion.base.diseno.componentes.HojaInferior
import pe.redactcode.aplicacion.base.diseno.componentes.IconoEnCuadro
import pe.redactcode.aplicacion.base.diseno.componentes.PestanaRedact
import pe.redactcode.aplicacion.base.diseno.componentes.PosicionHoja
import pe.redactcode.aplicacion.base.diseno.componentes.TipoAviso
import pe.redactcode.aplicacion.base.diseno.componentes.rememberEstadoAvisos
import pe.redactcode.aplicacion.base.diseno.componentes.rememberEstadoBarraNavegacion
import kotlin.math.roundToInt

private enum class ModoAlertaCatalogo { Ninguna, DosBotones, Destructiva, TresBotones }

class CatalogoDiseno : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val temaInicial = when (intent?.getStringExtra("tema")) {
            "claro" -> 0
            "alto" -> 2
            else -> 1
        }
        val escalaInicial = intent?.getFloatExtra("escala", 1f)?.coerceIn(1f, 2f) ?: 1f
        val seccionInicial = intent?.getStringExtra("seccion")
        val desenfoqueInicial = intent?.getBooleanExtra("desenfoque", false) ?: false
        val soloLogoPx = intent?.getIntExtra("solo_logo_px", 0) ?: 0

        setContent {
            if (soloLogoPx > 0) {
                val tamanoDp = with(LocalDensity.current) { soloLogoPx.toDp() }
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(PaletaRedact.Claro.fondo),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(R.drawable.logo_redact_baldosa),
                        contentDescription = null,
                        modifier = Modifier.size(tamanoDp)
                    )
                }
                return@setContent
            }

            var indiceTema by rememberSaveable { mutableIntStateOf(temaInicial) }
            var escalaTexto by rememberSaveable { mutableFloatStateOf(escalaInicial) }
            var desenfoque by rememberSaveable { mutableStateOf(desenfoqueInicial) }

            val oscuro = indiceTema != 0
            val altoContraste = indiceTema == 2

            LaunchedEffect(oscuro) {
                val barra = if (oscuro) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = barra, navigationBarStyle = barra)
            }

            TemaRedact(
                oscuro = oscuro,
                escalaTexto = escalaTexto,
                altoContraste = altoContraste
            ) {
                ContenidoCatalogo(
                    indiceTema = indiceTema,
                    alCambiarTema = { indiceTema = it },
                    escalaTexto = escalaTexto,
                    alCambiarEscala = { escalaTexto = it },
                    desenfoque = desenfoque,
                    alCambiarDesenfoque = { desenfoque = it },
                    seccionInicial = seccionInicial
                )
            }
        }
    }
}

@Composable
private fun ContenidoCatalogo(
    indiceTema: Int,
    alCambiarTema: (Int) -> Unit,
    escalaTexto: Float,
    alCambiarEscala: (Float) -> Unit,
    desenfoque: Boolean,
    alCambiarDesenfoque: (Boolean) -> Unit,
    seccionInicial: String?
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    val direccion = LocalLayoutDirection.current
    val estadoNav = rememberEstadoBarraNavegacion()
    val estadoLista = rememberLazyListState()
    val alcance = rememberCoroutineScope()
    val avisos = rememberEstadoAvisos()

    var pestanaActiva by rememberSaveable { mutableIntStateOf(0) }
    var hojaVisible by remember { mutableStateOf(false) }
    var posicionHoja by remember { mutableStateOf(PosicionHoja.Media) }
    var modoAlerta by remember { mutableStateOf(ModoAlertaCatalogo.Ninguna) }

    val secciones = remember {
        listOf(
            "Color",
            "Tipografía",
            "Formas",
            "Movimiento",
            "Botones",
            "Controles",
            "Campos",
            "Etiquetas y progreso",
            "Listas y celdas",
            "Tarjetas",
            "Hoja inferior",
            "Alerta",
            "Menú contextual",
            "Avisos",
            "Estado vacío"
        )
    }

    LaunchedEffect(seccionInicial) {
        if (seccionInicial != null) {
            val indice = secciones.indexOfFirst { it.equals(seccionInicial, ignoreCase = true) }
            if (indice >= 0) {
                estadoNav.colapsar()
                estadoLista.scrollToItem(indice + 1)
            }
        }
    }

    val pestanas = remember {
        listOf(
            PestanaRedact("Inicio", Icons.Outlined.Home, Icons.Rounded.Home),
            PestanaRedact("Proyectos", Icons.Outlined.Folder, Icons.Rounded.Folder, insignia = 3),
            PestanaRedact("Aprender", Icons.Outlined.School, Icons.Rounded.School),
            PestanaRedact("Práctica", Icons.Outlined.Code, Icons.Rounded.Code, puntoInsignia = true),
            PestanaRedact("Más", Icons.Outlined.MoreHoriz, Icons.Rounded.MoreHoriz)
        )
    }

    Box(Modifier.fillMaxSize()) {
        AndamioRedact(
            barraSuperior = {
                BarraNavegacion(
                    titulo = "Catálogo",
                    estado = estadoNav,
                    desenfoque = desenfoque
                )
            },
            barraInferior = {
                BarraPestanas(
                    pestanas = pestanas,
                    seleccionada = pestanaActiva,
                    alSeleccionar = { pestanaActiva = it },
                    desenfoque = desenfoque
                )
            },
            desenfoque = desenfoque
        ) { relleno ->
            LazyColumn(
                state = estadoLista,
                modifier = Modifier
                    .fillMaxSize()
                    .nestedScroll(estadoNav.conexionDesplazamiento),
                contentPadding = PaddingValues(
                    start = relleno.calculateStartPadding(direccion),
                    top = relleno.calculateTopPadding() + espacio.ocho,
                    end = relleno.calculateEndPadding(direccion),
                    bottom = relleno.calculateBottomPadding() + espacio.treintaYDos
                ),
                verticalArrangement = Arrangement.spacedBy(espacio.veinticuatro)
            ) {
                item(key = "controles_catalogo") {
                    Column(verticalArrangement = Arrangement.spacedBy(espacio.doce)) {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = espacio.margenPantalla),
                            verticalArrangement = Arrangement.spacedBy(espacio.doce)
                        ) {
                            ControlSegmentado(
                                opciones = listOf("Claro", "Oscuro", "Alto contraste"),
                                seleccionada = indiceTema,
                                alSeleccionar = alCambiarTema
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(espacio.cuatro)) {
                                val porcentaje = (escalaTexto * 100f).roundToInt()
                                BasicText(
                                    "Tamaño de texto: $porcentaje %",
                                    style = tipos.subtitulo.copy(color = colores.textoSecundario)
                                )
                                Deslizador(
                                    valor = escalaTexto,
                                    alCambiar = alCambiarEscala,
                                    rango = 1f..2f,
                                    pasos = 9,
                                    descripcion = "Tamaño de texto"
                                )
                            }
                        }

                        GrupoLista {
                            Celda(
                                titulo = "Desenfoque",
                                subtitulo = if (desenfoque) "Encendido en barras" else "Apagado por defecto",
                                icono = { IconoEnCuadro(Icons.Rounded.Palette, colores.acento) },
                                final = FinalCelda.Interruptor(
                                    marcado = desenfoque,
                                    alCambiar = alCambiarDesenfoque
                                ),
                                separador = false,
                                alPulsar = { alCambiarDesenfoque(!desenfoque) }
                            )
                        }

                        Row(
                            Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = espacio.margenPantalla),
                            horizontalArrangement = Arrangement.spacedBy(espacio.ocho)
                        ) {
                            secciones.forEachIndexed { indice, nombre ->
                                Etiqueta(
                                    texto = nombre,
                                    alPulsar = {
                                        alcance.launch {
                                            estadoNav.colapsar()
                                            estadoLista.animateScrollToItem(indice + 1)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                item(key = "color") {
                    ContenedorSeccion("Color") { SeccionColor() }
                }
                item(key = "tipografia") {
                    ContenedorSeccion("Tipografía") { SeccionTipografia() }
                }
                item(key = "formas") {
                    ContenedorSeccion("Formas") { SeccionFormas() }
                }
                item(key = "movimiento") {
                    ContenedorSeccion("Movimiento") { SeccionMovimiento() }
                }
                item(key = "botones") {
                    ContenedorSeccion("Botones") { SeccionBotones() }
                }
                item(key = "controles") {
                    ContenedorSeccion("Controles") { SeccionControles() }
                }
                item(key = "campos") {
                    ContenedorSeccion("Campos") { SeccionCampos() }
                }
                item(key = "etiquetas_progreso") {
                    ContenedorSeccion("Etiquetas y progreso") { SeccionEtiquetasYProgreso() }
                }
                item(key = "listas") {
                    ContenedorSeccion("Listas y celdas") { SeccionListas() }
                }
                item(key = "tarjetas") {
                    ContenedorSeccion("Tarjetas") { SeccionTarjetas() }
                }
                item(key = "hoja_inferior") {
                    ContenedorSeccion("Hoja inferior") {
                        SeccionHojaInferior(
                            alAbrirMedia = {
                                posicionHoja = PosicionHoja.Media
                                hojaVisible = true
                            },
                            alAbrirCompleta = {
                                posicionHoja = PosicionHoja.Completa
                                hojaVisible = true
                            }
                        )
                    }
                }
                item(key = "alerta") {
                    ContenedorSeccion("Alerta") {
                        SeccionAlerta(
                            alAbrirDosBotones = { modoAlerta = ModoAlertaCatalogo.DosBotones },
                            alAbrirDestructiva = { modoAlerta = ModoAlertaCatalogo.Destructiva },
                            alAbrirTresBotones = { modoAlerta = ModoAlertaCatalogo.TresBotones }
                        )
                    }
                }
                item(key = "menu_contextual") {
                    ContenedorSeccion("Menú contextual") {
                        SeccionMenuContextual { mensaje ->
                            avisos.mostrar(mensaje, TipoAviso.Informativo)
                        }
                    }
                }
                item(key = "avisos") {
                    ContenedorSeccion("Avisos") {
                        SeccionAvisos(
                            alMostrar = { mensaje, tipo -> avisos.mostrar(mensaje, tipo) },
                            alLimpiar = { avisos.limpiar() }
                        )
                    }
                }
                item(key = "estado_vacio") {
                    ContenedorSeccion("Estado vacío") {
                        SeccionEstadoVacio {
                            avisos.mostrar("Acción de estado vacío pulsada", TipoAviso.Exito)
                        }
                    }
                }
            }
        }

        HojaInferior(
            visible = hojaVisible,
            alCerrar = { hojaVisible = false },
            posicionInicial = posicionHoja
        ) {
            BasicText(
                if (posicionHoja == PosicionHoja.Media) "Hoja inferior media" else "Hoja inferior completa",
                style = tipos.titulo2.copy(color = colores.texto)
            )
            Spacer(Modifier.height(espacio.ocho))
            BasicText(
                "Desliza hacia arriba para expandir o hacia abajo para cerrar.",
                style = tipos.subtitulo.copy(color = colores.textoSecundario)
            )
            Spacer(Modifier.height(espacio.veinte))
            Boton(
                texto = "Cerrar hoja",
                alPulsar = { hojaVisible = false },
                estilo = EstiloBoton.Principal
            )
        }

        val botonesAlerta = when (modoAlerta) {
            ModoAlertaCatalogo.Ninguna -> listOf(BotonAlerta("Aceptar", {}))
            ModoAlertaCatalogo.DosBotones -> listOf(
                BotonAlerta("Cancelar", { modoAlerta = ModoAlertaCatalogo.Ninguna }),
                BotonAlerta("Confirmar", { modoAlerta = ModoAlertaCatalogo.Ninguna }, EstiloBotonAlerta.Principal)
            )
            ModoAlertaCatalogo.Destructiva -> listOf(
                BotonAlerta("Cancelar", { modoAlerta = ModoAlertaCatalogo.Ninguna }),
                BotonAlerta("Eliminar", { modoAlerta = ModoAlertaCatalogo.Ninguna }, EstiloBotonAlerta.Destructivo)
            )
            ModoAlertaCatalogo.TresBotones -> listOf(
                BotonAlerta("Guardar cambios", { modoAlerta = ModoAlertaCatalogo.Ninguna }, EstiloBotonAlerta.Principal),
                BotonAlerta("Descartar", { modoAlerta = ModoAlertaCatalogo.Ninguna }, EstiloBotonAlerta.Destructivo),
                BotonAlerta("Cancelar", { modoAlerta = ModoAlertaCatalogo.Ninguna })
            )
        }

        val tituloAlerta = when (modoAlerta) {
            ModoAlertaCatalogo.Ninguna -> ""
            ModoAlertaCatalogo.DosBotones -> "Guardar proyecto"
            ModoAlertaCatalogo.Destructiva -> "¿Eliminar archivo?"
            ModoAlertaCatalogo.TresBotones -> "Cambios sin guardar"
        }

        val mensajeAlerta = when (modoAlerta) {
            ModoAlertaCatalogo.Ninguna -> null
            ModoAlertaCatalogo.DosBotones -> "Se actualizarán los archivos locales del proyecto."
            ModoAlertaCatalogo.Destructiva -> "Esta acción no se puede deshacer en el espacio de trabajo."
            ModoAlertaCatalogo.TresBotones -> "Elige qué hacer con las modificaciones antes de salir."
        }

        Alerta(
            visible = modoAlerta != ModoAlertaCatalogo.Ninguna,
            titulo = tituloAlerta,
            mensaje = mensajeAlerta,
            alCerrar = { modoAlerta = ModoAlertaCatalogo.Ninguna },
            botones = botonesAlerta
        )

        ContenedorAvisos(estado = avisos)
    }
}

@Composable
private fun ContenedorSeccion(
    titulo: String,
    contenido: @Composable () -> Unit
) {
    val colores = Redact.colores
    val espacio = Redact.espacio
    val tipos = Redact.tipos
    Column(verticalArrangement = Arrangement.spacedBy(espacio.doce)) {
        BasicText(
            titulo,
            modifier = Modifier
                .padding(horizontal = espacio.margenPantalla)
                .semantics { heading() },
            style = tipos.titulo2.copy(color = colores.texto)
        )
        contenido()
    }
}
