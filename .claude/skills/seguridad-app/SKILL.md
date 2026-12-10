---
name: seguridad-app
description: Checklist de seguridad defensiva de TuSolo (firma del APK y secretos, workflows de GitHub Actions, plugin nativo, configuración de Capacitor, XSS y dependencias). Usar al revisar cambios sensibles o pedir una auditoría. Complementa a la skill integrada security-review.
---

# Seguridad de la aplicación

Solo análisis defensivo sobre el repo. Nunca copiar un secreto a un informe.

## Firma y secretos

- [ ] Keystores (`*.keystore`, `*.jks`), `keystore-base64.txt` y contraseñas **no** trackeados (`git ls-files`). Hoy lo están: pendiente conocido grave.
- [ ] `android/app/build.gradle` sin contraseñas por defecto en el código; solo variables de entorno.
- [ ] Nada secreto en variables `VITE_*` (terminan en el bundle público).

## CI (`.github/workflows/`)

- [ ] Permisos mínimos: `contents: read`; `actions: write` solo para borrar paquetes viejos (`build-aab.yml`).
- [ ] Sin `${{ }}` interpolado dentro de `run` con datos controlables (títulos de PR, ramas).
- [ ] Acciones de terceros con versión fija.
- [ ] `PLAY_SERVICE_ACCOUNT_JSON` solo como secret: nunca en el repo ni en logs.

## Modelos y licencias

- [ ] Modelos (`public/basic-pitch/`) empaquetados en el repo; nunca cargados desde CDN ni de internet (ruta local vía `BASE_URL`).
- [ ] Licencias de dependencias permisivas (MIT, Apache-2.0, BSD, ISC). Nada AGPL, GPL ni no comercial: la app es paga. Revisar el campo `license` de `package-lock.json` en cada alta o actualización.
- [ ] El audio se analiza en el teléfono: ninguna API externa recibe el audio.

## Nativo (`YoutubePlugin.java`, `capacitor.config.ts`)

- [ ] Solo se aceptan URLs de YouTube (validación también del lado nativo, no solo `isValidYoutubeUrl`).
- [ ] Archivos escritos solo en caché, con nombre controlado (sin path traversal desde el título).
- [ ] `allowMixedContent` justificado o desactivado.

## Front

- [ ] Sin `dangerouslySetInnerHTML` con datos externos (título del video).
- [ ] Nombre del `.txt` saneado (ya se hace en `downloadTab`).
- [ ] Links externos con `rel="noopener noreferrer"`.

## Claude Code

- [ ] `.claude/settings*.json` sin reglas `allow` que permitan comandos destructivos.

## Dependencias

`npm audit --omit=dev` (solo lectura); reportar, no actualizar sin aprobación.

## Formato del hallazgo

Severidad · archivo:línea · qué controla el atacante · qué obtiene · mitigación · ¿nuevo o preexistente?
