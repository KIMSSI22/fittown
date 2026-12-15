import { createApp } from 'vue'
import { createPinia } from 'pinia'

import App from './App.vue'
import router from './router'
import { setAuthFailureHandler } from '@/api/http'
import { useAuthStore } from '@/stores/auth'

const app = createApp(App)
const pinia = createPinia()

app.use(pinia)
app.use(router)

const auth = useAuthStore(pinia)

// 로그인이 필요한 요청에서 토큰 재발급까지 실패하면 로그인 화면으로 보낸다.
setAuthFailureHandler(() => {
  auth.clear()
  if (router.currentRoute.value.name !== 'login') {
    router.push({ name: 'login', query: { redirect: router.currentRoute.value.fullPath } })
  }
})

auth.init() // 기다리지 않고 화면을 먼저 띄운다. 복원이 끝났는지는 auth.ready 로 확인한다.

app.mount('#app')