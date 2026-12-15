// 중요도 6개 항목. key 는 백엔드 Weights, DB user_weights 와 같은 이름을 쓴다.
// 순서는 UI 시안(편의점, 정류장, 병원, 안전수준, 공원, 음식점)을 따른다.
export const WEIGHT_ITEMS = [
  { key: 'convenience', label: '편의점' },
  { key: 'busStop', label: '정류장' },
  { key: 'hospital', label: '병원' },
  { key: 'safety', label: '안전수준' },
  { key: 'park', label: '공원' },
  { key: 'restaurant', label: '음식점' },
]

// 1 하, 2 중, 3 상 (백엔드와 같은 값)
export const WEIGHT_LEVELS = [
  { value: 1, label: '하' },
  { value: 2, label: '중' },
  { value: 3, label: '상' },
]

export const DEFAULT_WEIGHTS = Object.freeze({
  convenience: 2,
  busStop: 2,
  hospital: 2,
  park: 2,
  restaurant: 2,
  safety: 2,
})