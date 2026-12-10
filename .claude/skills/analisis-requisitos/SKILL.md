---
name: analisis-requisitos
description: Convertir un pedido en requisitos, criterios de aceptación verificables y un plan de tareas por agente antes de implementar. Usar ante pedidos nuevos o ambiguos, cambios que tocan la web y el servidor a la vez, o cuando hace falta aprobación antes de programar.
---

# Análisis de requisitos

## 1. Entender
- **Objetivo**: qué tarea real de la persona que baja el video resuelve.
- **Alcance / fuera de alcance**. Separar hechos (código, pedido) de supuestos.

## 2. Requisitos
- Funcionales y no funcionales: escritorio y celular, tiempos de espera (Render free se duerme), tamaño de los archivos.
- ¿Toca solo la web, solo el servidor, o los dos (contrato `src/api.js` ↔ `server/server.js`)?
- ¿Sigue funcionando el modo demo (sin `VITE_API_BASE`)?

## 3. Criterios de aceptación
"Dado / cuando / entonces", verificables por QA. Incluir: progreso, error con mensaje claro, cancelar, celular.

## 4. Riesgos y preguntas
Riesgos (YouTube bloquea la IP de Render, límites del plan free, archivos grandes en memoria del navegador, cambios de yt-dlp) y preguntas bloqueantes **antes** de implementar.

## 5. Plan

| # | Tarea | Agente | Depende de | Archivos |
| --- | --- | --- | --- | --- |
| 1 | … | … | — | … |

Elegir el **mínimo** equipo (reglas de `CLAUDE.md`: no usar Agent cuando Grep/Read alcanza). En cambios amplios, esperar aprobación antes de implementar.
