<script setup>
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { api } from './api'
import { connectStream, store } from './store'

const route = useRoute()
const now = ref(new Date().toLocaleTimeString('zh-CN', { hour12: false }))

const titles = { '/': '运营总览' }

const title = computed(() => {
  if (route.path.startsWith('/devices/')) return '设备详情'
  return titles[route.path] || '运营总览'
})

let clock
let refresh

async function refreshAll() {
  try {
    const [stats, devices] = await Promise.all([api.stats(), api.devices()])
    store.stats = stats
    store.devices = devices
    if (!store.alarms.length) store.alarms = await api.alarms()
  } catch (e) {
    /* 后端未启动时静默，页面显示 0 */
  }
}

onMounted(() => {
  connectStream()
  refreshAll()
  clock = setInterval(() => {
    now.value = new Date().toLocaleTimeString('zh-CN', { hour12: false })
  }, 1000)
  refresh = setInterval(refreshAll, 4000)
})

onUnmounted(() => {
  clearInterval(clock)
  clearInterval(refresh)
})
</script>

<template>
  <div class="shell">
    <aside class="sidebar">
      <div class="brand">
        <div class="logo">▣</div>
        <div>
          <strong>设备云</strong>
          <span>Device Cloud</span>
        </div>
      </div>

      <nav class="nav">
        <router-link to="/" exact-active-class="active">
          <span class="ico">◫</span> 运营总览
        </router-link>
        <router-link to="/devices/DEV-1001">
          <span class="ico">◈</span> 设备详情
        </router-link>
      </nav>

      <div class="side-foot">
        演示环境 · 模拟数据<br />
        Spring Boot 3 · Vue 3 · SSE
      </div>
    </aside>

    <main class="main">
      <header class="topbar">
        <div>
          <h1>{{ title }}</h1>
          <p>设备接入 · 实时遥测 · 阈值告警 · 下行指令</p>
        </div>
        <div class="top-right">
          <span class="conn" :class="{ on: store.connected }">
            <span class="dot"></span>{{ store.connected ? '实时连接' : '连接中…' }}
          </span>
          <span class="clock">{{ now }}</span>
        </div>
      </header>

      <router-view />
    </main>
  </div>
</template>
