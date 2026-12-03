<script setup>
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { api } from '../api'
import { store } from '../store'
import LiveChart from '../components/LiveChart.vue'
import { ago, dateTime, num } from '../lib/format'

const route = useRoute()
const id = computed(() => route.params.id)

const local = ref(null)
// 优先用全局轮询里的最新快照，拿不到再退回本页首次加载的数据
const device = computed(() => store.devices.find((d) => d.id === id.value) || local.value)

const commands = ref([])
const loading = ref(false)
const sending = ref(false)
let cmdTimer

const points = computed(() => store.series[id.value] || [])

const typeName = { SENSOR: '温湿度传感器', COLD: '冷库监测', METER: '电力监测', GATEWAY: '边缘网关' }
const statusText = { PENDING: '等待下发', SENT: '已下发', ACKED: '设备已确认' }

async function load() {
  loading.value = true
  try {
    const [d, t, c] = await Promise.all([
      api.device(id.value),
      api.telemetry(id.value, 120),
      api.commands(id.value)
    ])
    local.value = d
    if (!(store.series[id.value] || []).length) store.series[id.value] = t
    commands.value = c
  } catch (e) {
    local.value = null
  } finally {
    loading.value = false
  }
}

async function send(type, payload = '') {
  sending.value = true
  try {
    await api.sendCommand(id.value, type, payload)
    commands.value = await api.commands(id.value)
  } finally {
    sending.value = false
  }
}

onMounted(() => {
  load()
  // 指令状态机在后端 2~5 秒推进，这里轮询保证 UI 跟上
  cmdTimer = setInterval(async () => {
    try {
      commands.value = await api.commands(id.value)
    } catch (e) {
      /* 忽略 */
    }
  }, 2000)
})

onUnmounted(() => clearInterval(cmdTimer))
</script>

<template>
  <router-link to="/" class="crumb">← 返回总览</router-link>

  <div v-if="device">
    <div class="detail-grid">
      <div class="stat">
        <div class="k">设备名称</div>
        <div class="v" style="font-size: 15px">{{ device.name }}</div>
      </div>
      <div class="stat">
        <div class="k">类型 / 位置</div>
        <div class="v" style="font-size: 15px">{{ typeName[device.type] || device.type }}</div>
        <div class="k" style="margin-top: 4px">{{ device.location }}</div>
      </div>
      <div class="stat">
        <div class="k">状态</div>
        <div class="v" style="font-size: 15px">
          <span class="badge" :class="device.status === 'ONLINE' ? 'online' : 'offline'">
            {{ device.status === 'ONLINE' ? '在线' : '离线' }}
          </span>
        </div>
        <div class="k" style="margin-top: 4px">最后上报 {{ ago(device.lastSeen) }}</div>
      </div>
      <div class="stat">
        <div class="k">固件版本</div>
        <div class="v" style="font-size: 15px">{{ device.firmware || '—' }}</div>
        <div class="k" style="margin-top: 4px">设备 ID：{{ device.id }}</div>
      </div>
    </div>

    <div class="detail-grid">
      <div class="stat">
        <div class="k">温度</div>
        <div class="v">{{ num(device.temperature) }} <small>°C</small></div>
      </div>
      <div class="stat">
        <div class="k">湿度</div>
        <div class="v">{{ num(device.humidity) }} <small>%</small></div>
      </div>
      <div class="stat">
        <div class="k">供电电压</div>
        <div class="v">{{ num(device.voltage) }} <small>V</small></div>
      </div>
      <div class="stat">
        <div class="k">信号强度</div>
        <div class="v">{{ device.rssi ?? '—' }} <small>dBm</small></div>
      </div>
    </div>

    <div class="panel" style="margin-bottom: 16px">
      <div class="panel-head">
        <h2>实时曲线</h2>
        <span class="sub">最近 {{ points.length }} 个采样点</span>
      </div>
      <div class="panel-body">
        <LiveChart :points="points" />
      </div>
    </div>

    <div class="panel">
      <div class="panel-head">
        <h2>下行指令</h2>
        <span class="sub">PENDING → SENT → ACKED</span>
      </div>
      <div class="panel-body">
        <div class="cmd-row">
          <button class="btn primary" :disabled="sending" @click="send('REBOOT')">重启设备</button>
          <button class="btn" :disabled="sending" @click="send('CALIBRATE')">校准传感器</button>
          <button class="btn" :disabled="sending" @click="send('SET_REPORT_INTERVAL', '5000')">
            上报周期设为 5s
          </button>
        </div>

        <div class="table-wrap" style="max-height: 260px">
          <table class="table">
            <thead>
              <tr>
                <th>指令</th>
                <th>参数</th>
                <th>状态</th>
                <th>下发时间</th>
                <th>更新时间</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="c in commands" :key="c.id" style="cursor: default">
                <td class="name">{{ c.type }}</td>
                <td class="mono">{{ c.payload || '—' }}</td>
                <td>
                  <span
                    class="badge"
                    :class="c.status === 'ACKED' ? 'acked-cmd' : c.status === 'SENT' ? 'sent' : 'pending'"
                  >
                    {{ statusText[c.status] || c.status }}
                  </span>
                </td>
                <td>{{ dateTime(c.createdAt) }}</td>
                <td>{{ dateTime(c.updatedAt) }}</td>
              </tr>
              <tr v-if="!commands.length">
                <td colspan="5" style="text-align: center; color: #8a9bb4; padding: 24px">
                  还没有下发过指令
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>
    </div>
  </div>

  <div v-else class="panel">
    <div class="panel-body" style="color: #8a9bb4">
      {{ loading ? '加载中…' : `没有找到设备 ${id}` }}
    </div>
  </div>
</template>
