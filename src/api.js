// Capa de datos. YouTube no permite descargar desde el navegador (CORS y URLs firmadas),
// así que la descarga real la hace el servidor de server/ (desplegado en Render).
// Su URL llega en VITE_API_BASE: en GitHub Pages es una variable del repositorio
// (Settings > Secrets and variables > Actions > Variables); en local, un archivo .env.
//
//   GET {API_BASE}/info?id=VIDEO_ID
//     -> { id, title, author, thumbnail, formats: [{ id, kind: 'video'|'audio', container, quality, note, size, recommended? }] }
//   GET {API_BASE}/download?id=VIDEO_ID&format=FORMAT_ID
//     -> el archivo (con Content-Length para mostrar el progreso)
//   Errores: { error: 'mensaje para mostrar' }
//
// Sin VITE_API_BASE la app lee título y miniatura reales, pero no puede bajar archivos.
// Detalles en README.md.

const API_BASE = (import.meta.env.VITE_API_BASE || '').replace(/\/$/, '')
export const DEMO = !API_BASE

export async function getVideoInfo(id) {
  if (!DEMO) {
    const res = await fetch(`${API_BASE}/info?id=${id}`)
    if (!res.ok) throw new Error((await res.json().catch(() => ({}))).error || 'El servidor no pudo leer este video. Puede ser privado o tener restricción de edad.')
    return res.json()
  }

  let meta = { title: 'Video de YouTube', author: '' }
  try {
    const res = await fetch(`https://noembed.com/embed?url=https://www.youtube.com/watch?v=${id}`)
    const data = await res.json()
    if (data.error) throw new Error('No encontramos ese video. Puede ser privado o haber sido eliminado.')
    meta = { title: data.title, author: data.author_name }
  } catch (err) {
    if (err instanceof TypeError) {
      // Sin conexión con noembed: seguimos con datos genéricos.
    } else {
      throw err
    }
  }

  return {
    id,
    ...meta,
    thumbnail: `https://i.ytimg.com/vi/${id}/hqdefault.jpg`,
    formats: DEMO_FORMATS,
  }
}

export async function downloadFormat(video, format, { signal, onProgress }) {
  const filename = `${video.title.replace(/[\\/:*?"<>|]+/g, '').slice(0, 120)} (${format.quality}).${format.container}`

  if (DEMO) throw new Error('No hay un servidor de descargas configurado (VITE_API_BASE).')

  const res = await fetch(`${API_BASE}/download?id=${video.id}&format=${format.id}`, { signal })
  if (!res.ok || !res.body) throw new Error((await res.json().catch(() => ({}))).error || 'El servidor no pudo bajar este formato. Probá con otra calidad.')

  const total = Number(res.headers.get('content-length')) || format.size
  const reader = res.body.getReader()
  const chunks = []
  let received = 0
  for (;;) {
    const { done, value } = await reader.read()
    if (done) break
    chunks.push(value)
    received += value.length
    onProgress(Math.min(received / total, 1))
  }

  const link = document.createElement('a')
  link.href = URL.createObjectURL(new Blob(chunks))
  link.download = filename
  link.click()
  setTimeout(() => URL.revokeObjectURL(link.href), 10_000)
}

const MB = 1e6
const DEMO_FORMATS = [
  { id: 'mp4-2160', kind: 'video', container: 'mp4', quality: '2160p', note: '4K', size: 1900 * MB },
  { id: 'mp4-1440', kind: 'video', container: 'mp4', quality: '1440p', note: '2K', size: 980 * MB },
  { id: 'mp4-1080', kind: 'video', container: 'mp4', quality: '1080p', note: 'Full HD', size: 412 * MB, recommended: true },
  { id: 'mp4-720', kind: 'video', container: 'mp4', quality: '720p', note: 'HD', size: 214 * MB },
  { id: 'mp4-480', kind: 'video', container: 'mp4', quality: '480p', note: '', size: 118 * MB },
  { id: 'mp4-360', kind: 'video', container: 'mp4', quality: '360p', note: '', size: 74 * MB },
  { id: 'mp4-240', kind: 'video', container: 'mp4', quality: '240p', note: '', size: 41 * MB },
  { id: 'mp4-144', kind: 'video', container: 'mp4', quality: '144p', note: 'Ahorra datos', size: 22 * MB },
  { id: 'webm-2160', kind: 'video', container: 'webm', quality: '2160p', note: '4K', size: 1600 * MB },
  { id: 'webm-1440', kind: 'video', container: 'webm', quality: '1440p', note: '2K', size: 840 * MB },
  { id: 'webm-1080', kind: 'video', container: 'webm', quality: '1080p', note: 'Full HD', size: 355 * MB, recommended: true },
  { id: 'webm-720', kind: 'video', container: 'webm', quality: '720p', note: 'HD', size: 188 * MB },
  { id: 'webm-480', kind: 'video', container: 'webm', quality: '480p', note: '', size: 102 * MB },
  { id: 'webm-360', kind: 'video', container: 'webm', quality: '360p', note: '', size: 63 * MB },
  { id: 'mp3-320', kind: 'audio', container: 'mp3', quality: '320 kbps', note: 'Máxima calidad', size: 9.6 * MB },
  { id: 'mp3-192', kind: 'audio', container: 'mp3', quality: '192 kbps', note: '', size: 5.8 * MB, recommended: true },
  { id: 'mp3-128', kind: 'audio', container: 'mp3', quality: '128 kbps', note: 'Ocupa menos', size: 3.9 * MB },
  { id: 'm4a-128', kind: 'audio', container: 'm4a', quality: '128 kbps', note: 'Original de YouTube', size: 3.9 * MB },
  { id: 'opus-160', kind: 'audio', container: 'opus', quality: '160 kbps', note: 'Original de YouTube', size: 4.6 * MB },
]
