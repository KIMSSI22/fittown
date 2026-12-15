import http from './http'

import { clearAccessToken, setAccessToken } from '@/auth/tokenStore'

// 가입, 로그인, 로그아웃은 토큰 재발급 재시도 대상이 아니다
const NO_REFRESH = { skipAuthRefresh: true }

export async function signup({ loginId, password, nickname, email }) {
  const { data } = await http.post('/auth/signup', { loginId, password, nickname, email }, NO_REFRESH)
  return data
}

export async function login(loginId, password) {
  const { data } = await http.post('/auth/login', { loginId, password }, NO_REFRESH)
  setAccessToken(data.accessToken)
  return data
}

export async function logout() {
  try {
    await http.post('/auth/logout', null, NO_REFRESH)
  } finally {
    clearAccessToken() // 서버 요청이 실패해도 이 브라우저에서는 로그아웃 상태로 만든다
  }
}

export async function fetchMe() {
  const { data } = await http.get('/users/me')
  return data
}