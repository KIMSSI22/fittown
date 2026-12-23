<script setup>
import { nextTick, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'

import { fetchChatRegion } from '@/api/ai'
import { useChat } from '@/composables/useChat'
import { useAuthStore } from '@/stores/auth'
import { useChatRegionStore } from '@/stores/chatRegion'
import { useToastStore } from '@/stores/toast'

// 화면 오른쪽 아래의 챗봇 버튼과 대화 창. App.vue 에 있어서 다른 탭으로 가도 대화가 유지된다.
const EXAMPLES = [
  '유성구에서 유치원 가까운 동네 추천해줘',
  '대전에서 맥도날드랑 버거킹 둘 다 있는 동네 알려줘',
  '중구에서 공원 많고 안전한 동네 추천해줘',
  '대전역에서 충남대까지 많이 막혀?',
]

const route = useRoute()
const auth = useAuthStore()
const router = useRouter()
const chatRegion = useChatRegionStore()
const toast = useToastStore()
const { messages, loading, send } = useChat()

const open = ref(false)
const text = ref('')
const input = ref(null)
const list = ref(null)
const toggleButton = ref(null)
const mapLoading = ref(false) // 지도에 그릴 정보를 받는 중

async function openChat() {
  open.value = true
  await nextTick()
  input.value?.focus()
  scrollToEnd()
}

async function closeChat() {
  open.value = false
  await nextTick()
  toggleButton.value?.focus()
}

function submit() {
  if (!text.value.trim() || loading.value) return
  send(text.value)
  text.value = ''
}

function askExample(question) {
  send(question)
  input.value?.focus() // 누른 버튼이 사라지므로 입력 칸으로 옮긴다
}

// 지역 추천 화면으로 가서 그 동을 지도에 보여 준다. 지도가 가리지 않게 창은 닫는다 (대화는 남아 있다)
async function showOnMap(region) {
  if (mapLoading.value) return
  mapLoading.value = true
  try {
    chatRegion.show(await fetchChatRegion(region.admCode))
    await router.push({ name: 'region' })
    closeChat()
  } catch (e) {
    toast.show(e.message ?? '지역 정보를 불러오지 못했어요', 'error')
  } finally {
    mapLoading.value = false
  }
}

function scrollToEnd() {
  if (list.value) list.value.scrollTop = list.value.scrollHeight
}

// 새 말풍선이 생기면 맨 아래로 내린다 (flush: 'post' → 화면에 그려진 뒤에)
watch([messages, loading], scrollToEnd, { flush: 'post' })
</script>

<template>
  <button
    v-if="!open"
    ref="toggleButton"
    type="button"
    class="chat-button"
    aria-label="챗봇 열기"
    title="챗봇에게 물어보기"
    @click="openChat"
  >
    <svg viewBox="0 0 24 24" width="30" height="30" aria-hidden="true">
      <path
        fill="#fff"
        d="M12 3C6.5 3 2 6.6 2 11c0 2.5 1.5 4.8 3.8 6.2L5 21l4.3-2.2c.9.1 1.8.2 2.7.2 5.5 0 10-3.6 10-8s-4.5-8-10-8Z"
      />
      <g fill="#4f46e5">
        <circle cx="8" cy="11" r="1.3" />
        <circle cx="12" cy="11" r="1.3" />
        <circle cx="16" cy="11" r="1.3" />
      </g>
    </svg>
  </button>

  <section v-else class="chat" role="dialog" aria-label="동네 챗봇" @keydown.esc="closeChat">
    <header class="head">
      <strong>FitTown 챗봇</strong>
      <button type="button" class="close" aria-label="챗봇 닫기" @click="closeChat">×</button>
    </header>

    <div v-if="!auth.isLoggedIn" class="login">
      <p>로그인하면 챗봇에게 물어볼 수 있어요</p>
      <RouterLink
        :to="{ name: 'login', query: { redirect: route.fullPath } }"
        @click="open = false"
      >
        로그인하기
      </RouterLink>
    </div>

    <template v-else>
      <div ref="list" class="messages" role="log" aria-live="polite">
        <div class="bubble bot">
          유치원, 대형마트처럼 지도 필터에 없는 장소나 자동차로 걸리는 시간을 물어볼 수 있어요.
          지금은 대전만 답할 수 있어요.
        </div>
        <div v-if="messages.length === 0" class="examples">
          <button v-for="q in EXAMPLES" :key="q" type="button" @click="askExample(q)">
            {{ q }}
          </button>
        </div>

        <div v-for="m in messages" :key="m.id" class="bubble" :class="[m.from, { error: m.error }]">
          <p class="text">{{ m.text }}</p>
          <ol v-if="m.regions?.length" class="regions">
            <li v-for="(r, i) in m.regions" :key="r.admCode">
              <strong>{{ i + 1 }}. {{ r.sigunguName }} {{ r.dongName }}</strong>
              <span>{{ r.reason }}</span>
              <button type="button" class="map" :disabled="mapLoading" @click="showOnMap(r)">
                지도에서 보기
              </button>
            </li>
          </ol>
          <p v-if="m.notice" class="notice">{{ m.notice }}</p>
        </div>

        <div v-if="loading" class="bubble bot">답을 찾고 있어요...</div>
      </div>

      <form class="ask" @submit.prevent="submit">
        <!-- v-model 은 한글을 조합하는 동안 값이 늦게 바뀌어서 직접 연결한다 -->
        <input
          ref="input"
          :value="text"
          type="text"
          maxlength="200"
          placeholder="궁금한 동네를 물어보세요"
          aria-label="챗봇에게 할 질문"
          @input="text = $event.target.value"
        />
        <button type="submit" :disabled="!text.trim() || loading">보내기</button>
      </form>
      <p class="hint">질문은 AI가 분석해요. 이름, 연락처 같은 개인정보는 쓰지 마세요.</p>
    </template>
  </section>
</template>

<style scoped>
.chat-button {
  position: fixed;
  right: 20px;
  bottom: 20px;
  z-index: 800; /* 지도 버튼(20)보다 위, 비교 팝업(900)보다 아래 */
  display: flex;
  align-items: center;
  justify-content: center;
  width: 56px;
  height: 56px;
  padding: 0;
  border: none;
  border-radius: 50%;
  background: #4f46e5;
  cursor: pointer;
  box-shadow: 0 4px 12px rgb(0 0 0 / 0.25);
}
.chat-button:hover {
  background: #4338ca;
}
.chat {
  position: fixed;
  right: 20px;
  bottom: 20px;
  z-index: 800;
  display: flex;
  flex-direction: column;
  box-sizing: border-box;
  width: 360px;
  max-width: calc(100vw - 40px);
  height: 520px;
  max-height: calc(100vh - 40px);
  border: 1px solid #e5e7eb;
  border-radius: 12px;
  background: #fff;
  box-shadow: 0 8px 24px rgb(0 0 0 / 0.2);
  overflow: hidden;
}
.head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 14px;
  background: #4f46e5;
  color: #fff;
  font-size: 15px;
}
.close {
  border: none;
  background: none;
  color: #fff;
  font-size: 20px;
  line-height: 1;
  cursor: pointer;
}
.login {
  margin: auto;
  padding: 16px;
  text-align: center;
  color: #374151;
  font-size: 14px;
}
.login a {
  color: #4f46e5;
  font-weight: 600;
}
.messages {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  gap: 10px;
  padding: 14px;
  overflow-y: auto;
}
.bubble {
  max-width: 88%;
  padding: 9px 12px;
  border-radius: 12px;
  font-size: 14px;
  line-height: 1.5;
  overflow-wrap: anywhere;
}
.bubble.bot {
  align-self: flex-start;
  background: #f3f4f6;
  color: #111827;
}
.bubble.me {
  align-self: flex-end;
  background: #4f46e5;
  color: #fff;
}
.bubble.error {
  background: #fef2f2;
  color: #b91c1c;
}
.text {
  margin: 0;
  white-space: pre-line; /* 답변의 줄바꿈을 그대로 보여 준다 */
}
.regions {
  display: flex;
  flex-direction: column;
  gap: 6px;
  margin: 8px 0 0;
  padding: 0;
  list-style: none;
}
.regions li {
  display: flex;
  flex-direction: column;
  padding: 8px 10px;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  background: #fff;
}
.regions span {
  color: #4b5563;
  font-size: 13px;
  white-space: pre-line;
}
.regions .map {
  align-self: flex-start;
  margin-top: 6px;
  padding: 4px 10px;
  border: 1px solid #c7d2fe;
  border-radius: 6px;
  background: #fff;
  color: #4f46e5;
  font-size: 12px;
  cursor: pointer;
}
.regions .map:disabled {
  opacity: 0.6;
  cursor: default;
}
.notice {
  margin: 8px 0 0;
  color: #6b7280;
  font-size: 12px;
}
.examples {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 6px;
}
.examples button {
  padding: 7px 12px;
  border: 1px solid #c7d2fe;
  border-radius: 16px;
  background: #eef2ff;
  color: #4f46e5;
  font-size: 13px;
  text-align: left;
  cursor: pointer;
}
.ask {
  display: flex;
  gap: 6px;
  padding: 10px 12px 4px;
  border-top: 1px solid #e5e7eb;
}
.ask input {
  flex: 1;
  min-width: 0;
  padding: 9px 10px;
  border: 1px solid #d1d5db;
  border-radius: 8px;
  font-size: 14px;
}
.ask button {
  flex-shrink: 0;
  padding: 0 12px;
  border: none;
  border-radius: 8px;
  background: #4f46e5;
  color: #fff;
  font-size: 14px;
  cursor: pointer;
}
.ask button:disabled {
  background: #c7d2fe;
  cursor: default;
}
.hint {
  margin: 0;
  padding: 0 12px 10px;
  color: #6b7280;
  font-size: 11px;
}
</style>