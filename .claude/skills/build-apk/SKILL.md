---
name: build-apk
description: Genera el paquete Android de TuSolo (Capacitor, la web va empaquetada adentro): el CI genera el AAB en cada push y en `main` lo sube a la prueba cerrada de Play Console (ya no se genera APK). Usar cuando el usuario pida "genera el apk", "compila el apk", "build de Android", "hazme el instalable", "genera el aab" o "sube a Play Store". Cubre el camino normal (CI al pushear), el build local, las precondiciones y la entrega del archivo.
---

# Generar el paquete Android de TuSolo

El APK o el AAB **empaquetan la web** (`webDir: dist` en `capacitor.config.ts`, sin `server.url`): cualquier cambio de `src/` o nativo necesita un paquete nuevo (APK instalado a mano, o AAB subido a Play Console) para llegar a los teléfonos.

## 0. Camino normal: el CI

No se crea Release y el CI borra los paquetes de corridas anteriores (queda solo el último). Desde el 04/12/2026 el CI genera el AAB firmado (`PACKAGE: aab` en `build-aab.yml`, artifact `tusolo-<versionName>-aab`) y, en los push a `main` con el secret `PLAY_SERVICE_ACCOUNT_JSON`, lo sube a la prueba cerrada de Play Console (pista personalizada `Prueba cerrada - 02-12-2026`, id `02-12-2026` en la API, `status: completed`: se publica sola a los verificadores). Ya no se genera APK.


**Paquete del CI**: `.github/workflows/build-aab.yml` corre en cada push a cualquier rama y deja el artifact `tusolo-<versionName>-aab` (contiene `app-release.aab`, `PACKAGE: aab`) y en `main` lo publica en la prueba cerrada `Prueba cerrada - 02-12-2026` (id `02-12-2026`, status `completed`); retención 30 días. `VERSION_CODE` = `github.run_number * 10 + github.run_attempt` (un re-run no repite el código) y `VERSION_NAME` = `1.0.<n>`, que `android/app/build.gradle` lee del entorno: Play Store rechaza un `versionCode` repetido. Verificar con `gh run list --workflow build-aab.yml --limit 3`; bajar el artifact con `gh run download <id> -n tusolo-<versionName>-aab`.


## 1. Build local (solo si lo pide)

Precondiciones — comprobar antes, **sin instalar ni descargar nada sin preguntar**:

```powershell
java -version                      # JDK 21
Test-Path android\local.properties # sdk.dir del Android SDK (o ANDROID_HOME)
Test-Path tusolo-release.keystore  # clave de firma
```

Comandos, desde la raíz, **en primer plano y sin pipes** (timeout amplio):

```powershell
$env:VITE_BASE = "./"; npm run build
npx cap sync android
cd android; .\gradlew.bat assembleRelease   # o assembleDebug; para el AAB: bundleRelease
```

Definir `VERSION_CODE` (entero mayor que el último subido a Play Store) y `VERSION_NAME` antes de `bundleRelease`; si no, queda el valor por defecto de `build.gradle`.

La firma toma `KEYSTORE_PATH`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD` del entorno. **La clave no se puede regenerar**: una versión firmada con otra no se instala encima de la existente.

## 2. Antes de dar el AAB por bueno

- Verificar que el archivo exista:
  - APK: `android\app\build\outputs\apk\release\app-release.apk`
  - AAB: `android\app\build\outputs\bundle\release\app-release.aab`
- Si el paquete sale sin firmar, faltó la clave.
- Si Gradle falla, leer el error real y reportar la causa. Nunca "listo" con un build en rojo.

## 3. Entregar

Ruta del AAB para Play Console (en `main` el CI ya lo sube a la prueba cerrada; a mano: Producción o Pruebas → nueva versión). Ruta del APK solo si se pide (`assembleRelease`). Para versiones repartidas en local, subir `versionCode` / `versionName` en `android/app/build.gradle` o pasarlos por entorno.
