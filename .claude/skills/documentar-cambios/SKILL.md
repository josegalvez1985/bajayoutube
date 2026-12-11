---
name: documentar-cambios
description: Dónde y cómo se documenta cada tipo de cambio en bajarYoutube (README.md, comentarios de cabecera, CLAUDE.md), con fechas y el porqué. Usar al terminar una funcionalidad o decisión, o al redactar notas de versión.
---

# Documentar cambios

## Dónde va cada cosa

| Cambio | Dónde |
| --- | --- |
| Arquitectura (pantalla, puente, plugin nativo) | `README.md` → *Cómo está armado* |
| Formatos | `README.md` → *Formatos* |
| Variantes de APK, instalación | `README.md` → *Las dos APK* / *Bajar e instalar* |
| Desarrollo local, compilar las APK | `README.md` → *Trabajar en local* |
| Un error y su solución | `README.md` → *Problemas comunes* (y el mapa de la skill `diagnosticar-error`) |
| Por qué un archivo es como es | Comentario de cabecera del archivo (p. ej. `src/api.js`, `DownloaderPlugin.java`) |
| Regla de cómo trabaja Claude | `CLAUDE.md` (skill `registrar-decision`) |

No crear archivos ni carpetas de documentación nuevos sin pedido.

## Estilo

- Español rioplatense (voseo), directo, breve.
- Fechas absolutas `dd/mm/aaaa`.
- El porqué de cada decisión.
- Enlaces relativos; código y archivos entre backticks.

## Verificación

- Cada ruta, comando y archivo mencionado existe (`Glob`/`Grep`).
- Nada de valores secretos: solo el nombre de la variable y para qué sirve.
- Si cambia una convención resumida en una skill de `.claude/skills/`, actualizar también la skill.
