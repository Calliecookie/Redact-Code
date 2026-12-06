package pe.redactcode.aplicacion.funcionalidades.editor.gestos

import android.content.Context
import android.view.MotionEvent
import android.widget.FrameLayout
import io.github.rosemoe.sora.widget.CodeEditor

class ContenedorGestosEditor(contexto: Context) : FrameLayout(contexto) {
    var controlador: ControladorGestosEditor? = null
        set(valor) {
            field?.enviarCancelacionAlEditor = {}
            field = valor
            valor?.enviarCancelacionAlEditor = { cancelacion -> super.dispatchTouchEvent(cancelacion) }
        }

    var alTocar: (Boolean) -> Unit = {}

    override fun dispatchTouchEvent(evento: MotionEvent): Boolean {
        when (evento.actionMasked) {
            MotionEvent.ACTION_DOWN -> alTocar(true)
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> alTocar(false)
        }
        val gestos = controlador
        if (gestos == null || !gestos.activado) return super.dispatchTouchEvent(evento)
        val editor = (0 until childCount).map { getChildAt(it) }.filterIsInstance<CodeEditor>().firstOrNull()
            ?: return super.dispatchTouchEvent(evento)
        if (gestos.procesar(evento, editor)) {
            if (gestos.detector.tomado) parent?.requestDisallowInterceptTouchEvent(true)
            return true
        }
        return super.dispatchTouchEvent(evento)
    }
}
