package pe.redactcode.aplicacion

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import pe.redactcode.aplicacion.base.ControladorFrecuenciaPantalla
import pe.redactcode.aplicacion.base.ModoPantalla
import pe.redactcode.aplicacion.base.ProgramadorFrecuencia
import pe.redactcode.aplicacion.base.RETRASO_REPOSO_FRECUENCIA_MS
import pe.redactcode.aplicacion.base.descripcionFrecuenciaPantalla
import pe.redactcode.aplicacion.base.elegirModoPantalla
import pe.redactcode.aplicacion.base.frecuenciaMaximaHz
import pe.redactcode.aplicacion.base.preferencias.FrecuenciaPantalla
import pe.redactcode.aplicacion.base.preferencias.RepositorioPreferencias
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class FrecuenciaPantallaTest {
    private lateinit var contexto: Context
    private lateinit var repositorio: RepositorioPreferencias

    private val modo60 = ModoPantalla(id = 1, anchoPx = 1080, altoPx = 2400, frecuenciaHz = 60f)
    private val modo90 = ModoPantalla(id = 2, anchoPx = 1080, altoPx = 2400, frecuenciaHz = 90f)
    private val modo120 = ModoPantalla(id = 3, anchoPx = 1080, altoPx = 2400, frecuenciaHz = 120f)
    private val modoMayorResolucion = ModoPantalla(id = 4, anchoPx = 1440, altoPx = 3200, frecuenciaHz = 144f)

    @Before
    fun preparar() {
        contexto = ApplicationProvider.getApplicationContext()
        repositorio = RepositorioPreferencias(contexto)
        runBlocking { repositorio.restablecer() }
    }

    @Test
    fun eligeMayorFrecuenciaConMismaResolucionYDescartaResolucionMayor() {
        val modos = listOf(modo60, modo90, modo120, modoMayorResolucion)
        val elegidoMaxima = elegirModoPantalla(FrecuenciaPantalla.MAXIMA, modo60, modos)
        assertEquals(modo120, elegidoMaxima)

        val elegidoSesenta = elegirModoPantalla(FrecuenciaPantalla.SESENTA, modo120, modos)
        assertEquals(modo60, elegidoSesenta)

        val elegidoAhorro = elegirModoPantalla(FrecuenciaPantalla.AHORRO, modo60, modos)
        assertNull(elegidoAhorro)
    }

    @Test
    fun listaSoloSesentaHzEligeSesentaParaMaximaYSesentaYNadaParaAhorro() {
        val soloSesenta = listOf(modo60)
        assertEquals(modo60, elegirModoPantalla(FrecuenciaPantalla.MAXIMA, modo60, soloSesenta))
        assertEquals(modo60, elegirModoPantalla(FrecuenciaPantalla.SESENTA, modo60, soloSesenta))
        assertNull(elegirModoPantalla(FrecuenciaPantalla.AHORRO, modo60, soloSesenta))
    }

    @Test
    fun descripcionDePantallaUsaMismaResolucion() {
        val modos = listOf(modo60, modo90, modo120, modoMayorResolucion)
        val maxima = frecuenciaMaximaHz(modo60, modos)
        assertEquals(120, maxima)
        assertEquals("Esta pantalla llega a 120 Hz", descripcionFrecuenciaPantalla(maxima))

        val maximaSoloSesenta = frecuenciaMaximaHz(modo60, listOf(modo60))
        assertEquals(60, maximaSoloSesenta)
        assertEquals("Esta pantalla solo ofrece 60 Hz", descripcionFrecuenciaPantalla(maximaSoloSesenta))
    }

    @Test
    fun preferenciaFrecuenciaSeGuardaYSeLeePorSuNombre() = runBlocking {
        assertEquals(FrecuenciaPantalla.MAXIMA, repositorio.actuales().frecuenciaPantalla)
        assertEquals(listOf("MAXIMA", "SESENTA", "AHORRO"), FrecuenciaPantalla.entries.map { it.name })

        repositorio.frecuenciaPantalla(FrecuenciaPantalla.SESENTA)
        assertEquals(FrecuenciaPantalla.SESENTA, RepositorioPreferencias(contexto).actuales().frecuenciaPantalla)

        repositorio.frecuenciaPantalla(FrecuenciaPantalla.AHORRO)
        assertEquals(FrecuenciaPantalla.AHORRO, RepositorioPreferencias(contexto).actuales().frecuenciaPantalla)

        repositorio.frecuenciaPantalla(FrecuenciaPantalla.MAXIMA)
        assertEquals(FrecuenciaPantalla.MAXIMA, RepositorioPreferencias(contexto).actuales().frecuenciaPantalla)
    }

    @Test
    fun archivoFrecuenciaPantallaNoUsaDisenoClasicoNiMaterial3() {
        val archivo = File("src/main/java/pe/redactcode/aplicacion/base/FrecuenciaPantalla.kt").takeIf { it.exists() }
            ?: File("aplicacion/src/main/java/pe/redactcode/aplicacion/base/FrecuenciaPantalla.kt")
        val texto = archivo.readText()
        assertEquals(false, texto.contains("base.diseno.clasico"))
        assertEquals(false, texto.contains("androidx.compose.material3"))
    }

    private class ProgramadorFalso : ProgramadorFrecuencia {
        var ahoraMs: Long = 0L
        private var venceEnMs: Long? = null
        private var accionPendiente: (() -> Unit)? = null
        var cancelaciones: Int = 0
            private set

        val hayPendiente: Boolean
            get() = accionPendiente != null

        override fun programar(retrasoMs: Long, accion: () -> Unit) {
            if (accionPendiente != null) cancelaciones++
            venceEnMs = ahoraMs + retrasoMs
            accionPendiente = accion
        }

        override fun cancelar() {
            if (accionPendiente != null) {
                cancelaciones++
                venceEnMs = null
                accionPendiente = null
            }
        }

        fun avanzarMs(deltaMs: Long) {
            ahoraMs += deltaMs
            val vence = venceEnMs ?: return
            if (ahoraMs >= vence) {
                val ejecutar = accionPendiente
                venceEnMs = null
                accionPendiente = null
                ejecutar?.invoke()
            }
        }
    }

    @Test
    fun controladorEnMaximaPideAlTocarYSueltaALosDosSegundos() {
        val programador = ProgramadorFalso()
        val aplicadas = ArrayList<FrecuenciaPantalla>()
        val controlador = ControladorFrecuenciaPantalla(programador) { aplicadas.add(it) }

        controlador.actualizarFrecuencia(FrecuenciaPantalla.MAXIMA)
        assertTrue(controlador.modoAltoActivo)
        assertEquals(listOf(FrecuenciaPantalla.MAXIMA), aplicadas)
        assertTrue(programador.hayPendiente)

        programador.avanzarMs(RETRASO_REPOSO_FRECUENCIA_MS - 1L)
        assertTrue(controlador.modoAltoActivo)
        assertEquals(listOf(FrecuenciaPantalla.MAXIMA), aplicadas)

        programador.avanzarMs(1L)
        assertFalse(controlador.modoAltoActivo)
        assertEquals(listOf(FrecuenciaPantalla.MAXIMA, FrecuenciaPantalla.AHORRO), aplicadas)
        assertFalse(programador.hayPendiente)

        controlador.alTocar()
        assertTrue(controlador.modoAltoActivo)
        assertEquals(
            listOf(FrecuenciaPantalla.MAXIMA, FrecuenciaPantalla.AHORRO, FrecuenciaPantalla.MAXIMA),
            aplicadas
        )
        assertTrue(programador.hayPendiente)

        programador.avanzarMs(RETRASO_REPOSO_FRECUENCIA_MS)
        assertFalse(controlador.modoAltoActivo)
        assertEquals(
            listOf(
                FrecuenciaPantalla.MAXIMA,
                FrecuenciaPantalla.AHORRO,
                FrecuenciaPantalla.MAXIMA,
                FrecuenciaPantalla.AHORRO
            ),
            aplicadas
        )
    }

    @Test
    fun controladorEnMaximaReprogramaConCadaToqueSinSoltarAntesDeDosSegundos() {
        val programador = ProgramadorFalso()
        val aplicadas = ArrayList<FrecuenciaPantalla>()
        val controlador = ControladorFrecuenciaPantalla(programador) { aplicadas.add(it) }

        controlador.actualizarFrecuencia(FrecuenciaPantalla.MAXIMA)
        programador.avanzarMs(RETRASO_REPOSO_FRECUENCIA_MS)
        aplicadas.clear()

        controlador.alTocar()
        assertEquals(listOf(FrecuenciaPantalla.MAXIMA), aplicadas)

        programador.avanzarMs(1_500L)
        controlador.alTocar()
        assertEquals(1, aplicadas.size)
        assertTrue(controlador.modoAltoActivo)

        programador.avanzarMs(1_500L)
        assertTrue(controlador.modoAltoActivo)
        assertEquals(listOf(FrecuenciaPantalla.MAXIMA), aplicadas)

        programador.avanzarMs(500L)
        assertFalse(controlador.modoAltoActivo)
        assertEquals(listOf(FrecuenciaPantalla.MAXIMA, FrecuenciaPantalla.AHORRO), aplicadas)
    }

    @Test
    fun controladorEnSesentaYAhorroNoCambiaAlTocarNiProgramaTemporizador() {
        val programador = ProgramadorFalso()
        val aplicadas = ArrayList<FrecuenciaPantalla>()
        val controlador = ControladorFrecuenciaPantalla(programador) { aplicadas.add(it) }

        controlador.actualizarFrecuencia(FrecuenciaPantalla.SESENTA)
        assertFalse(controlador.modoAltoActivo)
        assertFalse(programador.hayPendiente)
        controlador.alTocar()
        assertFalse(programador.hayPendiente)
        assertEquals(listOf(FrecuenciaPantalla.SESENTA), aplicadas)

        controlador.actualizarFrecuencia(FrecuenciaPantalla.AHORRO)
        assertFalse(programador.hayPendiente)
        controlador.alTocar()
        assertFalse(programador.hayPendiente)
        assertEquals(listOf(FrecuenciaPantalla.SESENTA, FrecuenciaPantalla.AHORRO), aplicadas)
    }
}
