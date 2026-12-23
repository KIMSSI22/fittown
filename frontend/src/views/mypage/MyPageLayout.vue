<script setup>
const menus = [
  { to: '/mypage/profile', label: '회원정보 수정' },
  { to: '/mypage/infra', label: '인프라 설정 저장' },
]
</script>

<template>
  <div class="mypage">
    <aside class="side">
      <RouterLink to="/" class="back">&lt; 메인 화면으로</RouterLink>
      <RouterLink v-for="menu in menus" :key="menu.to" :to="menu.to" class="menu">
        {{ menu.label }}
      </RouterLink>
    </aside>
    <section class="body">
      <h2 class="title">마이페이지</h2>
      <div class="content">
        <RouterView />
      </div>
    </section>
  </div>
</template>

<style scoped>
.mypage {
  display: flex;
  min-height: 100%;
}
.side {
  width: 180px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 24px 12px;
  border-right: 1px solid #e5e7eb;
}
.back {
  margin-bottom: 16px;
  font-size: 13px;
  color: #374151;
  text-decoration: none;
}
.menu {
  padding: 10px 12px;
  border-radius: 8px;
  font-size: 14px;
  color: #374151;
  text-decoration: none;
}
.menu.router-link-active {
  background: #eef2ff;
  color: #4f46e5;
  font-weight: 600;
}
.body {
  flex: 1;
  min-width: 0;
  padding: 24px 32px;
}
.title {
  margin: 0 0 24px;
  text-align: center;
}
.content {
  max-width: 420px;
  margin: 0 auto;
}
</style>