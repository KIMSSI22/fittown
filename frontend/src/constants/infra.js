// 지도 필터에 보이는 인프라 6종 (DB infra_categories 중 is_filter_visible = TRUE)
// code 는 DB, API 와 같은 값을 쓴다.
// CCTV 는 점이 너무 많아 필터에서 뺐다. (길찾기 경로 주변과 통계, 안전수준 계산에는 그대로 쓰인다)
export const INFRA_CATEGORIES = [
  { code: 'CONVENIENCE', label: '편의점', color: '#16a34a' },
  { code: 'BUS_STOP', label: '정류장', color: '#2563eb' },
  { code: 'HOSPITAL', label: '병원', color: '#dc2626' },
  { code: 'PARK', label: '공원', color: '#0d9488' },
  { code: 'RESTAURANT', label: '음식점', color: '#ea580c' },
  { code: 'POLICE', label: '경찰서', color: '#7c3aed' },
]

export const INFRA_BY_CODE = Object.fromEntries(INFRA_CATEGORIES.map((c) => [c.code, c]))

// 지도 레벨이 이 값보다 크면(더 넓게 보면) 시설을 요청하지 않는다.
// 대전 전체 시설(3만 건 이상)을 한 번에 받으면 느려서, 확대했을 때만 보여 준다.
export const INFRA_MAX_LEVEL = 7