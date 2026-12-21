<script setup>
import { reactive, ref, watch } from 'vue'
import { useRouter } from 'vue-router'

import { checkNickname } from '@/api/auth'
import WithdrawModal from '@/components/mypage/WithdrawModal.vue'
import { useDuplicateCheck } from '@/composables/useDuplicateCheck'
import { useAuthStore } from '@/stores/auth'
import { useToastStore } from '@/stores/toast'
import {
  NICKNAME_MESSAGE,
  PASSWORD_MESSAGE,
  PASSWORD_PLACEHOLDER,
  PASSWORD_RE,
  isValidNickname,
} from '@/utils/authRules'

const auth = useAuthStore()
const toast = useToastStore()
const router = useRouter()

// 마이페이지는 로그인한 사용자만 열 수 있어서(라우터 가드) auth.user 가 항상 있다.
const form = reactive({
  nickname: auth.user.nickname,
  email: auth.user.email ?? '',
  currentPassword: '',
  changePassword: false,
  newPassword: '',
  newPasswordConfirm: '',
})
const errors = reactive({ nickname: '', currentPassword: '', newPassword: '', newPasswordConfirm: '' })
const serverError = ref('')
const loading = ref(false)
const showWithdraw = ref(false)

const nicknameCheck = useDuplicateCheck(checkNickname, {
  available: '사용할 수 있는 닉네임이에요',
  taken: '이미 사용 중인 닉네임이에요',
  required: '닉네임 중복 확인을 해 주세요',
})
watch(
  () => form.nickname,
  () => nicknameCheck.reset(),
)

// 지금 내 닉네임 그대로면 중복 확인이 필요 없다
function isMyNickname() {
  return form.nickname.trim() === auth.user.nickname
}

function nicknameFormatError() {
  return isValidNickname(form.nickname) ? '' : NICKNAME_MESSAGE
}

function onCheckNickname() {
  errors.nickname = nicknameFormatError()
  if (!errors.nickname) nicknameCheck.check(form.nickname.trim())
}

function validate() {
  errors.nickname =
    nicknameFormatError() || (isMyNickname() ? '' : nicknameCheck.submitError(form.nickname.trim()))
  errors.currentPassword = form.currentPassword ? '' : '현재 비밀번호를 입력해 주세요'

  if (form.changePassword) {
    errors.newPassword = PASSWORD_RE.test(form.newPassword) ? '' : PASSWORD_MESSAGE
    errors.newPasswordConfirm =
      form.newPassword === form.newPasswordConfirm ? '' : '비밀번호가 일치하지 않습니다'
  } else {
    errors.newPassword = ''
    errors.newPasswordConfirm = ''
  }
  return Object.values(errors).every((message) => message === '')
}

async function onSubmit() {
  if (loading.value) return
  serverError.value = ''
  if (!validate()) return

  loading.value = true
  try {
    await auth.updateProfile({
      currentPassword: form.currentPassword,
      nickname: form.nickname.trim(),
      email: form.email.trim(), // 비우면 이메일이 지워진다
      newPassword: form.changePassword ? form.newPassword : undefined,
    })
  } catch (e) {
    serverError.value = e.message ?? '저장에 실패했습니다'
    return
  } finally {
    loading.value = false
  }

  toast.show('회원정보가 저장되었습니다', 'success')
  // 서버가 돌려준 값으로 칸을 맞추고, 비밀번호 칸은 비운다
  form.nickname = auth.user.nickname
  form.email = auth.user.email ?? ''
  form.currentPassword = ''
  form.changePassword = false
  form.newPassword = ''
  form.newPasswordConfirm = ''
}

async function onLogout() {
  try {
    await auth.logout()
  } catch {
    // 서버 요청이 실패해도 이 브라우저에서는 이미 로그아웃된 상태다
  }
  toast.show('로그아웃되었습니다')
  router.push('/')
}

async function onWithdrawDone() {
  showWithdraw.value = false
  toast.show('탈퇴가 완료되었습니다. 이용해 주셔서 감사합니다.')
  try {
    await router.push('/')
  } finally {
    auth.clear() // 마이페이지가 닫힌 뒤에 로그인 상태를 지운다
  }
}
</script>

<template>
  <div v-if="auth.user">
    <h3 class="heading">회원정보 수정</h3>

    <p v-if="!auth.user.hasPassword" class="notice">
      소셜 로그인 계정은 아직 회원정보를 수정하거나 탈퇴할 수 없습니다.
    </p>

    <form class="form" novalidate @submit.prevent="onSubmit">
      <fieldset :disabled="!auth.user.hasPassword || loading">
        <div class="field">
          <label for="nickname"><span class="req">*</span>닉네임</label>
          <div class="row">
            <input id="nickname" v-model="form.nickname" type="text" maxlength="20" />
            <button
              type="button"
              class="dup-check"
              :disabled="
                nicknameCheck.checking ||
                isMyNickname() ||
                nicknameCheck.isChecked(form.nickname.trim())
              "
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
          <input id="loginId" :value="auth.user.loginId ?? '소셜 로그인 계정'" type="text" readonly />
        </div>

        <div class="field">
          <label for="email">이메일</label>
          <input id="email" v-model="form.email" type="email" maxlength="255" />
        </div>

        <div class="field">
          <label for="currentPassword"><span class="req">*</span>현재 비밀번호</label>
          <input
            id="currentPassword"
            v-model="form.currentPassword"
            type="password"
            maxlength="50"
            autocomplete="current-password"
          />
          <p v-if="errors.currentPassword" class="error">{{ errors.currentPassword }}</p>
        </div>

        <label class="check">
          <input v-model="form.changePassword" type="checkbox" /> 비밀번호 변경
        </label>

        <template v-if="form.changePassword">
          <div class="field">
            <label for="newPassword"><span class="req">*</span>새 비밀번호</label>
            <input
              id="newPassword"
              v-model="form.newPassword"
              type="password"
              maxlength="50"
              :placeholder="PASSWORD_PLACEHOLDER"
              autocomplete="new-password"
            />
            <p v-if="errors.newPassword" class="error">{{ errors.newPassword }}</p>
          </div>
          <div class="field">
            <label for="newPasswordConfirm"><span class="req">*</span>새 비밀번호 확인</label>
            <input
              id="newPasswordConfirm"
              v-model="form.newPasswordConfirm"
              type="password"
              maxlength="50"
              autocomplete="new-password"
            />
            <p v-if="errors.newPasswordConfirm" class="error">{{ errors.newPasswordConfirm }}</p>
          </div>
        </template>
      </fieldset>

      <p v-if="serverError" class="error" role="alert">{{ serverError }}</p>

      <div class="actions">
        <button
          type="button"
          class="withdraw"
          :disabled="!auth.user.hasPassword"
          @click="showWithdraw = true"
        >
          회원탈퇴
        </button>
        <button type="button" class="logout" @click="onLogout">로그아웃</button>
        <button type="submit" class="save" :disabled="!auth.user.hasPassword || loading">
          {{ loading ? '저장 중...' : '저장' }}
        </button>
      </div>
    </form>

    <WithdrawModal v-if="showWithdraw" @close="showWithdraw = false" @done="onWithdrawDone" />
  </div>
</template>

<style scoped>
.heading {
  margin: 0 0 24px;
  padding-bottom: 12px;
  border-bottom: 1px solid #e5e7eb;
  font-size: 16px;
  font-weight: 500;
}
.notice {
  margin: 0 0 16px;
  color: #6b7280;
  font-size: 13px;
}
.form {
  max-width: 420px;
}
fieldset {
  display: flex;
  flex-direction: column;
  gap: 14px;
  margin: 0;
  padding: 0;
  border: 0;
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
input[type='text'],
input[type='email'],
input[type='password'] {
  padding: 6px 8px;
  border: 1px solid #d1d5db;
  border-radius: 4px;
}
input[readonly] {
  background: #f3f4f6;
  color: #6b7280;
}
.check {
  font-size: 13px;
  color: #374151;
}
.row {
  display: flex;
  gap: 6px;
}
.row input {
  flex: 1;
  min-width: 0;
}
.dup-check {
  padding: 6px 10px;
  border: 1px solid #d1d5db;
  border-radius: 4px;
  background: #fff;
  color: #374151;
  font-size: 13px;
  white-space: nowrap;
  cursor: pointer;
}
.dup-check:disabled {
  opacity: 0.6;
  cursor: default;
}
.error,
.taken,
.available {
  margin: 4px 0 0;
  font-size: 12px;
}
.error,
.taken {
  color: #dc2626;
}
.available {
  color: #16a34a;
}
.actions {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 12px;
  margin-top: 32px;
}
.withdraw,
.logout,
.save {
  padding: 6px 16px;
  border-radius: 4px;
  cursor: pointer;
}
.withdraw {
  margin-right: auto;
  padding-left: 0;
  border: 0;
  background: none;
  color: #dc2626;
}
.logout {
  border: 1px solid #9ca3af;
  background: #fff;
}
.save {
  border: 0;
  background: #4f46e5;
  color: #fff;
}
.withdraw:disabled,
.save:disabled {
  opacity: 0.6;
  cursor: default;
}
</style>