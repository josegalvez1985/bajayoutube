import { formatBytes } from './youtube.js'

const STATE_TEXT = {
  done: 'Guardado en Descargas',
  cancelled: 'Cancelado',
  error: 'No se descargó',
}

export default function Downloads({ items, onCancel, onRemove }) {
  if (!items.length) return null

  return (
    <section className="downloads" aria-labelledby="downloads-title">
      <h2 id="downloads-title" className="downloads-title">
        Descargas
      </h2>
      <ul>
        {items.map((item) => {
          const pct = Math.round(item.progress * 100)
          return (
            <li key={item.key} className={`dl is-${item.state}`}>
              <img src={item.thumbnail} alt="" className="dl-thumb" />
              <div className="dl-main">
                <p className="dl-title">{item.title}</p>
                <p className="dl-meta">
                  {item.format.container.toUpperCase()} en {item.format.quality}, {formatBytes(item.format.size)}
                </p>
                <div
                  className="dl-bar"
                  role="progressbar"
                  aria-valuenow={pct}
                  aria-valuemin={0}
                  aria-valuemax={100}
                  aria-label={`Progreso de ${item.title}`}
                >
                  <span style={{ width: `${pct}%` }} />
                </div>
                {item.state === 'error' && <p className="dl-error">{item.message}</p>}
              </div>
              <div className="dl-side">
                <span className="dl-status" aria-live="polite">
                  {item.state === 'downloading' ? `${pct} %` : STATE_TEXT[item.state]}
                </span>
                {item.state === 'downloading' ? (
                  <button type="button" className="btn btn-quiet btn-small" onClick={() => onCancel(item)}>
                    Cancelar
                  </button>
                ) : (
                  <button type="button" className="btn btn-quiet btn-small" onClick={() => onRemove(item)}>
                    Quitar
                  </button>
                )}
              </div>
            </li>
          )
        })}
      </ul>
    </section>
  )
}
