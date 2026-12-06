# Redact Code

**Programa, aprende y crea desde cualquier lugar.**

Redact Code es un entorno de desarrollo y aprendizaje de programación para Android, escrito en Kotlin y Jetpack Compose. Combina un editor de código táctil con gestos avanzados, validación real en cinco lenguajes con explicaciones en español, ejecución local de Python y JavaScript, terminal interactiva con depurador, aprendizaje guiado y un asistente de programación integrado que funciona sin conexión a internet.

## Capturas

| Inicio | Editor y gestos | Redact AI |
|---|---|---|
| ![Inicio](documentacion/capturas/inicio.png) | ![Editor](documentacion/capturas/editor.png) | ![Redact AI](documentacion/capturas/redact_ai.png) |

| Terminal y depuración | Tema claro | Ajustes |
|---|---|---|
| ![Terminal y depuración](documentacion/capturas/terminal.png) | ![Tema claro](documentacion/capturas/tema_claro.png) | ![Ajustes](documentacion/capturas/ajustes.png) |

## Funciones principales (v3.0)

- **Diseño Cristal y navegación renovada:** superficies translúcidas con desenfoque nativo en Android 12+, luces de fondo, movimiento continuo, barra flotante inferior en teléfonos y riel lateral en pantallas anchas para **Inicio**, **Proyectos**, **Aprender**, **Práctica** y **Más**.
- **Tema oscuro y tema claro Solarized:** paleta oscura de alto contraste y tema claro inspirado en Solarized Light, además de modo automático, modo de alto contraste y paleta renovada de íconos.
- **Editor de código rápido con gestos:** resaltado léxico, autocompletado, cierre automático, búsqueda y reemplazo global, formateo (JSON, CSS y HTML), barra de símbolos configurable como *joystick* para mover el cursor y extender la selección, arrastre de texto con doble toque y mantener, selección inteligente por niveles y teclado que se oculta automáticamente con el botón **«Seguir escribiendo»**.
- **Validación en vivo y revisión de calidad:** analizadores reales para Python, JavaScript (Acorn), HTML5 (jsoup), CSS y JSON con 83 explicaciones detalladas en español, correcciones automáticas y revisión heurística.
- **Ejecución, terminal PTY y depuración:** CPython 3.13 integrado (Chaquopy), JavaScript en V8 aislado (`JavaScriptSandbox`) o Rhino, vista previa web en `WebView`, terminal con sesiones divididas, comandos integrados (`python`, `node`, `git`, `pip`, `npm`, `redact`) y depurador de Python con puntos de interrupción, pasos y evaluación de expresiones.
- **Redact AI (sin internet):** asistente de código que se ejecuta íntegramente en el teléfono mediante `llama.cpp` con modelos `.gguf` importados localmente, filtro de alcance para programación, memoria persistente por proyecto, indicador de contexto con compactación (`/compactar`) y escritura directa en el archivo abierto con opción de deshacer.
- **Aprendizaje y práctica:** 8 proyectos guiados con verificación automática, 29 retos en Python y JavaScript, importación de retos en JSON, mentor adaptativo, biblioteca de fragmentos con repaso espaciado SM-2 y estadísticas reales de progreso.
- **GitHub, extensiones y seguridad:** control de versiones local, importación de ZIP, clonación, sincronización y publicación en GitHub, extensiones declarativas de fragmentos y temas desde archivos `.vsix` o Open VSX, bloqueo con PIN y biometría, cifrado con Android Keystore y copias de seguridad en `.zip`.

## Requisitos

- **Sistema operativo:** Android 8.0 (API 26) o superior.
- **Arquitectura:** procesador de **64 bits** (`arm64-v8a` en teléfonos actuales o `x86_64` en emuladores). No es compatible con dispositivos de 32 bits (`armeabi-v7a`).
- **Memoria recomendada para Redact AI:** el modelo recomendado (`Qwen2.5-Coder 1,5 B Instruct Q4_K_M`, ≈ 1,1 GB) requiere espacio de almacenamiento suficiente y memoria RAM libre para cargarse en el dispositivo.

## Instalación del APK según tu teléfono

Para reducir el tamaño de descarga, Redact Code compila instaladores optimizados por arquitectura:

1. **Teléfonos y tabletas Android actuales (`arm64-v8a`):** instala el APK compilado para `arm64-v8a`.
2. **Emuladores en PC de 64 bits (`x86_64`):** instala el APK compilado para `x86_64`.
3. **Compilación desde Android Studio:** abre esta carpeta con **File › Open**, conecta tu dispositivo por USB con la depuración activada, selecciona la configuración `aplicacion` y pulsa **Run**.

Si dudas de la arquitectura de tu teléfono, puedes consultarla en **Ajustes › Acerca del dispositivo** o con `adb shell getprop ro.product.cpu.abi` (la gran mayoría de teléfonos Android modernos usan `arm64-v8a`).

## Documentación

- [Manual de usuario](documentacion/MANUAL_DE_USUARIO.md)
- [Arquitectura del sistema](documentacion/ARQUITECTURA_DEL_SISTEMA.md)
- [Guía de compilación](documentacion/GUIA_DE_COMPILACION.md)
- [Historial de versiones](documentacion/HISTORIAL_DE_VERSIONES.md)
- [Limitaciones conocidas](documentacion/LIMITACIONES_CONOCIDAS.md)
- [Resultados de pruebas](documentacion/RESULTADOS_DE_PRUEBAS.md)
- [Informe técnico final](documentacion/INFORME_TECNICO_FINAL.md)

## Licencia

Copyright (c) 2026 Calliecookie. Todos los derechos reservados. Ver [LICENSE](LICENSE).

Los componentes de terceros conservan sus propias licencias: ver [NOTICE](NOTICE).
