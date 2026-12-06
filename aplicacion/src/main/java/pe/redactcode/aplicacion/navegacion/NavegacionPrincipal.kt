package pe.redactcode.aplicacion.navegacion

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.School
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import pe.redactcode.aplicacion.base.PerfilDispositivo
import pe.redactcode.aplicacion.base.diseno.LocalAltoContrasteRedact
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.componentes.BarraPestanas
import pe.redactcode.aplicacion.base.diseno.componentes.EstadoDesenfoqueRedact
import pe.redactcode.aplicacion.base.diseno.componentes.LocalEstadoDesenfoqueRedact
import pe.redactcode.aplicacion.base.diseno.componentes.PestanaRedact

private data class Pestana(val destino: Any, val visual: PestanaRedact)

private val pestanas = listOf(
    Pestana(Inicio, PestanaRedact("Inicio", Icons.Outlined.Home, Icons.Rounded.Home)),
    Pestana(Proyectos, PestanaRedact("Proyectos", Icons.Outlined.Folder, Icons.Rounded.Folder)),
    Pestana(Aprender, PestanaRedact("Aprender", Icons.Outlined.School, Icons.Rounded.School)),
    Pestana(Practica, PestanaRedact("Práctica", Icons.Outlined.Bolt, Icons.Rounded.Bolt)),
    Pestana(Mas, PestanaRedact("Más", Icons.Outlined.MoreHoriz, Icons.Rounded.MoreHoriz))
)

private val pestanasVisuales = pestanas.map { it.visual }

internal val LocalRellenoInferiorPestanas = compositionLocalOf { 0.dp }

private enum class RanuraNavegacion { Contenido, Barra }

@Composable
internal fun NavegacionPrincipal(destinoInicial: String?, alConsumirDestino: () -> Unit) {
    val nav = rememberNavController()
    val arranque: ArranqueViewModel = hiltViewModel()
    LaunchedEffect(Unit) {
        if (destinoInicial == null) arranque.ultimoProyecto()?.let { nav.navigate(Editor(it)) }
    }
    val entrada by nav.currentBackStackEntryAsState()
    val destinoActual = entrada?.destination
    LaunchedEffect(destinoInicial) {
        destinoDeExtra(destinoInicial)?.let {
            nav.navigate(it)
            alConsumirDestino()
        }
    }
    val indiceSeleccionado = pestanas.indexOfFirst { destinoActual?.hasRoute(it.destino::class) == true }
    val mostrarNavegacion = indiceSeleccionado >= 0
    val esPestanaRedisenada = destinoActual?.hasRoute(Inicio::class) == true ||
        destinoActual?.hasRoute(Proyectos::class) == true ||
        destinoActual?.hasRoute(Aprender::class) == true ||
        destinoActual?.hasRoute(Practica::class) == true ||
        destinoActual?.hasRoute(Mas::class) == true
    val alElegir: (Int) -> Unit = { indice ->
        val destino = pestanas[indice].destino
        nav.navigate(destino) {
            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = destino != Inicio
        }
    }
    val colores = Redact.colores
    val cristalActivo = Redact.cristalActivo
    val altoContraste = LocalAltoContrasteRedact.current
    val contexto = LocalContext.current
    val desenfoque = remember(contexto) { PerfilDispositivo.obtener(contexto).desenfoquePorDefecto }
    val desenfoqueActivo = desenfoque && cristalActivo && !altoContraste && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val capaContenido = if (desenfoqueActivo) rememberGraphicsLayer() else null
    var coordenadasFondo by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val estadoDesenfoque = remember(capaContenido) {
        capaContenido?.let { EstadoDesenfoqueRedact(it) { coordenadasFondo } }
    }
    val margenesSistema = WindowInsets.safeDrawing

    CompositionLocalProvider(LocalEstadoDesenfoqueRedact provides estadoDesenfoque) {
        SubcomposeLayout(
            Modifier
                .fillMaxSize()
                .background(colores.fondo)
                .onGloballyPositioned { coordenadasFondo = it }
        ) { restricciones ->
            val anchoTotal = restricciones.maxWidth
            val altoTotal = restricciones.maxHeight
            val sueltas = restricciones.copy(minWidth = 0, minHeight = 0)

            val colocablesBarra = if (mostrarNavegacion) {
                subcompose(RanuraNavegacion.Barra) {
                    BarraPestanas(
                        pestanas = pestanasVisuales,
                        seleccionada = indiceSeleccionado,
                        alSeleccionar = alElegir,
                        desenfoque = desenfoque
                    )
                }.map { it.measure(sueltas) }
            } else {
                emptyList()
            }

            val anchoBarra = colocablesBarra.maxOfOrNull { it.width } ?: 0
            val altoBarra = colocablesBarra.maxOfOrNull { it.height } ?: 0
            val esBarraLateral = colocablesBarra.isNotEmpty() &&
                altoBarra >= altoTotal &&
                anchoBarra > 0 &&
                anchoBarra < anchoTotal

            val inicioExtra: Dp = if (mostrarNavegacion && esBarraLateral) anchoBarra.toDp() else 0.dp
            val inferiorBarra: Dp = if (mostrarNavegacion && !esBarraLateral) altoBarra.toDp() else 0.dp
            val rellenoInferiorContenido: Dp = if (mostrarNavegacion && !esBarraLateral && !esPestanaRedisenada) inferiorBarra else 0.dp
            val rellenoPestanaLocal: Dp = if (mostrarNavegacion && !esBarraLateral && esPestanaRedisenada) inferiorBarra else 0.dp

            val insetsConsumidos = when {
                !mostrarNavegacion -> WindowInsets(0, 0, 0, 0)
                esBarraLateral -> margenesSistema.only(WindowInsetsSides.Start)
                else -> margenesSistema.only(WindowInsetsSides.Bottom)
            }

            val colocablesContenido = subcompose(RanuraNavegacion.Contenido) {
                val grabacion = if (estadoDesenfoque != null && mostrarNavegacion && esBarraLateral) {
                    Modifier.drawWithContent {
                        estadoDesenfoque.capa.record {
                            drawRect(colores.fondo)
                            this@drawWithContent.drawContent()
                        }
                        drawLayer(estadoDesenfoque.capa)
                    }
                } else {
                    Modifier
                }
                CompositionLocalProvider(LocalRellenoInferiorPestanas provides rellenoPestanaLocal) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .padding(start = inicioExtra, bottom = rellenoInferiorContenido)
                            .consumeWindowInsets(insetsConsumidos)
                            .then(grabacion)
                    ) {
                        GrafoNavegacion(nav)
                    }
                }
            }.map { it.measure(restricciones) }

            layout(anchoTotal, altoTotal) {
                colocablesContenido.forEach { it.place(0, 0) }
                colocablesBarra.forEach {
                    if (esBarraLateral) {
                        val x = if (layoutDirection == LayoutDirection.Ltr) 0 else anchoTotal - it.width
                        it.place(x, 0)
                    } else {
                        it.place(0, altoTotal - it.height)
                    }
                }
            }
        }
    }
}
