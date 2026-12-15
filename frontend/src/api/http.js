import axios from 'axios'

import { clearAccessToken, getAccessToken, setAccessToken } from '@/auth/tokenStore'

const http = axios.create({ baseURL: '/api', timeout: 10000 })

// 재발급 전용 클라이언트. 인터셉터가 없어서 재발급이 실패해도 다시 재발급을 시도하는 무한 루프가 생기지 않는다.
const refreshClient = axios.create({ baseURL: '/api', timeout: 10000 })

let refreshPromise = null
let authFailureHandler = () => console.warn('로그인이 필요합니다')

// 재발급까지 실패했을 때 호출할 함수를 등록한다. (로그인 화면으로 보내기 등. 인증 스토어에서 등록)
export function setAuthFailureHandler(handler) {
  authFailureHandler = handler
}

// 진행 중인 재발급 요청 하나를 모두가 공유한다.
// Refresh 토큰은 한 번 쓰면 폐기되므로, 동시에 두 번 보내면 한쪽이 실패해 로그아웃된다.
export function refreshAccessToken() {
  if (!refreshPromise) {
    refreshPromise = refreshClient
      .post('/auth/refresh')
      .then((res) => {
        setAccessToken(res.data.accessToken)
        return res.data.accessToken
      })
      .catch((error) => {
        clearAccessToken()
        throw error
      })
      .finally(() => {
        refreshPromise = null
      })
  }
  return refreshPromise
}

// 모든 오류를 { status, code, message } 형식으로 통일
function normalize(error) {
  const data = error.response?.data
  return {
    status: error.response?.status ?? 0,
    code: data?.code ?? 'NETWORK_ERROR',
    message: data?.message ?? '서버에 연결할 수 없습니다',
  }
}

http.interceptors.request.use((config) => {
  const token = getAccessToken()
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

http.interceptors.response.use(
  (response) => response,
  async (error) => {
    const normalized = normalize(error)
    const config = error.config

    // 토큰이 만료되었거나 없을 때: 재발급 후 원래 요청을 한 번만 다시 보낸다.
    // 로그인, 재발급, 로그아웃 요청은 skipAuthRefresh 로 제외한다.
    const canRetry =
      normalized.status === 401 &&
      normalized.code === 'LOGIN_REQUIRED' &&
      config &&
      !config._retry &&
      !config.skipAuthRefresh

    if (canRetry) {
      config._retry = true
      try {
        await refreshAccessToken() // 새 토큰은 저장소에 들어가고, 재시도할 때 요청 인터셉터가 붙여 준다
      } catch {
        authFailureHandler()
        return Promise.reject(normalized) // 원래 요청의 오류(LOGIN_REQUIRED)를 그대로 전달
      }
      return http(config)
    }

    return Promise.reject(normalized)
  },
)

export default http