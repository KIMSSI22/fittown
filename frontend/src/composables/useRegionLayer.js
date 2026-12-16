import { onBeforeUnmount, watch } from 'vue'

// 말풍선에 보여 줄 카테고리 (응답 facilityCounts 키 → 표시 이름)
const COUNT_ROWS = [
  ['convenience', '편의점'],
  ['busStop', '정류장'],
  ['hospital', '병원'],
  ['park', '공원'],
  ['restaurant', '음식점'],
  ['cctv', 'CCTV'],
]

const NORMAL_STYLE = {
  strokeWeight: 3,
  strokeColor: '#4f46e5',
  strokeOpacity: 0.9,
  fillColor: '#818cf8',
  fillOpacity: 0.35,
  zIndex: 1,
}
const SELECTED_STYLE = {
  strokeWeight: 4,
  strokeColor: '#ef4444',
  strokeOpacity: 1,
  fillColor: '#fca5a5',
  fillOpacity: 0.5,
  zIndex: 2,
}

// 말풍선 내용. 텍스트는 textContent 로 넣어서 HTML 로 해석되지 않게 한다.
function bubbleContent(region, onClose) {
  const box = document.createElement('div')
  box.style.cssText =
    'position:relative;margin-left:14px;padding:10px 28px 10px 12px;min-width:150px;' +
    'border-radius:8px;background:#fff;box-shadow:0 2px 8px rgba(0,0,0,.25);font-size:13px;line-height:1.6'

  const close = document.createElement('button')
  close.type = 'button'
  close.textContent = '×'
  close.setAttribute('aria-label', '닫기')
  close.style.cssText =
    'position:absolute;top:4px;right:6px;border:none;background:none;color:#6b7280;font-size:16px;cursor:pointer'
  close.addEventListener('click', onClose)

  const title = document.createElement('strong')
  title.textContent = `${region.sigunguName} ${region.dongName}`
  const score = document.createElement('div')
  score.style.cssText = 'font-size:18px;font-weight:700;color:#4f46e5'
  score.textContent = `${region.score}점`

  box.append(close, title, score)
  for (const [key, label] of COUNT_ROWS) {
    const row = document.createElement('div')
    row.textContent = `${label}: ${region.facilityCounts[key]}개`
    box.append(row)
  }
  return box
}

// GeoJSON([경도, 위도]) → 카카오 LatLng. Polygon / MultiPolygon 둘 다 받는다.
function toPaths(boundary) {
  const kakao = window.kakao
  const polygons = boundary.type === 'Polygon' ? [boundary.coordinates] : boundary.coordinates
  return polygons.map((rings) =>
    rings.map((ring) => ring.map(([lng, lat]) => new kakao.maps.LatLng(lat, lng))),
  )
}

/**
 * 추천된 동을 지도에 색칠하고, 선택된 동 옆에 말풍선을 띄운다.
 * @param {import('vue').ShallowRef} mapRef kakao.maps.Map 이 들어 있는 ref
 * @param {import('vue').Ref<Array>} resultsRef 추천 결과 (recommendRegions 의 반환값)
 * @param {import('vue').Ref<string|null>} selectedRef 선택된 동의 admCode
 * @param {(admCode: string|null) => void} onSelect 폴리곤을 누르거나 말풍선을 닫을 때 호출
 */
export function useRegionLayer(mapRef, resultsRef, selectedRef, onSelect) {
  let entries = new Map() // admCode → { region, polygons: [] }
  let overlay = null

  function closeOverlay() {
    overlay?.setMap(null)
    overlay = null
  }

  function clear() {
    for (const { polygons } of entries.values()) polygons.forEach((p) => p.setMap(null))
    entries = new Map()
    closeOverlay()
  }

  function draw(map, regions) {
    const kakao = window.kakao
    const bounds = new kakao.maps.LatLngBounds()

    for (const region of regions) {
      const polygons = toPaths(region.boundary).map((path) => {
        path.forEach((ring) => ring.forEach((point) => bounds.extend(point)))
        const polygon = new kakao.maps.Polygon({ map, path, ...NORMAL_STYLE })
        kakao.maps.event.addListener(polygon, 'click', () => onSelect(region.admCode))
        return polygon
      })
      entries.set(region.admCode, { region, polygons })
    }
    // 위쪽은 인프라 필터 바에 가리지 않도록 여백을 더 둔다
    map.setBounds(bounds, 70, 40, 40, 40)
  }

  function applySelection(admCode) {
    const kakao = window.kakao
    for (const [code, { polygons }] of entries) {
      const style = code === admCode ? SELECTED_STYLE : NORMAL_STYLE
      polygons.forEach((p) => p.setOptions(style))
    }
    closeOverlay()

    const entry = admCode ? entries.get(admCode) : null
    const map = mapRef.value
    if (!entry || !map) return

    const position = new kakao.maps.LatLng(entry.region.center.lat, entry.region.center.lng)
    overlay = new kakao.maps.CustomOverlay({
      position,
      content: bubbleContent(entry.region, () => onSelect(null)),
      xAnchor: 0, // 말풍선 왼쪽 끝이 동 중심에 오도록 (동 옆에 뜸)
      yAnchor: 0.5,
      zIndex: 10,
      clickable: true, // 말풍선을 눌러도 지도 클릭으로 넘어가지 않게
    })
    overlay.setMap(map)
    map.panTo(position)
  }

  // 지도나 결과가 바뀌면 처음부터 다시 그린다
  watch(
    [mapRef, resultsRef],
    ([map, regions]) => {
      clear()
      if (!map || regions.length === 0) return
      draw(map, regions)
      applySelection(selectedRef.value)
    },
    { immediate: true },
  )
  // 선택만 바뀌면 강조와 말풍선만 바꾼다
  watch(selectedRef, applySelection)

  onBeforeUnmount(clear)
}