<script setup>
const tabs = [
  { to: '/', label: '지역 추천' },
  { to: '/location', label: '위치 분석' },
  { to: '/route', label: '길찾기' },
  { to: '/board', label: '게시판' },
]
</script>

<template>
  <nav class="sidebar">
    <h1 class="logo">FitTown</h1>
    <RouterLink v-for="tab in tabs" :key="tab.to" :to="tab.to" class="tab">
      {{ tab.label }}
    </RouterLink>
    <RouterLink to="/login" class="tab profile">로그인</RouterLink>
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
.profile {
  margin-top: auto;
}
</style>
