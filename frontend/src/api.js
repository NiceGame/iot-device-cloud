const BASE = '/api'

async function req(path, options = {}) {
  const res = await fetch(BASE + path, {
    headers: { 'Content-Type': 'application/json' },
    ...options
  })
  if (!res.ok) {
    let detail = res.statusText
    try {
      const body = await res.json()
      detail = body.detail || body.message || detail
    } catch (_) { /* ignore */ }
    throw new Error(detail)
  }
  return res.status === 204 ? null : res.json()
}

export const api = {
  stats: () => req('/stats'),
  devices: (params = {}) => {
    const qs = new URLSearchParams(
      Object.entries(params).filter(([, v]) => v !== undefined && v !== null && v !== '')
    ).toString()
    return req('/devices' + (qs ? `?${qs}` : ''))
  },
  device: (id) => req(`/devices/${id}`),
  telemetry: (id, limit = 120) => req(`/devices/${id}/telemetry?limit=${limit}`),
  commands: (id) => req(`/devices/${id}/commands`),
  sendCommand: (id, type, payload = '') =>
    req(`/devices/${id}/commands`, {
      method: 'POST',
      body: JSON.stringify({ type, payload })
    }),
  alarms: (status) => req('/alarms' + (status ? `?status=${status}` : '')),
  ackAlarm: (id) => req(`/alarms/${id}/ack`, { method: 'POST' })
}
