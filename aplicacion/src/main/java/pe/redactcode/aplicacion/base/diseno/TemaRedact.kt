package pe.redactcode.aplicacion.base.diseno

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf

val LocalColoresRedact = staticCompositionLocalOf { PaletaRedact.Oscuro }
val LocalColoresCristalRedact = staticCompositionLocalOf { PaletaCristal.Oscuro }
val LocalTiposRedact = staticCompositionLocalOf { tiposRedact(1f) }
val LocalFormasRedact = staticCompositionLocalOf { FormasRedact() }
val LocalEspacioRedact = staticCompositionLocalOf { EspacioRedact() }
val LocalAnimacionesRedact = staticCompositionLocalOf { true }
val LocalObjetivosGrandesRedact = staticCompositionLocalOf { false }
val LocalCristalRedact = staticCompositionLocalOf { true }
val LocalLucesRedact = staticCompositionLocalOf { true }
val LocalAltoContrasteRedact = staticCompositionLocalOf { false }
val LocalVibracionRedact = staticCompositionLocalOf { true }

object Redact {
    val colores: ColoresRedact
        @Composable @ReadOnlyComposable get() = LocalColoresRedact.current

    val cristal: ColoresCristal
        @Composable @ReadOnlyComposable get() = LocalColoresCristalRedact.current

    val tipos: TiposRedact
        @Composable @ReadOnlyComposable get() = LocalTiposRedact.current

    val formas: FormasRedact
        @Composable @ReadOnlyComposable get() = LocalFormasRedact.current

    val espacio: EspacioRedact
        @Composable @ReadOnlyComposable get() = LocalEspacioRedact.current

    val animaciones: Boolean
        @Composable @ReadOnlyComposable get() = LocalAnimacionesRedact.current

    val objetivosGrandes: Boolean
        @Composable @ReadOnlyComposable get() = LocalObjetivosGrandesRedact.current

    val cristalActivo: Boolean
        @Composable @ReadOnlyComposable get() = LocalCristalRedact.current

    val lucesActivas: Boolean
        @Composable @ReadOnlyComposable get() = LocalLucesRedact.current

    val movimiento: MovimientoRedact
        @Composable @ReadOnlyComposable get() = LocalMovimientoRedact.current

    val vibracion: Boolean
        @Composable @ReadOnlyComposable get() = LocalVibracionRedact.current
}

@Composable
fun TemaRedact(
    oscuro: Boolean,
    escalaTexto: Float = 1f,
    altoContraste: Boolean = false,
    animaciones: Boolean = true,
    objetivosGrandes: Boolean = false,
    cristal: Boolean = true,
    luces: Boolean = true,
    reducirMovimiento: Boolean = false,
    vibracion: Boolean = true,
    contenido: @Composable () -> Unit
) {
    val colores = remember(oscuro, altoContraste) { PaletaRedact.para(oscuro, altoContraste) }
    val coloresCristal = remember(oscuro, altoContraste) { PaletaCristal.para(oscuro, altoContraste) }
    val tipos = remember(escalaTexto) { tiposRedact(escalaTexto) }
    val movimiento = rememberMovimientoRedact(animaciones, reducirMovimiento)
    CompositionLocalProvider(
        LocalColoresRedact provides colores,
        LocalColoresCristalRedact provides coloresCristal,
        LocalTiposRedact provides tipos,
        LocalFormasRedact provides FormasRedact(),
        LocalEspacioRedact provides EspacioRedact(),
        LocalAnimacionesRedact provides animaciones,
        LocalObjetivosGrandesRedact provides objetivosGrandes,
        LocalCristalRedact provides cristal,
        LocalLucesRedact provides luces,
        LocalAltoContrasteRedact provides altoContraste,
        LocalMovimientoRedact provides movimiento,
        LocalVibracionRedact provides vibracion,
        content = contenido
    )
}
