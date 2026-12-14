---
name: plugin-descargas
description: Convenciones del plugin nativo Downloader de bajarYoutube — DownloaderPlugin.java y DownloaderImpl.java (NewPipeExtractor, OkHttp, MediaMuxer), el contrato con src/api.js, los ids de formato, el guardado en Descargas (Android 10+ y Android 9) y las variantes standard/fire. Usar al crear o modificar el plugin, cambiar formatos o diagnosticar fallas de extracción o descarga de YouTube.
---

# Plugin de descargas (Android)

La extracción y la descarga corren en el teléfono, sin servidor. (`server/`, `render.yaml` y `deploy.yml` son de la versión anterior; la app no los usa.)

## Estructura

| Qué | Dónde |
| --- | --- |
| Plugin Capacitor `Downloader`: getInfo, download, cancel, unión y guardado | `android/app/src/main/java/com/bajayoutube/app/DownloaderPlugin.java` |
| Pedidos HTTP de NewPipeExtractor (OkHttp, User-Agent de escritorio) | `android/app/src/main/java/com/bajayoutube/app/DownloaderImpl.java` |
| Dependencias (NewPipeExtractor, OkHttp) y variantes `standard` / `fire` | `android/app/build.gradle` |
| minSdk base (28) que también usan las librerías de Capacitor | `android/variables.gradle` |
| Permisos (INTERNET, WRITE_EXTERNAL_STORAGE con `maxSdkVersion="28"`) | `android/app/src/main/AndroidManifest.xml` |
| Cliente en la web | `src/api.js` |

## Contrato con `src/api.js`

| Llamada | Respuesta |
| --- | --- |
| `getInfo({ id })` | `{ id, title, author, thumbnail, formats: [{ id, kind: 'video'\|'audio', container, quality, note, size, recommended? }] }` |
| `download({ id, format, downloadId })` | `{ name, size, uri }` cuando el archivo quedó en Descargas/bajarYoutube |
| Evento `progress` | `{ downloadId, loaded, total }` |
| `cancel({ downloadId })` | `download` rechaza con `code === 'CANCELLED'` |
| `readClipboard()` | `{ text }` (`""` si está vacío); rechaza con "No se pudo leer el portapapeles." |

Errores: la promesa rechaza con el mensaje ya en español (`errorMessage()`); la web lo muestra tal cual. El genérico lleva `(Detalle: Clase: mensaje)` con la causa de fondo (14/12/2026). Fuera de la app no hay plugin: `getVideoInfo` avisa que hay que instalar el APK.

Ids de formato: `mp4|webm-<2160|1440|1080|720|480|360|240|144>`, `m4a-128`, `opus-160`. Si se agrega uno, tocar a la vez `getInfo` y `download` (y `FormatPicker.jsx` si cambia la forma).

## Reglas

- Recomendado: la primera calidad ≤ 1080 de cada contenedor y `m4a-128`.
- Descarga en bloques de 10 MB (`CHUNK`, parámetro `range=`): YouTube frena los pedidos largos.
- Video y audio separados → `mux()` con MediaMuxer, sin recodificar. El m4a se reempaqueta (DASH fragmentado); si falla, va tal cual. OPUS se guarda como `.webm`. No hay MP3 (haría falta recodificar).
- Temporales en `getCacheDir()`, borrados en `finally`. Cancelar marca el `Job` y corta el `Call` de OkHttp.
- Guardado: Android 10+ con MediaStore (`RELATIVE_PATH` Descargas/bajarYoutube, `IS_PENDING`). Android 9 (APK fire) con `saveLegacy()`: pide el permiso `storage` antes de descargar, escribe en la carpeta pública, evita nombres repetidos con " (1)" y avisa a `MediaScannerConnection`. Nombres pasados por `safeName()`.
- Cuando YouTube rompe la extracción, lo primero es subir la versión de NewPipeExtractor en `build.gradle`; explicar el motivo de cada cambio.
- `coreLibraryDesugaring` es `desugar_jdk_libs_nio:2.1.5`. No volver a `desugar_jdk_libs` sin `_nio`: no reescribe `URLDecoder.decode(String, Charset)` y da `NoSuchMethodError` en Android 9 (14/12/2026). Al subir NewPipeExtractor, probar la APK fire en Android 9.
- Portapapeles: la pantalla lo lee con `readClipboard()` del plugin, no con `navigator.clipboard` (el WebView de Fire OS lo bloquea; 14/12/2026).
- Sin dependencias nuevas sin aprobación. Sin secretos en el repo.

## Validar

Compilar las dos variantes (skill `validar-cambios`). La descarga real solo se prueba instalando la APK en un equipo.
