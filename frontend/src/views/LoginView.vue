<script setup>
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'

import { useAuthStore } from '@/stores/auth'

const SAVED_ID_KEY = 'fittown.savedLoginId'

const auth = useAuthStore()
const router = useRouter()
const route = useRoute()

const loginId = ref('')
const password = ref('')
const saveId = ref(false)
const errorMessage = ref('')
const loading = ref(false)

onMounted(() => {
  try {
    const saved = localStorage.getItem(SAVED_ID_KEY)
    if (saved) {
      loginId.value = saved
      saveId.value = true
    }
  } catch {
    // 저장소를 쓸 수 없는 환경이면 무시한다
  }
})

function saveOrForgetId(id) {
  try {
    if (saveId.value) localStorage.setItem(SAVED_ID_KEY, id)
    else localStorage.removeItem(SAVED_ID_KEY)
  } catch {
    // 저장소를 쓸 수 없는 환경이면 무시한다
  }
}

// 로그인 후 돌아갈 주소. 사이트 안의 경로만 허용한다.
function nextPath() {
  const redirect = route.query.redirect
  return typeof redirect === 'string' && redirect.startsWith('/') && !redirect.startsWith('//')
    ? redirect
    : '/'
}

async function onSubmit() {
  if (loading.value) return
  errorMessage.value = ''
  loading.value = true
  const id = loginId.value.trim()
  try {
    await auth.login(id, password.value)
    saveOrForgetId(id)
    router.push(nextPath())
  } catch (e) {
    errorMessage.value = e.message ?? '로그인에 실패했습니다'
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="page">
    <form class="form" @submit.prevent="onSubmit">
      <h2>로그인</h2>

      <label class="row">
        <span class="label">ID</span>
        <input v-model="loginId" type="text" autocomplete="username" maxlength="50" required />
      </label>
      <label class="row">
        <span class="label">PW</span>
        <input v-model="password" type="password" autocomplete="current-password" required />
      </label>
      <label class="save"><input v-model="saveId" type="checkbox" /> 아이디 저장</label>

      <p v-if="errorMessage" class="error" role="alert">{{ errorMessage }}</p>

      <button type="submit" :disabled="loading">{{ loading ? '로그인 중...' : '로그인' }}</button>
      <RouterLink to="/signup" class="link">회원가입하기</RouterLink>
    </form>
  </div>
</template>

<style scoped>
.page {
  display: flex;
  justify-content: center;
  padding: 64px 24px;
}
.form {
  width: 320px;
  display: flex;
  flex-direction: column;
  gap: 12px;
}
h2 {
  text-align: center;
  margin: 0 0 12px;
}
.row {
  display: flex;
  align-items: center;
  gap: 8px;
}
.label {
  width: 28px;
  font-size: 14px;
}
.row input[type='text'],
.row input[type='password'] {
  flex: 1;
  padding: 6px 8px;
  border: 1px solid #d1d5db;
  border-radius: 4px;
}
.save {
  font-size: 13px;
  color: #374151;
}
.error {
  margin: 0;
  color: #dc2626;
  font-size: 13px;
}
button {
  padding: 8px;
  border: 0;
  border-radius: 6px;
  background: #4f46e5;
  color: #fff;
  cursor: pointer;
}
button:disabled {
  opacity: 0.6;
  cursor: default;
}
.link {
  text-align: center;
  font-size: 13px;
  color: #4f46e5;
}
</style>