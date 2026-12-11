---
name: seguridad-app
description: Checklist de seguridad defensiva de bajarYoutube (plugin nativo, permisos del manifest, guardado de archivos, workflow de la APK, WebView y dependencias). Usar al revisar cambios sensibles o pedir una auditoría. Complementa a la skill integrada security-review.
---

# Seguridad de la aplicación

Solo análisis defensivo sobre el repo. Nunca copiar un secreto a un informe.

## Plugin nativo (`DownloaderPlugin.java`)

- [ ] `id` y `format` que llegan de la web validados antes de usarlos (formatos conocidos, `isKnownHeight`).
- [ ] Nombre del archivo tomado del título del video pasado por `safeName()` (sin `/`, `\`, `..`, controles; ≤ 240 bytes).
- [ ] `saveLegacy()` escribe solo dentro de Descargas/bajarYoutube y no pisa archivos existentes.
- [ ] Temporales en `getCacheDir()` borrados en `finally`; cancelar corta el pedido.
- [ ] Mensajes de error genéricos en español: sin rutas ni trazas hacia la web.

## Manifest y permisos

- [ ] Permisos mínimos: `INTERNET` y `WRITE_EXTERNAL_STORAGE` con `maxSdkVersion="28"` (solo Android 9).
- [ ] `FileProvider` con `exported="false"`; revisar que `file_paths.xml` no exponga más de lo necesario.
- [ ] `MainActivity` exportada solo por el launcher.

## APK y CI (`.github/workflows/build-apk.yml`)

- [ ] APK debug sin firmar para tienda: aceptable para uso personal; no distribuir como versión final.
- [ ] Sin keystores ni contraseñas en el repo (`git ls-files`).
- [ ] Permisos del workflow: `contents: read` y `actions: write` (solo para borrar artefactos viejos).
- [ ] Sin `${{ }}` interpolado dentro de `run` con datos controlables (títulos de PR, ramas).
- [ ] Acciones oficiales con versión fija.

## Pantalla (WebView)

- [ ] Sin `dangerouslySetInnerHTML` con datos externos (título y autor del video).
- [ ] Iframe de `youtube-nocookie.com`; links externos con `rel="noopener noreferrer"`.

## Claude Code

- [ ] `.claude/settings*.json` sin reglas `allow` que permitan comandos destructivos.

## Dependencias

`npm audit --omit=dev` (solo lectura) y versiones de NewPipeExtractor / OkHttp en `android/app/build.gradle`; reportar, no actualizar sin aprobación.

`server/`, `render.yaml` y `deploy.yml` son de la versión anterior y la app no los usa; revisarlos solo si se pide.

## Formato del hallazgo

Severidad · archivo:línea · qué controla el atacante · qué obtiene · mitigación · ¿nuevo o preexistente?
