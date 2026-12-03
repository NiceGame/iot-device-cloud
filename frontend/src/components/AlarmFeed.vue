<script setup>
import { ago } from '../lib/format'

defineProps({
  alarms: { type: Array, default: () => [] }
})
const emit = defineEmits(['ack'])
</script>

<template>
  <div class="alarm-list">
    <div v-if="!alarms.length" class="alarm-empty">暂无告警，一切正常</div>

    <div
      v-for="a in alarms"
      :key="a.id"
      class="alarm-item"
      :class="a.severity === 'CRITICAL' ? 'critical' : 'warning'"
    >
      <span class="bar"></span>
      <div>
        <div class="msg">{{ a.message }}</div>
        <div class="meta">
          {{ a.deviceName }} · {{ ago(a.ts) }} ·
          <span v-if="a.status === 'OPEN'" style="color: #f59e0b">未处理</span>
          <span v-else style="color: #8a9bb4">已确认</span>
        </div>
      </div>
      <button v-if="a.status === 'OPEN'" class="btn ack" @click.stop="emit('ack', a)">确认</button>
      <span v-else class="badge acked">已处理</span>
    </div>
  </div>
</template>
