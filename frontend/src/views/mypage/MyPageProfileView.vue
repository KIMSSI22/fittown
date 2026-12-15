<script setup>
import { useRouter } from 'vue-router'

import { useAuthStore } from '@/stores/auth'
import { useToastStore } from '@/stores/toast'

const auth = useAuthStore()
const toast = useToastStore()
const router = useRouter()

async function onLogout() {
  try {
    await auth.logout()
  } catch {
    // 서버 요청이 실패해도 이 브라우저에서는 이미 로그아웃된 상태다
  }
  toast.show('로그아웃되었습니다')
  router.push('/')
}
</script>

<template>
  <div>
    <h3 class="heading">회원정보 수정</h3>

    <dl v-if="auth.user" class="info">
      <dt>닉네임</dt>
      <dd>{{ auth.user.nickname }}</dd>
      <dt>아이디</dt>
      <dd>{{ auth.user.loginId ?? '소셜 로그인 계정' }}</dd>
      <dt>이메일</dt>
      <dd>{{ auth.user.email ?? '-' }}</dd>
    </dl>

    <div class="actions">
      <button type="button" class="logout" @click="onLogout">로그아웃</button>
    </div>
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
.info {
  display: grid;
  grid-template-columns: 90px 1fr;
  gap: 10px 12px;
  margin: 24px 0;
  max-width: 420px;
}
dt {
  color: #6b7280;
}
dd {
  margin: 0;
}
.actions {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  margin-top: 48px;
}
.logout {
  padding: 6px 16px;
  border: 1px solid #9ca3af;
  border-radius: 4px;
  background: #fff;
  cursor: pointer;
}
</style>