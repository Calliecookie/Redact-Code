package pe.redactcode.aplicacion.navegacion

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.navigation.NavHostController
import pe.redactcode.aplicacion.base.diseno.ColoresIcono
import pe.redactcode.aplicacion.base.diseno.Redact
import pe.redactcode.aplicacion.base.diseno.aparicion
import pe.redactcode.aplicacion.base.diseno.componentes.AndamioRedact
import pe.redactcode.aplicacion.base.diseno.componentes.BarraNavegacion
import pe.redactcode.aplicacion.base.diseno.componentes.Celda
import pe.redactcode.aplicacion.base.diseno.componentes.FinalCelda
import pe.redactcode.aplicacion.base.diseno.componentes.GrupoLista
import pe.redactcode.aplicacion.base.diseno.componentes.IconoEnCuadro
import pe.redactcode.aplicacion.base.diseno.componentes.rememberEstadoBarraNavegacion

private data class EntradaMas(
    val titulo: String,
    val subtitulo: String,
    val icono: ImageVector,
    val color: Color,
    val destino: Any
)

private val ColorMentor = ColoresIcono.violeta
private val ColorFragmentos = ColoresIcono.naranja
private val ColorProgreso = ColoresIcono.verde
private val ColorGitHub = ColoresIcono.azul
private val ColorAjustes = ColoresIcono.gris

@Composable
internal fun PantallaMas(nav: NavHostController) {
    val espacio = Redact.espacio
    val direccion = LocalLayoutDirection.current
    val estadoNav = rememberEstadoBarraNavegacion()
    val rellenoBarraInferior = LocalRellenoInferiorPestanas.current

    val herramientas = listOf(
        EntradaMas(
            titulo = "Mentor de programación",
            subtitulo = "Explicaciones, correcciones y ejercicios",
            icono = Icons.Rounded.Psychology,
            color = ColorMentor,
            destino = Mentor
        ),
        EntradaMas(
            titulo = "Biblioteca de fragmentos",
            subtitulo = "Tu código reutilizable y repasos",
            icono = Icons.Rounded.CollectionsBookmark,
            color = ColorFragmentos,
            destino = Fragmentos
        ),
        EntradaMas(
            titulo = "Progreso",
            subtitulo = "Perfil de aprendizaje, mapa de errores y estadísticas",
            icono = Icons.Rounded.Insights,
            color = ColorProgreso,
            destino = Progreso
        ),
        EntradaMas(
            titulo = "GitHub",
            subtitulo = "Repositorios y publicación de cambios",
            icono = Icons.Rounded.Cloud,
            color = ColorGitHub,
            destino = GitHub
        )
    )

    AndamioRedact(
        barraSuperior = {
            BarraNavegacion(
                titulo = "Más",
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
                bottom = relleno.calculateBottomPadding() + rellenoBarraInferior + espacio.veinticuatro
            ),
            verticalArrangement = Arrangement.spacedBy(espacio.veinte)
        ) {
            item(key = "herramientas_mas") {
                GrupoLista(
                    modifier = Modifier.aparicion(0),
                    encabezado = "Herramientas"
                ) {
                    herramientas.forEachIndexed { indice, entrada ->
                        Celda(
                            titulo = entrada.titulo,
                            subtitulo = entrada.subtitulo,
                            icono = { IconoEnCuadro(entrada.icono, entrada.color) },
                            final = FinalCelda.Chevron,
                            separador = indice < herramientas.lastIndex,
                            alPulsar = { nav.navigate(entrada.destino) }
                        )
                    }
                }
            }

            item(key = "ajustes_mas") {
                GrupoLista(
                    modifier = Modifier.aparicion(1),
                    encabezado = "Preferencias"
                ) {
                    Celda(
                        titulo = "Ajustes",
                        subtitulo = "Apariencia, editor, seguridad y copias de seguridad",
                        icono = { IconoEnCuadro(Icons.Rounded.Settings, ColorAjustes) },
                        final = FinalCelda.Chevron,
                        separador = false,
                        alPulsar = { nav.navigate(Ajustes) }
                    )
                }
            }
        }
    }
}
