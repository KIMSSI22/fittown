import { fileURLToPath, URL } from 'node:url'

import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import vueDevTools from 'vite-plugin-vue-devtools'

// https://vite.dev/config/
export default defineConfig({
  plugins: [
    vue(),
    vueDevTools(),
  ],
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url)),
    },
  },
  server: {
    port: 5173,
    strictPort: true, // 5173이 사용 중이면 다른 포트로 바꾸지 않고 오류를 냄 (카카오 도메인 등록 주소와 맞추기 위해)
    proxy: {
      '/api': 'http://localhost:8080', 
    },
  },
})