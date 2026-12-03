export function time(iso) {
  if (!iso) return '—'
  const d = new Date(iso)
  return d.toLocaleTimeString('zh-CN', { hour12: false })
}

export function dateTime(iso) {
  if (!iso) return '—'
  return new Date(iso).toLocaleString('zh-CN', { hour12: false })
}

export function ago(iso) {
  if (!iso) return '—'
  const s = Math.max(0, Math.round((Date.now() - new Date(iso).getTime()) / 1000))
  if (s < 60) return `${s} 秒前`
  if (s < 3600) return `${Math.floor(s / 60)} 分钟前`
  return `${Math.floor(s / 3600)} 小时前`
}

export function num(v, digits = 1) {
  return v === null || v === undefined ? '—' : Number(v).toFixed(digits)
}
