package pe.redactcode.aplicacion.navegacion

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.View
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import pe.redactcode.aplicacion.base.diseno.LocalAlcanceAnimado
import pe.redactcode.aplicacion.base.diseno.LocalAlcanceCompartido
import pe.redactcode.aplicacion.base.diseno.rememberTransicionesRedact
import pe.redactcode.aplicacion.base.diseno.transicionCompartida
import pe.redactcode.aplicacion.funcionalidades.ajustes.PantallaAjustes
import pe.redactcode.aplicacion.funcionalidades.aprendizaje.PantallaAprender
import pe.redactcode.aplicacion.funcionalidades.aprendizaje.PantallaProgreso
import pe.redactcode.aplicacion.funcionalidades.aprendizaje.PantallaProyectoGuiado
import pe.redactcode.aplicacion.funcionalidades.espacio.PantallaEspacio
import pe.redactcode.aplicacion.funcionalidades.fragmentos.PantallaEditarFragmento
import pe.redactcode.aplicacion.funcionalidades.fragmentos.PantallaFragmentos
import pe.redactcode.aplicacion.funcionalidades.fragmentos.PantallaRepaso
import pe.redactcode.aplicacion.funcionalidades.github.PantallaGitHub
import pe.redactcode.aplicacion.funcionalidades.github.PantallaPublicarGitHub
import pe.redactcode.aplicacion.funcionalidades.inicio.PantallaInicio
import pe.redactcode.aplicacion.funcionalidades.mentor.PantallaMentor
import pe.redactcode.aplicacion.funcionalidades.practica.PantallaPractica
import pe.redactcode.aplicacion.funcionalidades.practica.PantallaReto
import pe.redactcode.aplicacion.funcionalidades.proyectos.PantallaProyectos

private fun NavBackStackEntry.esPestana(): Boolean = destinosPestana.any { destination.hasRoute(it::class) }

private tailrec fun Context.buscarActividad(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.buscarActividad()
    else -> null
}

internal fun ocultarTecladoVentana(vista: View, foco: FocusManager) {
    foco.clearFocus(force = true)
    vista.rootView.findFocus()?.clearFocus()
    val ventana = vista.context.buscarActividad()?.window ?: return
    WindowInsetsControllerCompat(ventana, vista).hide(WindowInsetsCompat.Type.ime())
}

@Composable
internal fun GrafoNavegacion(nav: NavHostController) {
    val foco = LocalFocusManager.current
    val vista = LocalView.current
    DisposableEffect(nav, foco, vista) {
        var entradaAnterior = nav.currentBackStackEntry?.id
        val escucha = NavController.OnDestinationChangedListener { controlador, _, _ ->
            val entradaActual = controlador.currentBackStackEntry?.id
            if (entradaActual != null && entradaActual == entradaAnterior) return@OnDestinationChangedListener
            entradaAnterior = entradaActual
            ocultarTecladoVentana(vista, foco)
        }
        nav.addOnDestinationChangedListener(escucha)
        onDispose { nav.removeOnDestinationChangedListener(escucha) }
    }
    val transiciones = rememberTransicionesRedact()
    val abrirEditor: (Long, String) -> Unit = { id, ruta -> nav.navigate(Editor(id, ruta)) }
    val abrirReto: (String) -> Unit = { nav.navigate(Reto(it)) }
    val abrirProyecto: (Long) -> Unit = { nav.navigate(Editor(it)) }
    val entrar: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
        if (initialState.esPestana() && targetState.esPestana()) transiciones.aparecer else transiciones.empujar.entra
    }
    val salir: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
        if (initialState.esPestana() && targetState.esPestana()) transiciones.desaparecer else transiciones.empujar.sale
    }
    val volverEntrar: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
        if (initialState.esPestana() && targetState.esPestana()) transiciones.aparecer else transiciones.volver.entra
    }
    val volverSalir: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
        if (initialState.esPestana() && targetState.esPestana()) transiciones.desaparecer else transiciones.volver.sale
    }
    SharedTransitionLayout {
        CompositionLocalProvider(LocalAlcanceCompartido provides this) {
            NavHost(
                nav,
                startDestination = Inicio,
                enterTransition = entrar,
                exitTransition = salir,
                popEnterTransition = volverEntrar,
                popExitTransition = volverSalir
            ) {
                composable<Inicio> {
                    PantallaInicio(
                        alAbrirArchivo = abrirEditor,
                        alAbrirProyecto = abrirProyecto,
                        alVerProyectos = { nav.navigate(Proyectos) { launchSingleTop = true } },
                        alAbrirMentor = { nav.navigate(Mentor) },
                        alAbrirReto = abrirReto,
                        alVerPractica = { nav.navigate(Practica) { launchSingleTop = true } },
                        alRepasar = { nav.navigate(Repaso) },
                        alVerProgreso = { nav.navigate(Progreso) },
                        alAbrirGitHub = { nav.navigate(GitHub) },
                        alAbrirFragmentos = { nav.navigate(Fragmentos) },
                        alAbrirAjustes = { nav.navigate(Ajustes) }
                    )
                }
                composable<Proyectos> {
                    CompositionLocalProvider(LocalAlcanceAnimado provides this) {
                        PantallaProyectos(alAbrirProyecto = abrirProyecto)
                    }
                }
                composable<Aprender> { PantallaAprender(alAbrirGuiado = { nav.navigate(Guiado(it)) }, alVerProgreso = { nav.navigate(Progreso) }) }
                composable<Practica> { PantallaPractica(alAbrirReto = abrirReto) }
                composable<Mas> { PantallaMas(nav) }
                composable<Editor> { entrada ->
                    CompositionLocalProvider(LocalAlcanceAnimado provides this) {
                        Box(Modifier.fillMaxSize().transicionCompartida("proyecto_${entrada.toRoute<Editor>().proyectoId}")) {
                            PantallaEspacio(
                                alVolver = { nav.popBackStack() },
                                alAbrirMentor = { nav.navigate(Mentor) },
                                alPublicarGitHub = { id, rutaArchivo -> nav.navigate(Publicar(id, rutaArchivo)) },
                                alAbrirAjustes = { nav.navigate(Ajustes) },
                                alAbrirGitHub = { nav.navigate(GitHub) },
                                conExploradorAbierto = entrada.toRoute<Editor>().ruta == null
                            )
                        }
                    }
                }
                composable<Reto> { PantallaReto(alVolver = { nav.popBackStack() }) }
                composable<Guiado> {
                    PantallaProyectoGuiado(alVolver = { nav.popBackStack() }, alAbrirArchivo = abrirEditor)
                }
                composable<Progreso> { PantallaProgreso(alVolver = { nav.popBackStack() }, alAbrirReto = abrirReto) }
                composable<Mentor> { PantallaMentor(alVolver = { nav.popBackStack() }, alAbrirReto = abrirReto) }
                composable<Fragmentos> {
                    PantallaFragmentos(alEditar = { nav.navigate(Fragmento(it ?: 0)) }, alRepasar = { nav.navigate(Repaso) }, alAbrirArchivo = abrirEditor)
                }
                composable<Fragmento> { PantallaEditarFragmento(alVolver = { nav.popBackStack() }) }
                composable<Repaso> { PantallaRepaso(alVolver = { nav.popBackStack() }) }
                composable<GitHub> { PantallaGitHub(alVolver = { nav.popBackStack() }, alAbrirProyecto = abrirProyecto) }
                composable<Publicar> { PantallaPublicarGitHub(alVolver = { nav.popBackStack() }, alConectar = { nav.navigate(GitHub) }) }
                composable<Ajustes> {
                    PantallaAjustes(alAbrirGitHub = { nav.navigate(GitHub) }, alReiniciar = { nav.popBackStack(Inicio, false) })
                }
            }
        }
    }
}
