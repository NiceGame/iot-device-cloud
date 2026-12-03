<script setup>
import * as echarts from 'echarts'
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'

const props = defineProps({
  points: { type: Array, default: () => [] }
})

const el = ref(null)
let chart
let ro

function buildOption() {
  const ts = props.points.map((p) => new Date(p.ts).toLocaleTimeString('zh-CN', { hour12: false }))
  const temp = props.points.map((p) => p.temperature)
  const hum = props.points.map((p) => p.humidity)

  return {
    backgroundColor: 'transparent',
    animation: true,
    animationDuration: 300,
    grid: { left: 46, right: 46, top: 26, bottom: 28 },
    tooltip: {
      trigger: 'axis',
      backgroundColor: 'rgba(10,17,30,0.92)',
      borderColor: 'rgba(148,163,184,0.25)',
      textStyle: { color: '#e6edf7', fontSize: 12 }
    },
    legend: {
      right: 8,
      top: 0,
      itemWidth: 10,
      itemHeight: 10,
      textStyle: { color: '#8a9bb4', fontSize: 11 }
    },
    xAxis: {
      type: 'category',
      data: ts,
      boundaryGap: false,
      axisLine: { lineStyle: { color: 'rgba(148,163,184,0.18)' } },
      axisLabel: { color: '#6f8099', fontSize: 10, interval: Math.max(0, Math.floor(ts.length / 6) - 1) },
      axisTick: { show: false }
    },
    yAxis: [
      {
        type: 'value',
        name: '°C',
        nameTextStyle: { color: '#6f8099', fontSize: 10 },
        splitLine: { lineStyle: { color: 'rgba(148,163,184,0.09)' } },
        axisLabel: { color: '#6f8099', fontSize: 10 }
      },
      {
        type: 'value',
        name: '%',
        nameTextStyle: { color: '#6f8099', fontSize: 10 },
        splitLine: { show: false },
        axisLabel: { color: '#6f8099', fontSize: 10 }
      }
    ],
    series: [
      {
        name: '温度',
        type: 'line',
        smooth: true,
        showSymbol: false,
        data: temp,
        lineStyle: { width: 2, color: '#22d3ee' },
        itemStyle: { color: '#22d3ee' },
        areaStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: 'rgba(34,211,238,0.28)' },
            { offset: 1, color: 'rgba(34,211,238,0)' }
          ])
        }
      },
      {
        name: '湿度',
        type: 'line',
        smooth: true,
        showSymbol: false,
        yAxisIndex: 1,
        data: hum,
        lineStyle: { width: 1.6, color: '#a78bfa', type: 'dashed' },
        itemStyle: { color: '#a78bfa' }
      }
    ]
  }
}

function render() {
  if (!chart) return
  chart.setOption(buildOption(), true)
}

onMounted(() => {
  chart = echarts.init(el.value)
  render()
  ro = new ResizeObserver(() => chart && chart.resize())
  ro.observe(el.value)
})

watch(() => props.points, render, { deep: true })

onBeforeUnmount(() => {
  if (ro) ro.disconnect()
  if (chart) chart.dispose()
})
</script>

<template>
  <div ref="el" style="width: 100%; height: 300px"></div>
</template>
