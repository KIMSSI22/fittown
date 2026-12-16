<script setup>
import { onMounted, ref, watch } from 'vue'
import { fetchSidos, fetchSigungus } from '@/api/regions'
import { DEFAULT_WEIGHTS } from '@/constants/weights'
import WeightsInput from '@/components/weights/WeightsInput.vue'

// 부모가 로딩·오류 상태를 내려주고, 추천받기를 누르면 조건을 올려보낸다
defineProps({
  loading: { type: Boolean, default: false },
  error: { type: String, default: null },
})
const emit = defineEmits(['submit'])

const sidos = ref([])
const sigungus = ref([])
const sidoCode = ref('')
const sigunguCode = ref('') // '' = 시도 전체
const weights = ref({ ...DEFAULT_WEIGHTS })
const loadError = ref(null)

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

    <WeightsInput v-model="weights" :disabled="loading" />

    <p v-if="error || loadError" class="error">{{ error || loadError }}</p>
    <button type="submit" class="submit" :disabled="!sidoCode || loading">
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