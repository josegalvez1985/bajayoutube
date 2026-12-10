import http from 'node:http'
import { spawn } from 'node:child_process'
import { createReadStream, existsSync, copyFileSync } from 'node:fs'
import { mkdtemp, readdir, rm, stat } from 'node:fs/promises'
import { tmpdir } from 'node:os'
import { join } from 'node:path'
import { pipeline } from 'node:stream/promises'

const PORT = process.env.PORT || 3000
const YTDLP = process.env.YTDLP || 'yt-dlp'
const ALLOWED_ORIGIN = process.env.ALLOWED_ORIGIN || '*'

const ID_RE = /^[A-Za-z0-9_-]{11}$/
const FORMAT_RE = /^(?:(mp4|webm)-(2160|1440|1080|720|480|360|240|144)|mp3-(320|192|128)|m4a-128|opus-160)$/
const HEIGHTS = [2160, 1440, 1080, 720, 480, 360, 240, 144]
const NOTES = { 2160: '4K', 1440: '2K', 1080: 'Full HD', 720: 'HD', 144: 'Ahorra datos' }

// yt-dlp reescribe el archivo de cookies al terminar y /etc/secrets es de solo lectura: usamos una copia.
const baseArgs = ['--no-playlist', '--js-runtimes', 'node']
if (process.env.FFMPEG) baseArgs.push('--ffmpeg-location', process.env.FFMPEG)
let cookiesLoaded = false
if (process.env.COOKIES_FILE && existsSync(process.env.COOKIES_FILE)) {
  const copy = join(tmpdir(), 'bajayoutube-cookies.txt')
  copyFileSync(process.env.COOKIES_FILE, copy)
  baseArgs.push('--cookies', copy)
  cookiesLoaded = true
}
// Solo ruta y estado, nunca el contenido del archivo.
console.log(`cookies: ${cookiesLoaded ? 'si' : 'no'} (COOKIES_FILE=${process.env.COOKIES_FILE || 'sin definir'}${process.env.COOKIES_FILE && !cookiesLoaded ? ', el archivo no existe' : ''})`)

function run(args, signal) {
  return new Promise((resolve) => {
    const p = spawn(YTDLP, [...baseArgs, ...args], { signal, windowsHide: true })
    let out = ''
    let err = ''
    p.stdout.on('data', (d) => (out += d))
    p.stderr.on('data', (d) => (err += d))
    p.on('error', (e) => (err += `\n${e.code || e.name}`))
    p.on('close', (code) => resolve({ code, out, err }))
  })
}

let version = '?'
run(['--version']).then(({ out, err }) => console.log(`yt-dlp ${(version = (out || err).trim())}`))

function ytError(full) {
  // Clasificar solo con las líneas ERROR: (los WARNING: pueden nombrar "rate-limited", "not available", etc.).
  const errLines = full.split('\n').filter((l) => l.startsWith('ERROR:')).join('\n')
  const err = errLines || full
  const d = `[yt-dlp ${version}] [cookies:${cookiesLoaded ? 'si' : 'no'}] ${full.trim().slice(0, 2000)}`
  if (/ENOENT/.test(full)) return [500, 'yt-dlp no está instalado en el servidor.', d]
  if (/not a bot/i.test(err)) return [503, 'YouTube bloqueó al servidor (pide confirmar que no es un bot). Probá de nuevo más tarde.', d]
  if (/ip is likely being blocked|rate-limited|captcha|HTTP Error 429/i.test(err)) return [503, 'YouTube está limitando al servidor. Probá de nuevo más tarde.', d]
  if (/private video/i.test(err)) return [403, 'El video es privado.', d]
  if (/confirm your age|age.restrict|inappropriate for some users/i.test(err)) return [403, 'El video tiene restricción de edad.', d]
  if (/requested format is not available/i.test(err)) return [422, 'Ese formato no está disponible para este video. Probá con otra calidad.', d]
  if (/video unavailable|not available|removed|does not exist/i.test(err)) return [404, 'El video no está disponible. Puede haber sido eliminado.', d]
  return [502, 'No se pudo procesar el video. Probá de nuevo en un rato.', d]
}

function sendJson(res, status, body) {
  res.writeHead(status, { 'Content-Type': 'application/json; charset=utf-8' })
  res.end(JSON.stringify(body))
}

async function info(res, id) {
  const { code, out, err } = await run(['-J', `https://www.youtube.com/watch?v=${id}`])
  if (code !== 0) {
    console.error(err)
    const [status, error, detail] = ytError(err)
    return sendJson(res, status, { error, detail })
  }
  const j = JSON.parse(out)
  const size = (f) => f.filesize || f.filesize_approx || 0
  const audios = j.formats.filter((f) => f.vcodec === 'none' && f.acodec !== 'none')
  const bestAudio = (ext) => Math.max(0, ...audios.filter((f) => f.ext === ext).map(size)) || Math.max(0, ...audios.map(size))
  const audioSize = (kbps) => Math.round(((j.duration || 0) * kbps * 1000) / 8)

  // "1080p" de YouTube, o el lado menor: así entran Shorts verticales (1080x1920) y panorámicos (1920x816).
  const resOf = (f) => parseInt(f.format_note) || Math.min(f.width || f.height, f.height || f.width)

  const formats = []
  for (const container of ['mp4', 'webm']) {
    const audio = bestAudio(container === 'mp4' ? 'm4a' : 'webm')
    const videos = j.formats.filter((f) => f.vcodec && f.vcodec !== 'none' && f.ext === container)
    const heights = HEIGHTS.filter((h) => videos.some((f) => resOf(f) === h))
    const rec = heights.find((h) => h <= 1080)
    for (const h of heights) {
      const video = Math.max(0, ...videos.filter((f) => resOf(f) === h).map(size))
      formats.push({
        id: `${container}-${h}`, kind: 'video', container, quality: `${h}p`, note: NOTES[h] || '',
        size: video + audio, ...(h === rec && { recommended: true }),
      })
    }
  }
  formats.push(
    { id: 'mp3-320', kind: 'audio', container: 'mp3', quality: '320 kbps', note: 'Máxima calidad', size: audioSize(320) },
    { id: 'mp3-192', kind: 'audio', container: 'mp3', quality: '192 kbps', note: '', size: audioSize(192), recommended: true },
    { id: 'mp3-128', kind: 'audio', container: 'mp3', quality: '128 kbps', note: 'Ocupa menos', size: audioSize(128) },
    { id: 'm4a-128', kind: 'audio', container: 'm4a', quality: '128 kbps', note: 'Original de YouTube', size: audioSize(128) },
    { id: 'opus-160', kind: 'audio', container: 'opus', quality: '160 kbps', note: 'Original de YouTube', size: audioSize(160) },
  )

  sendJson(res, 200, {
    id,
    title: j.title,
    author: j.uploader || j.channel || '',
    thumbnail: j.thumbnail || `https://i.ytimg.com/vi/${id}/hqdefault.jpg`,
    formats,
  })
}

async function download(res, id, format) {
  const [container, q] = format.split('-')
  let args
  // -S res:Q elige la mejor resolución <= Q medida por el lado menor (sirve para videos verticales).
  if (container === 'mp4') args = ['-f', 'bv*[ext=mp4]+ba[ext=m4a]/bv*+ba/b', '-S', `res:${q}`, '--merge-output-format', 'mp4']
  else if (container === 'webm') args = ['-f', 'bv*[ext=webm]+ba[ext=webm]/bv*+ba/b', '-S', `res:${q}`, '--merge-output-format', 'webm']
  else if (container === 'mp3') args = ['-f', 'ba', '-x', '--audio-format', 'mp3', '--audio-quality', `${q}K`]
  else if (container === 'm4a') args = ['-f', 'ba[ext=m4a]/ba', '-x', '--audio-format', 'm4a']
  else args = ['-f', 'ba[acodec=opus]/ba', '-x', '--audio-format', 'opus']

  const dir = await mkdtemp(join(tmpdir(), 'bajayoutube-'))
  const abort = new AbortController()
  res.on('close', () => abort.abort())
  try {
    const { code, err } = await run(
      [...args, '-P', dir, '-o', '%(title).150B.%(ext)s', `https://www.youtube.com/watch?v=${id}`],
      abort.signal,
    )
    if (abort.signal.aborted) return
    if (code !== 0) {
      console.error(err)
      const [status, error, detail] = ytError(err)
      return sendJson(res, status, { error, detail })
    }
    const name = (await readdir(dir)).find((f) => f.endsWith(`.${container}`))
    if (!name) return sendJson(res, 500, { error: 'No se generó el archivo. Probá con otra calidad.' })
    const file = join(dir, name)
    const ascii = name.replace(/[^\x20-\x7e]|["\\]/g, '_')
    res.writeHead(200, {
      'Content-Type': 'application/octet-stream',
      'Content-Length': (await stat(file)).size,
      'Content-Disposition': `attachment; filename="${ascii}"; filename*=UTF-8''${encodeURIComponent(name)}`,
    })
    await pipeline(createReadStream(file), res).catch(() => {})
  } finally {
    await rm(dir, { recursive: true, force: true }).catch(() => {})
  }
}

http
  .createServer(async (req, res) => {
    res.setHeader('Access-Control-Allow-Origin', ALLOWED_ORIGIN)
    res.setHeader('Access-Control-Expose-Headers', 'Content-Length, Content-Disposition')
    if (req.method === 'OPTIONS') {
      res.writeHead(204, { 'Access-Control-Allow-Methods': 'GET, OPTIONS', 'Access-Control-Allow-Headers': '*' })
      return res.end()
    }

    const url = new URL(req.url, 'http://localhost')
    const id = url.searchParams.get('id') || ''
    const format = url.searchParams.get('format') || ''
    try {
      if (req.method !== 'GET') return sendJson(res, 405, { error: 'Método no permitido.' })
      if (url.pathname === '/') {
        res.writeHead(302, { Location: 'https://josegalvez1985.github.io/bajayoutube/' })
        return res.end()
      }
      if (url.pathname === '/health') {
        res.writeHead(200, { 'Content-Type': 'text/plain' })
        return res.end('ok')
      }
      if (url.pathname !== '/info' && url.pathname !== '/download') return sendJson(res, 404, { error: 'No existe esa ruta.' })
      if (!ID_RE.test(id)) return sendJson(res, 400, { error: 'El id del video no es válido.' })
      if (url.pathname === '/info') return await info(res, id)
      if (!FORMAT_RE.test(format)) return sendJson(res, 400, { error: 'El formato pedido no es válido.' })
      await download(res, id, format)
    } catch (e) {
      console.error(e)
      if (!res.headersSent) sendJson(res, 500, { error: 'Error interno del servidor.' })
      else res.destroy()
    }
  })
  .listen(PORT, () => console.log(`Escuchando en el puerto ${PORT}`))
