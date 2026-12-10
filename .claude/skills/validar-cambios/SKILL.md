---
name: validar-cambios
description: Qué validaciones existen en bajá y cómo correrlas (build de Vite, chequeo del servidor, capturas, servidor con yt-dlp simulado), qué no se puede verificar desde aquí (la descarga real de YouTube) y cómo reportarlo con honestidad. Usar al terminar cualquier cambio de código, antes de entregar.
---

# Validar un cambio

**No hay pruebas automatizadas, ni lint, ni TypeScript.** Agregar un framework se propone, no se instala sin aprobación.

## Validación automática

Correr **en primer plano**, sin pipes que oculten la salida, y reportar el resultado real:

| Paso | Comando |
| --- | --- |
| Build de producción (web) | `npm run build` |
| Sintaxis del servidor | `node --check server/server.js` |
| Vista (si cambió la UI) | `npm run build` + `npx vite preview` y captura con Edge headless a 1280 y 390 px |
| Rutas del servidor (si cambió) | servidor local con `YTDLP` apuntando a un yt-dlp simulado |

Si ya hay un `npm run dev` del usuario corriendo, no levantar otro (Vite lo bloquea).

Archivos cambiados: `git diff --name-only` y `git ls-files --others --exclude-standard`.

Si algo falla, distinguir **nuevo** (en archivos tocados) de **preexistente**. Nunca `git stash`/`git checkout` para comparar: usar `git show HEAD:<archivo>`.

## Lo que NO se puede verificar desde aquí — decirlo siempre

- **La descarga real de YouTube**: solo contra el servidor de Render, después del push del usuario. En esta PC no se corre el yt-dlp ni el ffmpeg reales ni `docker build`.
- **El deploy de Pages y de Render**: lo hacen GitHub Actions y Render al pushear.

## Pruebas manuales para la entrega

Lista corta para el usuario, en https://josegalvez1985.github.io/bajayoutube/: link válido, youtu.be, Shorts, inválido y privado; un video y un audio; cancelar una descarga; celular.

## Formato del reporte

| Verificación | Resultado |
| --- | --- |
| `npm run build` | ✅ / ❌ (nuevos: …) |
| `node --check server/server.js` | … |
| Capturas | … |
| Descarga real | no verificable aquí: probar … |

"Pasó" solo si se corrió y se vio la salida.
