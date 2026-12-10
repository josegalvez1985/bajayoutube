# bajá

Pegás un enlace de YouTube y bajás el video o solo el audio, en el formato y la calidad que elijas.

- **Página:** https://josegalvez1985.github.io/bajayoutube/ (GitHub Pages)
- **Servidor de descargas:** https://bajayoutube-api.onrender.com (Render, plan gratis)

## Cómo está armado

| Parte | Carpeta | Dónde corre | Qué hace |
| --- | --- | --- | --- |
| Página | `src/`, `index.html` | GitHub Pages | Lee el enlace, muestra el video, los formatos y las descargas. |
| Servidor | `server/` | Render (Docker) | Usa yt-dlp y ffmpeg para leer el video y armar el archivo. |

GitHub Pages solo sirve archivos estáticos y YouTube no deja bajar videos desde el navegador, por eso las descargas pasan por el servidor. La página sabe dónde está el servidor por la variable `VITE_API_BASE`.

Formatos disponibles:

- **Video:** MP4 y WEBM, de 144p a 2160p (solo las calidades que ofrece cada video).
- **Audio:** MP3 (320, 192 y 128 kbps), M4A y OPUS.

## Trabajar en local

Requisitos: Node 24.

```
npm install
npm run dev
```

Abre en http://localhost:5173. Para que las descargas funcionen en local, creá un archivo `.env` en la raíz:

```
VITE_API_BASE=https://bajayoutube-api.onrender.com
```

Sin `.env`, la página busca videos y muestra título y miniatura, pero al bajar muestra "No se descargó".

`npm run build` genera la versión final en `dist/`.

## Publicar la página (GitHub Pages)

Se publica sola con cada push a `main`, usando `.github/workflows/deploy.yml`.

Configuración (una sola vez):

1. **Settings > Pages > Source:** GitHub Actions.
2. **Settings > Secrets and variables > Actions > Variables:** crear `VITE_API_BASE` con la dirección del servidor, sin `/` al final.

Si cambiás `VITE_API_BASE`, volvé a correr la publicación desde **Actions > Publicar en GitHub Pages > Run workflow**: la variable se lee al construir, no al abrir la página.

## Publicar el servidor (Render)

Se configura con `render.yaml` (Blueprint) y se actualiza solo con cada push a `main`.

Primera vez:

1. En render.com, **New > Blueprint** y elegir el repositorio `bajayoutube`.
2. Confirmar que el servicio `bajayoutube-api` diga plan **Free** y tocar **Deploy Blueprint**.
3. Cuando quede en **Live**, abrir `https://bajayoutube-api.onrender.com/health`: tiene que responder `ok`.

Rutas del servidor:

| Ruta | Respuesta |
| --- | --- |
| `/` | Redirige a la página. |
| `/health` | `ok` si el servidor está activo. |
| `/info?id=VIDEO_ID` | Título, autor, miniatura y formatos disponibles (JSON). |
| `/download?id=VIDEO_ID&format=FORMAT_ID` | El archivo. |

Variables de entorno del servidor:

| Variable | Para qué |
| --- | --- |
| `ALLOWED_ORIGIN` | Dominio que puede usar el servidor. Ya viene en `render.yaml`: `https://josegalvez1985.github.io`. |
| `COOKIES_FILE` | Ruta a un `cookies.txt` de YouTube, si YouTube bloquea al servidor (ver abajo). |

## Problemas comunes

**Abrir la dirección del servidor da 404 o redirige.**
Es normal: el servidor no tiene página propia. La página está en GitHub Pages.

**La primera búsqueda tarda casi un minuto.**
En el plan gratis, Render apaga el servidor tras 15 minutos sin uso y lo vuelve a prender con el primer pedido.

**"YouTube bloqueó al servidor" o error 502 al buscar un video.**
YouTube suele bloquear servidores en la nube. Para ver la causa exacta: Render > **bajayoutube-api** > **Logs**, líneas que empiezan con `ERROR:`. Si es el bloqueo:

1. Exportar las cookies de YouTube desde el navegador en formato `cookies.txt` (con una extensión como "Get cookies.txt LOCALLY"), con una sesión iniciada en YouTube.
2. En Render > **bajayoutube-api** > **Environment** > **Secret Files**, subirlo con el nombre `cookies.txt`.
3. Agregar la variable `COOKIES_FILE` = `/etc/secrets/cookies.txt` y guardar (Render vuelve a desplegar).

Si en los logs aparece `no such option: --js-runtimes`, borrar `'--js-runtimes', 'node'` de `baseArgs` en `server/server.js` y hacer push.

**"No se descargó: No hay un servidor de descargas configurado".**
Falta `VITE_API_BASE` en la publicación. Crearla (ver arriba) y volver a correr el workflow.

**La publicación de GitHub Pages falla con "No artifacts named github-pages".**
`upload-pages-artifact` y `deploy-pages` tienen que ir en versiones compatibles; en `deploy.yml` están las dos en v5.

**Videos en 4K que fallan o tardan mucho.**
El plan gratis de Render tiene poca memoria y disco; probá con 1080p o menos.
