# Guía de compilación y ejecución — Redact Code v3.0

Esta guía describe los requisitos del entorno, cómo abrir y compilar Redact Code en Android Studio, cómo generar los APK optimizados por arquitectura, cómo regenerar el perfil de arranque y cómo ejecutar las pruebas automatizadas y el análisis estático.

---

## 1. Requisitos del entorno

| Componente | Versión verificada | Notas |
|---|---|---|
| **Android Studio** | Versión con JetBrains Runtime 25 | Incluye JBR 25 compatible con el daemon de Gradle. |
| **JDK** | **JDK 25** | Exigido por `gradle/gradle-daemon-jvm.properties` (`toolchainVersion=25`). |
| **Gradle** | **9.9.1** | Descargado automáticamente por el *wrapper* (`./gradlew` / `.\gradlew.bat`). |
| **Android Gradle Plugin (AGP)** | **9.5.2** | — |
| **Kotlin** | **2.4.21** | Integrado mediante AGP 9 + plugin Compose; KSP `2.3.13`. |
| **Android SDK** | `compileSdk` **37** · `targetSdk` **36** · `minSdk` **26** | Android 8.0 o superior. |
| **NDK** | **28.2.13676358** | Requerido para compilar `libtermux.so` con alineación de 16 KB. |
| **CMake** | **3.31.6** | Configurado en `aplicacion/build.gradle.kts` (`src/main/cpp/CMakeLists.txt`). |
| **Chaquopy / Python** | Chaquopy **17.2.0** · Python **3.13** | Solo disponible para ABI de 64 bits (`arm64-v8a` y `x86_64`). |
| **Red (primera compilación)** | Maven Central, Google Maven, Gradle Plugin Portal y **JitPack** | `settings.gradle.kts` restringe `https://jitpack.io` al grupo `com.github.termux.termux-app`. |

---

## 2. Abrir el proyecto en Android Studio

1. En Android Studio elige **File › Open** y selecciona la carpeta raíz del repositorio.
2. Permite que Gradle descargue dependencias, el entorno Python de Chaquopy y el paquete nativo de `llamacpp-kotlin`.
3. Si el SDK Manager solicita instalar la plataforma **Android 37**, el **NDK 28.2.13676358** o **CMake 3.31.6**, acepta la instalación.
4. `local.properties` se genera localmente con la ruta `sdk.dir` (y nunca se versiona).

Para ejecutar directamente en un teléfono o emulador conectado desde Android Studio, selecciona la configuración **`aplicacion`** y pulsa **Run ▶** (compila la variante `debug`).

---

## 3. Compilar por línea de comandos

En Windows asegúrate de que `JAVA_HOME` apunte a JDK/JBR 25 y de incluir herramientas POSIX en `PATH` si vas a correr las pruebas del núcleo (por ejemplo, `C:\Program Files\Git\usr\bin`):

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
$env:PATH = "C:\Program Files\Git\usr\bin;" + $env:PATH
```

### Variante de depuración (`debug`)
```bash
./gradlew :aplicacion:assembleDebug
```

### Variante optimizada (`release`)
La configuración `release` activa R8 (`isMinifyEnabled = true`), reducción de recursos (`isShrinkResources = true`), incorpora `aplicacion/src/main/baseline-prof.txt` y firma el APK con la clave de depuración del SDK para pruebas internas:

```bash
./gradlew :aplicacion:assembleRelease
```

---

## 4. Generar el APK por arquitectura

La propiedad de Gradle `abiPublicacion` controla las ABI incluidas en `ndk.abiFilters` dentro de `aplicacion/build.gradle.kts`. Los únicos valores válidos son `arm64-v8a` y `x86_64` (cualquier otro valor falla inmediatamente al configurar el proyecto).

| Objetivo | Comando | Resultado |
|---|---|---|
| **Teléfonos reales (`arm64-v8a`)** | `./gradlew :aplicacion:assembleRelease -PabiPublicacion=arm64-v8a` | Genera el APK optimizado solo con bibliotecas nativas `arm64-v8a` (sin `lib/x86_64`). |
| **Emuladores (`x86_64`)** | `./gradlew :aplicacion:assembleRelease -PabiPublicacion=x86_64` | Genera el APK optimizado solo con bibliotecas nativas `x86_64` (sin `lib/arm64-v8a`). |
| **Ambas arquitecturas (por defecto)** | `./gradlew :aplicacion:assembleRelease` | Si no se pasa `-PabiPublicacion`, empaqueta `arm64-v8a` y `x86_64` en un mismo APK. |

En Windows sustituye `./gradlew` por `.\gradlew.bat`.

---

## 5. Regenerar el perfil de arranque (`baseline-prof.txt`)

El módulo `:perfiles` contiene `GeneradorPerfilArranque`, que recorre el inicio, la bienvenida si aparece, la apertura/desplazamiento de un archivo en el editor y el panel de Redact AI para generar el archivo `aplicacion/src/main/baseline-prof.txt` que optimiza el arranque e interfaces en frío en la variante `release`.

Con un emulador o dispositivo de pruebas conectado y desbloqueado:

```bash
./gradlew :aplicacion:generateReleaseBaselineProfile
```

### Advertencia crítica en Windows (rutas largas)
En Windows, **`adb` tiene un límite de 260 caracteres** al extraer el archivo del perfil desde el emulador. Si ejecutas la generación del perfil desde una carpeta con una ruta larga, **`adb` fallará silenciosamente al copiar, borrará `aplicacion/src/main/baseline-prof.txt` y Gradle terminará mostrando igualmente `BUILD SUCCESSFUL`**.

Para generar el perfil en Windows sin perder el archivo:
1. Clona o ubica la copia de trabajo en una **ruta corta** (por ejemplo, `C:\rc` o `C:\Proyectos\RedactCode`).
2. Ejecuta `.\gradlew.bat :aplicacion:generateReleaseBaselineProfile`.
3. **Comprueba siempre inmediatamente después** con `git status` que `aplicacion/src/main/baseline-prof.txt` aparezca como **`modified`** y **nunca como `deleted`**.

---

## 6. Ejecutar pruebas y análisis estático (lint)

### Pruebas unitarias en JVM (sin dispositivo)
```bash
# Módulo :nucleo (JUnit 4) + módulo :aplicacion (Robolectric y Compose UI Test)
./gradlew :nucleo:test :aplicacion:testDebugUnitTest
```
- En Windows, `PuenteTest` (del módulo `:nucleo`) requiere un intérprete `/bin/sh` POSIX y se omite automáticamente cuando no está en un entorno Unix/Linux; el resto de pruebas de `:nucleo` necesita al menos `sh`/`cat` accesibles en `PATH` (`C:\Program Files\Git\usr\bin`).

### Análisis estático de Android (Lint)
```bash
./gradlew :aplicacion:lintDebug
```
- En Windows, si el compilador K2 falla durante el análisis en paralelo, repite el comando con `--no-parallel`:
  ```powershell
  .\gradlew.bat :aplicacion:lintDebug --no-parallel
  ```

### Pruebas Python de escritorio
Con Python 3.13 instalado en el equipo pueden ejecutarse directamente los guiones de prueba de los motores Python:
```bash
python3 -I aplicacion/src/test/python/test_redact_python.py
python3 -I aplicacion/src/test/python/test_redact_sesion.py
```

### Derivados del logotipo
Si necesitas regenerar los recursos derivados a partir de `recursos_graficos/logo_redact_code_original.jpg` (sin alterar el original):
```bash
python3 recursos_graficos/derivar_logo.py
```
(Requiere la biblioteca `Pillow`).

---

## 7. Problemas conocidos del entorno de compilación

- **«Unable to establish loopback connection» en Windows:** sucede cuando el directorio temporal por defecto no admite *sockets* de dominio Unix para el daemon de Gradle. Define antes `JAVA_TOOL_OPTIONS=-Djdk.net.unixdomain.tmpdir=C:\ruta\corta`.
- **Advertencia sobre `buildPython` de Chaquopy:** si no hay un Python 3.13 en el equipo de compilación, Chaquopy empaqueta los `.py` sin precompilar a *bytecode*. La aplicación funciona con normalidad; solo el primer arranque de Python es ligeramente más lento.
- **Pruebas de Robolectric sin acceso a internet:** la primera ejecución de Robolectric descarga artefactos `android-all` desde repositorios de Google (`gcp.mirrors.maven.org`).

---

## 8. Integración continua

El flujo `.github/workflows/verificacion.yml` en GitHub Actions configura JDK 25, Python 3.13, NDK `28.2.13676358` y CMake `3.31.6` sobre Ubuntu y ejecuta en cada `push` a `main` o ramas `v*` y en cada *pull request*:
- `:nucleo:test`
- `:aplicacion:testDebugUnitTest`
- `:aplicacion:lintDebug`
- `:aplicacion:assembleRelease` (con `--no-daemon`)
- Publicación del resumen de pruebas y artefactos de informes.
