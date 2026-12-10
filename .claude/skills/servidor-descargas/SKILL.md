---
name: servidor-descargas
description: Convenciones del servidor de descargas de bajá — server/server.js (Node 24, módulo http, yt-dlp con spawn), rutas /info y /download, formatos, errores, variables de entorno, Dockerfile y render.yaml, y el contrato con src/api.js. Usar al crear o modificar el servidor, cambiar formatos o argumentos de yt-dlp, o diagnosticar fallas de extracción de YouTube.
---

# Servidor de descargas

## Estructura

| Qué | Dónde |
| --- | --- |
| Servidor HTTP (sin dependencias npm) | `server/server.js` |
| Imagen Docker: Node 24 slim + ffmpeg + binario `yt-dlp_linux`; `yt-dlp -U` al arrancar | `server/Dockerfile` |
| Servicio en Render (`bajayoutube-api`, plan free, health `/health`) | `render.yaml` |
| Cliente en la web (`getVideoInfo`, `downloadFormat`, `DEMO_FORMATS`) | `src/api.js` |

## Rutas

| Ruta | Qué hace |
| --- | --- |
| `/` | Redirige (302) a la página de GitHub Pages |
| `/health` | `ok` para el health check de Render |
| `/info?id=<11 chars>` | Corre `yt-dlp -J` y devuelve id, título, autor, miniatura y formatos agrupados por altura (`HEIGHTS`) con tamaño estimado y recomendado (≤ 1080 y `mp3-192`) |
| `/download?id=…&format=…` | Baja a una carpeta temporal, manda el archivo con `Content-Length` y `Content-Disposition` (`filename*`) y borra la carpeta |

Ids de formato (`FORMAT_RE`): `mp4|webm-<2160…144>`, `mp3-320|192|128`, `m4a-128`, `opus-160`. Si se agrega uno, actualizar a la vez `FORMAT_RE`, `info()`, `download()` y `DEMO_FORMATS` en `src/api.js`.

## Variables de entorno

| Variable | Para qué |
| --- | --- |
| `PORT` | Puerto (Render lo fija) |
| `ALLOWED_ORIGIN` | Origen permitido por CORS: `https://josegalvez1985.github.io` (sin barra) |
| `COOKIES_FILE` | Opcional: cookies.txt de YouTube como Secret File (`/etc/secrets/cookies.txt`); se copia a un temporal porque `/etc/secrets` es de solo lectura |
| `FFMPEG` | Opcional: ruta de ffmpeg (`--ffmpeg-location`) |
| `YTDLP` | Opcional: ruta de yt-dlp; sirve para probar con un yt-dlp simulado |

## Reglas

- `spawn` con array de argumentos, nunca shell. Validar `id` (`ID_RE`) y `format` (`FORMAT_RE`) antes de llamar a yt-dlp.
- Argumentos base: `--no-playlist --js-runtimes node`. Calidad con `-S res:<q>` (toma el lado menor, así los videos verticales funcionan).
- Errores siempre JSON `{ error }` en español, clasificados en `ytError`: bot → 503, 429/captcha/IP bloqueada → 503, privado o con edad → 403, formato no disponible → 422, no disponible → 404, resto → 502 con `detail` (`[yt-dlp <versión>]` + primeros 2000 caracteres) para diagnosticar.
- Temporales en `os.tmpdir()`, borrados en `finally`; si el cliente corta (`res.on('close')`), matar yt-dlp.
- CORS: `Access-Control-Expose-Headers` incluye `Content-Length` y `Content-Disposition`; `OPTIONS` responde 204.
- Sin dependencias npm. Sin secretos en el repo.

## Validar

`node --check server/server.js`. Para probar rutas sin YouTube: levantar el servidor con `YTDLP` apuntando a un yt-dlp simulado. **No** correr el yt-dlp ni el ffmpeg reales en esta PC ni `docker build` (no autorizado). La prueba real es contra Render después del push del usuario.
