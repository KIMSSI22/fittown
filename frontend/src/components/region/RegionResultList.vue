<script setup>
import { useRoute } from 'vue-router'

import { useAuthStore } from '@/stores/auth'
import { useSavedRegionsStore } from '@/stores/savedRegions'

defineProps({
  results: { type: Array, required: true },
  selectedAdmCode: { type: String, default: null },
  pendingAdmCode: { type: String, default: null }, // 저장·해제 요청 중인 동
})
const emit = defineEmits(['select', 'back', 'toggleSave'])

const route = useRoute()
const auth = useAuthStore()
const saved = useSavedRegionsStore()

// '대전광역시' → '대전' (정의서의 "1. 대전 유성구 탄방동" 표기)
function shortSido(name) {
  return name.replace(/(특별자치시|특별자치도|특별시|광역시)$/, '')
}
</script>

<template>
  <section class="result">
    <button type="button" class="back" @click="emit('back')">‹ 조건 설정으로</button>
    <h2 class="title">설정한 조건에 맞는 추천 리스트</h2>

    <p v-if="results.length === 0" class="empty">조건에 맞는 지역이 없어요</p>
    <ol v-else class="list">
      <li v-for="r in results" :key="r.admCode">
        <button
          type="button"
          class="item"
          :class="{ on: r.admCode === selectedAdmCode }"
          @click="emit('select', r.admCode)"
        >
          <span class="name">{{ r.rank }}. {{ shortSido(r.sidoName) }} {{ r.sigunguName }} {{ r.dongName }}</span>
          <span class="score">{{ r.score }}점</span>
        </button>
        <button
          v-if="auth.isLoggedIn"
          type="button"
          class="save"
          :class="{ saved: saved.isSaved(r.admCode) }"
          :disabled="pendingAdmCode !== null"
          :title="saved.isSaved(r.admCode) ? '눌러서 저장 해제' : '이 지역 저장'"
          @click="emit('toggleSave', r)"
        >
          {{ pendingAdmCode === r.admCode ? '...' : saved.isSaved(r.admCode) ? '저장됨' : '저장' }}
        </button>
      </li>
    </ol>

    <p v-if="auth.ready && !auth.isLoggedIn" class="login-hint">
      <RouterLink :to="{ name: 'login', query: { redirect: route.fullPath } }">로그인</RouterLink>하면
      지역을 저장할 수 있어요
    </p>
  </section>
</template>

<style scoped>
.back {
  padding: 0;
  border: none;
  background: none;
  color: #6b7280;
  font-size: 13px;
  cursor: pointer;
}
.title {
  margin: 8px 0 16px;
  font-size: 16px;
}
.empty {
  color: #6b7280;
  font-size: 14px;
}
.list {
  display: flex;
  flex-direction: column;
  gap: 8px;
  margin: 0;
  padding: 0;
  list-style: none;
}
li {
  display: flex;
  gap: 6px;
}
.item {
  flex: 1;
  min-width: 0;
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 10px 12px;
  border: 1px solid transparent;
  border-radius: 6px;
  background: #e5e7eb;
  font-size: 14px;
  text-align: left;
  cursor: pointer;
}
.item:hover {
  background: #d1d5db;
}
.item.on {
  border-color: #ef4444;
  background: #c7d2fe;
}
.score {
  flex-shrink: 0;
  margin-left: 8px;
  color: #4f46e5;
  font-weight: 600;
}
.save {
  flex-shrink: 0;
  width: 56px;
  border: 1px solid #c7d2fe;
  border-radius: 6px;
  background: #fff;
  color: #4f46e5;
  font-size: 12px;
  cursor: pointer;
}
.save.saved {
  background: #eef2ff;
  font-weight: 600;
}
.save:disabled {
  opacity: 0.6;
  cursor: default;
}
.login-hint {
  margin-top: 16px;
  font-size: 13px;
  color: #6b7280;
}
.login-hint a {
  color: #4f46e5;
  font-weight: 600;
}
</style>