---
name: diagnosticar-error
description: Diagnóstico sistemático de un error en bajá — ubicar si está en el despliegue (Pages o Render), el servidor, yt-dlp/YouTube o la web — antes de corregir. Usar cuando el usuario diga "no funciona", "da error", "no descarga", "502" o pegue un mensaje de error.
---

# Diagnosticar un error

Primero ubicar la capa; después corregir. Sin evidencia de la causa no se propone arreglo.

## 0. ¿Qué versión corre?

- Web: ¿el último workflow de Pages terminó en verde? ¿El bundle (`index-XXXX.js`) es el nuevo?
- Servidor: ¿Render está **Live** con el último commit? Un cambio no llega sin push del usuario.

## 1. Reproducir

Link exacto, formato y calidad elegidos, mensaje en pantalla, error de la consola. Para el servidor: `curl -s -m 150 "https://bajayoutube-api.onrender.com/info?id=<id>"` y leer `detail` completo.

## 2. Mapa de síntomas

| Síntoma | Capa probable | Dónde mirar |
| --- | --- | --- |
| "No hay un servidor de descargas configurado (VITE_API_BASE)" | Build | La variable del repo no estaba al construir: revisarla y volver a correr el workflow |
| `{"error":"No existe esa ruta."}` (404) | Servidor | Ruta mal escrita; `/` redirige a Pages |
| El primer pedido tarda ~1 min o se corta | Render free | Servicio dormido: reintentar |
| 502 "No se pudo procesar el video" con `Failed to extract any player response` en `detail` | yt-dlp / YouTube | Leer las advertencias del `detail`: IP de datacenter bloqueada (cookies), yt-dlp viejo (redeploy), runtime JS (`--js-runtimes node`) o timeouts de red |
| 503 "not a bot" | YouTube | IP de Render marcada: cookies.txt como Secret File + `COOKIES_FILE` (no garantizado) |
| 503 "YouTube está limitando al servidor" | 429 / captcha | Esperar; cookies |
| 403 privado o con edad | Video | Restricción del video; con edad necesita cookies |
| 422 formato no disponible | Selector | Calidad que el video no tiene: revisar `info()` y `-S res:` |
| Error de CORS en la consola | Servidor | `ALLOWED_ORIGIN` debe ser exactamente `https://josegalvez1985.github.io` |
| La descarga no muestra % | Contrato | Falta `Content-Length` o no está en `Access-Control-Expose-Headers` |
| La pestaña se cuelga con videos largos o 4K | Navegador | El archivo se arma como Blob en memoria |
| Dice "Descargado" pero no hay archivo | Web | Revisar `downloadFormat` en `src/api.js` (no debe quedar ninguna simulación) |
| "No artifacts named github-pages" | CI | `upload-pages-artifact` y `deploy-pages` en la misma versión (v5) |
| Página en blanco o assets 404 en Pages | Build | `base: './'` en `vite.config.js` |
| "Found another Vite serve process" | Local | Ya hay un `npm run dev` corriendo en el proyecto |
| Acentos rotos (á → Ã¡) en un archivo | Edición | Se usó `Get-Content`/`Set-Content` de PowerShell 5.1 sobre UTF-8: no hacerlo |

## 3. Hipótesis

Ordenadas por probabilidad, con evidencia a favor/en contra y la prueba de solo lectura que la descarta.

## 4. Entregar

Causa raíz (o la más probable, marcada como tal), evidencia, corrección mínima y cómo verificarla. Si la falla es nueva, sumar su fila al mapa.
