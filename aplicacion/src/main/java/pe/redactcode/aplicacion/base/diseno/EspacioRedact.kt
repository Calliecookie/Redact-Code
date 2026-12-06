package pe.redactcode.aplicacion.base.diseno

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
data class EspacioRedact(
    val cuatro: Dp = 4.dp,
    val ocho: Dp = 8.dp,
    val doce: Dp = 12.dp,
    val dieciseis: Dp = 16.dp,
    val veinte: Dp = 20.dp,
    val veinticuatro: Dp = 24.dp,
    val treintaYDos: Dp = 32.dp,
    val cuarentaYOcho: Dp = 48.dp,
    val margenPantalla: Dp = 16.dp,
    val margenTituloGrande: Dp = 20.dp
)
