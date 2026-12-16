<script setup>
import { ref } from 'vue'
import { useRoute } from 'vue-router'

import { useAuthStore } from '@/stores/auth'
import { useSavedLocationsStore } from '@/stores/savedLocations'
import { useToastStore } from '@/stores/toast'

// 지금 핀 위치를 이름을 붙여 저장한다.
// 이름은 사용자가 직접 입력한다. 카카오 장소명을 자동으로 채우지 않는다.
const props = defineProps({
  point: { type: Object, default: null }, // { lat, lng } 사용자가 지도에서 찍은 핀
})

const route = useRoute()
const auth = useAuthStore()
const saved = useSavedLocationsStore()
const toast = useToastStore()

const alias = ref('')
const saving = ref(false) // 저장 중에는 버튼을 막아 두 번 저장되지 않게

async function submit() {
  const name = alias.value.trim()
  if (!name || !props.point || saving.value) return
  saving.value = true
  try {
    await saved.save({ alias: name, lat: props.point.lat, lng: props.point.lng })
    toast.show(`'${name}' 위치를 저장했어요`, 'success')
    alias.value = ''
  } catch (e) {
    toast.show(e.message, 'error') // 예: 같은 이름으로 저장한 위치가 있어요
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <form v-if="auth.isLoggedIn" class="save-form" @submit.prevent="submit">
    <input v-model="alias" maxlength="50" placeholder="이름 (예: 자취방 후보 1)" />
    <button type="submit" :disabled="!alias.trim() || saving">
      {{ saving ? '저장 중...' : '위치 저장' }}
    </button>
  </form>
  <p v-else-if="auth.ready" class="login-hint">
    <RouterLink :to="{ name: 'login', query: { redirect: route.fullPath } }">로그인</RouterLink>하면
    이 위치를 저장할 수 있어요
  </p>
</template>

<style scoped>
.save-form {
  display: flex;
  gap: 6px;
  margin-top: 12px;
}
input {
  flex: 1;
  min-width: 0;
  padding: 8px;
  border: 1px solid #d1d5db;
  border-radius: 6px;
}
button {
  padding: 8px 12px;
  border: 1px solid #d1d5db;
  border-radius: 6px;
  background: #fff;
  cursor: pointer;
}
button:disabled {
  color: #9ca3af;
  cursor: default;
}
.login-hint {
  margin-top: 12px;
  font-size: 13px;
  color: #6b7280;
}
</style>