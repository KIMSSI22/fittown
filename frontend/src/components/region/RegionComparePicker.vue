<script setup>
import { useRoute } from 'vue-router'

import { useAuthStore } from '@/stores/auth'
import { useSavedRegionsStore } from '@/stores/savedRegions'

// 패널 아래쪽 "비교할 지역을 저장된 지역에서 선택하세요". 고른 행정동 코드는 v-model 로 주고받는다.
const codeA = defineModel('codeA', { type: String, default: null })
const codeB = defineModel('codeB', { type: String, default: null })
defineProps({
  canCompare: { type: Boolean, default: false },
  loading: { type: Boolean, default: false },
})
const emit = defineEmits(['compare'])

const auth = useAuthStore()
const saved = useSavedRegionsStore()
const route = useRoute()

const label = (item) => `${item.sigunguName} ${item.dongName}`
</script>

<template>
  <section class="compare">
    <h3>비교할 지역을 저장된 지역에서 선택하세요</h3>

    <!-- 로그인 상태와 저장 목록을 확인하기 전에는 안내가 깜빡이지 않게 숨긴다 -->
    <template v-if="auth.ready">
      <p v-if="!auth.isLoggedIn" class="hint">
        <RouterLink :to="{ name: 'login', query: { redirect: route.fullPath } }">로그인</RouterLink
        >하면 저장한 지역을 비교할 수 있어요
      </p>
      <p v-else-if="saved.loaded && saved.items.length < 2" class="hint">
        지역을 두 곳 이상 저장하면 비교할 수 있어요
      </p>
      <form v-else-if="saved.loaded" @submit.prevent="emit('compare')">
        <label>
          <span><i class="dot a" />지역 1</span>
          <select v-model="codeA" :disabled="loading">
            <option :value="null" disabled>선택</option>
            <option
              v-for="item in saved.items"
              :key="item.admCode"
              :value="item.admCode"
              :disabled="item.admCode === codeB"
            >
              {{ label(item) }}
            </option>
          </select>
        </label>
        <label>
          <span><i class="dot b" />지역 2</span>
          <select v-model="codeB" :disabled="loading">
            <option :value="null" disabled>선택</option>
            <option
              v-for="item in saved.items"
              :key="item.admCode"
              :value="item.admCode"
              :disabled="item.admCode === codeA"
            >
              {{ label(item) }}
            </option>
          </select>
        </label>
        <p class="hint">지금 설정한 인프라 중요도가 반영돼요</p>
        <button type="submit" :disabled="!canCompare || loading">
          {{ loading ? 'AI 분석 중...' : '비교' }}
        </button>
      </form>
    </template>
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
  margin: 0;
  font-size: 13px;
  color: #6b7280;
}
.hint a {
  color: #4f46e5;
  font-weight: 600;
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
  width: 58px;
}
.dot {
  display: inline-block;
  width: 8px;
  height: 8px;
  margin-right: 4px;
  border-radius: 50%;
}
.dot.a {
  background: #3b82f6;
}
.dot.b {
  background: #f97316;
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