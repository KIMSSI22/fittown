import http from './http'
import { mockFacilities } from './mocks/infraMock'

// .env.local 에 VITE_USE_MOCK_INFRA=true 면 가짜 데이터, 아니면 실제 API
const USE_MOCK = import.meta.env.VITE_USE_MOCK_INFRA === 'true'

/**
 * 지도 영역 안의 시설 목록
 * @param {{ categories: string[], sw: {lat: number, lng: number}, ne: {lat: number, lng: number} }} params
 * @returns {Promise<Array<{ id: number, categoryCode: string, name: string, address: string|null, lat: number, lng: number }>>}
 */
export async function fetchFacilities({ categories, sw, ne }) {
  if (categories.length === 0) return []
  if (USE_MOCK) return mockFacilities({ categories, sw, ne })

  const { data } = await http.get('/infra/facilities', {
    params: {
      categories: categories.join(','),
      swLat: sw.lat,
      swLng: sw.lng,
      neLat: ne.lat,
      neLng: ne.lng,
    },
  })
  return data
}