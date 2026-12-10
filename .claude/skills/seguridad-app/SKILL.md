---
name: seguridad-app
description: Checklist de seguridad defensiva de bajá (servidor de descargas, yt-dlp, CORS, cookies y secretos en Render, workflow de GitHub Pages, XSS y dependencias). Usar al revisar cambios sensibles o pedir una auditoría. Complementa a la skill integrada security-review.
---

# Seguridad de la aplicación

Solo análisis defensivo sobre el repo. Nunca copiar un secreto a un informe.

## Servidor (`server/server.js`)

- [ ] `spawn` con array de argumentos, sin shell.
- [ ] `id` y `format` validados con `ID_RE` y `FORMAT_RE` antes de cualquier llamada a yt-dlp; ningún otro parámetro del query llega a los argumentos.
- [ ] Nombre del archivo controlado por yt-dlp (`-o '%(title).150B.%(ext)s'`) dentro de la carpeta temporal; `Content-Disposition` con `filename*` codificado.
- [ ] Carpeta temporal borrada en `finally` y yt-dlp terminado si el cliente corta.
- [ ] `ALLOWED_ORIGIN` configurado en Render (si falta queda `*`).
- [ ] El `detail` de los errores no expone rutas de secretos ni cookies.
- [ ] Abuso: no hay autenticación ni límite de pedidos; evaluar si hace falta según el uso.

## Secretos

- [ ] Cookies de YouTube solo como Secret File de Render (`COOKIES_FILE`), nunca trackeadas (`git ls-files`).
- [ ] Nada secreto en variables `VITE_*` (terminan en el bundle público); `VITE_API_BASE` es pública por diseño.
- [ ] `.env` en `.gitignore`.

## CI (`.github/workflows/deploy.yml`)

- [ ] Permisos mínimos: `contents: read`, `pages: write`, `id-token: write`.
- [ ] Sin `${{ }}` interpolado dentro de `run` con datos controlables (títulos de PR, ramas).
- [ ] Acciones oficiales con versión fija.

## Front

- [ ] Sin `dangerouslySetInnerHTML` con datos externos (título y autor del video).
- [ ] Iframe de `youtube-nocookie.com`; links externos con `rel="noopener noreferrer"`.
- [ ] Object URLs de las descargas liberadas con `URL.revokeObjectURL`.

## Claude Code

- [ ] `.claude/settings*.json` sin reglas `allow` que permitan comandos destructivos.

## Dependencias

`npm audit --omit=dev` (solo lectura); reportar, no actualizar sin aprobación. El servidor no tiene dependencias npm; yt-dlp se actualiza solo al arrancar (`yt-dlp -U`).

## Formato del hallazgo

Severidad · archivo:línea · qué controla el atacante · qué obtiene · mitigación · ¿nuevo o preexistente?
