<script setup>
import { onMounted, watch } from 'vue'

import { useAuthStore } from '@/stores/auth'
import { useSavedLocationsStore } from '@/stores/savedLocations'
import { useToastStore } from '@/stores/toast'

// 패널 아래쪽 "비교할 위치를 저장된 위치에서 선택하세요". 고른 id 는 v-model 로 주고받는다.
const idA = defineModel('idA', { type: Number, default: null })
const idB = defineModel('idB', { type: Number, default: null })
defineProps({
  canCompare: { type: Boolean, default: false },
  loading: { type: Boolean, default: false },
})
const emit = defineEmits(['compare'])

const auth = useAuthStore()
const saved = useSavedLocationsStore()
const toast = useToastStore()

async function loadSaved() {
  if (!auth.isLoggedIn) return
  try {
    await saved.load()
  } catch (e) {
    toast.show(e.message, 'error')
  }
}

onMounted(loadSaved)
watch(() => auth.isLoggedIn, loadSaved) // 새로고침 직후 로그인 확인이 늦게 끝나는 경우
</script>

<template>
  <section class="compare">
    <h3>비교할 위치를 저장된 위치에서 선택하세요</h3>

    <p v-if="!auth.isLoggedIn" class="hint">로그인하면 저장한 위치를 비교할 수 있어요</p>
    <p v-else-if="saved.items.length < 2" class="hint">
      위치를 두 곳 이상 저장하면 비교할 수 있어요
    </p>

    <form v-else @submit.prevent="emit('compare')">
      <label>
        <span>위치 1</span>
        <select v-model="idA" :disabled="loading">
          <option :value="null" disabled>선택</option>
          <option
            v-for="item in saved.items"
            :key="item.id"
            :value="item.id"
            :disabled="item.id === idB"
          >
            {{ item.alias }}
          </option>
        </select>
      </label>
      <label>
        <span>위치 2</span>
        <select v-model="idB" :disabled="loading">
          <option :value="null" disabled>선택</option>
          <option
            v-for="item in saved.items"
            :key="item.id"
            :value="item.id"
            :disabled="item.id === idA"
          >
            {{ item.alias }}
          </option>
        </select>
      </label>
      <button type="submit" :disabled="!canCompare || loading">
        {{ loading ? 'AI 분석 중...' : '비교' }}
      </button>
    </form>
  </section>
</template>

<style scoped>
.compare {
  margin-top: 16px;
  padding-top: 12px;
  border-top: 1px solid #e5e7eb;
}
h3 {
  margin: 0 0 8px;
  font-size: 15px;
}
.hint {
  font-size: 13px;
  color: #6b7280;
}
form {
  display: flex;
  flex-direction: column;
  gap: 6px;
}
label {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
}
label span {
  flex: none;
  width: 42px;
}
select {
  flex: 1;
  min-width: 0;
  padding: 6px;
  border: 1px solid #d1d5db;
  border-radius: 6px;
}
button {
  align-self: flex-end;
  padding: 6px 16px;
  border: 1px solid #d1d5db;
  border-radius: 6px;
  background: #fff;
  cursor: pointer;
}
button:disabled {
  color: #9ca3af;
  cursor: default;
}
</style>