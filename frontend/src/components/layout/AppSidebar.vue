<script setup>
import { useRoute } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { usePanelStore } from '@/stores/panel'

// hasPanel: 왼쪽 패널(MapPageLayout)이 있는 탭
const tabs = [
  { to: '/', label: '지역 추천', hasPanel: true },
  { to: '/location', label: '위치 분석', hasPanel: true },
  { to: '/route', label: '길찾기', hasPanel: true },
  { to: '/board', label: '게시판' },
]

const auth = useAuthStore()
const panel = usePanelStore()
const route = useRoute()

// 지금 보고 있는 탭을 한 번 더 누르면 패널을 접거나 편다. 다른 탭으로 갈 때는 상태를 그대로 둔다.
function onTabClick(tab) {
  if (tab.hasPanel && route.path === tab.to) panel.toggle()
}
</script>

<template>
  <nav class="sidebar">
    <h1 class="logo">FitTown</h1>
    <RouterLink v-for="tab in tabs" :key="tab.to" :to="tab.to" class="tab" @click="onTabClick(tab)">
      {{ tab.label }}
    </RouterLink>
    <RouterLink to="/sources" class="tab sources">데이터 출처</RouterLink>
    <div class="account">
      <template v-if="auth.ready">
        <template v-if="auth.isLoggedIn">
          <span class="nickname" :title="auth.user.nickname">{{ auth.user.nickname }}</span>
          <RouterLink to="/mypage" class="tab">마이페이지</RouterLink>
        </template>
        <RouterLink v-else to="/login" class="tab">로그인</RouterLink>
      </template>
    </div>
  </nav>
</template>

<style scoped>
.sidebar {
  width: 88px;
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 12px 8px;
  border-right: 1px solid #e5e7eb;
}
.logo {
  font-size: 14px;
  text-align: center;
  margin-bottom: 12px;
}
.tab {
  padding: 10px 4px;
  border-radius: 8px;
  text-align: center;
  font-size: 13px;
  color: #374151;
  text-decoration: none;
}
.tab.router-link-active {
  background: #eef2ff;
  color: #4f46e5;
  font-weight: 600;
}
.sources {
  margin-top: auto;
  font-size: 11px;
  color: #6b7280;
}
.account {
  display: flex;
  flex-direction: column;
  gap: 4px;
  margin-top: 12px;
  padding-top: 12px;
  border-top: 1px solid #e5e7eb;
}
.nickname {
  padding: 0 4px;
  font-size: 12px;
  text-align: center;
  color: #6b7280;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
</style>