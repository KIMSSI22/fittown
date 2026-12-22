import http from './http'

// 도보 길찾기. 서버가 TMAP 을 여러 번 불러서 기본 10초보다 길게 기다린다.
// 응답: { routes: [{ type: 'SAFE'|'SHORTEST'|'MAIN_ROAD', distanceM, timeSec, safetyScore,
//                    cctvCount, policeCount, crosswalkCount, stairsCount, underpassCount,
//                    path: [{lat,lng}], cctvs: [{lat,lng}], polices: [{lat,lng}] }] }
export async function searchWalkRoutes({ start, end }) {
  const { data } = await http.post(
    '/routes/walk',
    { startLat: start.lat, startLng: start.lng, endLat: end.lat, endLng: end.lng },
    { timeout: 30000 },
  )
  return data
}