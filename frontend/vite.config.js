import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

export default defineConfig({
  plugins: [vue()],
  server: {
    port: 5173,
    proxy: {
      // SSE 也能通过这个代理，Vite 默认不缓冲
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true
      }
    }
  }
})
