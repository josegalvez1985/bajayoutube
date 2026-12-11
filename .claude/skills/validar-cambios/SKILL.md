---
name: validar-cambios
description: Qué validaciones existen en bajarYoutube y cómo correrlas (build de Vite, sync de Capacitor, compilación de las APK standard y fire, capturas), qué no se puede verificar desde aquí (la descarga real en un equipo) y cómo reportarlo con honestidad. Usar al terminar cualquier cambio de código, antes de entregar.
---

# Validar un cambio

**No hay pruebas automatizadas, ni lint, ni TypeScript.** Agregar un framework se propone, no se instala sin aprobación.

## Validación automática

Correr **en primer plano** y reportar el resultado real. Requisitos locales: Node 24, JDK 21, SDK de Android en `ANDROID_HOME`.

| Paso | Comando |
| --- | --- |
| Build de la web | `npm run build` |
| Copiar la web al proyecto Android | `npx cap sync android` |
| Compilar las dos APK (si cambió algo de `android/` o la web) | `cd android && ./gradlew.bat assembleStandardDebug assembleFireDebug` |
| minSdk y permisos de cada APK (si cambió Gradle o el manifest) | `aapt2 dump badging <apk>` (en `$ANDROID_HOME/build-tools/<versión>/`) |
| Vista (si cambió la UI) | `npm run build` + `npx vite preview` y captura con Edge headless a 1280 y 390 px |

Las APK quedan en `android/app/build/outputs/apk/{standard,fire}/debug/`. Si ya hay un `npm run dev` del usuario corriendo, no levantar otro (Vite lo bloquea).

Archivos cambiados: `git diff --name-only` y `git ls-files --others --exclude-standard`.

Si algo falla, distinguir **nuevo** (en archivos tocados) de **preexistente**. Nunca `git stash`/`git checkout` para comparar: usar `git show HEAD:<archivo>`.

## Lo que NO se puede verificar desde aquí — decirlo siempre

- **La descarga real de YouTube**: solo instalando la APK en un equipo. Si hay uno conectado por USB, `adb` está en `$ANDROID_HOME/platform-tools` (`adb devices`, `adb install -r`, `adb logcat`); si no, queda para el usuario.
- **Fire OS 7 (Android 9)**: permiso de almacenamiento, guardado con `saveLegacy()`, WebView de Amazon y WEBM.
- **La compilación en Actions**: la hace GitHub al pushear.

## Pruebas manuales para la entrega

Lista corta para el usuario, en el teléfono y, si aplica, en la tablet Fire: link válido, youtu.be, Shorts, inválido y privado; un video y un audio; cancelar una descarga; el archivo aparece en Descargas/bajarYoutube.

## Formato del reporte

| Verificación | Resultado |
| --- | --- |
| `npm run build` | ✅ / ❌ (nuevos: …) |
| APK standard y fire | … |
| Capturas | … |
| Descarga real | no verificable aquí: probar … |

"Pasó" solo si se corrió y se vio la salida.
