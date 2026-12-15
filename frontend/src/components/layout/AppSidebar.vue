<script setup>
import { useAuthStore } from '@/stores/auth'

const tabs = [
  { to: '/', label: '지역 추천' },
  { to: '/location', label: '위치 분석' },
  { to: '/route', label: '길찾기' },
  { to: '/board', label: '게시판' },
]

const auth = useAuthStore()
</script>

<template>
  <nav class="sidebar">
    <h1 class="logo">FitTown</h1>
    <RouterLink v-for="tab in tabs" :key="tab.to" :to="tab.to" class="tab">
      {{ tab.label }}
    </RouterLink>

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
.tab.router-link-exact-active {
  background: #eef2ff;
  color: #4f46e5;
  font-weight: 600;
}
.account {
  margin-top: auto;
  display: flex;
  flex-direction: column;
  gap: 4px;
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