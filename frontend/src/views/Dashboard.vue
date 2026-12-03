<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { api } from '../api'
import { store } from '../store'
import KpiCard from '../components/KpiCard.vue'
import LiveChart from '../components/LiveChart.vue'
import AlarmFeed from '../components/AlarmFeed.vue'
import DeviceTable from '../components/DeviceTable.vue'

const selected = ref('DEV-1001')

const device = computed(() => store.devices.find((d) => d.id === selected.value))
const points = computed(() => store.series[selected.value] || [])
const openAlarms = computed(() => store.alarms.filter((a) => a.status === 'OPEN'))
const onlinePct = computed(() => {
  const total = store.stats.totalDevices || 0
  return total ? Math.round((store.stats.onlineDevices / total) * 100) : 0
})

async function loadHistory(id) {
  if ((store.series[id] || []).length) return
  try {
    const data = await api.telemetry(id, 120)
    if (!(store.series[id] || []).length) store.series[id] = data
  } catch (e) {
    /* 忽略 */
  }
}

async function ack(alarm) {
  try {
    const updated = await api.ackAlarm(alarm.id)
    const i = store.alarms.findIndex((a) => a.id === updated.id)
    if (i >= 0) store.alarms.splice(i, 1, updated)
  } catch (e) {
    /* 忽略 */
  }
}

onMounted(() => loadHistory(selected.value))
watch(selected, (id) => loadHistory(id))
</script>

<template>
  <div class="kpi-grid">
    <KpiCard
      label="在线设备"
      :value="store.stats.onlineDevices"
      :unit="`/ ${store.stats.totalDevices}`"
      :hint="`在线率 ${onlinePct}% · 60 秒无上报判离线`"
      tone="green"
    />
    <KpiCard
      label="实时消息速率"
      :value="store.stats.messageRate"
      unit="msg/s"
      hint="最近 10 秒滑动窗口"
      tone="cyan"
    />
    <KpiCard
      label="今日消息量"
      :value="store.stats.messagesToday.toLocaleString()"
      unit="条"
      hint="遥测点写入 + 规则引擎已处理"
      tone="violet"
    />
    <KpiCard
      label="未处理告警"
      :value="openAlarms.length"
      unit="条"
      hint="阈值触发 · 同规则不重复告警"
      :tone="openAlarms.length ? 'red' : 'amber'"
    />
  </div>

  <div class="grid-main">
    <div class="panel">
      <div class="panel-head">
        <h2>实时遥测 <span class="sub">{{ device?.name || '—' }}</span></h2>
        <div style="display: flex; align-items: center; gap: 8px">
          <span class="badge online">LIVE</span>
          <select v-model="selected">
            <option v-for="d in store.devices" :key="d.id" :value="d.id">
              {{ d.name }}
            </option>
          </select>
        </div>
      </div>
      <div class="panel-body">
        <LiveChart :points="points" />
      </div>
    </div>

    <div class="panel">
      <div class="panel-head">
        <h2>告警流</h2>
        <span class="sub">{{ openAlarms.length }} 条未处理</span>
      </div>
      <div class="panel-body">
        <AlarmFeed :alarms="store.alarms.slice(0, 30)" @ack="ack" />
      </div>
    </div>
  </div>

  <DeviceTable :devices="store.devices" />
</template>
