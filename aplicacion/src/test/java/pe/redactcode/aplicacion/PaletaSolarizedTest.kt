package pe.redactcode.aplicacion

import android.app.Application
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import pe.redactcode.aplicacion.base.diseno.PaletaRedact
import pe.redactcode.aplicacion.base.diseno.TemaRedact
import pe.redactcode.aplicacion.base.diseno.componentes.Interruptor
import pe.redactcode.aplicacion.base.diseno.componentes.InterruptorRedact

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PaletaSolarizedTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun paletaClaraUsaLosValoresSolarized() {
        assertEquals(Color(0xFFFDF6E3), PaletaRedact.Claro.fondo)
        assertEquals(Color(0xFF073642), PaletaRedact.Claro.texto)
    }

    @Test
    fun paletaOscuraConservaSusValores() {
        assertEquals(Color(0xFF05070B), PaletaRedact.Oscuro.fondo)
        assertEquals(Color(0xFF4DA3FF), PaletaRedact.Oscuro.acento)
    }

    @Test
    fun interruptorMide62Por28ConPerillaCapsula() {
        assertEquals(62.dp, InterruptorRedact.ancho)
        assertEquals(28.dp, InterruptorRedact.alto)
        assertEquals(38.dp, InterruptorRedact.anchoPerilla)
        assertEquals(24.dp, InterruptorRedact.altoPerilla)
        assertEquals(2.dp, InterruptorRedact.margen)
        compose.setContent {
            TemaRedact(oscuro = false, animaciones = false) {
                Interruptor(marcado = false, alCambiar = {}, modifier = Modifier.testTag("interruptor"))
            }
        }
        compose.onNodeWithTag("interruptor")
            .assertWidthIsEqualTo(62.dp)
            .assertHeightIsAtLeast(48.dp)
    }
}
