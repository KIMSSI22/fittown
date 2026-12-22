import { onBeforeUnmount, watch } from 'vue'

// 말풍선에 보여 줄 카테고리 (응답 facilityCounts 키 → 표시 이름)
const COUNT_ROWS = [
  ['convenience', '편의점'],
  ['busStop', '정류장'],
  ['hospital', '병원'],
  ['park', '공원'],
  ['restaurant', '음식점'],
  ['cctv', 'CCTV'],
  ['police', '지구대·파출소'],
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
// action: { visible, label, disabled, saved, title } 저장 버튼 상태 (없으면 버튼을 그리지 않는다)
function bubbleContent(region, { onClose, action, onSave }) {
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
  box.append(close, title)

  // 저장된 지역에서 불러온 동은 점수가 없다 (점수는 가중치에 따라 달라지는 값이라 저장하지 않는다)
  if (region.score != null) {
    const score = document.createElement('div')
    score.style.cssText = 'font-size:18px;font-weight:700;color:#4f46e5'
    score.textContent = `${region.score}점`
    box.append(score)
  }

  for (const [key, label] of COUNT_ROWS) {
    const row = document.createElement('div')
    row.textContent = `${label}: ${region.facilityCounts[key]}개`
    box.append(row)
  }

  if (action?.visible) {
    const save = document.createElement('button')
    save.type = 'button'
    save.textContent = action.label
    save.title = action.title ?? ''
    save.disabled = action.disabled
    save.style.cssText =
      'margin-top:8px;width:100%;padding:5px 0;border:1px solid #c7d2fe;border-radius:6px;' +
      `background:${action.saved ? '#eef2ff' : '#fff'};color:#4f46e5;font-size:12px;` +
      `cursor:${action.disabled ? 'default' : 'pointer'}`
    save.addEventListener('click', () => onSave(region))
    box.append(save)
  }
  return box
}

// GeoJSON([경도, 위도]) → 카카오 LatLng. Polygon / MultiPolygon 둘 다 받는다.
export function toPaths(boundary) {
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
 * @param {{
 *   extraRef?: import('vue').Ref<object|null>,
 *   saveAction?: (region: object) => { visible: boolean, label?: string, disabled?: boolean, saved?: boolean, title?: string },
 *   onToggleSave?: (region: object) => void,
 * }} [options]
 *   extraRef: 추천 결과에 없는 지역 하나를 같이 그린다 (저장된 지역을 눌렀을 때). 점수가 없어도 된다.
 *   saveAction: 말풍선의 저장 버튼. 안에서 읽는 반응형 값이 바뀌면 버튼만 다시 그린다.
 */
export function useRegionLayer(mapRef, resultsRef, selectedRef, onSelect, options = {}) {
  const { extraRef, saveAction, onToggleSave } = options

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

  // 추천 결과 + (결과에 없는) 추가 지역 하나
  function allRegions() {
    const regions = resultsRef.value
    const extra = extraRef?.value
    if (!extra || regions.some((r) => r.admCode === extra.admCode)) return regions
    return [...regions, extra]
  }

  // fitRegions: 이 지역들이 한 화면에 들어오도록 지도를 맞춘다 (비어 있으면 지도를 움직이지 않는다)
  function draw(map, regions, fitRegions) {
    const kakao = window.kakao
    const bounds = new kakao.maps.LatLngBounds()
    const fitCodes = new Set(fitRegions.map((r) => r.admCode))

    for (const region of regions) {
      const polygons = toPaths(region.boundary).map((path) => {
        if (fitCodes.has(region.admCode)) {
          path.forEach((ring) => ring.forEach((point) => bounds.extend(point)))
        }
        const polygon = new kakao.maps.Polygon({ map, path, ...NORMAL_STYLE })
        kakao.maps.event.addListener(polygon, 'click', () => onSelect(region.admCode))
        return polygon
      })
      entries.set(region.admCode, { region, polygons })
    }
    // 위쪽은 인프라 필터 바에 가리지 않도록 여백을 더 둔다
    if (fitCodes.size > 0) map.setBounds(bounds, 70, 40, 40, 40)
  }

  // 말풍선을 (다시) 그린다. pan 이 true 일 때만 지도를 그 동으로 옮긴다.
  function showBubble(admCode, { pan }) {
    const kakao = window.kakao
    closeOverlay()

    const entry = admCode ? entries.get(admCode) : null
    const map = mapRef.value
    if (!entry || !map) return

    const position = new kakao.maps.LatLng(entry.region.center.lat, entry.region.center.lng)
    overlay = new kakao.maps.CustomOverlay({
      position,
      content: bubbleContent(entry.region, {
        onClose: () => onSelect(null),
        action: saveAction ? saveAction(entry.region) : null,
        onSave: (region) => onToggleSave?.(region),
      }),
      xAnchor: 0, // 말풍선 왼쪽 끝이 동 중심에 오도록 (동 옆에 뜸)
      yAnchor: 0.5,
      zIndex: 10,
      clickable: true, // 말풍선을 눌러도 지도 클릭으로 넘어가지 않게
    })
    overlay.setMap(map)
    if (pan) map.panTo(position)
  }

  function applySelection(admCode) {
    for (const [code, { polygons }] of entries) {
      const style = code === admCode ? SELECTED_STYLE : NORMAL_STYLE
      polygons.forEach((p) => p.setOptions(style))
    }
    showBubble(admCode, { pan: true })
  }

  // 전부 지우고 다시 그린다
  function rebuild(fitRegions) {
    clear()
    const map = mapRef.value
    if (!map) return
    const regions = allRegions()
    if (regions.length === 0) return
    draw(map, regions, fitRegions)
    applySelection(selectedRef.value)
  }

  // 지도나 결과가 바뀌면: 추천 결과 전체가 보이게 맞춘다
  watch([mapRef, resultsRef], () => rebuild(resultsRef.value), { immediate: true })
  // 추가 지역이 바뀌면: 지도 배율은 그대로 두고 다시 그리기만 한다 (이동은 applySelection 의 panTo 가 한다)
  if (extraRef) {
    watch(extraRef, () => rebuild([]))
  }
  // 선택만 바뀌면 강조와 말풍선만 바꾼다
  watch(selectedRef, applySelection)

  // 저장 버튼 상태가 바뀌면(저장, 해제, 처리 중, 로그인 상태) 말풍선만 다시 그린다. 지도는 움직이지 않는다.
  if (saveAction) {
    watch(
      () => {
        const entry = selectedRef.value ? entries.get(selectedRef.value) : null
        return entry ? JSON.stringify(saveAction(entry.region)) : ''
      },
      () => {
        if (selectedRef.value) showBubble(selectedRef.value, { pan: false })
      },
    )
  }

  onBeforeUnmount(clear)
}