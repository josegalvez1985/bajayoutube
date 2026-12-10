---
name: deploy-web
description: Cómo se publica TuSolo (cualquier push → paquete firmado como artifact: AAB; en `main` se sube a la prueba cerrada de Play Console; queda solo el último), qué revisar antes de pushear, cómo verificar que llegó y cómo volver atrás. Usar antes de pushear, cuando el APK o el AAB no salen bien o al tocar build-apk.yml, build-aab.yml, vite.config.ts o capacitor.config.ts.
---

# Despliegue

> **Desde el 02/12/2026 TuSolo es solo app móvil (sin web)**: GitHub Pages queda fuera del producto (`deploy.yml` se eliminó el 02/12/2026).

## Lo esencial

- No hay Release: solo `build-aab.yml` (decisión del 02/12/2026). Desde el 04/12/2026 el CI genera el AAB firmado (`PACKAGE: aab` en `build-aab.yml`, artifact `tusolo-<versionName>-aab`) y, en los push a `main` con el secret `PLAY_SERVICE_ACCOUNT_JSON`, lo sube a la prueba cerrada de Play Console (pista personalizada `Prueba cerrada - 02-12-2026`, id `02-12-2026` en la API, `status: completed`: se publica sola a los verificadores). Ya no se genera APK.
- **Cualquier push (cualquier rama)**: `build-aab.yml` deja el AAB firmado como artifact `tusolo-<versionName>-aab`. Solo los push a `main` (con el secret `PLAY_SERVICE_ACCOUNT_JSON`) lo publican en la prueba cerrada `Prueba cerrada - 02-12-2026` (id `02-12-2026`, status `completed`, sin pasos manuales).
- **Claude nunca hace commit ni push**: los hace el usuario a mano.
- El paquete (AAB) es el producto real: la web sola no extrae audio (necesita el plugin nativo).

## Antes de pushear

- [ ] Validación verde (skill `validar-cambios`), incluido `npm run build`.
- [ ] `git status` sin archivos ajenos a la tarea; nada de keystores, `.apk`, `.env`.
- [ ] Qué se va a publicar: `git log origin/main..HEAD --oneline`.
- [ ] Resumen corto para el usuario: qué cambia y riesgos.

## Verificar que llegó

1. `gh run list --limit 5`: el run `build-aab` del commit en verde (`gh run view <id> --log-failed` si falló).
2. Artifact `tusolo-<versionName>-aab` en la corrida; los anteriores se borran solos. En `main`, el resumen de la corrida indica si se publicó en la prueba cerrada.
3. Paquete: artifact descargable en la corrida de `build-aab`, con `versionCode` nuevo.

## Volver atrás

`git revert <commit>` + push (lo hace el usuario): genera de nuevo el paquete con el estado anterior.

## Prohibido sin aprobación explícita

Push, `gh workflow run`, `gh run rerun`, cambiar Settings o secrets de GitHub, borrar releases o artefactos, subir el AAB a Play Console a mano (en `main` lo hace el CI).
