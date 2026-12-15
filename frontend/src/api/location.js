import http from './http'

// 위치 분석. TMAP 도보 거리를 여러 번 부를 수 있어서 기본 10초보다 길게 기다린다.
export async function analyzeLocation({ lat, lng, weights }) {
  const { data } = await http.post('/locations/analyze', { lat, lng, weights }, { timeout: 30000 })
  return data
}