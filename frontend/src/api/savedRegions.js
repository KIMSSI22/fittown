import http from './http'

// 내 저장 지역 (로그인 필요). 저장 가능한 최대 개수는 10개.

/**
 * 내 저장 지역 목록 (최근 저장 순)
 * @returns {Promise<Array<{
 *   admCode: string, sidoName: string, sigunguName: string, dongName: string,
 *   center: { lat: number, lng: number },
 *   facilityCounts: { convenience: number, busStop: number, hospital: number, park: number, restaurant: number, cctv: number, police: number },
 *   boundary: { type: string, coordinates: Array }
 * }>>}
 */
export async function fetchSavedRegions() {
  const { data } = await http.get('/saved-regions')
  return data
}

// 저장. 이미 저장했으면 409(DUPLICATE), 10개가 차 있으면 400(INVALID_INPUT)
export async function createSavedRegion(admCode) {
  await http.post('/saved-regions', { admCode })
}

// 저장 해제. 저장돼 있지 않아도 성공(204)
export async function deleteSavedRegion(admCode) {
  await http.delete(`/saved-regions/${admCode}`)
}

// 저장된 지역 두 곳 비교 (AI 설명 포함, 로그인 필요).
// AI 응답을 기다려야 해서 대기 시간을 길게 잡는다 (기본 10초)
export async function compareSavedRegions({ admCodeA, admCodeB, weights }) {
  const { data } = await http.post(
    '/saved-regions/compare',
    { admCodeA, admCodeB, weights },
    { timeout: 60000 },
  )
  return data
}