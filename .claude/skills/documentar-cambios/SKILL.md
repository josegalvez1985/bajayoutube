---
name: documentar-cambios
description: Dónde y cómo se documenta cada tipo de cambio en TuSolo (README.md, comentarios de cabecera, CLAUDE.md), con fechas y el porqué. Usar al terminar una funcionalidad o decisión, o al redactar notas de versión.
---

# Documentar cambios

## Dónde va cada cosa

| Cambio | Dónde |
| --- | --- |
| Funcionalidad visible para el usuario | `README.md` → *Características* / *Cómo Usar* |
| Algoritmo de detección o tablatura | `README.md` → *Algoritmo de Detección* / *Formato de Tablatura* |
| Build, APK, despliegue | `README.md` (sección nueva solo si no existe una adecuada) |
| Por qué un archivo es como es | Comentario de cabecera del archivo |
| Regla de cómo trabaja Claude | `CLAUDE.md` (skill `registrar-decision`) |

No crear archivos ni carpetas de documentación nuevos sin pedido.

## Estilo

- Español, directo, breve.
- Fechas absolutas `dd/mm/aaaa`.
- El porqué de cada decisión.
- Enlaces relativos; código y archivos entre backticks.

## Verificación

- Cada ruta, comando y archivo mencionado existe (`Glob`/`Grep`).
- Nada de valores secretos: solo el nombre del secret y para qué sirve.
- Si cambia una convención resumida en una skill de `.claude/skills/`, actualizar también la skill.
