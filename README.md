# bajarYoutube

App de Android: pegás un enlace de YouTube y bajás el video o solo el audio, en el formato y la calidad que elijas. El archivo queda en **Descargas/bajarYoutube**.

Todo pasa en el teléfono, sin servidor: la app lee el video con [NewPipeExtractor](https://github.com/TeamNewPipe/NewPipeExtractor) y lo baja directo de YouTube.

## Las dos APK

| APK | Para | Android mínimo |
| --- | --- | --- |
| `bajayoutube-apk` (`app-standard-debug.apk`) | Celulares y tablets en general | Android 10 |
| `bajayoutube-fire-apk` (`app-fire-debug.apk`) | Tablets Amazon Fire con Fire OS 7 (2019-2020) | Android 9 |

Las dos usan el mismo paquete (`com.bajayoutube.app`): una reemplaza a la otra si se instalan en el mismo equipo. Las tablets Fire con Fire OS 8 o más nuevo (2021 en adelante) pueden usar cualquiera de las dos.

La APK fire existe porque Android 9 no tiene la carpeta de Descargas compartida que usa Android 10 (MediaStore): ahí la app pide permiso de almacenamiento en la primera descarga y guarda el archivo directo en la carpeta. (11/12/2026)

### Bajar e instalar

1. En GitHub: **Actions > Compilar APK**, la última corrida en verde, sección **Artifacts**. Solo queda el APK de la última corrida.
2. Bajar `bajayoutube-apk` o `bajayoutube-fire-apk` (viene en un .zip) y pasar el `.apk` al equipo.
3. Permitir la instalación:
   - Android: aceptar "Instalar apps desconocidas" para la app con la que se abre el archivo.
   - Amazon Fire: **Configuración > Seguridad y privacidad > Aplicaciones de fuentes desconocidas**.

Son APK debug: no están firmadas para publicar en una tienda.

## Formatos

- **Video:** MP4 y WEBM, de 144p a 2160p (solo las calidades que ofrece cada video). Si YouTube da el video y el audio por separado, la app los une en el teléfono sin recodificar (MediaMuxer).
- **Audio:** M4A (128 kbps) y OPUS (160 kbps, se guarda como `.webm`). No hay MP3: haría falta recodificar.

## Cómo está armado

| Parte | Dónde | Qué hace |
| --- | --- | --- |
| Pantalla | `src/` (React 19 + Vite 8) | Enlace, vista previa, formato y calidad, lista de descargas. |
| Puente | `src/api.js` | Llama al plugin nativo `Downloader` con Capacitor. |
| Plugin nativo | `android/app/src/main/java/com/bajayoutube/app/` | `DownloaderPlugin.java` lee el video, baja, une y guarda. `DownloaderImpl.java` hace los pedidos HTTP de NewPipeExtractor con OkHttp. |
| App Android | `android/` (Capacitor 8) | Proyecto Gradle. Variantes `standard` y `fire` en `android/app/build.gradle`. |
| Compilación | `.github/workflows/build-apk.yml` | Compila las dos APK con cada push a `main`. |

Si la pantalla se abre en un navegador (fuera de la app), no hay plugin: muestra "Instalá el APK para bajar videos".

## Trabajar en local

Requisitos: Node 24, JDK 21 y el SDK de Android (variable `ANDROID_HOME`).

```
npm install
npm run dev
```

`npm run dev` abre la pantalla en http://localhost:5173, útil para diseño; buscar un video ahí da el aviso de instalar el APK.

Para compilar las APK:

```
npm run build
npx cap sync android
cd android
./gradlew assembleStandardDebug assembleFireDebug
```

Quedan en `android/app/build/outputs/apk/standard/debug/` y `android/app/build/outputs/apk/fire/debug/`. Con el equipo conectado por USB y la depuración activada: `adb install -r <archivo.apk>` (si da `INSTALL_FAILED_UPDATE_INCOMPATIBLE`, ver *Problemas comunes*).

### Ver el error en el equipo

Con la depuración ADB activada (**Configuración > Opciones del dispositivo**, tocar 7 veces **Número de serie** y después **Opciones para desarrolladores**):

- `adb logcat -s bajarYoutube`: la excepción de `getInfo` y de `download`. Los fallos de `readClipboard` salen con el tag `Downloader`.
- Lo que pasa dentro de la pantalla (WebView, solo en las APK debug): `adb forward tcp:9222 localabstract:webview_devtools_remote_<pid>` y después conectar por CDP al puerto 9222. `<pid>` es el del proceso de la app.
- En Android 9 no existe `adb shell cmd clipboard`: el portapapeles no se puede revisar desde `adb`.

(14/12/2026)

## Página web y servidor (versión anterior)

Antes de la app, bajá era una página en GitHub Pages con un servidor en Render (yt-dlp). Todavía están en el repo y se siguen publicando con cada push a `main`, pero la app no los usa:

- `.github/workflows/deploy.yml` publica la pantalla en https://josegalvez1985.github.io/bajayoutube/, que hoy solo muestra el aviso de instalar el APK.
- `server/`, `render.yaml`: el servidor `bajayoutube-api` en Render.

## Problemas comunes

**"YouTube pidió una verificación. Probá de nuevo más tarde."**
YouTube marcó la conexión como sospechosa. Esperar un rato o cambiar de red (wifi ↔ datos).

**"No se pudo procesar el video" con todos los videos.**
Probablemente YouTube cambió algo y NewPipeExtractor quedó viejo. Subir la versión de `com.github.TeamNewPipe:NewPipeExtractor` en `android/app/build.gradle` a la última de https://github.com/TeamNewPipe/NewPipeExtractor/releases y volver a compilar. El mensaje trae `(Detalle: Clase: mensaje)` con la causa de fondo: copiarlo al reportar el error. Con el equipo por USB, la causa completa aparece en `adb logcat` (ver *Trabajar en local*). (14/12/2026)

**"YouTube no deja bajar este video por ahora. Pasa con algunos videos para chicos; probá con otro."** (14/12/2026)
Limitación de NewPipeExtractor v0.27.1 con videos "hechos para niños": falla con `UNPLAYABLE` aunque el video es público. Se resuelve subiendo la versión en `android/app/build.gradle` cuando salga una release que incluya el arreglo (TeamNewPipe/NewPipeExtractor PR #1597/#1600).

**"Sin permiso para guardar en Descargas" (APK fire).**
Se negó el permiso de almacenamiento. Activarlo en **Configuración > Aplicaciones > bajarYoutube > Permisos**.

**La APK no se instala en una tablet Fire ("error al analizar el paquete").**
La tablet tiene Fire OS 7 (Android 9): usar la APK fire.

**La app abre en blanco en una tablet Fire.**
El navegador interno (WebView de Amazon) puede estar viejo. Actualizarlo desde la Appstore de Amazon.

**WEBM falla en Android 9.**
Unir video y audio en WEBM puede no andar en Android 9. Bajar en MP4.

**Videos en 4K que tardan mucho.**
YouTube limita la velocidad: la app baja en bloques de 10 MB para no quedar frenada, pero un 4K largo igual puede tardar. Probar con 1080p o menos.

**"No se pudo pegar. Mantené apretado el campo y elegí Pegar."** (14/12/2026)
En la tablet Fire el WebView de Amazon bloquea `navigator.clipboard.readText()` (permiso `clipboard-read` denegado). Por eso la app lee el portapapeles con el método nativo `readClipboard()` del plugin. El aviso sale si el portapapeles está vacío o no se puede leer.

**`NoSuchMethodError` con cualquier enlace (APK fire).** (14/12/2026)
NewPipeExtractor usa `URLDecoder.decode(String, Charset)` (Java 10), que Android 9 no tiene. Por eso `coreLibraryDesugaring` en `android/app/build.gradle` tiene que ser `desugar_jdk_libs_nio`: la variante sin `_nio` no reescribe esa llamada. Al subir NewPipeExtractor, probar la APK fire en Android 9.

**`INSTALL_FAILED_UPDATE_INCOMPATIBLE` al instalar con `adb install -r`.** (14/12/2026)
La APK compilada en esta PC y la de GitHub Actions tienen firmas debug distintas, así que una no reemplaza a la otra. Hay que desinstalar la app antes de instalar: se borran sus datos, pero los archivos ya bajados en Descargas quedan.
