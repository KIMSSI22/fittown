import axios from 'axios'

const http = axios.create({ baseURL: '/api', timeout: 10000 })

// 모든 오류를 { code, message } 형식으로 통일
http.interceptors.response.use(
  (response) => response,
  (error) => {
    const data = error.response?.data
    const normalized = {
      status: error.response?.status ?? 0,
      code: data?.code ?? 'NETWORK_ERROR',
      message: data?.message ?? '서버에 연결할 수 없습니다',
    }

    // 로그인이 필요한 경우 한 곳에서 처리 (로그인 기능을 만들 때 팝업 띄우기로)
    if (normalized.code === 'LOGIN_REQUIRED') {
      console.warn('로그인이 필요합니다')
    }

    return Promise.reject(normalized)
  },
)

export default http