<script setup>
import { computed, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ago, num } from '../lib/format'

const props = defineProps({
  devices: { type: Array, default: () => [] }
})

const router = useRouter()
const q = ref('')
const status = ref('')

const filtered = computed(() => {
  const kw = q.value.trim().toLowerCase()
  return props.devices.filter((d) => {
    const hit = !kw || d.name.toLowerCase().includes(kw) || d.id.toLowerCase().includes(kw) ||
      (d.location || '').toLowerCase().includes(kw)
    return hit && (!status.value || d.status === status.value)
  })
})

const typeName = { SENSOR: '温湿度', COLD: '冷库', METER: '电表', GATEWAY: '网关' }

function open(d) {
  router.push(`/devices/${d.id}`)
}
</script>

<template>
  <div class="panel">
    <div class="panel-head">
      <h2>设备列表 <span class="sub">（{{ filtered.length }} / {{ devices.length }}）</span></h2>
      <div style="display: flex; gap: 8px">
        <input v-model="q" placeholder="搜索设备 / 位置" style="width: 190px" />
        <select v-model="status">
          <option value="">全部状态</option>
          <option value="ONLINE">在线</option>
          <option value="OFFLINE">离线</option>
        </select>
      </div>
    </div>

    <div class="table-wrap">
      <table class="table">
        <thead>
          <tr>
            <th>设备</th>
            <th>类型</th>
            <th>位置</th>
            <th>状态</th>
            <th>温度</th>
            <th>湿度</th>
            <th>电压</th>
            <th>信号</th>
            <th>最后上报</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="d in filtered" :key="d.id" @click="open(d)">
            <td>
              <div class="name">{{ d.name }}</div>
              <div class="mono">{{ d.id }}</div>
            </td>
            <td>{{ typeName[d.type] || d.type }}</td>
            <td>{{ d.location || '—' }}</td>
            <td>
              <span class="badge" :class="d.status === 'ONLINE' ? 'online' : 'offline'">
                {{ d.status === 'ONLINE' ? '在线' : '离线' }}
              </span>
            </td>
            <td class="num">{{ num(d.temperature) }} °C</td>
            <td class="num">{{ num(d.humidity) }} %</td>
            <td class="num">{{ num(d.voltage) }} V</td>
            <td class="num">{{ d.rssi ?? '—' }} dBm</td>
            <td>{{ ago(d.lastSeen) }}</td>
          </tr>
          <tr v-if="!filtered.length">
            <td colspan="9" style="text-align: center; color: #8a9bb4; padding: 30px">没有匹配的设备</td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>
</template>
