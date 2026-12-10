---
name: registrar-decision
description: Dejar por escrito una decisión o regla nueva y mantener sincronizados README, CLAUDE.md, agentes y skills que la repiten. Usar cuando el usuario elige entre alternativas, acepta una excepción, pide algo "a partir de ahora", o un error revela una regla a respetar.
---

# Registrar una decisión

1. **Redactarla** en una o dos oraciones, con fecha y por qué: "(dd/mm/aaaa: <motivo>)".
2. **Ubicarla**:
   - Funcionalidad o comportamiento de la app → `README.md`.
   - Regla de cómo trabaja Claude → `CLAUDE.md`, corta.
3. **Si contradice una regla existente**, reemplazarla; no dejar las dos vigentes.
4. **Sincronizar en el mismo cambio**: `grep -rn "<palabra clave>" CLAUDE.md README.md .claude/agents .claude/skills` y actualizar lo que diga lo contrario. Si nace de un error, sumar la fila al mapa de `diagnosticar-error`.
5. **Mostrar** al usuario el texto agregado y los archivos sincronizados.

`CLAUDE.md` prevalece sobre agentes y skills cuando no coinciden.
