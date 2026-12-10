---
name: validar-cambios
description: Qué validaciones existen en TuSolo y cómo correrlas (type-check, ESLint, build), qué no se puede verificar desde aquí (el plugin nativo, el APK en un teléfono) y cómo reportarlo con honestidad. Usar al terminar cualquier cambio de código, antes de entregar.
---

# Validar un cambio

**No hay pruebas automatizadas.** Agregar un framework se propone, no se instala sin aprobación.

## Validación automática

Correr **en primer plano**, sin pipes que oculten la salida, y reportar el resultado real:

| Paso | Comando |
| --- | --- |
| Type-check | `npx tsc --noEmit` |
| Lint de lo cambiado | `npx eslint <archivos .ts/.tsx cambiados>` |
| Build de producción | `npm run build` (el CI de `build-aab.yml` lo corre con `VITE_BASE=./`) |

Archivos cambiados: `git diff --name-only` y `git ls-files --others --exclude-standard`.

Si algo falla, distinguir **nuevo** (en archivos tocados) de **preexistente**. Nunca `git stash`/`git checkout` para comparar: usar `git show HEAD:<archivo>`.

## Lo que NO se puede verificar desde aquí — decirlo siempre

- **El plugin nativo y la descarga de YouTube**: solo en el APK en un teléfono.
- **El build de Gradle**: lo hace el CI (o la skill `build-apk`).

## Pruebas manuales para la entrega

Lista corta para el usuario: pasos y resultado esperado, en el celular; link válido, inválido y privado; rango sin notas; cambio de afinación; historial.

## Formato del reporte

| Verificación | Resultado |
| --- | --- |
| `npx tsc --noEmit` | ✅ / ❌ N errores (nuevos: …) |
| ESLint (archivos) | … |
| `npm run build` | … |
| Nativo / APK | no verificable aquí: probar … |

"Pasó" solo si se corrió y se vio la salida.
