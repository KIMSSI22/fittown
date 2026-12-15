<script setup>
import { nextTick, onMounted, ref } from 'vue'

import { useAuthStore } from '@/stores/auth'

const emit = defineEmits(['close', 'done'])
const auth = useAuthStore()

const password = ref('')
const errorMessage = ref('')
const loading = ref(false)
const passwordInput = ref(null)

onMounted(async () => {
  await nextTick()
  passwordInput.value?.focus()
})

function close() {
  if (!loading.value) emit('close') // 요청 중에는 닫지 않는다
}

async function onSubmit() {
  if (loading.value) return
  if (!password.value) {
    errorMessage.value = '현재 비밀번호를 입력해 주세요'
    return
  }
  errorMessage.value = ''
  loading.value = true
  try {
    await auth.withdraw(password.value)
  } catch (e) {
    errorMessage.value = e.message ?? '탈퇴에 실패했습니다'
    return
  } finally {
    loading.value = false
  }
  emit('done')
}
</script>

<template>
  <Teleport to="body">
    <div class="backdrop" @click.self="close" @keydown.esc="close">
      <div class="dialog" role="dialog" aria-modal="true" aria-labelledby="withdraw-title">
        <h3 id="withdraw-title">회원 탈퇴</h3>

        <ul class="warn">
          <li>저장한 지역, 위치, 가중치 설정이 모두 삭제되며 복구할 수 없습니다.</li>
          <li>작성한 게시글과 댓글은 삭제되지 않고 "탈퇴한 사용자"로 표시됩니다.</li>
          <li>탈퇴한 아이디로는 다시 가입할 수 없습니다.</li>
        </ul>

        <form @submit.prevent="onSubmit">
          <label for="withdraw-password">탈퇴하려면 현재 비밀번호를 입력해 주세요</label>
          <input
            id="withdraw-password"
            ref="passwordInput"
            v-model="password"
            type="password"
            maxlength="50"
            autocomplete="current-password"
            :disabled="loading"
          />
          <p v-if="errorMessage" class="error" role="alert">{{ errorMessage }}</p>

          <div class="actions">
            <button type="button" class="cancel" :disabled="loading" @click="close">취소</button>
            <button type="submit" class="danger" :disabled="loading">
              {{ loading ? '처리 중...' : '탈퇴하기' }}
            </button>
          </div>
        </form>
      </div>
    </div>
  </Teleport>
</template>

<style scoped>
.backdrop {
  position: fixed;
  inset: 0;
  z-index: 900; /* 알림(1000)보다 아래 */
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgb(0 0 0 / 0.4);
}
.dialog {
  width: 380px;
  max-width: calc(100vw - 32px);
  padding: 24px;
  border-radius: 10px;
  background: #fff;
}
h3 {
  margin: 0 0 12px;
}
.warn {
  margin: 0 0 16px;
  padding-left: 18px;
  color: #374151;
  font-size: 13px;
  line-height: 1.6;
}
label {
  display: block;
  margin-bottom: 6px;
  font-size: 13px;
}
input {
  box-sizing: border-box;
  width: 100%;
  padding: 6px 8px;
  border: 1px solid #d1d5db;
  border-radius: 4px;
}
.error {
  margin: 6px 0 0;
  color: #dc2626;
  font-size: 12px;
}
.actions {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  margin-top: 20px;
}
.cancel,
.danger {
  padding: 6px 16px;
  border-radius: 4px;
  cursor: pointer;
}
.cancel {
  border: 1px solid #9ca3af;
  background: #fff;
}
.danger {
  border: 0;
  background: #dc2626;
  color: #fff;
}
button:disabled {
  opacity: 0.6;
  cursor: default;
}
</style>