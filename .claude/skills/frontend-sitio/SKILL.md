---
name: frontend-sitio
description: Convenciones de la app web de TuSolo (src/) — React 19, TanStack Router, Tailwind 4, Radix, lucide, análisis de audio (Basic Pitch, con respaldo pitchy) y de acordes, tablaturas, historial local y la integración con el plugin nativo. Usar al diseñar, crear, modificar o revisar cualquier pantalla, componente o el análisis de audio.
---

# App web: convenciones

## Estructura

| Qué | Dónde |
| --- | --- |
| Pantalla principal (flujo completo, requiere sesión) | `src/routes/index.tsx` (`Stage`: idle → downloading → ready → analyzing → done) |
| Layout raíz | `src/routes/__root.tsx` |
| Entrada y router (hash history) | `src/main.tsx`, `src/router.tsx` |
| Cuenta: login, registro, recuperar contraseña | `src/routes/login.tsx`, `registro.tsx`, `recuperar.tsx` (+ `src/components/AuthLayout.tsx`) |
| Cuenta: perfil (foto, nombre, apariencia, cerrar sesión, eliminar cuenta) | `src/routes/perfil.tsx`, `src/lib/profile-photo.ts` |
| Cuenta con Firebase (Auth + Firestore `users/{uid}`) | `src/lib/firebase.ts` (config), `src/lib/auth.ts` (`authReady`, `isLoggedIn`, `login`, `register`, `getProfile`…), `firestore.rules` |
| Asistente (chat → Cloud Function, 30/día en `uso/{uid}`) | `src/components/AssistantChat.tsx`, `src/lib/assistant.ts`, `functions/src/index.ts` |
| Manual de usuario | `src/routes/manual.tsx` (muestra `src/content/manual.md`) |
| Primeros pasos (desplegable en login y perfil) | `src/components/FirstSteps.tsx` |
| Modo claro/oscuro y temas | `src/components/ThemeToggle.tsx`, `src/lib/theme.ts` (`applyTheme`, `THEMES`); `index.html` lo aplica antes de pintar |
| Fondo "Partitura collage" | `src/components/MusicBackground.tsx` |
| Reproductor, loop, afinación | `src/components/PlayerControls.tsx` |
| Selector de rango a analizar | `src/components/RangeSelector.tsx` |
| Tablatura sincronizada con la reproducción | `src/components/TabRenderer.tsx` |
| Seguimiento automático (scroll vertical al elemento activo, pausa 4 s si el usuario desliza) | `src/hooks/useFollowScroll.ts`; `LyricsChords` tiene el suyo |
| Íconos de la app y pantalla de inicio | `assets/*.svg`, `scripts/generar-iconos.cjs` (ver README → Íconos y pantalla de inicio) |
| Botones y tarjetas | `src/components/ui/` (`button`, `card`) |
| Detección de notas, afinaciones, tablaturas, cifrado americano | `src/utils/audioAnalyzer.ts` (`detectPitch`, `TUNINGS`, `generateGuitarTabSegments`, `generateBassTabSegments`, `notesToText`) |
| Acordes (modo "Letra y acordes") | `src/utils/chordDetector.ts` (`detectChords`) |
| Letra: LRCLIB (artista/canción y texto libre, ≤ 20 s de diferencia) y subtítulos de YouTube (los automáticos se unen en líneas de ~8 palabras) | `src/lib/lyrics.ts` (`fetchLyrics`, `parseVtt`); se muestra en `src/components/LyricsChords.tsx` |
| Vistas del solo: piano y notas en cifrado | `src/components/SoloPiano.tsx`, `src/components/NoteSequence.tsx` |
| Transcripción del solo con Basic Pitch (guitarra, bajo, piano) y tramos instrumentales | `src/utils/soloTranscriber.ts`; TF.js y modelo: `src/utils/neuralChroma.ts`, `public/basic-pitch/` |
| Descarga vía plugin nativo | `src/lib/youtube.ts` |
| Historial local y audio guardado | `src/lib/history.ts` (`localStorage`, `STORAGE_KEY`, máx. 30 por URL; `saveAudioFile`, `deleteAudioFile`), `src/lib/youtube.ts` (`loadSavedAudio`); audio en `Directory.Data/audio` |
| Asistente musical (API de Claude) | `src/lib/assistant.ts` (prompt, modelo, clave del usuario) + `src/components/AssistantChat.tsx` |
| Tokens de color, temas y modo oscuro | `src/styles.css` |

`src/routeTree.gen.ts` es generado: no se edita.

## Reglas

- **Mobile-first**: el uso real es la app instalada en el celular. Probar ≤ 640px.
- **Colores solo con tokens** (`bg-background`, `text-foreground`, `text-primary`, `bg-card`…, registrados en `src/styles.css`). Nada de hex, `bg-white` ni `text-black` fijos: hay modo claro/oscuro y 6 temas (`src/lib/theme.ts`); un color fijo se rompe en alguna combinación.
- **Rutas privadas**: `beforeLoad` con `if (!isLoggedIn()) throw redirect({ to: "/login" })` (ver `index.tsx`, `perfil.tsx`). Las rutas de acceso (`login`, `registro`, `recuperar`) redirigen a `/` si ya hay sesión.
- Estados siempre: progreso (descarga y análisis con %), error con `ErrorBanner` (reintento si `retryable`), vacío, sin notas.
- Textos en español.
- Seguimiento con la reproducción: usar `useFollowScroll` (solo eje vertical, con `window.scrollTo`). Un desplazamiento horizontal con `behavior: "smooth"` en el mismo momento cancela en Chrome el vertical: el horizontal va sin animación.
- Cada vista con resultados (tablatura, Piano, Notas) debe tener forma de volver a *Letra y acordes* si la canción tiene acordes.
- Fuera de la app instalada, la descarga de YouTube muestra el aviso de que requiere la app (`src/lib/youtube.ts`); no romper ese camino.
- El análisis es pesado: mantener el `await setTimeout(0)` periódico y `onProgress` para no congelar la UI.
- Si cambia la forma de `HistoryEntry`, subir la versión de `STORAGE_KEY` (hoy `tusolo:history:v1`) o migrar. Los campos nuevos (`bassNotes`, `pianoNotes`, `instrumental`) son opcionales y no obligan a subirla.
- No agregar dependencias sin aprobación. Solo licencias permisivas (MIT, Apache-2.0, BSD, ISC): nada AGPL, GPL ni no comercial, porque la app es paga. Revisar el campo `license` de `package-lock.json`.
- Análisis en el dispositivo: el audio no sale del teléfono. Nada de APIs online para transcribir o detectar acordes; la IA solo va por la Cloud Function `asistente`.
- Modelos empaquetados en `public/` (hoy `public/basic-pitch/`), cargados por ruta local. Nunca desde CDN ni de internet.
- Basic Pitch con respaldo DSP: si no carga o no halla notas de guitarra, la tablatura de solo usa `detectPitch`. Los acordes usan DSP (`USE_NEURAL = false` en `chordDetector.ts`).
- TF.js se carga de forma diferida y con `getBasicPitch` (`src/utils/neuralChroma.ts`), que comparten el chroma y el solo: no cargar el modelo dos veces.
- Asistente: **nunca** empaquetar una clave de la API en el código, en `VITE_*` ni en el APK (es público). La clave vive en Secret Manager y solo la usa la Cloud Function `asistente` (`functions/`), que también aplica el límite de 30 consultas por día (decisión del 02/12/2026).

## Accesibilidad mínima

Objetivos táctiles ≥ 44px, foco visible, `aria-label` en botones de solo ícono, `role="alert"`/`aria-live` en errores y progreso, contraste AA.
