---
name: android-nativo
description: Convenciones de la capa nativa Android de TuSolo — plugin Capacitor YoutubePlugin.java, DownloaderImpl.java, NewPipeExtractor, build.gradle y capacitor.config.ts, y el contrato con src/lib/youtube.ts. Usar al crear o modificar el plugin, cambiar lo que devuelve, actualizar NewPipeExtractor o diagnosticar fallas de extracción de YouTube.
---

# Capa nativa Android

## Mapa

| Qué | Dónde |
| --- | --- |
| Plugin `Youtube` (`extractAndDownload`) | `android/app/src/main/java/com/tusolo/app/YoutubePlugin.java` |
| Downloader HTTP de NewPipe (OkHttp) | `android/app/src/main/java/com/tusolo/app/DownloaderImpl.java` |
| Registro del plugin | `android/app/src/main/java/com/tusolo/app/MainActivity.java` |
| Dependencias, firma, versión | `android/app/build.gradle` (`NewPipeExtractor`, `okhttp`, `versionCode`) |
| Config Capacitor | `capacitor.config.ts` (`appId com.tusolo.app`, `webDir dist`) |
| Contrato del lado web | `src/lib/youtube.ts` (`ExtractResult`, `classifyError`) |
| Íconos y pantalla de inicio | `res/mipmap-*` (adaptativo sin `inset`, con `monochrome`), `res/drawable/splash.xml` + `drawable-*dpi/splash_logo.png`, `res/values/colors.xml` (`splash_background`); se regeneran con `scripts/generar-iconos.cjs`, no a mano ni con `@capacitor/assets` |

## Contrato `extractAndDownload({ url })`

Devuelve `{ path, absolutePath, title, duration, mimeType, bitrate }`:
- `path`: nombre del archivo relativo a `Directory.Cache` (el front lo lee con `Filesystem.readFile`).
- `absolutePath`: para `Capacitor.convertFileSrc` (reproducción).
- Errores con `call.reject(mensaje)`; el mensaje debe contener palabras que `classifyError` reconozca (`private`/`403`, `no se encontraron streams`/`no audio`, `network`/`timeout`/`unknownhost`/`connect`, `decode`).

Si cambia un campo, cambia los dos lados en el mismo cambio.

## Reglas

- Red y escritura de archivos fuera del hilo principal; siempre `resolve` o `reject`.
- Cuando YouTube rompe la extracción, lo primero es subir `NewPipeExtractor` a la última versión (`com.github.TeamNewPipe:NewPipeExtractor:<versión>`).
- Ningún secreto nuevo en `build.gradle` ni en el código: por variables de entorno / secrets de GitHub.
- Cualquier cambio nativo (o de la web, porque va empaquetada) requiere un APK nuevo.

## Al terminar

- [ ] `src/lib/youtube.ts` coincide con lo que devuelve el plugin.
- [ ] Indicar qué probar en el teléfono (link válido, privado, sin red).
- [ ] El build lo hace el CI al pushear o la skill `build-apk`.
