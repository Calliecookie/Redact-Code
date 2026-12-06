package pe.redactcode.aplicacion.funcionalidades.ajustes

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.OfflineBolt
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import pe.redactcode.aplicacion.base.diseno.ColoresIcono

enum class GrupoAjustes(val titulo: String) {
    APARIENCIA("Apariencia"),
    EDICION("Edición"),
    INTELIGENCIA("Inteligencia"),
    CUENTA_Y_DATOS("Cuenta y datos"),
    SISTEMA("Sistema")
}

enum class SeccionAjustes(
    val titulo: String,
    val descripcion: String,
    val icono: ImageVector,
    val grupo: GrupoAjustes,
    val color: Color
) {
    APARIENCIA("Apariencia", "Tema, colores y paneles", Icons.Rounded.Palette, GrupoAjustes.APARIENCIA, ColoresIcono.azul),
    TIPOGRAFIA("Tipografía", "Tamaños y fuente del código", Icons.Rounded.TextFields, GrupoAjustes.APARIENCIA, ColoresIcono.violeta),
    ACCESIBILIDAD("Accesibilidad", "Texto, contraste y toque", Icons.Rounded.AccessibilityNew, GrupoAjustes.APARIENCIA, ColoresIcono.cian),
    EDITOR("Editor", "Escritura, ayudas y validación", Icons.Rounded.Code, GrupoAjustes.EDICION, ColoresIcono.verde),
    TECLADO_GESTOS("Teclado y gestos", "Ocultar el teclado, arrastrar texto y cursor", Icons.Rounded.Keyboard, GrupoAjustes.EDICION, ColoresIcono.cian),
    LENGUAJES("Lenguajes", "Validación y motores", Icons.Rounded.Translate, GrupoAjustes.EDICION, ColoresIcono.amarillo),
    TERMINAL("Terminal", "Comandos y ejecución", Icons.Rounded.Terminal, GrupoAjustes.EDICION, ColoresIcono.gris),
    ARCHIVOS("Archivos", "Explorador, guardado y copias", Icons.Rounded.Folder, GrupoAjustes.EDICION, ColoresIcono.naranja),
    IA("Inteligencia artificial", "Mentor y proveedores", Icons.Rounded.Psychology, GrupoAjustes.INTELIGENCIA, ColoresIcono.violeta),
    REDACT_AI("Redact AI", "Asistente de código en el teléfono, sin internet", Icons.Rounded.OfflineBolt, GrupoAjustes.INTELIGENCIA, ColoresIcono.magenta),
    AGENTES("Agentes", "Agente de código y permisos", Icons.Rounded.SmartToy, GrupoAjustes.INTELIGENCIA, ColoresIcono.violeta),
    EXTENSIONES("Extensiones", "Fragmentos y temas instalados", Icons.Rounded.Extension, GrupoAjustes.INTELIGENCIA, ColoresIcono.cian),
    GENERAL("General", "Perfil y arranque", Icons.Rounded.Tune, GrupoAjustes.CUENTA_Y_DATOS, ColoresIcono.gris),
    GIT("Git y GitHub", "Autor, ramas y publicación", Icons.Rounded.AccountTree, GrupoAjustes.CUENTA_Y_DATOS, ColoresIcono.azul),
    NOTIFICACIONES("Notificaciones", "Recordatorios de repaso", Icons.Rounded.Notifications, GrupoAjustes.CUENTA_Y_DATOS, ColoresIcono.rojo),
    PRIVACIDAD("Privacidad y seguridad", "Bloqueo y datos", Icons.Rounded.Security, GrupoAjustes.CUENTA_Y_DATOS, ColoresIcono.azul),
    AVANZADO("Avanzado", "Restablecer y borrar", Icons.Rounded.Build, GrupoAjustes.SISTEMA, ColoresIcono.gris),
    ACERCA("Acerca de", "Versión y licencias", Icons.Rounded.Info, GrupoAjustes.SISTEMA, ColoresIcono.gris)
}
