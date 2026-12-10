import { useState } from 'react'
import { formatBytes } from './youtube.js'

const KINDS = [
  { id: 'video', label: 'Video' },
  { id: 'audio', label: 'Solo audio' },
]

export default function FormatPicker({ formats, onDownload }) {
  const [kind, setKind] = useState(formats.some((f) => f.kind === 'video') ? 'video' : 'audio')
  const [container, setContainer] = useState(null)
  const [selectedId, setSelectedId] = useState(null)

  const ofKind = formats.filter((f) => f.kind === kind)
  const containers = [...new Set(ofKind.map((f) => f.container))]
  const current = containers.includes(container) ? container : containers[0]
  const list = ofKind.filter((f) => f.container === current)
  const selected = list.find((f) => f.id === selectedId) ?? list.find((f) => f.recommended) ?? list[0]
  const maxSize = Math.max(...list.map((f) => f.size))

  return (
    <div className="picker">
      <div className="segmented" role="radiogroup" aria-label="Qué querés bajar">
        {KINDS.map((k) => (
          <button
            key={k.id}
            type="button"
            role="radio"
            aria-checked={kind === k.id}
            className={kind === k.id ? 'is-on' : ''}
            onClick={() => setKind(k.id)}
          >
            {k.label}
          </button>
        ))}
      </div>

      <div className="chips" role="radiogroup" aria-label="Formato de archivo">
        {containers.map((c) => (
          <button
            key={c}
            type="button"
            role="radio"
            aria-checked={current === c}
            className={current === c ? 'chip is-on' : 'chip'}
            onClick={() => setContainer(c)}
          >
            {c.toUpperCase()}
          </button>
        ))}
      </div>

      <fieldset className="qualities">
        <legend className="sr-only">Calidad</legend>
        {list.map((f) => (
          <label key={f.id} className={f.id === selected?.id ? 'quality is-on' : 'quality'}>
            <input
              type="radio"
              name="quality"
              className="sr-only"
              checked={f.id === selected?.id}
              onChange={() => setSelectedId(f.id)}
            />
            <span className="q-name">{f.quality}</span>
            <span className="q-note">
              {f.recommended ? 'Recomendado' : f.note}
            </span>
            <span className="q-bar" aria-hidden="true">
              <span style={{ width: `${Math.max((f.size / maxSize) * 100, 3)}%` }} />
            </span>
            <span className="q-size">{formatBytes(f.size)}</span>
          </label>
        ))}
      </fieldset>

      {!selected && <p className="help">No hay formatos de {kind === 'video' ? 'video' : 'audio'} para este enlace.</p>}

      <button type="button" className="btn btn-primary btn-download" disabled={!selected} onClick={() => onDownload(selected)}>
        <svg viewBox="0 0 24 24" width="20" height="20" aria-hidden="true">
          <path
            d="M12 4v11m-5-5 5 5 5-5M5 20h14"
            stroke="currentColor"
            strokeWidth="2.4"
            fill="none"
            strokeLinecap="round"
            strokeLinejoin="round"
          />
        </svg>
        {selected ? `Bajar ${current.toUpperCase()} en ${selected.quality}` : 'Bajar'}
      </button>
    </div>
  )
}
