import { ref } from 'vue'
import { defineStore } from 'pinia'

export const useToastStore = defineStore('toast', () => {
  const message = ref('')
  const type = ref('info') // 'success' | 'error' | 'info'
  let timer = null

  function show(text, kind = 'info', duration = 3000) {
    message.value = text
    type.value = kind
    clearTimeout(timer) // 이미 떠 있는 알림이 있으면 타이머를 새로 시작한다
    timer = setTimeout(() => {
      message.value = ''
    }, duration)
  }

  function hide() {
    clearTimeout(timer)
    message.value = ''
  }

  return { message, type, show, hide }
})