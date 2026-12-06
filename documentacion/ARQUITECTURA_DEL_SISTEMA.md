# Arquitectura del sistema — Redact Code v3.0

Este documento describe la arquitectura completa de Redact Code v3.0: estructura modular, capas, sistema de diseño Cristal, motor de IA local (Redact AI), flujo del editor con gestos táctiles, terminal, depuración y modelo de datos.

---

## 1. Módulos Gradle

El proyecto se organiza en tres módulos:

| Módulo | Tipo | Responsabilidad |
|---|---|---|
| `:nucleo` | Kotlin/JVM puro (sin dependencias de Android) | Dominio, validadores (JSON, CSS, HTML, JS vía Acorn/Rhino), revisor heurístico, mentor local, catálogo de retos y proyectos guiados, aprendizaje SM-2, cliente GitHub y sincronizador, control de versiones local (`.redact/`), búsqueda/diferencias/formateo/símbolos, extensiones declarativas, puente de terminal y seguridad de comandos, depuración y lógica pura de gestos de edición (`edicion`). |
| `:aplicacion` | Aplicación Android (`com.android.application`) | Interfaz Jetpack Compose con sistema de diseño **Cristal** propio (sin dependencia de Material 3), navegación tipada, base de datos Room, seguridad (Android Keystore, PIN, biometría), archivos privados, ejecución Python (Chaquopy), motores JavaScript (`JavaScriptSandbox` / Rhino), WebView, terminal PTY (Termux), motor local **Redact AI** (`llamacpp-kotlin` / `llama.cpp`), WorkManager e inyección de dependencias (Hilt). |
| `:perfiles` | Pruebas y perfiles (`com.android.test`) | Generador de perfil de arranque (`GeneradorPerfilArranque`) y pruebas de rendimiento Macrobenchmark (`MedicionArranque`, `MedicionEscritura`, `MedicionTeclado`, `MedicionNavegacion`, `PruebaHumoOptimizada`). |

La separación entre `:nucleo` y `:aplicacion` permite probar la lógica pura en JUnit en segundos y mantener desacoplado el dominio de las API de Android.

---

## 2. Estructura de paquetes

### 2.1 Módulo `:nucleo` (`pe.redactcode.nucleo`)

| Paquete | Contenido principal |
|---|---|
| `modelo` | `Lenguaje`, `Diagnostico`, `ExplicacionError`, `ResultadoEjecucion`, `CategoriaConcepto`, `NivelExperiencia`. |
| `validacion` | `AnalizadorCss`, `ValidadorHtml` (jsoup), `ValidadorJson`, `CatalogoExplicaciones` (83 explicaciones en `catalogos/`). |
| `javascript` | `MotorJavaScript`, `MotorRhino`, `ServicioJavaScript` (sobre `acorn.js` y `analisis_redact.js`). |
| `revision` | `RevisionCodigo`: análisis estático heurístico y detección de código duplicado. |
| `mentor` | `Mentor`, `ExplicadorLineas`, `CorrectorAutomatico`, `CatalogoConceptos`, `MentorLocal`. |
| `retos` | `Retos`, `CatalogoRetos`, `ComparadorValores`, `InterpreteArnes`. |
| `proyectos` | `ProyectosGuiados` (8 proyectos guiados con verificadores reales). |
| `aprendizaje` | `AlgoritmoSm2`, `CalculadoraRacha`, `AnalizadorAprendizaje`. |
| `edicion` | Lógica pura de gestos: `ArrastreTexto` (`calcularMovimiento`, `reajustarSangria`), `SeleccionInteligente` y `SeleccionInteligenteBloques` (`nivelesSeleccion`). |
| `ide` | `Diferencias` (Myers), `BusquedaGlobal`, `CoincidenciaDifusa`, `Formateador`, `Simbolos` (`ExtractorSimbolos`), `TerminalLocal`. |
| `control` | `ControlVersiones` (repositorio local `.redact/` con hashes de blob compatibles con Git). |
| `github` | `DatosGit`, `ClienteGitHub`, `SincronizadorGitHub`, `ExtractorZip`. |
| `agentes` | `AgenteCodigo`, `ProveedorCompatibleOpenAI`, `PanelAntigravity`. |
| `extensiones` | `LectorExtensiones` (`.json` y `.vsix`), `ClienteOpenVsx`, `FragmentosBase`. |
| `terminal` | `Puente` (`PuenteComandos`, `ServidorPuente`), `ComandoGit`, `InstaladorPip`, `Pep440`, `InstaladorNpm`, `SeguridadComandos` (`ClasificadorRiesgo`, `CensorSecretos`), `RegistroEjecuciones`. |
| `depuracion` | `SesionDepuracion` (`ReductorSesion`, `PuntosInterrupcion`). |

### 2.2 Módulo `:aplicacion` (`pe.redactcode.aplicacion`)

| Paquete | Contenido principal |
|---|---|
| `di` | `ModuloAplicacion` (Hilt). |
| `base` | `PerfilDispositivo`, `FrecuenciaPantalla`, `archivos/GestorArchivos`, `base_datos/` (Room: `Entidades`, `Daos`, `BaseDatosRedactCode`), `ejecucion/` (`PuentePython`, `MotoresJavaScript`), `preferencias/` (`ModoTema`, `RepositorioPreferencias`), `seguridad/` (`GestorPin`, `CifradorKeystore`, `AlmacenCredenciales`, `AutenticadorBiometrico`), `diseno/` (sistema **Cristal**). |
| `datos` | Repositorios (`Proyectos`, `Perfil`, `Actividad`, `Aprendizaje`, `Retos`, `Fragmentos`, `GitHub`, `Extensiones`), `ServicioCodigo`, `GestorCopiasSeguridad`, y `asistente/` (incluyendo `asistente/local/`). |
| `navegacion` | `Rutas` (objetos y clases `@Serializable`), `GrafoNavegacion`, `NavegacionPrincipal`, `PantallaMas`, `ArranqueViewModel`, `AppRedactCode` y `acceso/` (`AccesoViewModel`, `PantallaBloqueo`, `BloqueoViewModel`, `TecladoNumericoPin`). |
| `trabajos` | `RecordatoriosRepaso` (WorkManager + Hilt). |
| `funcionalidades` | Pantallas y ViewModels organizados por función: `bienvenida`, `inicio`, `proyectos`, `espacio` (`agente`, `busqueda`, `control`, `explorador`, `extensiones`, `inferior`, `paleta`), `editor` (`gestos`), `terminal`, `depuracion`, `practica`, `aprendizaje`, `mentor`, `fragmentos`, `github` y `ajustes` (`apariencia`, `secciones`). |

---

## 3. Patrón de presentación y navegación

- **MVVM con Hilt:** cada pantalla y panel dispone de un `@HiltViewModel` que expone un `StateFlow` inmutable observado mediante `collectAsStateWithLifecycle`.
- **Navegación tipada:** `Rutas.kt` define rutas `@Serializable` para `navigation-compose` (`Inicio`, `Proyectos`, `Aprender`, `Practica`, `Mas`, `Editor(proyectoId, ruta)`, `Reto`, `Guiado`, `Progreso`, `Mentor`, `Fragmentos`, `Fragmento`, `Repaso`, `GitHub`, `Publicar`, `Ajustes`).
- **Control de acceso (`AccesoViewModel`):** decide en el arranque si mostrar `PantallaBienvenida`, `PantallaBloqueo` (PIN/biometría, con bloqueo persistente cifrado y rebloqueo tras > 30 s en segundo plano) o `NavegacionPrincipal`.
- **Navegación adaptable:** `NavegacionPrincipal` coordina las 5 pestañas principales mediante `BarraPestanas`, alternando entre la cápsula flotante inferior (`BarraPestanasInferior`) en teléfonos y el riel vertical lateral (`BarraPestanasLateral`) a partir de `600 dp`, propagando `LocalEstadoDesenfoqueRedact` para el desenfoque en tiempo real del fondo.

---

## 4. Sistema de diseño Cristal (`base/diseno`)

Redact Code v3.0 reemplaza los componentes de Material 3 por un sistema visual propio sin dependencia de `material3`:

- **Tokens y paletas (`TemaRedact.kt`, `ColoresRedact.kt`):** `TemaRedact` provee mediante `CompositionLocal` (`Redact.colores`, `Redact.cristal`, `Redact.tipos`, `Redact.formas`, `Redact.espacio`, `Redact.movimiento`, `Redact.cristalActivo`, `Redact.lucesActivas`, `Redact.vibracion`) las paletas:
  - `PaletaRedact.Oscuro`: fondo `#05070B`, celdas `#14171D` / `#1D2129`, acento `#4DA3FF`, marca `#1E7BFF` → `#4FEABF`.
  - `PaletaRedact.Claro`: paleta clara cálida inspirada en **Solarized Light** (fondo `#FDF6E3`, celdas `#FFFCF2` / `#EEE8D5`, texto `#073642`, acento `#1F6AA8`, sintaxis Solarized).
  - Variantes de **alto contraste** (`PaletaRedact.altoContraste`) y paleta unificada de íconos (`ColoresIcono`, 9 tonos Solarized).
- **Material Cristal (`MaterialCristal.kt`):** define `PaletaCristal.Oscuro` y `PaletaCristal.Claro` y el modificador `cristal(...)`. En Android 12+ (`API 31+`) en dispositivos con al menos 2 GB de RAM, captura el fondo en una `GraphicsLayer` compartida y aplica `BlurEffect` para barras flotantes, hojas y diálogos; en versiones anteriores o dispositivos con poca memoria usa un respaldo translúcido con luz superior y borde sutil. Las luces de fondo (`LucesFondo`) se renderizan con degradados suaves desactivables por ajuste.
- **Movimiento y formas (`MovimientoRedact.kt`, `FormaContinua.kt`, `Aparicion.kt`, `Pulsable.kt`, `TransicionesRedact.kt`):** resortes físicos calibrados (`MovimientoRedact`), formas continuas suaves (`FormaHojaContinua`), animaciones escalonadas de entrada (`aparicion`), respuesta táctil con escala y háptica (`pulsable`) y modo `reducirMovimiento` / desactivación total de animaciones.
- **Componentes propios (`base/diseno/componentes/`):** `AndamioRedact`, `BarraNavegacion`, `BarraPestanas`, `Boton`, `BotonIcono`, `CampoTexto`, `Celda`, `GrupoLista`, `ControlSegmentado`, `Deslizador`, `Etiqueta`, `HojaInferior`, `Alerta`, `BarraProgreso`, `IndicadorCarga` y `Tarjeta`.
- **Frecuencia de pantalla (`FrecuenciaPantalla.kt`):** permite elegir entre tasa máxima del dispositivo, 60 Hz o modo ahorro.

---

## 5. Motor local de IA — Redact AI (`datos/asistente/local`)

Redact AI ejecuta modelos de lenguaje cuantizados directamente en el dispositivo, completamente separado de los proveedores externos:

| Componente | Responsabilidad |
|---|---|
| `AlmacenModeloLocal` | Importa archivos `.gguf` desde `ContentResolver` validando extensión, cabecera mágica `GGUF` y espacio libre (margen mínimo de 100 MB); escribe primero en archivo temporal y guarda metadatos en `filesDir/redact-ai/`. |
| `MotorLocal` / `MotorLlamaCpp` | Interfaz desacoplada implementada sobre `io.github.ljcamargo:llamacpp-kotlin` (`llama.cpp` nativo en `arm64-v8a` y `x86_64`), con carga, generación por flujo (*streaming*) y detención cooperativa. |
| `GestorModeloLocal` | Serializa el acceso con `Mutex` en un despachador de un solo hilo (`Dispatchers.IO.limitedParallelism(1)`), verifica memoria libre antes de cargar (tamaño del modelo + 512 MB de margen), libera el modelo tras 120 s de inactividad y responde a `ComponentCallbacks2` (`TRIM_MEMORY_RUNNING_CRITICAL` / `onLowMemory`). |
| `PlantillaChatQwen` | Formatea el historial y las instrucciones del sistema con la plantilla de chat ChatML de Qwen2.5-Coder y sus tokens de parada. |
| `PreparadorContexto.prepararLocal` | Selecciona del archivo activo el fragmento más relevante alrededor de los símbolos citados en la pregunta (hasta 60 líneas / 600 tokens) y ajusta resumen + turnos recientes al presupuesto de entrada (`1 664` tokens, dejando reserva para `320` tokens de respuesta dentro de la ventana de `2 048` tokens). |
| `FiltroAlcance` | Evalúa localmente si la consulta pertenece a programación antes de invocar al modelo (acepta automáticamente si hay fragmento de archivo activo o si empieza por `/`). |
| `ContadorContexto` | Estima tokens usados y porcentaje respecto a los 2 048 tokens totales, marcando niveles `Normal`, `Cerca` (≥ 70 %) y `Lleno` (≥ 85 %). |
| `AlmacenConversaciones` y `ResumidorConversacion` | Persiste la conversación por `proyectoId` en `filesDir/redact-ai/conversaciones/<id>.json` con escritura atómica (`ATOMIC_MOVE`), guarda qué mensajes escribieron código en el archivo y resume turnos antiguos al compactar (`/compactar`, compactación manual o automática, y límite de 200 mensajes). |
| `ExtractorBloqueCodigo` y `AgenteModoLocal` | Extrae el bloque de código de la respuesta cuando la escritura directa está activa y coordina con `EditorViewModel` / `ControladorEditores` la inserción reversible en el archivo activo. |
| `ProveedorLocal` | Adapta `GestorModeloLocal` a la interfaz `ProveedorAsistente`, aplicando límite máximo de 320 tokens y 2 000 caracteres por respuesta. |

---

## 6. Flujo del editor y gestos (`funcionalidades/editor` y `nucleo/edicion`)

### 6.1 Base del editor
- **Sora Editor** (`io.github.rosemoe:editor` 0.24.7) envuelto mediante `AndroidView` y gestionado por `ControladorEditores`, que mantiene una instancia y pila de deshacer/rehacer por pestaña abierta (conservando el historial al renombrar archivos).
- **Analizadores propios:** `LexerResaltado` (Python, JavaScript, JSON, HTML, CSS y texto) y `LenguajeEditor` (autocompletado de palabras clave, identificadores y fragmentos; sangría inteligente; cierre automático configurable).
- **Validación asíncrona:** cada edición dispara en `EditorViewModel` un *debounce* de 400 ms con cancelación previa antes de invocar `ServicioCodigo.validar` fuera del hilo principal. Los errores se muestran subrayados en el editor, en la barra de estado y en **Problemas**, y alimentan `registro_error`.

### 6.2 Arquitectura de gestos del editor
El componente `EditorCodigo` envuelve al editor dentro de `ContenedorGestosEditor`, integrando las cuatro capacidades táctiles sin bloquear la escritura normal:

1. **Teclado inteligente (`TecladoInteligente` + `PildoraSeguirEscribiendo`):** observa eventos de cambio de texto, movimiento del cursor, estado del IME, teclado físico conectado (`hayTecladoFisico`), autocompletado y toques activos. Cuando detecta inactividad mayor al umbral configurado, oculta el IME sin perder la posición y muestra la píldora flotante `Seguir escribiendo · L<línea>`.
2. **Arrastre de texto (`ControladorGestosEditor` + `DetectorDobleToqueMantenido` + `GestorArrastreTexto` + `CapaArrastreTexto`):** intercepta la secuencia bajada → soltado breve → segunda pulsación mantenida sin superar la tolerancia de desplazamiento; envía `ACTION_CANCEL` limpio al editor Sora, calcula la palabra o rango previo bajo el dedo, proyecta una previsualización flotante y un indicador de inserción, permite alternar `MOVER` / `COPIAR` con un segundo dedo y delega en `:nucleo/edicion/ArrastreTexto.kt` (`calcularMovimiento` y `reajustarSangria`) aplicando el cambio como una única operación atómica en el historial de deshacer.
3. **Joystick en barra de símbolos (`BarraSimbolos` + `PanelTactilBarra` + `GestorJoystickCursor`):** tras 500 ms de pulsación fija sobre la barra de símbolos, `PanelTactilBarra` captura los desplazamientos y `AcumuladorJoystickCursor` los traduce a saltos de línea y columna con aceleración progresiva. Detectar un segundo puntero activa el modo `extendiendoSeleccion` manteniendo un ancla fija.
4. **Selección inteligente (`BarraSeleccionInteligente` + `GestorSeleccionInteligente`):** ante un cambio de selección (con *debounce* de 150 ms) calcula en `Dispatchers.Default` mediante `:nucleo/edicion/nivelesSeleccion` la cadena ordenada de rangos (`Palabra`, `Paréntesis`, `Línea`, `Bloque`, `Función`, `Archivo`) evitando solapar las asas ni el menú contextual nativo de Sora (`calcularDesfaseVerticalBarraSeleccion`).

---

## 7. Espacio de trabajo, terminal, depuración y datos

- **Espacio de trabajo (`funcionalidades/espacio`):** `PantallaEspacio` coordina `BarraSuperiorEspacio`, `ZonaEditorEspacio`, `PanelInferiorEspacio` y los paneles laterales (`ExploradorViewModel`, `BusquedaViewModel`, `ControlCodigoViewModel`, `AgenteViewModel`, `ExtensionesViewModel`), comunicados con `ControladorEditores` mediante flujos compartidos.
- **Terminal PTY (`funcionalidades/terminal`):** `SesionesTerminal` administra hasta 8 sesiones `TerminalSession` de Termux (`libtermux.so`, compilada mediante CMake con alineación de páginas a 16 KB) por proyecto, integradas con `VistaTerminal`, teclas extra y `PaletaAnsi` adaptada a tema oscuro y claro Solarized. `ServidorPuente` (`:nucleo/terminal`) y `ServicioPuenteTerminal` (`:aplicacion`) conectan `python`, `node`, `git`, `pip`, `npm` y `redact` dentro del directorio del proyecto.
- **Depuración Python (`funcionalidades/depuracion` y `redact_sesion.py`):** ejecuta Python en hilo dedicado sobre `bdb` con colas para `input()` interactivo, comandos de paso y límite de tiempo que excluye pausas y esperas.
- **Persistencia y seguridad:**
  - Room (12 tablas, esquema en `aplicacion/esquemas/`) para metadatos, fragmentos, SM-2, retos, actividad diaria y registro de errores.
  - Almacenamiento privado `files/proyectos/` con bloqueo de *path traversal*, escritura atómica (`Files.move` con `ATOMIC_MOVE` y respaldo con `REPLACE_EXISTING`) y limpieza de conversación local, entorno `pip` y carpeta de puente al eliminar un proyecto.
  - Cifrado de credenciales (token de GitHub y claves API) con AES-256-GCM en Android Keystore, PIN con PBKDF2-HMAC-SHA256 (60 000 iteraciones) y bloqueo progresivo cifrado, `allowBackup="false"` y configuración de seguridad de red sin tráfico en texto plano (salvo `localhost`, `127.0.0.1` y `10.0.2.2` para pruebas locales).
