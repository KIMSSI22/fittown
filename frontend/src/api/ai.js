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