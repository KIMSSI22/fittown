<script setup>
import { onMounted, ref, watch } from 'vue'
import { fetchSidos, fetchSigungus } from '@/api/regions'
import { parseConditions } from '@/api/ai'
import { useAuthStore } from '@/stores/auth'
import { DEFAULT_WEIGHTS } from '@/constants/weights'
import { storeToRefs } from 'pinia'
import { useWeightsStore } from '@/stores/weights'
import WeightsInput from '@/components/weights/WeightsInput.vue'
import MyWeightsActions from '@/components/weights/MyWeightsActions.vue'

// 부모가 로딩·오류 상태를 내려주고, 추천받기를 누르면 조건을 올려보낸다
defineProps({
  loading: { type: Boolean, default: false },
  error: { type: String, default: null },
})
const emit = defineEmits(['submit'])

const auth = useAuthStore()

const sidos = ref([])
const sigungus = ref([])
const sidoCode = ref('')
const sigunguCode = ref('') // '' = 시도 전체
const { weights } = storeToRefs(useWeightsStore()) // 지역 추천, 위치 분석, 비교가 같은 중요도를 본다
const loadError = ref(null)

// 자연어 입력
const nlOpen = ref(false)
const nlText = ref('')
const nlLoading = ref(false)
const nlMessage = ref(null) // { type: 'ok' | 'error', text }
let nlSeq = 0 // 닫거나 다시 눌렀을 때 늦게 도착한 옛 응답을 버리기 위한 번호

onMounted(async () => {
  try {
    sidos.value = await fetchSidos()
    if (sidos.value.length === 1) sidoCode.value = sidos.value[0].code // 선택지가 하나면 미리 골라 둔다
  } catch (e) {
    loadError.value = e.message ?? '지역 목록을 불러오지 못했습니다'
  }
})

let sigunguSeq = 0 // 시도를 연달아 바꿀 때 늦게 도착한 옛 응답을 버리기 위한 번호
watch(sidoCode, async (code) => {
  sigunguCode.value = ''
  sigungus.value = []
  if (!code) return
  const seq = ++sigunguSeq
  try {
    const list = await fetchSigungus(code)
    if (seq === sigunguSeq) sigungus.value = list
  } catch (e) {
    if (seq === sigunguSeq) loadError.value = e.message ?? '시군구 목록을 불러오지 못했습니다'
  }
})

function resetNl() {
  nlSeq++ // 진행 중인 요청의 응답은 무시
  nlLoading.value = false
  nlMessage.value = null
}

function toggleNl() {
  nlOpen.value = !nlOpen.value
  if (!nlOpen.value) resetNl()
}

// 로그아웃되면(직접 또는 세션 만료) 입력 칸을 닫는다
watch(
  () => auth.isLoggedIn,
  (loggedIn) => {
    if (!loggedIn) {
      nlOpen.value = false
      resetNl()
    }
  },
)

async function applyConditions() {
  const text = nlText.value.trim()
  if (!text) return
  const seq = ++nlSeq
  nlLoading.value = true
  nlMessage.value = null
  try {
    const result = await parseConditions(text)
    if (seq !== nlSeq) return
    weights.value = { ...DEFAULT_WEIGHTS, ...result }
    nlMessage.value = { type: 'ok', text: '조건을 반영했어요. 아래에서 직접 바꿀 수도 있어요.' }
  } catch {
    if (seq !== nlSeq) return
    weights.value = { ...DEFAULT_WEIGHTS }
    nlMessage.value = { type: 'error', text: '조건을 해석하지 못해 기본값으로 설정했어요.' }
  } finally {
    if (seq === nlSeq) nlLoading.value = false
  }
}

function submit() {
  emit('submit', {
    sidoCode: sidoCode.value,
    sigunguCode: sigunguCode.value,
    weights: { ...weights.value },
  })
}
</script>

<template>
  <form class="form" @submit.prevent="submit">
    <h2 class="title">원하는 인프라 조건을 선택하세요</h2>

    <!-- 로그인 상태를 확인하기 전에는 안내가 깜빡이지 않게 숨긴다 -->
    <div v-if="auth.ready" class="nl-row">
      <button v-if="auth.isLoggedIn" type="button" class="nl-toggle" :disabled="loading" @click="toggleNl">
        {{ nlOpen ? '자연어 입력 닫기' : '자연어로 검색하기' }}
      </button>
      <p v-else class="nl-hint"><RouterLink to="/login">로그인</RouterLink>하면 자연어로 검색할 수 있어요</p>
    </div>

    <div v-if="nlOpen && auth.isLoggedIn" class="nl-box">
      <textarea
        v-model="nlText"
        rows="3"
        maxlength="200"
        placeholder="예: 아이 키우기 좋은 조용한 동네"
        :disabled="nlLoading"
        aria-label="원하는 동네 조건"
      />
      <div class="nl-actions">
        <span class="count">{{ nlText.length }}/200</span>
        <button type="button" class="nl-apply" :disabled="!nlText.trim() || nlLoading" @click="applyConditions">
          {{ nlLoading ? '분석 중...' : '조건 반영하기' }}
        </button>
      </div>
      <p v-if="nlMessage" class="nl-message" :class="nlMessage.type">{{ nlMessage.text }}</p>
    </div>

    <div class="selects">
      <select v-model="sidoCode" aria-label="시도">
        <option value="" disabled>시/도</option>
        <option v-for="s in sidos" :key="s.code" :value="s.code">{{ s.name }}</option>
      </select>
      <select v-model="sigunguCode" :disabled="!sidoCode" aria-label="시군구">
        <option value="">전체</option>
        <option v-for="g in sigungus" :key="g.code" :value="g.code">{{ g.name }}</option>
      </select>
    </div>

    <WeightsInput v-model="weights" :disabled="loading || nlLoading" />
    <MyWeightsActions :disabled="loading || nlLoading" />

    <p v-if="error || loadError" class="error">{{ error || loadError }}</p>
    <button type="submit" class="submit" :disabled="!sidoCode || loading || nlLoading">
      {{ loading ? '찾는 중...' : '추천받기' }}
    </button>
  </form>
</template>

<style scoped>
.form {
  display: flex;
  flex-direction: column;
  gap: 16px;
}
.title {
  margin: 0;
  font-size: 16px;
}
.nl-row {
  margin-top: -8px;
}
.nl-toggle {
  padding: 4px 10px;
  border: 1px solid #c7d2fe;
  border-radius: 6px;
  background: #eef2ff;
  color: #4f46e5;
  font-size: 13px;
  cursor: pointer;
}
.nl-toggle:disabled {
  opacity: 0.6;
  cursor: default;
}
.nl-hint {
  margin: 0;
  color: #6b7280;
  font-size: 13px;
}
.nl-hint a {
  color: #4f46e5;
  font-weight: 600;
}
.nl-box {
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.nl-box textarea {
  box-sizing: border-box;
  width: 100%;
  padding: 8px;
  border: 1px solid #d1d5db;
  border-radius: 6px;
  font-family: inherit;
  font-size: 14px;
  resize: vertical;
}
.nl-actions {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.count {
  color: #9ca3af;
  font-size: 12px;
}
.nl-apply {
  padding: 6px 12px;
  border: none;
  border-radius: 6px;
  background: #4f46e5;
  color: #fff;
  font-size: 13px;
  cursor: pointer;
}
.nl-apply:disabled {
  background: #c7d2fe;
  cursor: default;
}
.nl-message {
  margin: 0;
  font-size: 13px;
}
.nl-message.ok {
  color: #166534;
}
.nl-message.error {
  color: #dc2626;
}
.selects {
  display: flex;
  gap: 8px;
}
select {
  flex: 1;
  min-width: 0;
  padding: 8px;
  border: 1px solid #d1d5db;
  border-radius: 6px;
  background: #fff;
  font-size: 14px;
}
select:disabled {
  background: #f3f4f6;
  color: #9ca3af;
}
.error {
  margin: 0;
  color: #dc2626;
  font-size: 13px;
}
.submit {
  padding: 10px;
  border: none;
  border-radius: 8px;
  background: #4f46e5;
  color: #fff;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
}
.submit:disabled {
  background: #c7d2fe;
  cursor: default;
}
</style>