// 시설 조회 API(GET /api/infra/facilities)가 나오기 전까지 쓰는 가짜 응답
// 대전 범위에 카테고리마다 점을 미리 만들어 두고, 요청한 지도 영역 안의 점만 돌려준다.
// 응답 형식은 실제 API와 같다: [{ id, categoryCode, name, address, lat, lng }]
import { INFRA_CATEGORIES } from '@/constants/infra'

const DAEJEON = { minLat: 36.19, maxLat: 36.5, minLng: 127.25, maxLng: 127.55 }
const PER_CATEGORY = 400
const MAX_RESULTS = 2000 // 실제 API와 같은 최대 개수

// 매번 같은 위치에 점이 생기도록 시드가 고정된 난수 (지도를 움직여도 마커가 튀지 않음)
function seededRandom(seed) {
  return () => {
    seed = (seed + 0x6d2b79f5) | 0
    let t = Math.imul(seed ^ (seed >>> 15), 1 | seed)
    t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296
  }
}

let allFacilities = null

function buildAll() {
  const random = seededRandom(20261213)
  const list = []
  let id = 1
  for (const c of INFRA_CATEGORIES) {
    for (let i = 1; i <= PER_CATEGORY; i++) {
      list.push({
        id: id++,
        categoryCode: c.code,
        name: `${c.label} ${i}`,
        address: null,
        lat: DAEJEON.minLat + random() * (DAEJEON.maxLat - DAEJEON.minLat),
        lng: DAEJEON.minLng + random() * (DAEJEON.maxLng - DAEJEON.minLng),
      })
    }
  }
  return list
}

export function mockFacilities({ categories, sw, ne }) {
  allFacilities ??= buildAll()
  const result = allFacilities
    .filter(
      (f) =>
        categories.includes(f.categoryCode) &&
        f.lat >= sw.lat &&
        f.lat <= ne.lat &&
        f.lng >= sw.lng &&
        f.lng <= ne.lng,
    )
    .slice(0, MAX_RESULTS)

  // 실제 네트워크처럼 조금 늦게 응답
  return new Promise((resolve) => setTimeout(() => resolve(result), 200))
}