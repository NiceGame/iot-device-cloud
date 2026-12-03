import { reactive } from 'vue'

export const MAX_POINTS = 120

export const store = reactive({
  connected: false,
  stats: {
    totalDevices: 0,
    onlineDevices: 0,
    messagesToday: 0,
    messageRate: 0,
    openAlarms: 0,
    liveConnections: 0
  },
  devices: [],
  alarms: [],
  series: {}
})

function upsertDevice(event) {
  const d = store.devices.find((x) => x.id === event.deviceId)
  if (!d) return
  d.status = 'ONLINE'
  d.temperature = event.temperature
  d.humidity = event.humidity
  d.voltage = event.voltage
  d.rssi = event.rssi
  d.lastSeen = event.ts
}

function pushSeries(event) {
  const list = store.series[event.deviceId] || (store.series[event.deviceId] = [])
  list.push(event)
  if (list.length > MAX_POINTS) list.splice(0, list.length - MAX_POINTS)
}

function upsertAlarm(alarm) {
  const i = store.alarms.findIndex((a) => a.id === alarm.id)
  if (i >= 0) store.alarms.splice(i, 1, alarm)
  else store.alarms.unshift(alarm)
  if (store.alarms.length > 100) store.alarms.length = 100
}

export function connectStream() {
  if (store._es) return
  const es = new EventSource('/api/stream')
  store._es = es

  es.addEventListener('hello', () => { store.connected = true })
  es.onopen = () => { store.connected = true }
  es.onerror = () => { store.connected = false }

  es.addEventListener('telemetry', (e) => {
    const data = JSON.parse(e.data)
    pushSeries(data)
    upsertDevice(data)
  })

  es.addEventListener('alarm', (e) => {
    upsertAlarm(JSON.parse(e.data))
  })
}
