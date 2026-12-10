---
name: analisis-requisitos
description: Convertir un pedido en requisitos, criterios de aceptación verificables y un plan de tareas por agente antes de implementar. Usar ante pedidos nuevos o ambiguos, cambios que tocan web y nativo a la vez, o cuando hace falta aprobación antes de programar.
---

# Análisis de requisitos

## 1. Entender
- **Objetivo**: qué tarea real del músico resuelve.
- **Alcance / fuera de alcance**. Separar hechos (código, pedido) de supuestos.

## 2. Requisitos
- Funcionales y no funcionales: celular primero (APK), rendimiento del análisis en el teléfono.
- ¿Toca solo la web, solo el nativo, o los dos (contrato `youtube.ts` ↔ `YoutubePlugin.java`)?
- ¿Cambia la forma del historial guardado?

## 3. Criterios de aceptación
"Dado / cuando / entonces", verificables por QA. Incluir: progreso, error con reintento, sin notas, celular.

## 4. Riesgos y preguntas
Riesgos (YouTube/NewPipe, rendimiento, historial viejo) y preguntas bloqueantes **antes** de implementar.

## 5. Plan

| # | Tarea | Agente | Depende de | Archivos |
| --- | --- | --- | --- | --- |
| 1 | … | … | — | … |

Elegir el **mínimo** equipo (ver *Política de optimización de consumo* en `CLAUDE.md`). En cambios amplios, esperar aprobación antes de implementar.
