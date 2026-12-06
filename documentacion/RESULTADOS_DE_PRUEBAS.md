# Resultados de pruebas — Redact Code v3.0

Este documento recoge los resultados reales de las pruebas automatizadas en la JVM, el análisis estático, los tamaños de compilación por arquitectura y las verificaciones en emulador de la versión **v3.0**.

---

## 1. Resumen de verificación automatizada (v3.0)

| Verificación | Resultado real | Notas |
|---|---|---|
| **`:nucleo:test` (JUnit 4, JVM)** | **108 pruebas totales · 0 fallos · 0 errores** | En Windows, 101 ejecutadas y 7 omitidas en `PuenteTest` (requieren `/bin/sh` POSIX); en Linux CI corren las **108/108**. |
| **`:aplicacion:testDebugUnitTest` (Robolectric + Compose UI Test)** | **469 pruebas · 0 fallos · 0 errores · 0 omitidas** | Ejecución completa en JVM sin dispositivo. |
| **Total pruebas automatizadas JVM** | **577 pruebas** | 14 suites en `:nucleo` + 56 suites en `:aplicacion`. |
| **`:aplicacion:lintDebug`** | **0 errores · 3 avisos** | 1 `OldTargetApi` (`targetSdk = 36`) y 2 `UseKtx` en `AlmacenModeloLocal.kt` (no bloqueantes). |
| **`:aplicacion:assembleDebug` y `assembleRelease`** | **Superadas** | Compilación universal y filtrada por ABI (`arm64-v8a` y `x86_64`). |

---

## 2. Desglose de suites por módulo

### 2.1 Módulo `:nucleo` (14 suites · 108 pruebas)

| Suite | Pruebas | Cobertura principal |
|---|---|---|
| `ValidadoresTest` | 14 | Catálogo de 83 explicaciones, JSON (RFC 8259), CSS, HTML5 (jsoup), JavaScript moderno (Acorn/Rhino) y rendimiento. |
| `RetosYProyectosTest` | 10 | 29 retos, soluciones de referencia JS, evaluación parcial/errores, importación JSON y los 8 proyectos guiados. |
| `RevisionMentorAprendizajeTest` | 14 | Revisor heurístico, mentor determinista, correcciones automáticas, SM-2, rachas y cliente GitHub simulado. |
| `ArrastreTextoTest` | 14 | Cálculo puro de movimiento/copia de texto, límites, cancelación y reajuste de sangría multilínea. |
| `IntegracionesTest` | 9 | `.vsix`, Open VSX simulado, clonación/publicación/sincronización GitHub simulada, agente y validación de URL del panel de Antigravity. |
| `IdeNucleoTest` | 7 | Diferencias de Myers, control de versiones local `.redact/`, búsqueda global, coincidencia difusa, formateadores y terminal local. |
| `PipYGitTest` | 7 | Versionado PEP 440, `pip` contra servidor simulado y comandos `git` locales/remotos. |
| `PuenteTest` | 7 | Script de puente, validación de directorio del proyecto y cancelación (omitidas en Windows por falta de `/bin/sh`; pasan en Linux). |
| `SeleccionInteligenteTest` | 7 | Cadena de selección por niveles en Python, JS, HTML, CSS y JSON (`Palabra` → `Paréntesis` → `Línea` → `Bloque` → `Función` → `Archivo`). |
| `AgenteComandosTest` | 5 | Propuesta de comandos del agente, validación de riesgo y registro de ejecuciones. |
| `DepuracionTest` | 4 | Reductor de estado de sesión de depuración y gestión de puntos de interrupción. |
| `NpmTest` | 4 | Resolución semver, dependencias, integridad, rutas seguras y nombres de paquetes npm. |
| `SeguridadComandosTest` | 4 | Clasificador heurístico de riesgo de comandos y censura de secretos. |
| `AnalizadorEstructuraTest` | 2 | Extracción de símbolos estructurales y alcance. |

### 2.2 Módulo `:aplicacion` (56 suites · 469 pruebas)

| Área cubierta | Suites destacadas | Pruebas |
|---|---|---|
| **Sistema Cristal, paletas y movimiento** | `MovimientoRedactTest` (31), `ControlesRedactTest` (33), `EstructuraRedactTest` (19), `ComponentesCristalTest` (8), `MaterialCristalTest` (8), `FormaContinuaTest` (5), `TiposRedactTest` (5), `IdentidadVisualTest` (4), `ColoresIconoTest` (3), `PaletaSolarizedTest` (3), `PaletaAnsiSolarizedTest` (2), `TemaContrasteTest` (2), `VerificacionTemaPrincipalTest` (2), `ContrasteRedactTest` (1), `BotonPrincipalTest` (1), `FocoControlesRedactTest` (1), `BordesYRellenosTest` (3), `DetallesVisualesTest` (3), `FrecuenciaPantallaTest` (8) | 142 |
| **Gestos del editor y teclado inteligente** | `GestosEditorTest` (18), `TecladoInteligenteLogicaTest` (18), `ArrastrarTextoTest` (10), `JoystickSeleccionTest` (9), `AccesibilidadGestosTest` (6), `TecladoInteligenteInterfazTest` (5), `EditorRecomposicionTest` (2) | 68 |
| **Pantallas principales y navegación** | `NavegacionTest` (14), `AprenderRedisenoTest` (10), `InicioRedisenoTest` (9), `ProyectosRedisenoTest` (9), `BienvenidaYBloqueoTest` (9), `MasRedisenoTest` (8), `PracticaRedisenoTest` (8), `ArranqueYAvisosTest` (6) | 73 |
| **Ajustes y apariencia** | `SeccionesAjustesParametrizadoTest` (18), `AjustesYExtensionesTest` (10), `PantallaAparienciaTest` (10), `AjustesRedisenoTest` (8) | 46 |
| **Espacio de trabajo, editor y explorador** | `ExploradorUnicoTest` (18), `PanelInferiorTest` (10), `PanelesLateralesTest` (9), `SalirSinGuardarTest` (9), `EditorYUiTest` (8), `EspacioBarrasTest` (8), `PanelesControlAgenteTest` (6) | 68 |
| **Redact AI y asistentes** | `RedactAIMemoriaTest` (11), `EscrituraDirectaTest` (8), `RedactAILocalTest` (7), `RedactAIPanelTest` (7), `AsistenteTest` (4) | 37 |
| **Terminal, depuración, datos y seguridad** | `BaseDatosYRepositoriosTest` (11), `TerminalProfesionalTest` (7), `TerminalDepuracionTest` (6), `PinSeguroTest` (6), `ImportacionZipTest` (3), `AccesibilidadBasicaTest` (2) | 35 |

---

## 3. Compilación optimizada y tamaños de APK

Medidos sobre la variante `release` (R8 activo, recursos reducidos y perfil de arranque `baseline-prof.txt` actualizado con `GeneradorPerfilArranque`):

| Artefacto | Tamaño | Detalle |
|---|---|---|
| APK `arm64-v8a` (`-PabiPublicacion=arm64-v8a`) | **61 827 199 B** (≈ 59,0 MiB) | Solo bibliotecas nativas de teléfonos de 64 bits (sin `lib/x86_64`). |
| APK `x86_64` (`-PabiPublicacion=x86_64`) | **40 549 186 B** (≈ 38,7 MiB) | Solo bibliotecas nativas de emuladores de 64 bits (sin `lib/arm64-v8a`). |
| APK universal (sin `-PabiPublicacion`) | **90 833 778 B** (≈ 86,6 MiB) | Incluye ambas ABI (`arm64-v8a` y `x86_64`). |
| `baseline.prof` dentro del APK | **17 218 B** | Generado recorriendo bienvenida, inicio, editor y panel de Redact AI. |

---

## 4. Pruebas y mediciones en emulador (`emulator-5554`)

| Prueba | Resultado en emulador |
|---|---|
| **`PruebaHumoOptimizada` (`benchmarkRelease`)** | **3/3 ejecuciones superadas**. Incluye comprobación de conservación de perfil, proyecto y archivos al actualizar la v3.0 sobre una instalación previa, además de ejecución real de código Python en Chaquopy. |
| **`MedicionArranque` (Macrobenchmark con perfil)** | Ejecutada en el emulador sobre `benchmarkRelease` (**~609 ms** de arranque en frío con el perfil de arranque aplicado). |
| **`MedicionEscritura`, `MedicionTeclado`, `MedicionNavegacion`** | Ejecutadas en el emulador (`emulator-5554`) sobre `benchmarkRelease`. Dado el margen de variación propio de un emulador, la fluidez definitiva se verifica directamente en el dispositivo físico. |

---

## 5. Lo que queda pendiente de verificar en dispositivo físico

| Aspecto | Estado |
|---|---|
| **Instalación del APK `arm64-v8a` sobre versión previa con PIN activo** | Pendiente de comprobación directa en teléfono físico. |
| **Gestos táctiles reales en pantalla** | Lógica y componentes probados en 68 pruebas unitarias y de Compose; pendiente sensación táctil real en teléfono físico (arrastre de texto, *joystick* en barra de símbolos, selección inteligente y ocultamiento de teclado). |
| **Inferencia real de Redact AI con archivo `.gguf`** | Flujo completo de almacenamiento, contexto, compactación, escritura directa y gestor probado en 33 pruebas unitarias/Compose y motor nativo empaquetado; pendiente prueba de extremo a extremo con un modelo `.gguf` importado en un teléfono físico. |
| **TalkBack completo y fuentes extremas en dispositivo** | Semántica y contraste AA verificados automáticamente; pendiente recorrido de voz completo en teléfono. |
| **Servicios externos reales (GitHub, Open VSX, Anthropic/OpenAI y panel web de Antigravity)** | Probados contra servidores HTTP simulados; el dominio del panel web de Antigravity no pudo consultarse durante la verificación automatizada y requiere cuenta de Google y equipo anfitrión del usuario. |

---

## 6. Histórico breve de versiones anteriores

- **v2.5.1:** validada en emulador y en dispositivo físico Xiaomi Redmi Note 14 (terminal interactiva, huella, PIN, ícono y fluidez).
- **v2.5:** 83 pruebas `:nucleo`, 38 `:aplicacion`, 19 Python de escritorio, lint 0 errores.
- **v2.0:** 53 pruebas `:nucleo`, 29 `:aplicacion`, lint 0 errores.
- **v1.0:** 38 pruebas `:nucleo`, 15 `:aplicacion`, lint 0 errores.
