package pe.redactcode.aplicacion.funcionalidades.ajustes

import android.content.Context
import androidx.core.net.toUri
import pe.redactcode.nucleo.agentes.PanelAntigravity

fun abrirEnNavegador(contexto: Context, url: String, alError: (String) -> Unit) {
    PanelAntigravity.validar(url)?.let { alError(it); return }
    val intento = android.content.Intent(android.content.Intent.ACTION_VIEW, url.trim().toUri())
        .addCategory(android.content.Intent.CATEGORY_BROWSABLE)
        .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
    try { contexto.startActivity(intento) } catch (e: android.content.ActivityNotFoundException) { alError("No hay un navegador disponible para abrir el panel") }
}
