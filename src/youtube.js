const ID = /^[A-Za-z0-9_-]{11}$/

// Acepta watch?v=, youtu.be/, shorts/, embed/, live/ y el ID suelto.
export function parseVideoId(input) {
  const text = input.trim()
  if (ID.test(text)) return text

  let url
  try {
    url = new URL(/^https?:\/\//i.test(text) ? text : `https://${text}`)
  } catch {
    return null
  }

  const host = url.hostname.replace(/^(www\.|m\.|music\.)/, '')
  let id = null
  if (host === 'youtu.be') {
    id = url.pathname.slice(1).split('/')[0]
  } else if (host === 'youtube.com' || host === 'youtube-nocookie.com') {
    id = url.searchParams.get('v') || url.pathname.match(/^\/(?:shorts|embed|live|v)\/([^/?#]+)/)?.[1]
  }
  return id && ID.test(id) ? id : null
}

export function formatBytes(bytes) {
  if (bytes >= 1e9) return `${(bytes / 1e9).toFixed(1).replace('.', ',')} GB`
  if (bytes >= 1e7) return `${Math.round(bytes / 1e6)} MB`
  return `${(bytes / 1e6).toFixed(1).replace('.', ',')} MB`
}
