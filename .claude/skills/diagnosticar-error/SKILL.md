---
name: diagnosticar-error
description: Diagnóstico sistemático de un error en bajarYoutube — ubicar si está en la compilación (Gradle, Actions), el plugin nativo, NewPipeExtractor/YouTube, el equipo (Android 9, Fire OS) o la pantalla — antes de corregir. Usar cuando el usuario diga "no funciona", "da error", "no descarga", "no instala" o pegue un mensaje de error.
---

# Diagnosticar un error

Primero ubicar la capa; después corregir. Sin evidencia de la causa no se propone arreglo.

## 0. ¿Qué versión corre?

- ¿El último "Compilar APK" terminó en verde? ¿El usuario instaló la APK de esa corrida, y la variante correcta (standard o fire)?
- Un cambio no llega sin push del usuario y reinstalación.

## 1. Reproducir

Link exacto, formato y calidad elegidos, mensaje en pantalla, equipo y versión de Android. Con el equipo por USB: `adb logcat` muestra la excepción real.

## 2. Mapa de síntomas

| Síntoma | Capa probable | Dónde mirar |
| --- | --- | --- |
| "bajarYoutube funciona como app de Android…" | Pantalla | Se abrió en un navegador, no en la app |
| "Ese enlace no es de un video de YouTube…" | Pantalla | `parseVideoId` en `src/youtube.js` |
| "YouTube pidió una verificación…" | YouTube | ReCaptcha / "not a bot": esperar o cambiar de red |
| "No se pudo procesar el video…" con todos los videos | NewPipeExtractor | YouTube cambió: subir la versión en `android/app/build.gradle`; `adb logcat` para la causa |
| "El video es privado." / "…restricción de edad." | Video | Restricción del video |
| "El video no está disponible…" | Video | Eliminado o bloqueado en la región |
| "Ese formato no está disponible…" | Plugin | Calidad que el video no tiene: `pickVideo` / `bestAudio` |
| "No hay conexión…" | Red | `IOException`: internet del equipo |
| La descarga no muestra % | Plugin | Evento `progress` sin `total` y `format.size` en 0 (`streamSize`) |
| "Sin permiso para guardar en Descargas…" | Android 9 | Permiso de almacenamiento negado: activarlo en Configuración |
| La APK no instala en una Fire ("error al analizar el paquete") | Variante | Fire OS 7 = Android 9: usar la APK fire |
| La app abre en blanco en una Fire | WebView | WebView de Amazon viejo: actualizarlo desde la Appstore |
| WEBM falla en Android 9 | MediaMuxer | Unión WEBM en Android 9: bajar en MP4 |
| `minSdkVersion 28 cannot be smaller than version 29 declared in library [:capacitor-android]` | Build | `minSdkVersion` de `android/variables.gradle` tiene que ser 28; `standard` fija 29 en su flavor |
| La APK no tiene la pantalla nueva | Build | Faltó `npm run build` + `npx cap sync android` antes de Gradle |
| No aparece un artefacto en Actions | CI | Rutas de `upload-artifact` en `build-apk.yml` vs. `outputs/apk/{standard,fire}/debug/` |
| "Found another Vite serve process" | Local | Ya hay un `npm run dev` corriendo en el proyecto |
| Acentos rotos (á → Ã¡) en un archivo | Edición | Se usó `Get-Content`/`Set-Content` de PowerShell 5.1 sobre UTF-8: no hacerlo |

## 3. Hipótesis

Ordenadas por probabilidad, con evidencia a favor/en contra y la prueba de solo lectura que la descarta.

## 4. Entregar

Causa raíz (o la más probable, marcada como tal), evidencia, corrección mínima y cómo verificarla. Si la falla es nueva, sumar su fila al mapa.
