import { ref, shallowRef, watch } from 'vue'

import { askChat } from '@/api/ai'
import { useAuthStore } from '@/stores/auth'

/**
 * 챗봇 대화. 화면에만 두고 저장하지 않아서 새로고침하면 사라진다.
 * messages: [{ id, from: 'me' | 'bot', text, regions?, notice?, error? }]
 */
export function useChat() {
  const messages = shallowRef([])
  const loading = ref(false)
  let nextId = 1
  let seq = 0 // 로그아웃한 뒤 늦게 도착한 답을 버리기 위한 번호

  function add(message) {
    messages.value = [...messages.value, { id: nextId++, ...message }]
  }

  async function send(question) {
    const text = question.trim()
    if (!text || loading.value) return
    const mySeq = ++seq
    add({ from: 'me', text })
    loading.value = true
    try {
      const answer = await askChat(text)
      if (mySeq !== seq) return
      add({ from: 'bot', text: answer.message, regions: answer.regions, notice: answer.notice })
    } catch (e) {
      if (mySeq !== seq) return
      // 예: 오늘 AI 사용 횟수를 모두 썼어요 / 장소를 검색하지 못했어요
      add({ from: 'bot', text: e.message ?? '답을 받지 못했어요', error: true })
    } finally {
      if (mySeq === seq) loading.value = false
    }
  }

  function clear() {
    seq++
    messages.value = []
    loading.value = false
  }

  // 로그아웃하거나 다른 계정으로 바뀌면 이전 사람의 대화를 지운다
  const auth = useAuthStore()
  watch(() => auth.user?.id, clear)

  return { messages, loading, send }
}