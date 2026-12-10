---
name: diagnosticar-error
description: Diagnóstico sistemático de un error en TuSolo — ubicar si está en el despliegue/APK, la extracción nativa de YouTube (NewPipe), la lectura/decodificación del audio, la detección de notas o la UI — antes de corregir. Usar cuando el usuario diga "no funciona", "da error", "no descarga", "no detecta notas" o pegue un mensaje de error.
---

# Diagnosticar un error

Primero ubicar la capa; después corregir. Sin evidencia de la causa no se propone arreglo.

## 0. ¿Qué versión corre?

- ¿Web o APK? En la web la descarga **no** funciona por diseño.
- ¿La versión instalada es la del último paquete del CI? (`gh run list --workflow build-aab.yml --limit 3`). Un cambio no llega al teléfono sin un paquete nuevo: en `main` el CI lo sube a la prueba cerrada (si la pista tiene Publicación administrada, hay que tocar Publicar cambios).

## 1. Reproducir

Link exacto, rango elegido, afinación, mensaje en pantalla. En la app instalada, logs con `chrome://inspect` (WebView) o `adb logcat`.

## 2. Mapa de síntomas

| Síntoma | Capa probable | Dónde mirar |
| --- | --- | --- |
| "Esta función requiere la app instalada en Android" | Plataforma | Se abrió la web, no el APK |
| Falla la extracción con videos públicos que antes andaban | NewPipe | YouTube cambió: subir `NewPipeExtractor` en `android/app/build.gradle` |
| "El video es privado o no está disponible" | YouTube/NewPipe | Video privado, con restricción de edad o región; o 403 de NewPipe desactualizado |
| "Este video no tiene pista de audio" | Plugin | Sin streams de audio en `YoutubePlugin.java` |
| "No se pudo decodificar el audio" | WebView | Formato no soportado por `decodeAudioData` o archivo incompleto |
| "No se detectaron notas claras" | Análisis | Primero la sección "Sin notas" de abajo. Si el DSP tampoco halla nada: umbrales `gateDb` (volumen) y `clarityThr` (claridad) en `detectPitch`; `minClarity` lo fija el llamador; rango; mezcla con mucho acompañamiento |
| Sin notas en la tablatura de solo, sin mensaje claro | Basic Pitch | Ver "Sin notas" abajo |
| Solo lento | Rendimiento | Basic Pitch corre por ventanas de ~2 s con webgl: el tiempo crece con el rango. Acotar el rango con Inicio/Fin; el backend CPU (`allowCpu`) es solo para pruebas y muy lento |
| Letra mal escrita, en fragmentos o de otra canción | Letras | Fuente en `src/lib/lyrics.ts`: si vino de subtítulos automáticos de YouTube, los errores de palabras no se corrigen (se avisa en pantalla); la longitud de línea y el corte por pausa están en `mergeShortCues`. Si LRCLIB trae otra canción, revisar el filtro de duración (20 s) y el título que deja `cleanTitle` |
| Notas bajo "♪" que no aparecen | Tramos instrumentales | Solo con letra sincronizada y huecos de 4 s o más (`findInstrumentalGaps` en `soloTranscriber.ts`). Si Basic Pitch no carga, no se muestra nada y no hay error |
| "Track(s) could not be found" (CI, subida a Play) | CI | El input `tracks` de `build-aab.yml` no es el id de la pista: usar el id de la lista de pistas disponibles de la API (hoy `02-12-2026`, no el nombre visible) |
| Notas en trastes absurdos | Tablatura | Afinación elegida, `placeAll`/`maxFret` en `audioAnalyzer.ts` |
| Historial roto tras un cambio | Datos locales | Forma de `HistoryEntry` cambió sin subir `STORAGE_KEY` |
| Workflow APK o AAB en rojo | CI | Secrets de firma o Gradle: `gh run view <id> --log-failed` |
| "Correo o contraseña incorrectos" / 400 `INVALID_LOGIN_CREDENTIALS` en `accounts:signInWithPassword` | Cuenta (Firebase Auth) | No es la app: Firebase respondió. Contraseña distinta o cuenta creada con Google (sin contraseña): ver el proveedor en Firebase Console → Authentication → Usuarios. App Check bloqueando daría 401 |
| "El correo no es válido" con un correo correcto | Validación | Regex de correo con barras invertidas perdidas (`[^s@]` rechaza toda "s"; pasó en `recuperar.tsx`, corregido el 04/12/2026). Usar `/^[^\s@]+@[^\s@]+\.[^\s@]+$/` como en `registro.tsx` |
| Falla "Continuar con Google" en la versión de Play | Firma | Play firma con su clave: agregar SHA-1 y SHA-256 de "Certificado de la clave de firma de apps" (Play Console → Integridad de la app) en Firebase y bajar `google-services.json` |
| "Version code N has already been used" (Play rechaza el AAB) | CI / versión | `VERSION_CODE` se calcula en un paso de shell de `build-aab.yml` como `GITHUB_RUN_NUMBER * 10 + GITHUB_RUN_ATTEMPT`; un re-run o un nuevo Run workflow genera un código mayor |

## Sin notas en la tablatura de solo

1. ¿WebGL disponible? Si no, `getBasicPitch` lanza "Sin backend de TF.js" (`src/utils/neuralChroma.ts`).
2. ¿Cargó el modelo? `public/basic-pitch/model.json` y su shard tienen que estar en el paquete. Mirar el `console.warn` "Basic Pitch no disponible" (`src/utils/soloTranscriber.ts`).
3. ¿Cayó al DSP? Ese mismo aviso indica el respaldo: `src/routes/index.tsx` usa `detectPitch` si Basic Pitch falla o no halla notas de guitarra.

## 3. Hipótesis

Ordenadas por probabilidad, con evidencia a favor/en contra y la prueba de solo lectura que la descarta.

## 4. Entregar

Causa raíz (o la más probable, marcada como tal), evidencia, corrección mínima y cómo verificarla. Si la falla es nueva, sumar su fila al mapa.
