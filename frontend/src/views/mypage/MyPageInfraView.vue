<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { storeToRefs } from 'pinia'
import { DEFAULT_WEIGHTS, WEIGHT_ITEMS } from '@/constants/weights'
import { useWeightsStore } from '@/stores/weights'
import WeightsInput from '@/components/weights/WeightsInput.vue'

const store = useWeightsStore()
const { saved } = storeToRefs(store)

// 이 화면에서 고르는 값. 저장하기를 눌러야 서버에 저장되고, 지금 쓰는 값(지역 추천 등)에는 영향이 없다
const draft = ref({ ...DEFAULT_WEIGHTS })
const loading = ref(true)
const saving = ref(false)
const message = ref(null) // { type: 'ok' | 'error', text }

const same = (a, b) => WEIGHT_ITEMS.every(({ key }) => a[key] === b[key])
const changed = computed(() => !same(draft.value, saved.value ?? DEFAULT_WEIGHTS))
// 저장한 적이 없으면 기본값 그대로도 저장할 수 있다. 저장한 값이 있으면 바뀐 때만 저장할 수 있다
const canSave = computed(() => !saving.value && (saved.value === null || changed.value))

onMounted(async () => {
  try {
    await store.refreshSaved()
    draft.value = { ...DEFAULT_WEIGHTS, ...saved.value }
  } catch (e) {
    message.value = { type: 'error', text: e.message ?? '저장한 설정을 불러오지 못했어요.' }
  } finally {
    loading.value = false
  }
})

// 값을 다시 고르면 이전 결과 문구는 지운다
watch(draft, () => (message.value = null))

async function save() {
  saving.value = true
  message.value = null
  try {
    await store.save(draft.value)
    message.value = { type: 'ok', text: '저장했어요. 지역 추천, 위치 분석에서 불러올 수 있어요.' }
  } catch (e) {
    message.value = { type: 'error', text: e.message ?? '저장하지 못했어요.' }
  } finally {
    saving.value = false
  }
}

function resetToDefault() {
  draft.value = { ...DEFAULT_WEIGHTS }
}
</script>

<template>
  <div>
    <h3 class="heading">인프라 설정 저장</h3>
    <p class="desc">
      자주 쓰는 인프라 중요도를 저장해 두면 지역 추천, 위치 분석에서 한 번에 불러올 수 있어요.
    </p>

    <p v-if="loading" class="note">불러오는 중...</p>

    <template v-else>
      <p class="status">
        {{ saved ? '저장된 설정이 있어요. 바꾼 뒤 저장하면 덮어써요.' : '아직 저장한 설정이 없어요.' }}
      </p>

      <div class="box">
        <WeightsInput v-model="draft" :disabled="saving" />
      </div>

      <p v-if="message" class="message" :class="message.type">{{ message.text }}</p>

      <div class="buttons">
        <button type="button" class="btn" :disabled="saving" @click="resetToDefault">기본값으로</button>
        <button type="button" class="btn primary" :disabled="!canSave" @click="save">
          {{ saving ? '저장 중...' : '저장하기' }}
        </button>
      </div>
    </template>
  </div>
</template>

<style scoped>
.heading {
  margin: 0 0 16px;
  padding-bottom: 12px;
  border-bottom: 1px solid #e5e7eb;
  font-size: 16px;
  font-weight: 500;
}
.desc {
  margin: 0 0 20px;
  color: #6b7280;
  font-size: 14px;
}
.note {
  color: #9ca3af;
  font-size: 14px;
}
.status {
  margin: 0 0 12px;
  font-size: 13px;
  color: #4f46e5;
}
.box {
  max-width: 360px;
  padding: 16px;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
}
.message {
  margin: 12px 0 0;
  font-size: 13px;
}
.message.ok {
  color: #166534;
}
.message.error {
  color: #dc2626;
}
.buttons {
  display: flex;
  gap: 8px;
  max-width: 360px;
  margin-top: 16px;
}
.btn {
  flex: 1;
  padding: 10px;
  border: 1px solid #d1d5db;
  border-radius: 8px;
  background: #fff;
  color: #374151;
  font-size: 14px;
  cursor: pointer;
}
.btn.primary {
  border-color: #4f46e5;
  background: #4f46e5;
  color: #fff;
  font-weight: 600;
}
.btn:disabled {
  opacity: 0.5;
  cursor: default;
}
</style>