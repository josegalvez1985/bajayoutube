---
name: frontend-sitio
description: Convenciones de la pantalla de bajarYoutube (src/) — Vite 8, React 19 en JSX, CSS plano con variables, la pantalla única (enlace → vista previa → formato y calidad → descargas) que corre en el WebView de la app y la llamada al plugin nativo. Usar al diseñar, crear, modificar o revisar cualquier parte de la pantalla o sus estilos.
---

# Pantalla: convenciones

La pantalla corre dentro de la app de Android (WebView de Capacitor). `npm run build` genera `dist/`, que `npx cap sync android` copia al proyecto Android.

## Estructura

| Qué | Dónde |
| --- | --- |
| HTML, fuente, favicon, título | `index.html` |
| Entrada | `src/main.jsx` |
| Pantalla única: campo del enlace (X para borrar, Pegar, busca al pegar), carga, vista previa (miniatura → iframe youtube-nocookie) | `src/App.jsx` |
| Selector Video / Solo audio, contenedor y calidad con barra de tamaño | `src/FormatPicker.jsx` |
| Lista de descargas: progreso, cancelar, quitar, error | `src/Downloads.jsx` |
| Puente con el plugin nativo (`getVideoInfo`, `downloadFormat`, `readClipboard`) | `src/api.js` |
| `parseVideoId` (id suelto, youtu.be, watch, shorts, embed, live) y `formatBytes` | `src/youtube.js` |
| Colores, tipografía, medidas, responsive, `prefers-reduced-motion` | `src/styles.css` |
| `base: './'` (rutas relativas, necesarias en el WebView) | `vite.config.js` |

## Reglas

- **Colores con las variables de `:root`** (`--fog`, `--paper`, `--ink`, `--muted`, `--line`, `--cobalt`, `--cobalt-deep`, `--sun`, `--error`). Nada de hex sueltos fuera de `:root`.
- Mobile-first: probar a 390 px (teléfono) y a 1280 px (tablet apaisada).
- Estados siempre: buscando (skeleton), error (`role="alert"`, mensaje del plugin o uno claro), descargando con %, cancelado, error de descarga.
- Textos en español rioplatense (voseo), cortos, sin textos de demostración visibles.
- Fuera de la app (navegador, `npm run dev`) no hay plugin: buscar muestra el aviso de instalar el APK. No romper ese camino.
- El WebView de Fire OS 7 puede ser viejo: evitar APIs web muy nuevas sin comprobar soporte. `navigator.clipboard.readText()` está bloqueado ahí (`clipboard-read` denegado): el Pegar usa `readClipboard()` de `src/api.js` (14/12/2026).
- No agregar dependencias sin aprobación (hoy `react`, `react-dom` y `@capacitor/core`).
- El contrato con el plugin está en la skill `plugin-descargas`; no cambiarlo de un solo lado.

## Accesibilidad mínima

Objetivos táctiles ≥ 44px, foco visible, `aria-label` en botones de solo ícono (p. ej. "Borrar enlace"), etiqueta (aunque sea `sr-only`) en el campo, `role="alert"`/`aria-live` en errores y progreso, contraste AA.
