import { computed, onBeforeUnmount, ref, shallowRef, watch } from 'vue'

import { searchWalkRoutes } from '@/api/routes'
import { useToastStore } from '@/stores/toast'

const PIN = {
  start: { text: '출발', color: '#2563eb' },
  end: { text: '도착', color: '#dc2626' },
}
const LINE_SELECTED = { strokeWeight: 7, strokeColor: '#2563eb', strokeOpacity: 0.9, zIndex: 3 }
const LINE_OTHER = { strokeWeight: 5, strokeColor: '#6b7280', strokeOpacity: 0.5, zIndex: 2 }

/**
 * 도보 길찾기: 출발·도착 핀, 경로 3개, 고른 경로 주변 CCTV와 경찰 표시.
 * 출발·도착은 사용자가 지도를 누르거나 저장된 위치에서 고른 좌표만 쓴다. (검색 결과에 핀을 찍지 않는다)
 * 경로 좌표는 TMAP 결과라 화면에만 그리고 저장하지 않는다.
 */
export function useWalkRoutes(map) {
  const toast = useToastStore()

  const start = ref(null) // { lat, lng, label }
  const end = ref(null)
  const picking = ref('start') // 지도를 누르면 들어갈 칸: 'start' | 'end' | null
  const routes = shallowRef([]) // 경로 좌표가 많아서 깊은 반응형으로 만들지 않는다
  const selectedType = ref('SAFE')
  const loading = ref(false)
  const canSearch = computed(() => !!start.value && !!end.value && !loading.value)
  let seq = 0 // 출발·도착이 바뀐 뒤 늦게 도착한 옛 결과를 버리기 위한 번호

  // ---- 출발 / 도착 ----
  // 출발을 정했는데 도착이 비어 있으면 다음에 지도를 누를 때 도착을 고르게 한다
  function setPoint(which, point) {
    if (which === 'start') start.value = point
    else end.value = point
    clearRoutes()
    picking.value = which === 'start' && !end.value ? 'end' : null
  }

  function swap() {
    ;[start.value, end.value] = [end.value, start.value]
    clearRoutes()
  }

  // 지도 클릭: "지도에서 선택" 중인 칸에만 넣는다
  function onMapClick(e) {
    if (!picking.value) return
    setPoint(picking.value, {
      lat: e.latLng.getLat(),
      lng: e.latLng.getLng(),
      label: '지도에서 고른 위치',
    })
  }

  // ---- 지도 그리기 ----
  const pins = { start: null, end: null } // { marker, label }
  let lines = [] // { type, polyline }
  let cctvMarks = []
  let policeMarks = []

  function removePin(which) {
    pins[which]?.marker.setMap(null)
    pins[which]?.label.setMap(null)
    pins[which] = null
  }

  function drawPin(which, point) {
    removePin(which)
    if (!point || !map.value) return
    const kakao = window.kakao
    const position = new kakao.maps.LatLng(point.lat, point.lng)
    const marker = new kakao.maps.Marker({ position, map: map.value })
    const el = document.createElement('div')
    el.textContent = PIN[which].text
    el.style.cssText =
      `padding:2px 8px;border-radius:10px;background:${PIN[which].color};color:#fff;` +
      'font-size:12px;font-weight:600;white-space:nowrap'
    const label = new kakao.maps.CustomOverlay({
      position,
      content: el,
      yAnchor: 2.9,
      map: map.value,
    })
    pins[which] = { marker, label }
  }

  function clearLines() {
    lines.forEach(({ polyline }) => polyline.setMap(null))
    lines = []
    cctvMarks.forEach((m) => m.setMap(null))
    cctvMarks = []
    policeMarks.forEach((m) => m.setMap(null))
    policeMarks = []
  }

  function toPath(points) {
    const kakao = window.kakao
    return points.map((p) => new kakao.maps.LatLng(p.lat, p.lng))
  }

  // 고른 경로는 파란색으로 맨 위에, 나머지는 회색으로 그리고 고른 경로 주변 CCTV 와 경찰을 표시한다
  function drawRoutes() {
    clearLines()
    if (!map.value) return
    const kakao = window.kakao
    for (const route of routes.value) {
      const selected = route.type === selectedType.value
      const polyline = new kakao.maps.Polyline({
        map: map.value,
        path: toPath(route.path),
        ...(selected ? LINE_SELECTED : LINE_OTHER),
      })
      kakao.maps.event.addListener(polyline, 'click', () => (selectedType.value = route.type))
      lines.push({ type: route.type, polyline })
    }

    const selected = routes.value.find((r) => r.type === selectedType.value)

    for (const c of selected?.cctvs ?? []) {
      const dot = document.createElement('div')
      dot.title = 'CCTV'
      dot.style.cssText =
        'width:10px;height:10px;border:2px solid #fff;border-radius:50%;background:#f97316;' +
        'box-shadow:0 0 2px rgba(0,0,0,.5)'
      cctvMarks.push(
        new kakao.maps.CustomOverlay({
          position: new kakao.maps.LatLng(c.lat, c.lng),
          content: dot,
          zIndex: 4,
          map: map.value,
        }),
      )
    }

    // 경찰은 CCTV 점과 구별되게 청록색 네모에 '경' 글자로 표시한다
    for (const p of selected?.polices ?? []) {
      const mark = document.createElement('div')
      mark.title = '경찰'
      mark.textContent = '경'
      mark.style.cssText =
        'width:18px;height:18px;border:2px solid #fff;border-radius:4px;background:#0d9488;' +
        'color:#fff;font-size:10px;font-weight:700;line-height:18px;text-align:center;' +
        'box-shadow:0 0 2px rgba(0,0,0,.5)'
      policeMarks.push(
        new kakao.maps.CustomOverlay({
          position: new kakao.maps.LatLng(p.lat, p.lng),
          content: mark,
          zIndex: 5,
          map: map.value,
        }),
      )
    }
  }

  // 경로가 다 보이게 지도를 맞춘다 (왼쪽 위 필터와 아래 카드에 가리지 않게 여백을 둔다)
  function fitRoutes() {
    if (!map.value || routes.value.length === 0) return
    const kakao = window.kakao
    const bounds = new kakao.maps.LatLngBounds()
    routes.value.forEach((r) =>
      r.path.forEach((p) => bounds.extend(new kakao.maps.LatLng(p.lat, p.lng))),
    )
    map.value.setBounds(bounds, 70, 40, 180, 40)
  }

  function clearRoutes() {
    seq++
    loading.value = false
    routes.value = []
  }

  // ---- 길찾기 ----
  async function search() {
    if (!canSearch.value) return
    const mySeq = ++seq
    loading.value = true
    picking.value = null
    try {
      const data = await searchWalkRoutes({ start: start.value, end: end.value })
      if (mySeq !== seq) return
      selectedType.value = 'SAFE'
      routes.value = data.routes
      fitRoutes()
    } catch (e) {
      if (mySeq === seq) toast.show(e.message, 'error') // 예: 출발지와 도착지가 너무 가까워요
    } finally {
      if (mySeq === seq) loading.value = false
    }
  }

  // ---- 연결 ----
  watch([start, map], () => drawPin('start', start.value))
  watch([end, map], () => drawPin('end', end.value))
  watch([routes, selectedType], drawRoutes)

  watch(map, (m, old) => {
    if (old) window.kakao.maps.event.removeListener(old, 'click', onMapClick)
    if (m) window.kakao.maps.event.addListener(m, 'click', onMapClick)
  })

  onBeforeUnmount(() => {
    if (map.value) window.kakao.maps.event.removeListener(map.value, 'click', onMapClick)
    removePin('start')
    removePin('end')
    clearLines()
  })

  return { start, end, picking, routes, selectedType, loading, canSearch, setPoint, swap, search }
}