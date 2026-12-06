package pe.redactcode.aplicacion.base.diseno

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

@Immutable
data class ColoresEditor(
    val fondo: Color,
    val fondoNumeros: Color,
    val numeroLinea: Color,
    val lineaActual: Color,
    val texto: Color,
    val palabraClave: Color,
    val cadena: Color,
    val numero: Color,
    val comentario: Color,
    val funcion: Color,
    val tipo: Color,
    val operador: Color,
    val etiqueta: Color,
    val atributo: Color,
    val seleccion: Color,
    val cursor: Color,
    val error: Color,
    val advertencia: Color
)

val ColoresEditorOscuro = ColoresEditor(
    fondo = Color(0xFF0F131A),
    fondoNumeros = Color(0xFF0F131A),
    numeroLinea = Color(0xFF8794A6),
    lineaActual = Color(0xFF161C26),
    texto = Color(0xFFE6EDF3),
    palabraClave = Color(0xFFD2A8FF),
    cadena = Color(0xFFA5D6A7),
    numero = Color(0xFFFFB86C),
    comentario = Color(0xFF94A1B3),
    funcion = Color(0xFF79C0FF),
    tipo = Color(0xFF45E0C0),
    operador = Color(0xFFC9D1D9),
    etiqueta = Color(0xFF7EE787),
    atributo = Color(0xFFE5C07B),
    seleccion = Color(0xFF233B5C),
    cursor = Color(0xFF45E0C0),
    error = Color(0xFFFF7B72),
    advertencia = Color(0xFFE8B84A)
)

val ColoresEditorClaro = ColoresEditor(
    fondo = Color(0xFFFDF6E3),
    fondoNumeros = Color(0xFFFDF6E3),
    numeroLinea = Color(0xFF5F7378),
    lineaActual = Color(0xFFFFFCF2),
    texto = Color(0xFF073642),
    palabraClave = Color(0xFF5A6800),
    cadena = Color(0xFF1B7470),
    numero = Color(0xFFA33C11),
    comentario = Color(0xFF52666B),
    funcion = Color(0xFF1F6AA8),
    tipo = Color(0xFF7F5F00),
    operador = Color(0xFF3C5A62),
    etiqueta = Color(0xFF1B7470),
    atributo = Color(0xFF8E4A0C),
    seleccion = Color(0xFFDCE9EE),
    cursor = Color(0xFF1F6AA8),
    error = Color(0xFFB3241F),
    advertencia = Color(0xFF7F5F00)
)

fun coloresEditorPara(oscuro: Boolean, altoContraste: Boolean): ColoresEditor {
    val base = if (oscuro) ColoresEditorOscuro else ColoresEditorClaro
    if (!altoContraste) return base
    val texto = if (oscuro) Color(0xFFFFFFFF) else Color(0xFF000000)
    val tenue = if (oscuro) Color(0xFFC0CBD8) else Color(0xFF3B434C)
    return base.copy(texto = texto, comentario = tenue, numeroLinea = tenue, operador = texto)
}
