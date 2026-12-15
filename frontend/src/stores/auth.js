import { computed, ref } from 'vue'
import { defineStore } from 'pinia'

import * as authApi from '@/api/auth'
import { refreshAccessToken } from '@/api/http'
import * as usersApi from '@/api/users'

export const useAuthStore = defineStore('auth', () => {
  const user = ref(null) // /users/me 응답. 로그아웃 상태면 null
  const ready = ref(false) // 앱 시작 시 로그인 복원 시도가 끝났는지
  const isLoggedIn = computed(() => user.value !== null)

  let initPromise = null

  // 앱 시작 시 한 번: Refresh 쿠키로 로그인 상태를 복원한다.
  // 쿠키가 없거나 만료되었으면 조용히 로그아웃 상태로 둔다.
  function init() {
    if (!initPromise) {
      initPromise = (async () => {
        try {
          await refreshAccessToken()
          user.value = await authApi.fetchMe()
        } catch {
          user.value = null
        } finally {
          ready.value = true
        }
      })()
    }
    return initPromise
  }

  async function login(loginId, password) {
    await authApi.login(loginId, password)
    user.value = await authApi.fetchMe()
  }

  async function logout() {
    try {
      await authApi.logout()
    } finally {
      user.value = null
    }
  }

  async function updateProfile(payload) {
    user.value = await usersApi.updateMe(payload) // 서버가 돌려준 최신 정보로 교체
  }

  // 재발급까지 실패했을 때 http.js 가 호출한다.
  function clear() {
    user.value = null
  }

  return { user, ready, isLoggedIn, init, login, logout, updateProfile, clear }
})