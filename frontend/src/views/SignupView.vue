<script setup>
import { reactive, ref, watch } from 'vue'
import { useRouter } from 'vue-router'

import { checkLoginId, checkNickname, signup } from '@/api/auth'
import { useDuplicateCheck } from '@/composables/useDuplicateCheck'
import { useToastStore } from '@/stores/toast'
import {
  LOGIN_ID_MESSAGE,
  LOGIN_ID_RE,
  NICKNAME_MESSAGE,
  PASSWORD_MESSAGE,
  PASSWORD_PLACEHOLDER,
  PASSWORD_RE,
  isValidNickname,
} from '@/utils/authRules'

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

const nicknameCheck = useDuplicateCheck(checkNickname, {
  available: '사용할 수 있는 닉네임이에요',
  taken: '이미 사용 중인 닉네임이에요',
  required: '닉네임 중복 확인을 해 주세요',
})
const loginIdCheck = useDuplicateCheck(checkLoginId, {
  available: '사용할 수 있는 아이디예요',
  taken: '이미 사용 중인 아이디예요',
  required: '아이디 중복 확인을 해 주세요',
})

// 확인한 뒤 값을 바꾸면 다시 확인해야 한다
watch(
  () => form.nickname,
  () => nicknameCheck.reset(),
)
watch(
  () => form.loginId,
  () => loginIdCheck.reset(),
)

function nicknameFormatError() {
  return isValidNickname(form.nickname) ? '' : NICKNAME_MESSAGE
}

function loginIdFormatError() {
  return LOGIN_ID_RE.test(form.loginId.trim()) ? '' : LOGIN_ID_MESSAGE
}

// [중복 확인]은 형식이 맞을 때만 서버에 묻는다
function onCheckNickname() {
  errors.nickname = nicknameFormatError()
  if (!errors.nickname) nicknameCheck.check(form.nickname.trim())
}

function onCheckLoginId() {
  errors.loginId = loginIdFormatError()
  if (!errors.loginId) loginIdCheck.check(form.loginId.trim())
}

function validate() {
  errors.nickname = nicknameFormatError() || nicknameCheck.submitError(form.nickname.trim())
  errors.loginId = loginIdFormatError() || loginIdCheck.submitError(form.loginId.trim())
  errors.password = PASSWORD_RE.test(form.password) ? '' : PASSWORD_MESSAGE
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
    // 확인한 뒤 다른 사람이 먼저 가입한 경우에도 서버가 409로 막아 준다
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
        <div class="row">
          <input
            id="nickname"
            v-model="form.nickname"
            type="text"
            maxlength="20"
            autocomplete="nickname"
          />
          <button
            type="button"
            class="dup-check"
            :disabled="nicknameCheck.checking || nicknameCheck.isChecked(form.nickname.trim())"
            @click="onCheckNickname"
          >
            중복 확인
          </button>
        </div>
        <p v-if="errors.nickname" class="error">{{ errors.nickname }}</p>
        <p v-else-if="nicknameCheck.result" :class="nicknameCheck.result">
          {{ nicknameCheck.message }}
        </p>
      </div>

      <div class="field">
        <label for="loginId"><span class="req">*</span>아이디</label>
        <div class="row">
          <input
            id="loginId"
            v-model="form.loginId"
            type="text"
            maxlength="20"
            placeholder="4~20자 영문, 숫자, _"
            autocomplete="username"
          />
          <button
            type="button"
            class="dup-check"
            :disabled="loginIdCheck.checking || loginIdCheck.isChecked(form.loginId.trim())"
            @click="onCheckLoginId"
          >
            중복 확인
          </button>
        </div>
        <p v-if="errors.loginId" class="error">{{ errors.loginId }}</p>
        <p v-else-if="loginIdCheck.result" :class="loginIdCheck.result">
          {{ loginIdCheck.message }}
        </p>
      </div>

      <div class="field">
        <label for="password"><span class="req">*</span>비밀번호</label>
        <input
          id="password"
          v-model="form.password"
          type="password"
          maxlength="50"
          :placeholder="PASSWORD_PLACEHOLDER"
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
.row {
  display: flex;
  gap: 6px;
}
.row input {
  flex: 1;
  min-width: 0;
}
.error,
.taken,
.available {
  margin: 0;
  font-size: 12px;
}
.error,
.taken {
  color: #dc2626;
}
.available {
  color: #16a34a;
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
.dup-check {
  margin-top: 0;
  padding: 6px 10px;
  border: 1px solid #d1d5db;
  background: #fff;
  color: #374151;
  font-size: 13px;
  white-space: nowrap;
}
</style>