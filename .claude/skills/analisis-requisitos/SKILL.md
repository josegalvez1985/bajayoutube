---
name: analisis-requisitos
description: Convertir un pedido en requisitos, criterios de aceptación verificables y un plan de tareas por agente antes de implementar. Usar ante pedidos nuevos o ambiguos, cambios que tocan la pantalla y el plugin nativo a la vez, o cuando hace falta aprobación antes de programar.
---

# Análisis de requisitos

## 1. Entender
- **Objetivo**: qué tarea real de la persona que baja el video resuelve.
- **Alcance / fuera de alcance**. Separar hechos (código, pedido) de supuestos.

## 2. Requisitos
- Funcionales y no funcionales: teléfono y tablet Fire, Android 9 (APK fire) y 10+, tamaño de los archivos, velocidad de descarga.
- ¿Toca solo la pantalla (`src/`), solo el plugin nativo, o los dos (contrato `src/api.js` ↔ `DownloaderPlugin.java`)?
- ¿Afecta a una sola variante (`standard` / `fire`) o a las dos?

## 3. Criterios de aceptación
"Dado / cuando / entonces", verificables por QA. Incluir: progreso, error con mensaje claro, cancelar, celular.

## 4. Riesgos y preguntas
Riesgos (YouTube cambia y NewPipeExtractor queda viejo, verificación anti-bot, APIs que no existen en Android 9, WebView viejo en Fire OS, espacio en el equipo) y preguntas bloqueantes **antes** de implementar.

## 5. Plan

| # | Tarea | Agente | Depende de | Archivos |
| --- | --- | --- | --- | --- |
| 1 | … | … | — | … |

Elegir el **mínimo** equipo (reglas de `CLAUDE.md`: no usar Agent cuando Grep/Read alcanza). En cambios amplios, esperar aprobación antes de implementar.
