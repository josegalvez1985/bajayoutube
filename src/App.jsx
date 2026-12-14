import { useRef, useState } from 'react'
import { parseVideoId } from './youtube.js'
import { getVideoInfo, downloadFormat, readClipboard } from './api.js'
import FormatPicker from './FormatPicker.jsx'
import Downloads from './Downloads.jsx'

export default function App() {
  const [url, setUrl] = useState('')
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')
  const [video, setVideo] = useState(null)
  const [downloads, setDownloads] = useState([])
  const inputRef = useRef(null)

  async function search(value = url) {
    const id = parseVideoId(value)
    if (!id) {
      setError('Ese enlace no es de un video de YouTube. Copialo desde la barra del navegador o desde el botón Compartir.')
      inputRef.current?.focus()
      return
    }
    if (id === video?.id) return
    setError('')
    setVideo(null)
    setLoading(true)
    try {
      setVideo(await getVideoInfo(id))
    } catch (err) {
      setError(err.message || 'No pudimos leer el video. Revisá el enlace y volvé a buscar.')
    } finally {
      setLoading(false)
    }
  }

  async function pasteFromClipboard() {
    try {
      const text = ((await readClipboard()) || '').trim()
      if (!text) throw new Error('vacío')
      setUrl(text)
      search(text)
    } catch {
      setError('No se pudo pegar. Mantené apretado el campo y elegí Pegar.')
      inputRef.current?.focus()
    }
  }

  function handlePaste(e) {
    const text = e.clipboardData.getData('text').trim()
    if (parseVideoId(text)) {
      e.preventDefault()
      setUrl(text)
      search(text)
    }
  }

  function startDownload(format) {
    const key = crypto.randomUUID()
    const controller = new AbortController()
    const update = (patch) => setDownloads((list) => list.map((d) => (d.key === key ? { ...d, ...patch } : d)))

    setDownloads((list) => [
      { key, title: video.title, thumbnail: video.thumbnail, format, progress: 0, state: 'downloading', controller },
      ...list,
    ])
    downloadFormat(video, format, { signal: controller.signal, onProgress: (progress) => update({ progress }) })
      .then(() => update({ state: 'done', progress: 1 }))
      .catch((err) => update(err.name === 'AbortError' ? { state: 'cancelled' } : { state: 'error', message: err.message }))
  }

  return (
    <div className="page">
      <main>
        <section className="panel" aria-labelledby="hero-title">
        <div className="hero-flow" aria-hidden="true">
          <span />
          <span />
          <span />
        </div>
        <div className="panel-inner">
        <header className="top">
          <span className="wordmark" aria-label="bajarYoutube">
            bajarYoutube
          </span>
        </header>
        <h1 id="hero-title" className="hero-title">
          Pegá el enlace y bajalo.
        </h1>
        <form
          className="hero"
          onSubmit={(e) => {
            e.preventDefault()
            search()
          }}
        >
          <label htmlFor="url" className="sr-only">
            Enlace del video de YouTube
          </label>
          <div className="hero-field">
          <input
            id="url"
            ref={inputRef}
            className={`hero-input${url ? ' has-value' : ''}`}
            type="text"
            inputMode="url"
            autoComplete="off"
            autoCapitalize="off"
            spellCheck="false"
            placeholder="Pegá el enlace del video"
            value={url}
            onChange={(e) => {
              setUrl(e.target.value)
              setError('')
            }}
            onPaste={handlePaste}
            aria-invalid={!!error}
            aria-describedby="hero-help"
            autoFocus
          />
          {url && (
            <button
              type="button"
              className="clear"
              aria-label="Borrar enlace"
              onClick={() => {
                setUrl('')
                setError('')
                inputRef.current?.focus()
              }}
            >
              <svg viewBox="0 0 24 24" width="22" height="22" aria-hidden="true">
                <path d="M6 6l12 12M18 6 6 18" stroke="currentColor" strokeWidth="2.6" strokeLinecap="round" />
              </svg>
            </button>
          )}
          </div>
          <div className="hero-row">
            <p id="hero-help" className="help is-error" role="alert">
              {error}
            </p>
            <div className="hero-actions">
              <button type="button" className="btn btn-quiet" onClick={pasteFromClipboard}>
                Pegar
              </button>
              <button type="submit" className="btn btn-primary" disabled={!url.trim() || loading}>
                {loading ? 'Buscando…' : 'Buscar video'}
              </button>
            </div>
          </div>
        </form>
        </div>
        </section>

        <div className="content">
        <div aria-live="polite">
          {loading && (
            <section className="result is-loading">
              <div className="preview skeleton" />
              <p className="loading-text">Leyendo el video…</p>
            </section>
          )}

          {video && !loading && (
            <section className="result" key={video.id} aria-labelledby="video-title">
              <Preview video={video} />
              <div className="result-body">
                <h2 id="video-title" className="video-title">
                  {video.title}
                </h2>
                {video.author && <p className="author">{video.author}</p>}
                <FormatPicker formats={video.formats} onDownload={startDownload} />
              </div>
            </section>
          )}
        </div>

        <Downloads
          items={downloads}
          onCancel={(item) => item.controller.abort()}
          onRemove={(item) => setDownloads((list) => list.filter((d) => d.key !== item.key))}
        />
        </div>
      </main>
    </div>
  )
}

function Preview({ video }) {
  const [playing, setPlaying] = useState(false)

  if (playing) {
    return (
      <div className="preview">
        <iframe
          src={`https://www.youtube-nocookie.com/embed/${video.id}?autoplay=1`}
          title={video.title}
          allow="autoplay; encrypted-media; picture-in-picture"
          allowFullScreen
        />
      </div>
    )
  }

  return (
    <button type="button" className="preview" onClick={() => setPlaying(true)} aria-label="Ver vista previa del video">
      <img src={video.thumbnail} alt="" />
      <span className="play" aria-hidden="true">
        <svg viewBox="0 0 24 24" width="28" height="28">
          <path d="M8 5.5v13l10.5-6.5z" fill="currentColor" />
        </svg>
      </span>
    </button>
  )
}
