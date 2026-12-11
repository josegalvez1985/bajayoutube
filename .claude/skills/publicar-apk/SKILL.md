---
name: deploy-web
description: Cómo se publica bajá (push a main → GitHub Pages para la web y redeploy en Render para el servidor), qué revisar antes de pushear, cómo verificar que llegó y cómo volver atrás. Usar antes de pushear, cuando el deploy de Pages o de Render falla, o al tocar deploy.yml, vite.config.js, render.yaml o server/Dockerfile.
---

# Despliegue

## Lo esencial

- **Web**: `.github/workflows/deploy.yml` en cada push a `main` (o "Run workflow"). Construye con `VITE_API_BASE` de la variable del repo y publica en https://josegalvez1985.github.io/bajayoutube/.
- **Servidor**: Render (`render.yaml`, servicio `bajayoutube-api`) redeploya solo con cada push a `main`. URL: https://bajayoutube-api.onrender.com.
- **Claude nunca hace commit ni push**: los hace el usuario a mano.
- `VITE_API_BASE` se fija al construir: si cambia la variable, volver a correr el workflow.

## Antes de pushear

- [ ] Validación verde (skill `validar-cambios`): `npm run build` y `node --check server/server.js`.
- [ ] `git status` sin archivos ajenos a la tarea; nada de `.env`, cookies ni `dist/`.
- [ ] Qué se va a publicar: `git log origin/main..HEAD --oneline`.
- [ ] Resumen corto para el usuario: qué cambia y riesgos.

## Verificar que llegó

1. Workflow "Publicar en GitHub Pages" en verde (`gh run list --limit 5` si `gh` está autenticado; si no, pestaña Actions).
2. La página carga y el bundle es nuevo (nombre `index-XXXX.js` distinto).
3. Render: el servicio en **Live** con el commit nuevo (Events). `curl https://bajayoutube-api.onrender.com/health` → `ok`; el primer pedido puede tardar ~1 min si estaba dormido.
4. Prueba real: `/info?id=aqz-KE-bpKQ` y una descarga desde la página.

## Volver atrás

`git revert <commit>` + push (lo hace el usuario). En Render también existe **Rollback** a un deploy anterior desde Events.

## Prohibido sin aprobación explícita

Push, `gh workflow run`, `gh run rerun`, cambiar Settings, variables o secrets de GitHub o de Render, borrar deploys o artefactos.
