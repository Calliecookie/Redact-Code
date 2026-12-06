# Informe técnico final — Redact Code v3.0

## 1. Resumen ejecutivo

Redact Code v3.0 («Remasterización y optimización») es un entorno de desarrollo integrado y aprendizaje de programación para Android, desarrollado en Kotlin y Jetpack Compose. Sobre la base funcional de las entregas anteriores, la v3.0 reemplaza por completo la capa visual por el sistema de diseño propio **Cristal**, introduce una navegación adaptable en cinco pestañas, añade un tema claro inspirado en **Solarized Light**, incorpora gestos táctiles avanzados en el editor, integra un asistente local sin conexión a internet (**Redact AI** sobre `llama.cpp`), alinea su terminal nativa a páginas de 16 KB, optimiza la compilación con un perfil de arranque regenerado y separa los instaladores de publicación por arquitectura (`arm64-v8a` y `x86_64`).

**Estado verificado:** el proyecto compila en variantes `debug` y `release` (tanto universal como por arquitectura), supera 577 pruebas automatizadas en la JVM (`:nucleo` y `:aplicacion`), pasa `lintDebug` con 0 errores y 3 avisos menores, y supera 3/3 la prueba de humo automatizada sobre variante optimizada en emulador con conservación de datos al actualizar. Los detalles están en `RESULTADOS_DE_PRUEBAS.md` y `LIMITACIONES_CONOCIDAS.md`.

---

## 2. Tecnologías y versiones verificadas

| Área | Tecnología | Versión |
|---|---|---|
| Lenguaje | Kotlin (integrado de AGP 9) | `2.4.21` |
| Construcción | Gradle / Android Gradle Plugin / KSP | `9.9.1` / `9.5.2` / `2.3.13` |
| SDK Android | `compileSdk` / `targetSdk` / `minSdk` | `37` / `36` / `26` (Android 8.0+) |
| NDK / CMake | NDK / CMake (alineación 16 KB) | `28.2.13676358` / `3.31.6` |
| Interfaz | Jetpack Compose (BOM) + Sistema **Cristal** propio | `2026.09.00` (sin Material 3) |
| Arquitectura | MVVM, `StateFlow`, Kotlin Coroutines, Navigation Compose | `1.11.0` / `2.10.2` |
| Inyección | Dagger Hilt / AndroidX Hilt | `2.60.1` / `1.4.0` |
| Persistencia | Room (SQLite) / DataStore Preferences | `2.8.5` / `1.3.0` |
| Tareas y serialización | WorkManager / Kotlinx Serialization | `2.12.0` / `1.13.0` |
| Red | Retrofit / OkHttp | `3.0.0` / `5.5.1` |
| Editor | Sora Editor (`io.github.rosemoe:editor`) | `0.24.7` |
| Python | Chaquopy + CPython | `17.2.0` / Python `3.13` |
| JavaScript | Acorn (parser) · AndroidX `JavaScriptEngine` (V8 aislado) · Rhino (respaldo) | `8.19.0` · `1.1.1` · `1.9.2` |
| HTML y Web | jsoup · AndroidX WebKit (`WebViewAssetLoader`) | `1.24.1` · `1.18.0` |
| Terminal PTY | Termux `terminal-emulator` y `terminal-view` (`libtermux.so` 16 KB) | `0.118.1` |
| IA local (Redact AI) | `llamacpp-kotlin` (`io.github.ljcamargo`) + `llama.cpp` | `0.4.0` |
| IA externa opcional | SDK oficial `anthropic-java` / cliente compatible OpenAI | `3.8.0` |
| Seguridad | Android Keystore (AES-256-GCM), PBKDF2, AndroidX Biometric | `1.1.0` |
| Optimización y perfiles | ProfileInstaller · Macrobenchmark · Baseline Profile | `1.4.1` · `1.5.0` · `1.5.0` |
| Pruebas | JUnit 4 · Robolectric · Compose UI Test · MockWebServer | `4.13.2` · `4.17` |

---

## 3. Arquitectura y diseño visual

Véase `ARQUITECTURA_DEL_SISTEMA.md` para el mapa completo de paquetes y flujos. En síntesis:

- **Tres módulos Gradle:** `:nucleo` (Kotlin/JVM puro), `:aplicacion` (Android/Compose) y `:perfiles` (Macrobenchmark y Baseline Profile).
- **Sistema de diseño Cristal (`base/diseno`):** elimina la dependencia de Material 3 y unifica todas las pantallas bajo `TemaRedact`. Incluye desenfoque en tiempo real con `GraphicsLayer` y `BlurEffect` en Android 12+ (respaldo translúcido en versiones anteriores o dispositivos con poca RAM), luces de fondo ambientales, resortes de movimiento continuo (`MovimientoRedact`), formas continuas, vibración háptica y frecuencia de pantalla configurable.
- **Tema oscuro y tema claro Solarized:** paleta oscura (`#05070B`) y paleta clara cálida inspirada en **Solarized Light** (`#FDF6E3`, texto `#073642`, sintaxis y paleta ANSI adaptadas), ambas con variantes de alto contraste y verificadas con pruebas automáticas de contraste WCAG 2.2 AA (`TemaContrasteTest`, `PaletaSolarizedTest`, `PaletaAnsiSolarizedTest`).
- **Navegación adaptable:** cinco pestañas principales (**Inicio**, **Proyectos**, **Aprender**, **Práctica**, **Más**) con barra flotante tipo cápsula en teléfono y riel lateral desde `600 dp`, mediante rutas tipadas `@Serializable`.

---

## 4. Módulos funcionales implementados

| Módulo | Implementación en v3.0 |
|---|---|
| **Bienvenida y bloqueo** | Presentación de 4 diapositivas con animación de entrada de marca, perfil inicial local, PIN de 4–8 dígitos, biometría si está disponible y bloqueo progresivo tras 5 fallos persistente al reiniciar. |
| **Inicio** | Saludo, tarjeta de continuación del último archivo, accesos rápidos, racha diaria, minutos del día frente a objetivo, gráfico semanal, retos recomendados, repasos pendientes y proyectos recientes. |
| **Proyectos y explorador** | Plantillas (Python, Web, JS, Vacío), importación `.zip`, acciones CRUD en explorador, ordenamiento, comparación de archivos y eliminación integral (carpeta, entorno `pip`, puente y chat de Redact AI). |
| **Espacio de trabajo y editor** | Sora Editor 0.24.7 con pestañas independientes, resaltado propio para 5 lenguajes + texto, autocompletado, formateo (JSON/CSS/HTML), búsqueda/reemplazo global, paleta de comandos (`>`, `@`, `:`), comparación de diferencias (Myers) y barra de estado interactiva. |
| **Gestos del editor** | Teclado inteligente por inactividad con píldora **«Seguir escribiendo»**, arrastre táctil de texto con doble toque y mantener (alternancia Mover/Copiar y ajuste automático de sangría), barra de símbolos como *joystick* con extensión de selección a dos dedos, y barra flotante de **selección inteligente** por niveles. Configurables en **Ajustes › Teclado y gestos**. |
| **Validación y revisión** | Validación asíncrona (debounce 400 ms) con 83 explicaciones detalladas en español, correcciones automáticas verificadas y revisor heurístico de calidad y seguridad. |
| **Ejecución, terminal y depuración** | Python 3.13 (Chaquopy), JavaScript en V8 aislado o Rhino, vista previa web aislada en `WebView`, terminal PTY con hasta 8 sesiones y vista dividida, puente (`python`, `node`, `git`, `pip`, `npm`, `redact`) y depurador Python sobre `bdb` con `input()` interactivo. |
| **Redact AI (local)** | Importación segura de modelos `.gguf` (recomendado `Qwen2.5-Coder 1,5 B Instruct Q4_K_M`), gestión de RAM e inactividad (`GestorModeloLocal`), filtro de alcance de programación, ventana de 2 048 tokens con contador visual y `/compactar`, escritura directa en editor con deshacer, memoria persistente por proyecto y aviso «Puede equivocarse; verifícalo». |
| **Agentes externos y Antigravity** | Proveedores opcionales Claude (Anthropic) y compatible con OpenAI con consentimiento explícito, permisos granulares, revisión de diferencias por bloques, propuesta de comandos con clasificación de riesgo y acceso validado al panel web de Google Antigravity. |
| **Aprendizaje y práctica** | 8 proyectos guiados verificables, 29 retos en Python/JS con pruebas visibles/ocultas e importación JSON, mentor adaptativo, biblioteca de fragmentos SM-2 y estadísticas reales de progreso. |
| **GitHub y control local** | Repositorio local en `.redact/`, sincronización de tres vías (`Traer`/`Publicar`), clonación por *zipball* y publicación por archivo con verificación SHA. |
| **Extensiones y ajustes** | Extensiones declarativas (`.json`, `.vsix`, Open VSX) limitadas a fragmentos y temas; **18 secciones** de ajustes en 5 grupos con buscador y visor integrado de **Licencias de terceros**. |

---

## 5. Validación y formato de retos

| Lenguaje | Analizador | Alcance |
|---|---|---|
| Python | `compile()` de CPython 3.13 + `SyntaxWarning` | Parser oficial |
| JavaScript | Acorn 8.19 sobre V8 aislado o Rhino | Parser ECMAScript completo |
| HTML | jsoup + validación de cierres | Parser HTML5 |
| CSS | Analizador propio (CSS Syntax Level 3) | Parser propio con posiciones exactas |
| JSON | Analizador propio (RFC 8259) | Parser descendente recursivo |

El catálogo `explicaciones_errores.json` reúne **83 explicaciones** en español con causa probable, ejemplo incorrecto, ejemplo corregido y recomendación. El formato importable de retos `redactcode.retos` v1 valida estructura, unicidad, lenguaje, presencia de pruebas y firma de función inicial.

---

## 6. Base de datos, seguridad y licencias

- **Base de datos Room:** 12 entidades (`perfil`, `proyecto`, `archivo`, `fragmento_codigo`, `repaso`, `historial_repaso`, `reto`, `intento_reto`, `actividad_diaria`, `registro_error`, `perfil_aprendizaje`, `preferencia`), DAOs reactivos con `Flow` y esquemas exportados en `aplicacion/esquemas/`.
- **Seguridad y robustez de almacenamiento:**
  - `allowBackup="false"`, tráfico en texto plano bloqueado (salvo `localhost`, `127.0.0.1` y `10.0.2.2` para pruebas locales), credenciales cifradas con AES-256-GCM en Android Keystore y PIN derivado con PBKDF2-HMAC-SHA256 (60 000 iteraciones) y bloqueo progresivo persistente cifrado.
  - Protección contra *path traversal* y *zip-slip*, guardado atómico mediante archivo temporal y `Files.move` con `ATOMIC_MOVE` (con respaldo `REPLACE_EXISTING`), y limpieza completa de conversaciones locales, entornos `pip` y carpetas puente al eliminar un proyecto.
  - En cuanto a ejecución local, Python corre dentro del proceso de la aplicación (ver `LIMITACIONES_CONOCIDAS.md`, sección 3).
- **Licencias y R8:**
  - Redact Code es software propietario (`LICENSE`). Las dependencias conservan sus propias licencias documentadas en `NOTICE` y consultables dentro de la app en **Ajustes › Acerca de › Licencias de terceros** (`NOTICE`, Apache-2.0, MIT, LGPL-2.1, MPL-2.0, OFL-1.1, PSF).
  - `aplicacion/proguard-rules.pro` conserva las clases de Sora Editor (`io.github.rosemoe.**`), Rhino y `llamacpp-kotlin` para mantener intactos sus contratos y cumplimiento LGPL-2.1/MPL-2.0 sin afectar notablemente el tamaño de los `.dex`.

---

## 7. Decisiones técnicas relevantes de la v3.0

1. **Sistema Cristal propio sin Material 3:** elimina sobrecarga visual y dependencias rígidas de diseño, permitiendo desenfoque selectivo con respaldo en dispositivos antiguos y un control uniforme de contraste AA y movimiento.
2. **Motor `llama.cpp` desacoplado (`MotorLocal`):** mantiene el núcleo libre de dependencias nativas de IA y gestiona la memoria RAM con liberación automática por inactividad o presión del sistema.
3. **Arquitectura pura de gestos en `:nucleo/edicion`:** el movimiento/copia de texto, el ajuste de sangría y la jerarquía de selección inteligente residen en funciones puras sin Android, permitiendo probar todos los casos de borde en milisegundos dentro de la JVM.
4. **Alineación a 16 KB de `libtermux.so`:** compilación directa desde código fuente mediante NDK `28.2.13676358` y CMake `3.31.6` con `-Wl,-z,max-page-size=16384`.
5. **APK separados por ABI mediante `-PabiPublicacion`:** evita entregar bibliotecas nativas de `x86_64` en teléfonos `arm64-v8a`, reduciendo el APK de teléfonos a ~61,8 MB frente a ~90,8 MB del paquete combinado.
6. **Panel web de Google Antigravity:** como no existe una API o SDK público documentado para integrar proyectos externamente con Antigravity, se mantuvo el acceso validado al panel web en el navegador del teléfono. El dominio oficial no pudo consultarse durante la verificación automatizada, por lo que su prueba de extremo a extremo depende del equipo del usuario.

---

## 8. Pruebas, compilación y estado final

- **Pruebas JVM:** 577 pruebas automatizadas (108 en `:nucleo`, 469 en `:aplicacion`) sin fallos ni errores; `lintDebug` con 0 errores y 3 avisos menores.
- **Compilación y emulador:** `assembleDebug` y `assembleRelease` exitosos (`arm64-v8a`: 61 827 199 B; `x86_64`: 40 549 186 B; combinado: 90 833 778 B), perfil de arranque actualizado (`baseline.prof` 17 218 B) y prueba de humo 3/3 en emulador.
- **Estado:** lista para validación final directa en teléfono físico (`arm64-v8a`) antes de publicar la etiqueta `v3.0`.
