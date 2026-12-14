---
name: publicar-apk
description: Cómo se publica bajarYoutube (push a main → workflow "Compilar APK" genera bajayoutube-apk y bajayoutube-fire-apk), qué revisar antes de pushear, cómo verificar que llegó, cómo instalar y cómo volver atrás. Usar antes de pushear, cuando falla la compilación en Actions, o al tocar build-apk.yml, Gradle o capacitor.config.json.
---

# Publicar la APK

## Lo esencial

- `.github/workflows/build-apk.yml` corre en cada push a `main` (o "Run workflow"): `npm ci`, `npm run build`, `npx cap sync android` y `./gradlew assembleStandardDebug assembleFireDebug`.
- Sube dos artefactos: `bajayoutube-apk` (`app-standard-debug.apk`, Android 10+) y `bajayoutube-fire-apk` (`app-fire-debug.apk`, Android 9 / Fire OS 7). Borra los de corridas anteriores (permiso `actions: write`).
- Son APK debug, sin keystore ni secrets. Las dos usan el paquete `com.bajayoutube.app`.
- **Claude nunca hace commit ni push**: los hace el usuario a mano.
- `deploy.yml` (Pages) y `render.yaml` (Render) son de la versión anterior y se siguen publicando con el push; la app no los usa.

## Antes de pushear

- [ ] Validación verde (skill `validar-cambios`): las dos variantes compilan.
- [ ] `git status` sin archivos ajenos a la tarea; nada de `.env`, `dist/`, `android/app/build/` ni keystores.
- [ ] Qué se va a publicar: `git log origin/main..HEAD --oneline`.
- [ ] Resumen corto para el usuario: qué cambia y riesgos.

## Verificar que llegó

1. Workflow "Compilar APK" en verde (`gh run list --limit 5` si `gh` está autenticado; si no, pestaña Actions).
2. La corrida tiene los dos artefactos y no quedan los viejos.
3. Instalar: bajar el .zip del artefacto, pasar el `.apk` al equipo y permitir "Instalar apps desconocidas" (Fire: **Configuración > Seguridad y privacidad > Aplicaciones de fuentes desconocidas**). Con USB: `adb install -r <archivo.apk>`; si da `INSTALL_FAILED_UPDATE_INCOMPATIBLE` (firma distinta a la de Actions), desinstalar primero: se borran los datos de la app (14/12/2026).
4. Prueba real: buscar un video y bajar un video y un audio.

## Volver atrás

`git revert <commit>` + push (lo hace el usuario); el workflow genera APK nuevas.

## Prohibido sin aprobación explícita

Push, `gh workflow run`, `gh run rerun`, cambiar Settings, variables o secrets de GitHub, borrar corridas o artefactos a mano.
