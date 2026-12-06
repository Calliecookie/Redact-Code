package pe.redactcode.aplicacion.funcionalidades.editor.gestos

import android.content.res.Configuration
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

fun hayTecladoFisico(
    keyboard: Int,
    hardKeyboardHidden: Int,
    mostrarTecladoEnPantallaConFisico: Boolean = false
): Boolean = !mostrarTecladoEnPantallaConFisico &&
    keyboard != Configuration.KEYBOARD_NOKEYS &&
    hardKeyboardHidden != Configuration.HARDKEYBOARDHIDDEN_YES

class TecladoInteligente(private val reloj: () -> Long = { System.currentTimeMillis() }) {
    var activo: Boolean = true
    var esperaSegundos: Int = ESPERA_PREDETERMINADA_SEGUNDOS
        set(valor) {
            field = valor.coerceIn(ESPERA_MINIMA_SEGUNDOS, ESPERA_MAXIMA_SEGUNDOS)
        }
    var tecladoFisico: Boolean = false
    var tecladoVisible: Boolean = false
    var autocompletadoAbierto: Boolean = false
    var textoEnComposicion: Boolean = false
    var dedoTocando: Boolean = false
    var busquedaConFoco: Boolean = false
    var arrastrandoTexto: Boolean = false

    var ocultoPorInactividad by mutableStateOf(false)
        private set
    var lineaOculta by mutableIntStateOf(0)
        private set

    private var ultimaActividad = reloj()
    private var tecladoVisibleAntes = false
    private var ignorando = 0

    val esperaMs: Long get() = esperaSegundos * 1000L

    val bloqueado: Boolean
        get() = autocompletadoAbierto || textoEnComposicion || dedoTocando || busquedaConFoco || arrastrandoTexto

    fun alCambiarTexto() {
        if (ignorando == 0) registrarActividad()
    }

    fun alMoverCursor() {
        if (ignorando == 0) registrarActividad()
    }

    fun registrarActividad() {
        ultimaActividad = reloj()
    }

    fun <T> sinContar(bloque: () -> T): T {
        ignorando++
        try {
            return bloque()
        } finally {
            ignorando--
        }
    }

    fun evaluar(): Boolean {
        val ahora = reloj()
        if (tecladoVisible && !tecladoVisibleAntes) ultimaActividad = ahora
        tecladoVisibleAntes = tecladoVisible
        if (tecladoVisible) ocultoPorInactividad = false
        if (!activo || tecladoFisico || !tecladoVisible) return false
        if (bloqueado) {
            ultimaActividad = ahora
            return false
        }
        return ahora - ultimaActividad >= esperaMs
    }

    fun alOcultarPorInactividad(linea: Int) {
        lineaOculta = linea
        ocultoPorInactividad = true
        tecladoVisibleAntes = false
    }

    fun alSeguirEscribiendo() {
        ocultoPorInactividad = false
        ultimaActividad = reloj()
    }

    companion object {
        const val ESPERA_PREDETERMINADA_SEGUNDOS = 8
        const val ESPERA_MINIMA_SEGUNDOS = 3
        const val ESPERA_MAXIMA_SEGUNDOS = 60
        const val PERIODO_COMPROBACION_MS = 500L
    }
}
