// Capa de datos. bajarYoutube es una app de Android (Capacitor): la extracción y la descarga
// las hace el plugin nativo "Downloader" en el teléfono; no hay servidor.
//
//   Downloader.getInfo({ id })
//     -> { id, title, author, thumbnail, formats: [{ id, kind: 'video'|'audio', container: 'mp4'|'webm'|'m4a'|'opus', quality, note, size, recommended? }] }
//   Downloader.download({ id, format, downloadId })
//     -> { name, size, uri } cuando el archivo quedó en Descargas/bajarYoutube
//   Downloader.addListener('progress', ({ downloadId, loaded, total }) => …)
//   Downloader.cancel({ downloadId })  -> download rechaza con code === 'CANCELLED'
//   readClipboard()  -> string. Lee el portapapeles por el plugin nativo (en el WebView de Fire OS navigator.clipboard.readText es denegado); fuera de la app usa navigator.clipboard como respaldo.
//   Errores: la promesa rechaza con err.message ya en español.
//
// Fuera de la app (navegador) no hay plugin y getVideoInfo avisa que hay que instalar el APK.

import { Capacitor, registerPlugin } from '@capacitor/core'

const Downloader = registerPlugin('Downloader')

export async function getVideoInfo(id) {
  if (!Capacitor.isNativePlatform()) {
    throw new Error('bajarYoutube funciona como app de Android. Instalá el APK para bajar videos.')
  }
  return Downloader.getInfo({ id })
}

// Lee el portapapeles. En la app usa el plugin (el WebView de Fire OS lo bloquea); en el navegador, la API web.
export async function readClipboard() {
  if (Capacitor.isNativePlatform()) {
    const { text } = await Downloader.readClipboard()
    return text || ''
  }
  return navigator.clipboard.readText()
}

export async function downloadFormat(video, format, { signal, onProgress }) {
  const abort = () => new DOMException('Cancelado', 'AbortError')
  if (signal?.aborted) throw abort()

  const downloadId = crypto.randomUUID()
  const onAbort = () => Downloader.cancel({ downloadId }).catch(() => {})
  signal?.addEventListener('abort', onAbort)
  const handle = await Downloader.addListener('progress', (e) => {
    if (e.downloadId !== downloadId) return
    const total = e.total || format.size
    if (total) onProgress(Math.min(e.loaded / total, 1))
  })

  try {
    return await Downloader.download({ id: video.id, format: format.id, downloadId })
  } catch (err) {
    if (err?.code === 'CANCELLED') throw abort()
    throw err
  } finally {
    signal?.removeEventListener('abort', onAbort)
    handle.remove()
  }
}
