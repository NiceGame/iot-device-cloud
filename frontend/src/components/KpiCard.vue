<script setup>
defineProps({
  label: String,
  value: [String, Number],
  unit: String,
  hint: String,
  tone: { type: String, default: 'cyan' }
})
</script>

<template>
  <div class="kpi" :data-tone="tone">
    <div class="kpi-top">
      <span>{{ label }}</span>
      <span class="dot"></span>
    </div>
    <div class="kpi-value">{{ value }}<small v-if="unit">{{ unit }}</small></div>
    <div class="kpi-hint">{{ hint }}</div>
  </div>
</template>
