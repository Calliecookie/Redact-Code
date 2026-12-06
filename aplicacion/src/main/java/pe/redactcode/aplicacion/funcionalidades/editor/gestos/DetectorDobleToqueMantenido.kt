package pe.redactcode.aplicacion.funcionalidades.editor.gestos

import kotlin.math.hypot

class DetectorDobleToqueMantenido(
    var umbralMantenerMs: Long = UMBRAL_MANTENER_PREDETERMINADO_MS,
    var ventanaDobleToqueMs: Long = VENTANA_DOBLE_TOQUE_MS,
    var toleranciaPx: Float = 24f,
    var distanciaDobleToquePx: Float = 120f
) {
    enum class Fase { REPOSO, PRIMER_TOQUE, ENTRE_TOQUES, SEGUNDA_PULSACION, TOMADO }

    var fase: Fase = Fase.REPOSO
        private set

    private var inicioX = 0f
    private var inicioY = 0f
    private var instanteBajada = 0L
    private var primerX = 0f
    private var primerY = 0f
    private var instanteSubida = 0L

    val enSegundaPulsacion: Boolean get() = fase == Fase.SEGUNDA_PULSACION || fase == Fase.TOMADO
    val tomado: Boolean get() = fase == Fase.TOMADO

    fun alBajar(x: Float, y: Float, instante: Long) {
        val esSegundo = fase == Fase.ENTRE_TOQUES &&
            instante - instanteSubida >= VENTANA_MINIMA_MS &&
            instante - instanteSubida <= ventanaDobleToqueMs &&
            hypot(x - primerX, y - primerY) <= distanciaDobleToquePx
        inicioX = x
        inicioY = y
        instanteBajada = instante
        fase = if (esSegundo) Fase.SEGUNDA_PULSACION else Fase.PRIMER_TOQUE
    }

    fun alMover(x: Float, y: Float): Boolean {
        return when (fase) {
            Fase.PRIMER_TOQUE, Fase.SEGUNDA_PULSACION -> {
                if (hypot(x - inicioX, y - inicioY) > toleranciaPx) fase = Fase.REPOSO
                false
            }
            Fase.TOMADO -> true
            else -> false
        }
    }

    fun alSubir(instante: Long): Boolean {
        val estabaTomado = fase == Fase.TOMADO
        fase = if (fase == Fase.PRIMER_TOQUE && instante - instanteBajada <= DURACION_MAXIMA_TOQUE_MS) {
            primerX = inicioX
            primerY = inicioY
            instanteSubida = instante
            Fase.ENTRE_TOQUES
        } else {
            Fase.REPOSO
        }
        return estabaTomado
    }

    fun alCancelar(): Boolean {
        val estabaTomado = fase == Fase.TOMADO
        fase = Fase.REPOSO
        return estabaTomado
    }

    fun milisegundosParaTomar(instante: Long): Long {
        if (fase != Fase.SEGUNDA_PULSACION) return -1L
        return (umbralMantenerMs - (instante - instanteBajada)).coerceAtLeast(0L)
    }

    fun comprobarTiempo(instante: Long): Boolean {
        if (fase != Fase.SEGUNDA_PULSACION) return false
        if (instante - instanteBajada < umbralMantenerMs) return false
        fase = Fase.TOMADO
        return true
    }

    companion object {
        const val UMBRAL_MANTENER_PREDETERMINADO_MS = 400L
        const val VENTANA_DOBLE_TOQUE_MS = 300L
        const val VENTANA_MINIMA_MS = 40L
        const val DURACION_MAXIMA_TOQUE_MS = 300L
    }
}
