# Historial de versiones — Redact Code

## Política de versiones

| Tipo | Formato | Uso | Rama |
|---|---|---|---|
| Principal | `vX.0 - Titulo` | Nuevas capacidades, rediseños o cambios estructurales | Propia: `v2`, `v3`… |
| Incremental | `vX.Y - Titulo` | Mejoras funcionales o ampliaciones importantes | Propia cuando corresponda: `v2.1`, `v2.2`… |
| Parche | `vX.Y.Z - Titulo` | Correcciones, optimizaciones y ajustes pequeños | Dentro de la rama de desarrollo correspondiente; rama propia solo si se justifica |

- `main` conserva la v1.0. El proyecto avanza de forma continua desde la última versión.
- Cada versión publicada se etiqueta en el repositorio público (`v1.0`, `v2.0`, `v2.5.1`, `v3.0`…).
- Licencia: propietaria (`LICENSE`), con avisos de terceros en `NOTICE` y en **Ajustes › Acerca de**.
- `versionName` de Android usa el número de versión (`2.0`, `2.5.1`, `3.0`) y `versionCode` aumenta en cada entrega.

---

## Versiones

### v3.0 - Remasterización y optimización

- **Rama:** `v3` · **Etiqueta prevista:** `v3.0` · **versionName:** `3.0` · **versionCode:** `5` · **Fecha:** 2026-12-03
- **Estado:** compilación, pruebas automatizadas, perfil de arranque y verificación en emulador completados; lista para validación final en dispositivo físico.
- **Principales cambios:**
  - **Sistema de diseño Cristal y movimiento:** reemplazo completo de Material 3 por componentes propios (`TemaRedact`, `MaterialCristal`, `MovimientoRedact`, `FormaContinua`), desenfoque nativo en Android 12+ con respaldo translúcido, luces de fondo, háptica en controles y frecuencia de pantalla configurable.
  - **Tema claro Solarized y paleta de íconos:** tema claro cálido inspirado en Solarized Light (UI, sintaxis del editor y paleta ANSI clara), variantes de alto contraste y paleta renovada de íconos.
  - **Navegación y pantallas renovadas:** cinco pestañas principales (**Inicio**, **Proyectos**, **Aprender**, **Práctica**, **Más**) con cápsula flotante en teléfono y riel lateral desde `600 dp`; pantallas de Bienvenida, Bloqueo (PIN/biometría) y **Ajustes reorganizados en 18 secciones** en 5 grupos con buscador.
  - **Redact AI (asistente local sin internet):** integración nativa de `llama.cpp` (`llamacpp-kotlin` 0.4.0) para importar modelos `.gguf` (recomendado `Qwen2.5-Coder 1,5 B Instruct Q4_K_M`, ≈ 1,1 GB), filtro local de alcance, memoria persistente por proyecto, indicador de contexto con compactación automática y manual (`/compactar`), escritura directa en el archivo abierto con deshacer en un toque y aviso «Puede equivocarse; verifícalo».
  - **Editor más rápido y gestos táctiles:** teclado que se oculta por inactividad con píldora flotante **«Seguir escribiendo»** (sin ocultarse con teclado físico), arrastre de texto mediante doble toque y mantener (con alternancia Mover/Copiar al tocar con otro dedo y ajuste de sangría), barra de símbolos configurable como *joystick* para mover el cursor y extender la selección con dos dedos, y barra flotante de **selección inteligente** por niveles (`Palabra`, `Paréntesis`, `Línea`, `Bloque`, `Función`, `Archivo`). Todo configurable en **Ajustes › Teclado y gestos**.
  - **Compilación optimizada y APK por arquitectura:** compatibilidad de páginas de 16 KB en `libtermux.so`, perfil de arranque regenerado (`baseline-prof.txt`) incluyendo Inicio, editor y Redact AI, reglas R8 completas para Sora Editor y `llama.cpp`, y compilación separada por arquitectura (`-PabiPublicacion=arm64-v8a` para teléfonos y `-PabiPublicacion=x86_64` para emuladores).
  - **Seguridad, almacenamiento y licencias:** guardado atómico (`ATOMIC_MOVE`), limpieza completa de conversaciones locales, entornos `pip` y carpetas puente al eliminar proyectos, y visor integrado de **Licencias de terceros** en **Ajustes › Acerca de** (con `NOTICE`, Apache-2.0, MIT, LGPL-2.1, MPL-2.0, OFL-1.1 y PSF).

---

### v2.5.1 - Correcciones del diagnóstico de la v2.5

- **Rama:** `v2.5` (parche) · **Etiqueta:** `v2.5.1` · **versionName:** `2.5.1` · **versionCode:** `4`
- **Estado:** cerrada el 2026-11-16. Validada en el emulador y en dispositivo físico (Xiaomi Redmi Note 14).
- **Principales cambios:** estabilidad de la terminal con respaldo si la biblioteca nativa no carga; exigencia del PIN actual para quitarlo o cambiarlo y persistencia de la espera tras 5 fallos; arranque más rápido; avisos del depurador visibles; tráfico `http://` restringido a `localhost`, `127.0.0.1` y `10.0.2.2`; ícono adaptativo sin bordes negros; avisos de licencia de Termux; accesibilidad del depurador y botones; diálogo «Cambiar PIN».

---

### v2.5 - Terminal profesional, entornos de ejecución e identidad visual

- **Rama:** `v2.5` · **versionName:** `2.5` · **versionCode:** `3`
- **Estado:** implementada y verificada en JVM, Robolectric y CPython de escritorio (su versión corregida para dispositivo es la v2.5.1).
- **Principales cambios:** terminal interactiva con PTY real (Termux 0.118.1, hasta 8 sesiones por proyecto, división en dos paneles, teclas extra y paleta ANSI); puente de comandos `python`, `node`, `git`, `pip`, `npm` y `redact`; pestaña **Depuración** para Python con `input()` interactivo y `bdb`; comandos propuestos por el agente con clasificador de riesgo, aprobación explícita y censura de secretos; derivados del logotipo oficial y pantalla de inicio animada.

---

### v2.0 - Renovación integral del IDE

- **Rama:** `v2` · **Etiqueta:** `v2.0` · **versionName:** `2.0` · **versionCode:** `2`
- **Principales cambios:** espacio de trabajo completo (explorador, pestañas, búsqueda global, control de código local `.redact/`, agente de código, extensiones declarativas, panel inferior y paleta de comandos); temas claro y oscuro con contraste AA; ajustes en 16 secciones; terminal y consolas JavaScript/Python; importación ZIP, clonación y sincronización múltiple con GitHub; catálogo Open VSX; acceso al panel web de Google Antigravity; flujo de integración continua en GitHub Actions.

---

### v1.0 - Versión inicial

- **Rama:** `main` · **Etiqueta:** `v1.0` · **versionName:** `1.0.0` · **versionCode:** `1`
- **Principales cambios:** editor Sora con resaltado propio para cinco lenguajes, 83 explicaciones de errores en español, ejecución de Python (Chaquopy) y JavaScript (V8/Rhino), vista previa web, mentor adaptativo, 29 retos, 8 proyectos guiados, biblioteca de fragmentos con repaso SM-2, perfil de aprendizaje, publicación por archivo en GitHub, seguridad con Keystore/PIN/biometría y copias de seguridad en `.zip`.
