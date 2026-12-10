---
name: documentar-cambios
description: Dónde y cómo se documenta cada tipo de cambio en bajá (README.md, comentarios de cabecera, CLAUDE.md), con fechas y el porqué. Usar al terminar una funcionalidad o decisión, o al redactar notas de versión.
---

# Documentar cambios

## Dónde va cada cosa

| Cambio | Dónde |
| --- | --- |
| Arquitectura, formatos, rutas del servidor | `README.md` → *Cómo está armado* / *Publicar el servidor (Render)* |
| Desarrollo local, `.env` | `README.md` → *Trabajar en local* |
| Despliegue de la web o del servidor | `README.md` → *Publicar la página (GitHub Pages)* / *Publicar el servidor (Render)* |
| Un error y su solución | `README.md` → *Problemas comunes* (y el mapa de la skill `diagnosticar-error`) |
| Por qué un archivo es como es | Comentario de cabecera del archivo (p. ej. `src/api.js`) |
| Regla de cómo trabaja Claude | `CLAUDE.md` (skill `registrar-decision`) |

No crear archivos ni carpetas de documentación nuevos sin pedido.

## Estilo

- Español rioplatense (voseo), directo, breve.
- Fechas absolutas `dd/mm/aaaa`.
- El porqué de cada decisión.
- Enlaces relativos; código y archivos entre backticks.

## Verificación

- Cada ruta, comando y archivo mencionado existe (`Glob`/`Grep`).
- Nada de valores secretos: solo el nombre de la variable o del Secret File y para qué sirve.
- Si cambia una convención resumida en una skill de `.claude/skills/`, actualizar también la skill.
