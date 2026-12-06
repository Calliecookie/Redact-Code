# Manual de usuario — Redact Code v3.0

*Programa, aprende y crea desde cualquier lugar.*

Este manual explica todas las pantallas, gestos, herramientas y ajustes de Redact Code v3.0.

---

## 1. Primer inicio y pantalla de bloqueo

### Bienvenida y perfil inicial
1. Recorre las 4 pantallas de presentación o pulsa **Omitir**.
2. Completa tu perfil local: nombre, nivel de experiencia (**Principiante**, **Intermedio** o **Avanzado**), lenguajes de interés y tema preferido (**Claro**, **Oscuro** o **Automático**).
3. Opcional: activa el **bloqueo con PIN** (de 4 a 8 dígitos) y, si tu teléfono cuenta con sensor compatible, el **desbloqueo biométrico**.
4. Opcional: activa los **recordatorios diarios de repaso**.

No necesitas crear cuenta ni tener conexión a internet. Todo se guarda en el almacenamiento privado de tu teléfono.

### Pantalla de bloqueo y recuperación de PIN
- Cuando el bloqueo está activo, Redact Code solicita tu PIN (o tu huella/rostro) al abrir la aplicación y, si activas **Bloquear al volver de segundo plano**, también cuando regreses tras más de 30 segundos fuera de la app.
- Tras 5 intentos incorrectos se activa una espera progresiva que se conserva aunque cierres y vuelvas a abrir la aplicación.
- **Si olvidas tu PIN:** por seguridad no existe recuperación ni restablecimiento remoto del PIN. Debes borrar los datos de la aplicación desde **Ajustes de Android › Aplicaciones › Redact Code › Almacenamiento**. Exporta copias de seguridad con regularidad desde **Ajustes › Archivos**.

---

## 2. Navegación principal

La barra de navegación principal ofrece cinco secciones:

| Pestaña | Uso principal |
|---|---|
| **Inicio** | Resumen diario, último archivo abierto, accesos rápidos, racha, gráfico semanal, retos recomendados, repasos pendientes y proyectos recientes. |
| **Proyectos** | Lista de proyectos locales, creación desde plantillas, importación de archivos `.zip` y acceso directo al espacio de trabajo. |
| **Aprender** | 8 proyectos guiados paso a paso con verificación automática real. |
| **Práctica** | Retos de programación en Python y JavaScript, filtros por categoría y dificultad e importación de paquetes de retos en JSON. |
| **Más** | Acceso a **Mentor de programación**, **Biblioteca de fragmentos**, **Progreso**, **GitHub** y **Ajustes**. |

En teléfonos, la navegación aparece en una barra flotante en la parte inferior. En tabletas o pantallas anchas (desde 600 dp), se muestra como un riel vertical a la izquierda.

---

## 3. Inicio

La pantalla **Inicio** reúne tu punto de partida diario:

- **Continuar:** tarjeta para reabrir directamente el último archivo y proyecto en el que trabajaste.
- **Accesos rápidos:** entrada directa al editor, al mentor y a los retos.
- **Actividad y racha:** días consecutivos de práctica, minutos acumulados hoy frente a tu objetivo y gráfico de la semana.
- **Recomendaciones:** retos sugeridos según tus errores frecuentes y avisos cuando tienes fragmentos pendientes de repaso.
- **Proyectos recientes:** lista rápida para retomar cualquier proyecto.

---

## 4. Proyectos y explorador

En **Proyectos** puedes:

- Crear un proyecto nuevo pulsando el botón **Nuevo proyecto** y eligiendo nombre, descripción y plantilla (**Python**, **Sitio web**, **JavaScript** o **Vacío**).
- Importar un archivo `.zip` desde el botón de importación para crear un proyecto nuevo sin modificar los existentes.
- Renombrar o eliminar un proyecto desde el menú ⋮ o mediante pulsación larga. Al eliminar un proyecto se borran también su carpeta de archivos, su entorno de paquetes, su carpeta de puente de terminal y su conversación guardada de Redact AI.

Dentro del espacio de trabajo, el **Explorador** (panel lateral) permite crear archivos y carpetas, renombrar, mover, eliminar, ordenar (por nombre, tipo o última modificación) y **comparar un archivo con el archivo activo** desde su menú ⋮. Admite archivos de texto comunes (`.py`, `.js`, `.html`, `.css`, `.json`, `.txt`, `.md`, `.yml`, `.kt`, `.sql`, etc.) de hasta 2 MB.

---

## 5. El espacio de trabajo y editor de código

Al abrir un proyecto entras al espacio de trabajo:

- **En teléfono:** el editor ocupa toda la pantalla. El ícono ☰ de la barra superior abre el panel lateral con la barra de actividad (**Explorador**, **Buscar**, **Control de código**, **Agente** y **Extensiones**). Los botones de deshacer y rehacer acompañan la barra de símbolos.
- **En tableta o pantalla ancha:** la barra de actividad es vertical y el panel lateral permanece fijo junto al editor.
- **Pestañas y ruta:** cada archivo abierto tiene su pestaña con un indicador cuando hay cambios sin guardar. Sobre el editor se muestra la ruta del archivo y, en Python y JavaScript, la función o clase actual (*encabezado fijo*, configurable en Ajustes).
- **Barra de estado:** muestra línea y columna, lenguaje activo, motor de validación y conteo de errores y advertencias; tócala para abrir **Problemas**.
- **Zoom:** pellizca con dos dedos sobre el editor para ajustar el tamaño del texto.
- **Paleta de comandos:** toca la lupa de la barra superior para cambiar entre cuatro modos: **Archivos**, **Comandos** (`>`), **Símbolos** (`@`) e **Ir a línea** (`:`). La búsqueda tolera letras salteadas (por ejemplo, `fmt` encuentra «Formatear documento»).
- **Buscar en el proyecto:** el panel **Buscar** admite distinción de mayúsculas, palabra completa, expresiones regulares y filtros (`*.js`, `src/**`), con reemplazo por archivo o global con confirmación.
- **Comparar archivos:** usa ⋮ › **Comparar con el archivo activo** en el explorador, o el comando **Comparar con la versión guardada** desde la paleta.

### Validación en vivo y revisión de calidad

El código se analiza automáticamente 400 ms después de dejar de escribir. En la pestaña **Problemas** cada diagnóstico muestra lenguaje, línea, columna, tipo, código, título, explicación en español, causa probable, ejemplo incorrecto, ejemplo corregido y recomendación. Cuando existe una corrección segura aparece el botón **Aplicar corrección**.

Desde el menú ⋮ (o la paleta) puedes lanzar **Revisar calidad del código** para detectar bloques duplicados, variables sin uso, funciones largas o con muchos parámetros, anidamiento excesivo y posibles riesgos de seguridad (`eval`, `innerHTML`, `os.system`, etc.).

---

## 6. Gestos del editor y «Teclado y gestos»

Redact Code v3.0 incorpora cuatro ayudas táctiles diseñadas para programar sin estorbos en pantalla pequeña. Todas funcionan juntas y pueden configurarse al detalle en **Ajustes › Teclado y gestos**.

### 6.1 Teclado inteligente y píldora «Seguir escribiendo»
- Si dejas de escribir durante unos segundos (8 s por defecto, configurable entre 3 y 60 s), el teclado virtual se oculta automáticamente para dejarte ver todo el código, manteniendo el cursor en su lugar.
- Al ocultarse por inactividad aparece una píldora flotante **«Seguir escribiendo · L<línea>»**. Al tocarla, vuelve a abrir el teclado y te devuelve exactamente a esa línea.
- **Teclados físicos:** si conectas un teclado físico por Bluetooth o USB, el teclado no se oculta ni se interrumpe tu escritura.
- Tampoco se oculta mientras el autocompletado está abierto, mientras tienes el dedo sobre la pantalla, si estás arrastrando texto o si estás usando la barra de búsqueda.

### 6.2 Arrastrar texto con doble toque y mantener
1. Haz un **doble toque y mantén** presionado sobre una palabra o sobre un fragmento ya seleccionado.
2. Tras el tiempo configurado (400 ms por defecto), sentirás una vibración suave (si está activa) y el texto quedará tomado bajo tu dedo con una vista previa flotante.
3. Arrastra el dedo hasta la línea y columna de destino y suelta:
   - **Cambiar entre Mover y Copiar mientras arrastras:** sin soltar el dedo principal, toca brevemente la pantalla con un segundo dedo para alternar entre **Mover** y **Copiar**.
   - **Al soltar:** según tu ajuste en **Al soltar**, el editor mueve directamente, copia directamente o muestra una alerta para elegir entre **Mover** o **Copiar**.
   - **Ajuste de sangría:** si arrastras líneas completas, Redact Code puede alinearlas automáticamente al nivel de sangría del destino.
   - Si mueves el dedo fuera de la tolerancia antes de que termine el tiempo de toma, el gesto se cancela y el editor sigue funcionando con normalidad.

### 6.3 Barra de símbolos como *joystick* de cursor
- Mantén presionada la **barra de símbolos** durante medio segundo (500 ms) sin deslizar para convertirla en un panel táctil de precisión.
- Arrastra el dedo en cualquier dirección para mover el cursor línea por línea o carácter por carácter (la velocidad del deslizamiento acelera el desplazamiento).
- **Extender selección:** mientras usas el *joystick*, apoya un **segundo dedo** sobre la barra para ampliar o reducir la selección desde la posición inicial sin soltar.
- Al levantar los dedos, la barra recupera sus botones de símbolos de inmediato.

### 6.4 Selección inteligente por niveles
- Cuando seleccionas texto en el editor aparece una barra flotante **Selección inteligente** con los botones **Reducir**, la etiqueta del nivel actual, **Ampliar** y **Copiar**.
- Cada toque en **Ampliar** expande la selección al siguiente nivel estructural del lenguaje: **Palabra** → **Paréntesis / delimitadores** → **Línea** → **Bloque** → **Función** → **Archivo**.
- Cada toque en **Reducir** vuelve exactamente al rango anterior que habías seleccionado.

### 6.5 Sección **Ajustes › Teclado y gestos**
| Grupo | Opción | Descripción |
|---|---|---|
| **Teclado** | Ocultar al dejar de escribir | Activa o desactiva el ocultamiento automático tras inactividad. |
| | Esperar | Tiempo de espera entre 3 s y 60 s antes de ocultar el teclado. |
| | Botón «Seguir escribiendo» | Muestra u oculta la píldora flotante para volver a la línea guardada. |
| | Vibración en gestos | Vibración háptica suave al tomar o soltar texto y al usar la barra de selección. |
| **Arrastrar texto** | Doble toque y mantener | Activa o desactiva el arrastre táctil de palabras o selecciones. |
| | Al soltar | Elige comportamiento predeterminado: **Mover**, **Copiar** o **Preguntar**. |
| | Tiempo para tomar | Ajusta la duración de la segunda pulsación mantenida entre 250 ms y 800 ms (en pasos de 50 ms). |
| | Ajustar sangría al soltar | Alinea las líneas completas movidas o copiadas a la sangría de destino. |
| **Cursor y selección** | Barra de símbolos como joystick | Convierte la barra de símbolos en un panel táctil al mantenerla pulsada. |
| | Selección inteligente | Muestra la barra flotante con Reducir, Ampliar y Copiar sobre la selección. |

---

## 7. Ejecutar, consola, terminal y depuración

### Ejecutar desde la barra superior
- **Python:** pulsa ▶ para correr el archivo activo. Si usa `input()`, puedes escribir datos en **Entrada** (o usar la pestaña **Depuración** para entrada interactiva). El botón ■ detiene la ejecución.
- **JavaScript:** si el archivo está enlazado desde un HTML se abre la vista previa; en caso contrario corre como script mostrando `console.log`. En ⋮ tienes **Ejecutar como script**.
- **HTML y CSS:** ▶ guarda los cambios y abre la **Vista previa** con recarga y consola capturada.

### Consola
La pestaña **Consola** del panel inferior permite evaluar expresiones rápidas en JavaScript o Python. En Python las variables se conservan entre entradas hasta que pulses **Reiniciar sesión**.

### Terminal interactiva
En la pestaña **Terminal** del panel inferior dispones de sesiones de shell Android (`/system/bin/sh`) ubicadas en la carpeta del proyecto:
- Pulsa `+` para abrir nuevas sesiones (hasta 8 por proyecto), el ícono de columnas para **dividir en dos paneles** (el panel con borde recibe las teclas extra), la «T» para ver el texto plano accesible, el cuadrado para enviar `Ctrl+C` y `X` para cerrar la sesión.
- Pellizca para cambiar el tamaño de letra de la terminal.
- **Comandos integrados en el puente:** `python archivo.py`, `node archivo.js`, `git` (`init`, `status`, `add`, `commit`, `log`, `diff`, `branch`, `checkout`/`switch`, `clone`, `pull`, `push`), `pip install <paquete>` (paquetes Python puros), `npm install <paquete>` (descarga a `node_modules` sin scripts de instalación) y `redact` para ver la ayuda.
- Dentro de la terminal, `input()` no recibe teclado porque Python se ejecuta a través del puente; para programas interactivos usa **Depuración**.

### Depuración (Python)
En la pestaña **Depuración** del panel inferior:
- **Ejecutar:** corre el archivo activo permitiendo responder a `input()` en tiempo real desde la propia pestaña.
- **Depurar:** ejecuta el código bajo el depurador (`bdb`) deteniéndose en los puntos de interrupción que marques con **Punto en la línea del cursor** (o desde la paleta de comandos). Ofrece botones para **Continuar**, **Paso**, **Entrar**, **Salir**, **Detener**, inspección de **variables** y **pila de llamadas**, y evaluación de expresiones en el contexto pausado.

---

## 8. Redact AI (asistente de código sin internet)

Redact AI es el asistente local integrado en Redact Code. Todo el procesamiento ocurre dentro de tu teléfono sin enviar nada a servidores externos.

### 8.1 Modelo recomendado y requisitos
- **Modelo recomendado:** **Qwen2.5-Coder 1,5 B Instruct Q4_K_M** (≈ 1,1 GB) en formato **GGUF** (`.gguf`).
- El modelo más pequeño (**Qwen2.5-Coder 0,5 B**) se recomienda únicamente para completar fragmentos cortos de código, ya que tiene menor capacidad de razonamiento en explicaciones largas.
- Redact Code no descarga ni incluye modelos dentro del instalador: debes descargar el archivo `.gguf` por tu cuenta en el teléfono e importarlo en la app.

### 8.2 Cómo importar el modelo y activar Redact AI
1. Ve a **Más › Ajustes › Redact AI**.
2. Revisa la sección **Memoria del teléfono**, donde se muestra la información del dispositivo y la memoria libre disponible en ese momento.
3. Toca **Importar modelo** y selecciona el archivo `.gguf` en el explorador del sistema.
   - Redact Code comprueba que el archivo tenga extensión `.gguf`, firma válida `GGUF` en la cabecera y espacio libre suficiente en almacenamiento (dejando un margen de seguridad de 100 MB).
   - Durante la copia verás una barra de progreso porcentual que puedes **Cancelar** en cualquier momento.
4. Cuando termine, activa el interruptor **«Usar Redact AI en el asistente»**.
5. Opcionalmente, ajusta **«Escribir el código directo en el archivo»** (activado por defecto): cuando hagas una pregunta teniendo un archivo abierto en el editor, si la respuesta incluye un bloque de código, este se escribirá directamente en tu archivo y podrás revertirlo con un solo toque en **Deshacer** junto al mensaje.

Desde **Ajustes › Redact AI** también puedes **Eliminar modelo** para liberar el espacio en el teléfono o **Borrar todas las conversaciones** guardadas.

### 8.3 Uso en el espacio de trabajo
1. Abre un proyecto y entra al panel lateral › **Agente** (si Redact AI está activo, verás el encabezado con proveedor **Redact AI**).
2. Escribe tu pregunta sobre código o programación en el campo inferior y pulsa **Enviar al agente** (o **Detener** mientras está generando).
3. Si tienes un archivo abierto, Redact AI toma automáticamente el fragmento relevante alrededor del símbolo mencionado o las primeras líneas del archivo para darte contexto sin saturar la memoria.
4. Si la opción **«Escribir el código directo en el archivo»** está activa y la respuesta devuelve código, se inserta en el editor activo y la burbuja de respuesta muestra **«Código escrito en <archivo>»** junto al botón **Deshacer**.

### 8.4 Qué puede hacer y qué no puede hacer
- **Qué puede hacer:**
  - Responder consultas de programación y explicar código sin conexión a internet.
  - Detectar y explicar errores de sintaxis o lógica básica y proponer código corregido.
  - Completar funciones o dar consejos cortos de estilo y buenas prácticas.
  - Escribir el código de su respuesta en el archivo abierto (con deshacer en un toque).
- **Qué no puede hacer:**
  - **Responder temas ajenos a la programación:** un filtro de alcance local rechaza preguntas que no traten sobre código o desarrollo (salvo si tienes un fragmento o archivo como contexto o si usas una orden con `/`).
  - **Editar varios archivos a la vez ni proponer comandos de terminal:** en modo local funciona en modo conversación y escritura sobre el archivo activo; las propuestas multiarchivo con visor de diferencias y la propuesta de comandos pertenecen al modo de agente con proveedores en la nube.
  - **Navegar por internet ni consultar repositorios externos.**
  - **Respuestas extensas sin límite:** cada respuesta local se limita a un máximo de **320 tokens** (o **2 000 caracteres**) dentro de una ventana de **2 048 tokens** de contexto total.

### 8.5 Privacidad
- Redact AI funciona **100 % sin conexión a internet**: ni tu código, ni tus preguntas ni las respuestas salen del teléfono.
- Las conversaciones se guardan localmente en el almacenamiento privado de la app, separadas por proyecto (con un límite de 200 mensajes guardados por proyecto, resumiendo automáticamente los anteriores si se excede).
- Puedes borrar el chat de un proyecto en cualquier momento con el ícono de reinicio (**Nueva conversación**) en el panel, o borrar todas las conversaciones a la vez desde **Ajustes › Redact AI**.

### 8.6 Memoria de conversación, contador de contexto y `/compactar`
En la parte superior del panel aparece el indicador de uso del contexto:

- Muestra una barra de progreso y la lectura **`≈ <usados> / 2 048 · <porcentaje> %`**.
- **Color normal** (por debajo del 70 %): espacio holgado.
- **Aviso «Cerca del límite»** (entre 70 % y 84 %): conviene resumir pronto si vas a pegar más código.
- **Alerta «Compacta para liberar espacio»** (85 % o más): aparece el botón **Compactar** en el panel.
- **Comando `/compactar`:** escribe `/compactar` como mensaje en el chat o pulsa el botón **Compactar** para resumir los intercambios antiguos y conservar solo los turnos más recientes, mostrando cuánto contexto se liberó (`Contexto liberado: X % → Y %`). Si antes de enviar una pregunta el espacio libre es insuficiente, Redact AI compacta automáticamente los turnos anteriores para poder responder.

### 8.7 Aviso importante
Todas las respuestas de Redact AI muestran la advertencia **«Puede equivocarse; verifícalo»**. Los modelos locales pequeños pueden cometer errores de sintaxis, inventar funciones inexistentes o dar soluciones incompletas: revisa siempre el código antes de ejecutarlo o publicarlo.

---

## 9. Agente de código en la nube y Panel de Antigravity

Si prefieres usar un proveedor externo por internet en lugar de Redact AI:

1. En **Ajustes › Inteligencia artificial** activa el consentimiento explícito de envío de código, elige proveedor (**Claude (Anthropic)** o **Compatible con OpenAI**) y guarda tu clave de API (cifrada con Android Keystore). Si desactivas Redact AI en **Ajustes › Redact AI**, el panel usará el proveedor en la nube configurado.
2. En **Ajustes › Agentes** controla qué permisos tiene el agente: leer todo el proyecto, crear archivos, modificar archivos, eliminar archivos (desactivado por defecto), límite máximo de archivos en contexto y si puede **proponer comandos de terminal**.
3. En el panel **Agente**, el agente en la nube propone cambios en uno o varios archivos con visor de diferencias por bloques; nada se guarda en disco hasta que pulsas **Aplicar**. Los comandos propuestos muestran su nivel de riesgo y requieren pulsar **Ejecutar** uno por uno (los destructivos se bloquean).

### Panel de Google Antigravity
Si utilizas Google Antigravity en tu PC con control remoto activado (en su app: Ajustes › App; en su CLI: `/remote-control` o `agy --remote-control`), en **Ajustes › Agentes** (o desde la paleta de comandos) puedes tocar **Abrir el panel en el navegador**. Puedes personalizar la URL en **Dirección del panel** (solo direcciones `https://` de `antigravity.google` o `antigravity.google.com`). Redact Code únicamente abre ese enlace en el navegador de tu teléfono y no envía tus proyectos a Antigravity.

---

## 10. Aprender creando y Práctica

### Aprender creando
Reúne **8 proyectos guiados** (calculadora, lista de tareas, página personal, conversor de monedas, aplicación de notas, juego de adivinanza, gestor de gastos y formulario interactivo). Pulsa **Comenzar proyecto**, escribe la solución de cada paso en el editor integrado y toca **Verificar** para ejecutar pruebas reales sobre tus archivos y desbloquear el siguiente paso.

### Práctica y retos
Ofrece **29 retos** en Python y JavaScript organizados por categoría, dificultad y lenguaje. Cada reto incluye enunciado, ejemplos, código inicial, editor, ejecución contra pruebas visibles y ocultas, pistas progresivas e historial de intentos. También puedes importar paquetes propios de retos en formato JSON desde el botón de carga.

---

## 11. Más herramientas: Mentor, Fragmentos, Progreso y GitHub

- **Mentor de programación (`Más › Mentor`):** 8 tareas guiadas (explicar código, explicar línea por línea, explicar error, sugerir corrección, explicar concepto, proponer ejercicio, recomendar mejoras e identificar malas prácticas) adaptadas a tu nivel y a tus errores frecuentes. Funciona sin conexión con el mentor determinista local y opcionalmente con tu clave en **Ajustes › Inteligencia artificial**.
- **Biblioteca de fragmentos y repaso (`Más › Biblioteca de fragmentos`):** guarda fragmentos desde el editor (⋮ › **Guardar como fragmento**) o créalos manualmente. Búscalos por texto, lenguaje o etiqueta y prográmalos con el algoritmo de repetición espaciada **SM-2** (calificando **Olvidé**, **Difícil**, **Bien** o **Fácil**).
- **Progreso (`Más › Progreso`):** muestra tu racha actual, mejor racha, retos resueltos, minutos de la semana, objetivos editables, dominio por concepto, mapa de errores frecuentes y lenguajes más usados calculados a partir de tu actividad real.
- **GitHub (`Más › GitHub` y Control de código):** conecta un *fine-grained personal access token* (permiso **Contents: Read and write**, guardado cifrado). Puedes clonar repositorios completos, descargar carpetas o publicar archivos individuales (⋮ › **Publicar en GitHub**). Dentro del espacio de trabajo, el panel **Control de código** ofrece repositorio local en `.redact/` (estado, commits, diferencias, ramas) y sincronización con **Traer** (fusión de tres vías por archivo) y **Publicar** (commit múltiple).

---

## 12. Extensiones

Desde el panel lateral **Extensiones** o **Ajustes › Extensiones** puedes instalar **fragmentos de código y temas de color** desde archivos locales (`.json` o `.vsix`) o desde el catálogo de **Open VSX**. Las extensiones son puramente declarativas: nunca se ejecuta código de terceros y cualquier contribución no compatible se informa explícitamente. Revisa la licencia de cada extensión antes de instalarla.

---

## 13. Ajustes (18 secciones)

**Más › Ajustes** organiza todas las preferencias en **5 grupos y 18 secciones** (con buscador en la barra superior y vista en dos paneles en pantallas anchas):

| Grupo | Secciones |
|---|---|
| **Apariencia** | **Apariencia** (Tema Claro Solarized, Oscuro o Automático; Efecto cristal; Luces de fondo; Animaciones; Reducir movimiento; Vibración en la interfaz; Frecuencia de pantalla: Máxima, 60 Hz o Ahorro; Mostrar ruta; Barra de estado; Barra de símbolos; Alto contraste), **Tipografía** (escala de texto de interfaz, fuente del editor JetBrains Mono o sistema, tamaño de código, interlineado, ligaduras) y **Accesibilidad** (objetivos táctiles grandes de 56 dp, animaciones, alto contraste). |
| **Edición** | **Editor** (sangría 2/4/8 espacios, cierre automático, autocompletado, ajuste de línea, formatear al guardar en JSON/CSS/HTML, números de línea, resaltar línea actual, espacios invisibles, encabezado fijo, validación en vivo), **Teclado y gestos** (ocultamiento automático, espera, «Seguir escribiendo», vibración, arrastre con doble toque y mantener, joystick de barra, selección inteligente), **Lenguajes** (activar/desactivar validación por lenguaje, límite de ejecución, retraso de validación), **Terminal** (tamaño de fuente y límite de tiempo de comandos) y **Archivos** (orden del explorador, mostrar extensiones, confirmar antes de eliminar, guardado automático, exclusiones de búsqueda, exportar e importar copias `.zip`). |
| **Inteligencia** | **Inteligencia artificial** (consentimiento, proveedor externo del mentor, modelo, clave API), **Redact AI** (importar `.gguf`, activar asistente local, escribir directo en archivo, memoria del teléfono, borrar modelo/chats), **Agentes** (proveedor del agente, permisos de lectura/escritura/eliminación/comandos, registro de comandos ejecutados, dirección del panel de Antigravity) y **Extensiones** (gestión e instalación). |
| **Cuenta y datos** | **General** (nombre, nivel de experiencia, abrir último proyecto al iniciar), **Git y GitHub** (autor, correo, rama predeterminada, confirmar al publicar, token de GitHub), **Notificaciones** (recordatorios diarios de repaso y hora) y **Privacidad y seguridad** (PIN, cambiar PIN, biometría, bloquear al volver de segundo plano, resumen de privacidad). |
| **Sistema** | **Avanzado** (restablecer ajustes sin borrar proyectos ni claves; borrar todos los datos de la app) y **Acerca de** (versión y compilación, resumen del dispositivo, versiones de motores Python y JavaScript, licencia propia y visor integrado de **Licencias de terceros**). |
