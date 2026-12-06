package pe.redactcode.aplicacion

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import pe.redactcode.aplicacion.base.diseno.ColoresIcono
import pe.redactcode.aplicacion.funcionalidades.ajustes.SeccionAjustes

class ColoresIconoTest {

    private fun contraste(a: Color, b: Color): Double {
        val la = a.luminance().toDouble()
        val lb = b.luminance().toDouble()
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }

    @Test
    fun hayNueveColoresDeIcono() {
        assertEquals(9, ColoresIcono.todos.size)
        assertEquals(9, ColoresIcono.todos.toSet().size)
    }

    @Test
    fun blancoSobreCadaColorDeIconoCumpleAA() {
        ColoresIcono.todos.forEach { fondo ->
            val ratio = contraste(Color.White, fondo)
            assertTrue("Contraste insuficiente blanco sobre $fondo: $ratio", ratio >= 4.5)
        }
    }

    @Test
    fun cadaSeccionDeAjustesUsaUnColorDeIcono() {
        SeccionAjustes.entries.forEach { seccion ->
            assertTrue(
                "${seccion.name} usa un color fuera de ColoresIcono",
                seccion.color in ColoresIcono.todos
            )
        }
    }
}
