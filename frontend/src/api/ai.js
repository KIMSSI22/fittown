import http from './http'

/**
 * 자연어 조건 → 6개 항목 중요도 (로그인 필요)
 * @param {string} text 1~200자. 예: '아이 키우기 좋은 조용한 동네'
 * @returns {Promise<{ convenience: number, busStop: number, hospital: number, park: number, restaurant: number, safety: number }>}
 */
export async function parseConditions(text) {
  // AI 호출은 오래 걸릴 수 있어서 이 요청만 대기 시간을 길게 잡는다 (기본 10초)
  const { data } = await http.post('/ai/conditions', { text }, { timeout: 30000 })
  return data
}

/**
 * 챗봇에게 질문하기 (로그인 필요)
 * @param {string} question 1~200자. 예: '유성구에서 유치원 가까운 동네 추천해줘'
 * @returns {Promise<{
 *   message: string,
 *   regions: Array<{ admCode: string, sigunguName: string, dongName: string, reason: string }>,
 *   notice: string|null
 * }>}
 */
export async function askChat(question) {
  // 질문 해석(AI) + 동네마다 장소 검색이라 다른 요청보다 오래 걸린다
  const { data } = await http.post('/ai/chat', { question }, { timeout: 60000 })
  return data
}

/**
 * 챗봇이 추천한 동을 지도에 그릴 때 필요한 정보 (로그인 필요)
 * @param {string} admCode
 * @returns {Promise<{ admCode: string, sidoName: string, sigunguName: string, dongName: string,
 *   center: { lat: number, lng: number }, facilityCounts: object, boundary: { type: string, coordinates: Array } }>}
 */
export async function fetchChatRegion(admCode) {
  const { data } = await http.get(`/ai/chat/regions/${admCode}`)
  return data
}