import http from './http'

/**
 * 데이터가 있는 시도 목록
 * @returns {Promise<Array<{ code: string, name: string }>>}
 */
export async function fetchSidos() {
  const { data } = await http.get('/regions/sidos')
  return data
}

/**
 * 시도 안의 시군구 목록
 * @param {string} sidoCode 예: '30'
 * @returns {Promise<Array<{ code: string, name: string }>>}
 */
export async function fetchSigungus(sidoCode) {
  const { data } = await http.get('/regions/sigungus', { params: { sidoCode } })
  return data
}

/**
 * 지역 추천 (점수 상위 5개 동)
 * @param {{
 *   sidoCode: string,
 *   sigunguCode?: string,
 *   weights?: { convenience: number, busStop: number, hospital: number, park: number, restaurant: number, safety: number }
 * }} params  weights 는 각 1(하)~3(상). 생략하면 모두 2(중)
 * @returns {Promise<Array<{
 *   rank: number, admCode: string, sidoName: string, sigunguName: string, dongName: string,
 *   score: number,
 *   facilityCounts: { convenience: number, busStop: number, hospital: number, park: number, restaurant: number, cctv: number, police: number },
 *   center: { lat: number, lng: number },
 *   boundary: { type: string, coordinates: Array }
 * }>>}
 */
export async function recommendRegions({ sidoCode, sigunguCode, weights }) {
  const { data } = await http.post('/regions/recommend', {
    sidoCode,
    sigunguCode: sigunguCode || null,
    weights,
  })
  return data.regions
}

/**
 * 시군구 안의 동 목록 (이름순)
 * @param {string} sigunguCode 예: '30200'
 * @returns {Promise<Array<{ code: string, name: string }>>}
 */
export async function fetchDongs(sigunguCode) {
  const { data } = await http.get('/regions/dongs', { params: { sigunguCode } })
  return data
}