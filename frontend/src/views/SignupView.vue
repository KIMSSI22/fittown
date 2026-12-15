<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'

import { signup } from '@/api/auth'
import { useToastStore } from '@/stores/toast'

const router = useRouter()
const toast = useToastStore()

const form = reactive({
  nickname: '',
  loginId: '',
  password: '',
  passwordConfirm: '',
  email: '',
})
const errors = reactive({ nickname: '', loginId: '', password: '', passwordConfirm: '' })
const serverError = ref('')
const loading = ref(false)

// 백엔드 SignupRequest 규칙과 맞춘 값이다.
const LOGIN_ID_RE = /^[a-zA-Z0-9_]{4,20}$/
const PASSWORD_RE = /^[\x21-\x7E]{8,50}$/ // 영문, 숫자, 특수문자만. 한글과 공백은 불가

function validate() {
  const nickname = form.nickname.trim()
  errors.nickname =
    nickname.length >= 2 && nickname.length <= 20 ? '' : '닉네임은 2~20자로 입력해 주세요'
  errors.loginId = LOGIN_ID_RE.test(form.loginId.trim())
    ? ''
    : '아이디는 영문, 숫자, _ 로 4~20자여야 합니다'
  errors.password = PASSWORD_RE.test(form.password)
    ? ''
    : '비밀번호는 영문, 숫자, 특수문자로 8~50자여야 합니다 (한글, 공백 불가)'
  errors.passwordConfirm = form.password === form.passwordConfirm ? '' : '비밀번호가 일치하지 않습니다'
  return Object.values(errors).every((message) => message === '')
}

async function onSubmit() {
  if (loading.value) return
  serverError.value = ''
  if (!validate()) return

  loading.value = true
  try {
    await signup({
      loginId: form.loginId.trim(),
      password: form.password,
      nickname: form.nickname.trim(),
      email: form.email.trim() || undefined, // 비워 두면 항목 자체를 보내지 않는다
    })
  } catch (e) {
    serverError.value = e.message ?? '회원가입에 실패했습니다'
    return
  } finally {
    loading.value = false
  }
  toast.show('가입이 완료되었습니다. 로그인해 주세요.', 'success')
  router.push({ name: 'login' })
}
</script>

<template>
  <div class="page">
    <form class="form" novalidate @submit.prevent="onSubmit">
      <h2>회원가입</h2>

      <div class="field">
        <label for="nickname"><span class="req">*</span>닉네임</label>
        <input id="nickname" v-model="form.nickname" type="text" maxlength="20" autocomplete="nickname" />
        <p v-if="errors.nickname" class="error">{{ errors.nickname }}</p>
      </div>

      <div class="field">
        <label for="loginId"><span class="req">*</span>아이디</label>
        <input
          id="loginId"
          v-model="form.loginId"
          type="text"
          maxlength="20"
          placeholder="4~20자 영문, 숫자"
          autocomplete="username"
        />
        <p v-if="errors.loginId" class="error">{{ errors.loginId }}</p>
      </div>

      <div class="field">
        <label for="password"><span class="req">*</span>비밀번호</label>
        <input
          id="password"
          v-model="form.password"
          type="password"
          maxlength="50"
          placeholder="8~50자, 영문·숫자·특수문자"
          autocomplete="new-password"
        />
        <p v-if="errors.password" class="error">{{ errors.password }}</p>
      </div>

      <div class="field">
        <label for="passwordConfirm"><span class="req">*</span>비밀번호 확인</label>
        <input
          id="passwordConfirm"
          v-model="form.passwordConfirm"
          type="password"
          maxlength="50"
          autocomplete="new-password"
        />
        <p v-if="errors.passwordConfirm" class="error">{{ errors.passwordConfirm }}</p>
      </div>

      <div class="field">
        <label for="email">이메일 (선택)</label>
        <input id="email" v-model="form.email" type="email" maxlength="255" autocomplete="email" />
      </div>

      <p v-if="serverError" class="error" role="alert">{{ serverError }}</p>

      <button type="submit" :disabled="loading">{{ loading ? '가입 중...' : '가입하기' }}</button>
    </form>
  </div>
</template>

<style scoped>
.page {
  display: flex;
  justify-content: center;
  padding: 48px 24px;
}
.form {
  width: 340px;
  display: flex;
  flex-direction: column;
  gap: 14px;
}
h2 {
  text-align: center;
  margin: 0 0 8px;
}
.field {
  display: flex;
  flex-direction: column;
  gap: 4px;
}
label {
  font-size: 14px;
}
.req {
  color: #dc2626;
  margin-right: 2px;
}
input {
  padding: 6px 8px;
  border: 1px solid #d1d5db;
  border-radius: 4px;
}
.error {
  margin: 0;
  color: #dc2626;
  font-size: 12px;
}
button {
  margin-top: 4px;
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
</style>