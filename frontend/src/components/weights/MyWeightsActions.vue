<script setup>
import { onBeforeUnmount, ref, watch } from 'vue'
import { WEIGHT_ITEMS } from '@/constants/weights'
import { useAuthStore } from '@/stores/auth'
import { useWeightsStore } from '@/stores/weights'

// 인프라 중요도 버튼 아래에 붙이는 "내 가중치 불러오기 / 저장" 버튼.
// 지역 추천, 위치 분석 탭이 같이 쓴다. 지금 값(weights)은 스토어에 있어서 값을 주고받을 필요가 없다.
defineProps({
  disabled: { type: Boolean, default: false },
})

const auth = useAuthStore()
const store = useWeightsStore()

const busy = ref(false)
const message = ref(null) // { type: 'ok' | 'error' | 'login' | 'none', text }
let timer = null

// 안내 문구. 링크가 있는 안내(login, none)는 직접 닫히지 않고, 나머지는 5초 뒤에 사라진다
function show(type, text = '') {
  clearTimeout(timer)
  message.value = { type, text }
  if (type === 'ok' || type === 'error') {
    timer = setTimeout(() => (message.value = null), 5000)
  }
}

onBeforeUnmount(() => clearTimeout(timer))

// 로그아웃하면 안내를 지운다
watch(
  () => auth.isLoggedIn,
  () => {
    clearTimeout(timer)
    message.value = null
  },
)

async function load() {
  if (!auth.isLoggedIn) return show('login')
  busy.value = true
  try {
    if (await store.loadSaved()) show('ok', '내 가중치를 불러왔어요.')
    else show('none')
  } catch (e) {
    show('error', e.message ?? '내 가중치를 불러오지 못했어요.')
  } finally {
    busy.value = false
  }
}

async function save() {
  if (!auth.isLoggedIn) return show('login')
  busy.value = true
  try {
    const existing = await store.refreshSaved() // 다른 기기에서 바꿨을 수도 있어서 서버 값을 다시 확인한다
    if (existing) {
      const current = store.weights
      if (WEIGHT_ITEMS.every(({ key }) => existing[key] === current[key])) {
        show('ok', '이미 같은 설정으로 저장돼 있어요.')
        return
      }
      if (!window.confirm('이미 저장한 내 가중치가 있어요. 지금 설정으로 바꿀까요?')) return
    }
    await store.save()
    show('ok', '내 가중치로 저장했어요.')
  } catch (e) {
    show('error', e.message ?? '내 가중치를 저장하지 못했어요.')
  } finally {
    busy.value = false
  }
}
</script>

<template>
  <div v-if="auth.ready" class="my-weights">
    <div class="buttons">
      <button type="button" class="btn" :disabled="disabled || busy" @click="load">내 가중치 불러오기</button>
      <button type="button" class="btn" :disabled="disabled || busy" @click="save">내 가중치로 저장</button>
    </div>

    <p v-if="message" class="msg" :class="message.type">
      <template v-if="message.type === 'login'">
        <RouterLink to="/login">로그인</RouterLink>하면 내 가중치를 저장하고 불러올 수 있어요
      </template>
      <template v-else-if="message.type === 'none'">
        저장된 가중치가 없어요. <RouterLink to="/mypage/infra">마이페이지</RouterLink>에서 저장할 수 있어요.
      </template>
      <template v-else>{{ message.text }}</template>
    </p>
  </div>
</template>

<style scoped>
.my-weights {
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.buttons {
  display: flex;
  gap: 6px;
}
.btn {
  flex: 1;
  padding: 6px 4px;
  border: 1px solid #c7d2fe;
  border-radius: 6px;
  background: #eef2ff;
  color: #4f46e5;
  font-size: 13px;
  cursor: pointer;
}
.btn:disabled {
  opacity: 0.6;
  cursor: default;
}
.msg {
  margin: 0;
  font-size: 13px;
  color: #6b7280;
}
.msg a {
  color: #4f46e5;
  font-weight: 600;
}
.msg.ok {
  color: #166534;
}
.msg.error {
  color: #dc2626;
}
</style>