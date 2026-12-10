---
name: frontend-sitio
description: Convenciones de la web de bajá (src/) — Vite 8, React 19 en JSX, CSS plano con variables, la pantalla única (enlace → vista previa → formato y calidad → descargas) y la llamada al servidor. Usar al diseñar, crear, modificar o revisar cualquier parte de la pantalla o sus estilos.
---

# Web: convenciones

## Estructura

| Qué | Dónde |
| --- | --- |
| HTML, fuente, favicon, título | `index.html` |
| Entrada | `src/main.jsx` |
| Pantalla única: campo del enlace (X para borrar, Pegar, busca al pegar), carga, vista previa (miniatura → iframe youtube-nocookie) | `src/App.jsx` |
| Selector Video / Solo audio, contenedor y calidad con barra de tamaño | `src/FormatPicker.jsx` |
| Lista de descargas: progreso, cancelar, quitar, error | `src/Downloads.jsx` |
| Servidor (`getVideoInfo`, `downloadFormat`), modo demo (`DEMO`, `DEMO_FORMATS`) | `src/api.js` |
| `parseVideoId` (id suelto, youtu.be, watch, shorts, embed, live) y `formatBytes` | `src/youtube.js` |
| Colores, tipografía, medidas, responsive, `prefers-reduced-motion` | `src/styles.css` |
| `base: './'` para GitHub Pages | `vite.config.js` |

## Reglas

- **Colores con las variables de `:root`** (`--fog`, `--paper`, `--ink`, `--muted`, `--line`, `--cobalt`, `--cobalt-deep`, `--sun`, `--error`). Nada de hex sueltos fuera de `:root`.
- Mobile-first: probar a 390 px y a 1280 px.
- Estados siempre: buscando (skeleton), error (`role="alert"`, mensaje del servidor o uno claro), descargando con %, cancelado, error de descarga.
- Textos en español rioplatense (voseo), cortos, sin textos de demostración visibles.
- Sin `VITE_API_BASE` la web queda en modo demo: título y miniatura reales, la descarga muestra el error de servidor no configurado. No romper ese camino.
- Rutas relativas (la página vive bajo `/bajayoutube/`).
- No agregar dependencias sin aprobación (hoy solo `react` y `react-dom`).
- El contrato con el servidor está en la skill `servidor-descargas`; no cambiarlo de un solo lado.

## Accesibilidad mínima

Objetivos táctiles ≥ 44px, foco visible, `aria-label` en botones de solo ícono (p. ej. "Borrar enlace"), etiqueta (aunque sea `sr-only`) en el campo, `role="alert"`/`aria-live` en errores y progreso, contraste AA.
