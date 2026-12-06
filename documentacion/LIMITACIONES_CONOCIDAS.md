# Limitaciones conocidas — Redact Code v3.0

Este documento detalla con transparencia lo que Redact Code v3.0 no hace, lo que depende de hardware o credenciales externas, los riesgos técnicos asumidos y las validaciones pendientes en dispositivo físico.

---

## 1. Estado de verificación en dispositivo

- La versión **v3.0** superó la compilación (`debug` y `release`), el análisis estático (`lintDebug`), todas las pruebas automatizadas en la JVM (JUnit, Robolectric y Compose UI Test), la regeneración del perfil de arranque, la instalación sobre una versión previa de desarrollo y la prueba de humo automatizada (3/3) en el emulador (`emulator-5554`).
- **Pendiente de comprobación directa en teléfono físico (`arm64-v8a`):**
  - Instalación del APK `arm64-v8a` sobre una instalación previa conservando un **PIN activo**.
  - Sensación táctil real y fluidez de escritura con los gestos nuevos (arrastre con doble toque y mantener, *joystick* de la barra de símbolos, selección inteligente y ocultamiento del teclado), así como el rendimiento de las animaciones y el desenfoque Cristal en dispositivos físicos variados.
  - Recorrido completo con **TalkBack** y tamaños extremos de fuente del sistema en todas las pantallas nuevas.
  - Inferencia real de **Redact AI** importando un archivo `.gguf` real (`Qwen2.5-Coder 1,5 B Instruct Q4_K_M`) en un teléfono físico (el emulador y las pruebas unitarias no empaquetan un modelo de > 1 GB).

---

## 2. Redact AI (asistente local)

- **Modelo externo obligatorio:** Redact Code no incluye modelos dentro del APK. El usuario debe descargar e importar un archivo `.gguf` compatible (recomendado: `Qwen2.5-Coder 1,5 B Instruct Q4_K_M`, ≈ 1,1 GB; el modelo de `0,5 B` solo resulta recomendable para completar código corto).
- **Requisitos de memoria:** antes de cargar el modelo, la aplicación exige memoria libre suficiente (tamaño del modelo + 512 MB de margen). En teléfonos con poca RAM o muchas aplicaciones abiertas, el sistema operativo puede impedir la carga o solicitar liberar memoria.
- **Límites de conversación y respuesta:** la ventana de contexto está fijada en **2 048 tokens** y cada respuesta local se limita a **320 tokens** (o **2 000 caracteres**). Al compactar (`/compactar` o de forma automática), los turnos antiguos se resumen de manera extractiva para conservar el contexto reciente.
- **Capacidades locales acotadas:** en modo local no genera propuestas multiarchivo con visor de diferencias ni propone comandos de terminal. La opción «Escribir el código directo en el archivo» inserta el bloque de código en el editor activo (reversible con Deshacer).
- **Filtro de alcance heurístico:** el rechazo de consultas ajenas a la programación usa palabras clave y marcadores de sintaxis; preguntas ambiguas sin términos técnicos ni archivo abierto pueden rechazarse, y preguntas con términos técnicos pueden pasar aunque mezclen otros temas.
- **Fiabilidad:** los modelos locales cuantizados pueden equivocarse, omitir casos límite o inventar identificadores; cada respuesta muestra el aviso **«Puede equivocarse; verifícalo»**.

---

## 3. Ejecución de código, terminal y aislamiento

- **Python se ejecuta dentro del proceso de la aplicación; no es un *sandbox* aislado.**
  - Tanto el código Python que ejecuta el usuario (botón ▶, Consola, Depuración o puente de terminal) como **cualquier comando aprobado en el agente que invoque Python a través del puente hacia Chaquopy** corren en el mismo proceso Android de Redact Code, por lo que **pueden acceder al puente Java de Chaquopy y leer o modificar archivos internos y datos de la aplicación** dentro de los permisos del proceso.
  - El límite de tiempo y la cancelación usan `sys.settrace`, por lo que no interrumpen de inmediato llamadas bloqueantes en código nativo C (por ejemplo, `time.sleep` largos o lecturas de red síncronas).
- **Terminal PTY y puente de comandos:**
  - La biblioteca nativa `libtermux.so` se compila con alineación a páginas de **16 KB** mediante CMake. El shell subyacente es `/system/bin/sh` de Android (no `bash`), sin aislamiento tipo contenedor sobre la carpeta del proyecto.
  - Android 10+ impide ejecutar binarios arbitrarios descargados en el almacenamiento de la app: no existen `gcc`, `clang` ni un binario nativo de Node.js. `python`, `node`, `git`, `pip`, `npm` y `redact` son funciones puente que delegan en los motores integrados mediante archivos en `filesDir/terminal/puente/<proyecto>`.
  - `python archivo.py` dentro de la terminal PTY no recibe entrada estándar interactiva (`input()` recibe fin de archivo); para programas interactivos debe usarse la pestaña **Depuración**.
  - El comportamiento de `PS1` asume `mksh` (el shell estándar de Android) y `Ctrl+C` en comandos puente depende de que el shell ejecute la trampa `INT`.
  - Las sesiones de terminal permanecen vivas mientras vive el proceso (hasta 8 por proyecto) y pueden ser cerradas en segundo plano por políticas agresivas de batería del fabricante.
- **JavaScript y vista previa web:**
  - Con `JavaScriptSandbox` disponible en el sistema, el código JavaScript corre en un proceso V8 aislado sin acceso a la app. En dispositivos sin soporte, el respaldo **Rhino** corre en el mismo proceso con objetos seguros y sin soporte completo para sintaxis moderna (`class`, `async/await`, `for…of` con `const`).
  - `node` dentro del puente ejecuta únicamente el motor JavaScript integrado (no Node.js real: no resuelve `require` ni módulos de `node_modules`). Los paquetes instalados con `npm install` sirven para ser importados desde la vista previa web (`WebView`).
  - La vista previa `WebView` sirve exclusivamente la carpeta del proyecto desde `WebViewAssetLoader`, bloquea acceso a `file://`/`content://` y enlaces externos, aunque el JavaScript de la página sí puede hacer peticiones de red si el dispositivo tiene conexión.
- **Depuración Python:**
  - Opera sobre un único archivo activo (`<redact>`) usando `bdb`; no muestra íconos de punto de interrupción en el margen del editor Sora y los puntos de interrupción no se reubican al editar líneas ni persisten al cambiar de proyecto.
  - Redirige la salida estándar global mientras dura la sesión de depuración (no debe usarse la consola interactiva de Python simultáneamente). No hay depuración paso a paso de JavaScript ni de `WebView`.

---

## 4. Editor, gestos y validadores

- **Multicursor y pliegues de código:** no implementados.
- **Formateo de código:** JSON (RFC 8259), CSS y HTML (jsoup) aplican reformateo estructural; Python, JavaScript y texto plano solo normalizan espacios finales, tabulaciones iniciales y salto final (no equivalen a Black o Prettier).
- **Navegación de código:** la extracción de símbolos, «Ir a definición» y «Buscar referencias» se basan en análisis léxico y por líneas, no en un servidor de lenguaje (LSP).
- **Autocompletado:** palabras clave, identificadores del documento y fragmentos estáticos (los marcadores `${1}` colocan el cursor en el primer marcador, sin salto con `Tab` entre múltiples marcadores).
- **Validadores:** informan el primer error de sintaxis (CPython y Acorn); jsoup corrige automáticamente ciertas etiquetas HTML5 reportando advertencias; el analizador CSS no valida todos los valores de propiedades ni reglas recientes. El revisor de calidad es heurístico y puede producir falsos positivos.
- **Límites de archivo:** los archivos de más de 2 MB no se abren en el editor y los archivos binarios no son editables.

---

## 5. Control de código local, GitHub, `pip` y `npm`

- **Control de versiones local (`.redact/`):** sistema propio con hashes de blob compatibles con Git, pero incompatible con repositorios `.git` de escritorio. No hay `merge` entre ramas, `rebase`, `stash`, etiquetas ni versionado de carpetas vacías o archivos > 5 MB.
- **GitHub:** autenticación por *token* personal (sin OAuth). La clonación por *zipball* omite archivos > 10 MB y tiene límite de 300 MB descomprimidos / 20 000 archivos (sin submódulos ni Git LFS). Al **Traer**, si un archivo cambió en ambos lados se informa el conflicto sin aplicar cambios (sin asistente gráfico de fusión). La integración de red se verificó contra servidores simulados (`MockWebServer`) y no contra GitHub en producción desde las pruebas automatizadas.
- **`pip` y `npm`:** `pip` instala únicamente ruedas `py3-none-any` de PyPI (límite de 50 MB, 15 niveles, 60 paquetes; rechaza código nativo). `npm` descarga paquetes del registro público a `node_modules` sin ejecutar scripts de instalación (30 MB por paquete, 100 paquetes, 12 niveles; detiene ante conflictos). Ambos verificaron su lógica contra registros HTTP simulados.

---

## 6. Agentes externos, extensiones y panel de Antigravity

- **Proveedores externos (Anthropic / compatible con OpenAI):** requieren consentimiento explícito y clave del usuario; envían el código del proyecto incluido en el contexto (hasta el límite configurado) a terceros. La integración se verificó contra servidores simulados y compilación con el SDK oficial, sin ejecución contra cuentas reales de pago en el banco de pruebas.
- **Comandos propuestos por el agente:** el clasificador de riesgo bloquea patrones destructivos conocidos, pero al ser heurístico no sustituye la revisión humana antes de pulsar **Ejecutar**. Los secretos se censuran por patrones en el registro `registro_ejecuciones.jsonl`.
- **Extensiones:** modelo estrictamente declarativo (solo **fragmentos y temas**); el código JavaScript, servidores de lenguaje o gramáticas TextMate de un `.vsix` se ignoran explícitamente. Las consultas a Open VSX se validaron frente a un servidor simulado.
- **Panel web de Google Antigravity:** Redact Code abre una URL `https://` validada (`antigravity.google` / `antigravity.google.com`) en el navegador externo del teléfono, pero no intercambia proyectos ni dispone de API pública documentada para control programático. El dominio oficial no pudo consultarse durante la verificación automatizada, por lo que la conexión de extremo a extremo depende del equipo anfitrión del usuario y su cuenta de Google.

---

## 7. Seguridad, copias de seguridad y privacidad

- No existe recuperación de PIN si se olvida (requiere borrar los datos de la app desde Ajustes de Android).
- `allowBackup` está desactivado en el manifiesto. Las copias de seguridad manuales (`.zip`) **no están cifradas** y excluyen carpetas ocultas (como `.redact/`), extensiones instaladas y modelos `.gguf` importados.
- Las pantallas con PIN no aplican `FLAG_SECURE` en esta versión y el bloqueo por reentrada usa la hora del sistema.

---

## 8. Rendimiento y plataforma

- **Mediciones en emulador:** las pruebas de Macrobenchmark (`MedicionArranque`, `MedicionEscritura`, `MedicionTeclado`, `MedicionNavegacion`) se ejecutaron sobre la variante optimizada en el emulador (`emulator-5554`), que presenta alta variabilidad entre corridas según la carga del equipo anfitrión; la fluidez definitiva se verifica directamente en teléfono físico.
- **Compatibilidad de 64 bits:** solo `arm64-v8a` y `x86_64` (Android 8.0 / API 26 en adelante). No existe soporte para `armeabi-v7a` ni `x86` de 32 bits.
- **Tamaño de los APK:** debido al intérprete CPython 3.13, `llama.cpp`, Termux y Sora Editor, el APK compilado para `arm64-v8a` pesa ~61,8 MB (`x86_64` ~40,5 MB; paquete con ambas ABI ~90,8 MB).

---

## 9. Licencias

Redact Code es software propietario (`LICENSE`). Los componentes de terceros conservan sus propias licencias, reunidas en `NOTICE` y consultables dentro de la aplicación en **Ajustes › Acerca de › Licencias de terceros**.

En particular, **Sora Editor** se distribuye bajo **LGPL-2.1**: las reglas de R8 conservan sus clases y los textos completos de la licencia se incluyen en el APK; cualquier distribución comercial o en tienda requiere una revisión legal específica del cumplimiento de la LGPL-2.1 para software propietario.
