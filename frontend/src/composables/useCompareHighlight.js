import { onBeforeUnmount, watch } from 'vue'

// 비교할 지역으로 고른 두 곳을 지도에 색칠한다.
// 한 곳만 골랐을 때는 지도 위치와 확대를 바꾸지 않고, 두 곳이 다 골라지면 둘이 한 화면에 보이게 맞춘다.
// 지역 1 은 파랑, 지역 2 는 주황. 경계는 저장된 지역 목록에 들어 있는 GeoJSON 을 쓴다.
const STYLES = {
  A: { strokeColor: '#2563eb', fillColor: '#3b82f6' },
  B: { strokeColor: '#ea580c', fillColor: '#f97316' },
}

export function useCompareHighlight(map, pickedA, pickedB) {
  const drawn = { A: [], B: [] } // 슬롯별로 그린 카카오 Polygon 들 (MultiPolygon 이면 여러 개)
  const points = { A: [], B: [] } // 슬롯별 경계 좌표 (범위 맞출 때 쓴다)

  function clear(slot) {
    drawn[slot].forEach((polygon) => polygon.setMap(null))
    drawn[slot] = []
    points[slot] = []
  }

  function draw(slot, region) {
    clear(slot)
    if (!region?.boundary || !map.value) return
    const kakao = window.kakao
    const geometry = typeof region.boundary === 'string' ? JSON.parse(region.boundary) : region.boundary

    const ring = (coords) => coords.map(([lng, lat]) => new kakao.maps.LatLng(lat, lng))
    const polygons = geometry.type === 'MultiPolygon' ? geometry.coordinates : [geometry.coordinates]

    // 폴리곤마다 하나씩 만든다 (바깥 고리 + 구멍 고리들)
    drawn[slot] = polygons.map((rings) => {
      const path = rings.map(ring)
      points[slot].push(...path[0]) // 바깥 고리만 있으면 범위를 맞추기에 충분하다
      return new kakao.maps.Polygon({
        map: map.value,
        path,
        strokeWeight: 3,
        strokeColor: STYLES[slot].strokeColor,
        strokeOpacity: 0.9,
        fillColor: STYLES[slot].fillColor,
        fillOpacity: 0.4,
        zIndex: 5,
      })
    })
  }

  // 두 곳이 다 보이게 지도 범위를 맞춘다
  function fitBoth() {
    if (!map.value || !points.A.length || !points.B.length) return
    const bounds = new window.kakao.maps.LatLngBounds()
    for (const p of [...points.A, ...points.B]) bounds.extend(p)
    map.value.setBounds(bounds, 80, 80, 80, 80)
  }

  // 지도가 준비되기 전에 골랐어도 준비되면 그린다. 선택을 풀면(null) 지운다
  watch([pickedA, map], () => draw('A', pickedA.value), { immediate: true })
  watch([pickedB, map], () => draw('B', pickedB.value), { immediate: true })

  // 고른 지역(행정동 코드)이 바뀌었을 때만 맞춘다. 저장 목록을 다시 불러와 객체만 바뀐 경우에는 지도를 움직이지 않는다.
  // 위의 그리기 감시자보다 뒤에 선언해서, 그린 다음에 맞춘다.
  watch(
    [() => pickedA.value?.admCode, () => pickedB.value?.admCode, map],
    ([codeA, codeB]) => {
      if (codeA && codeB) fitBoth()
    },
    { immediate: true },
  )

  onBeforeUnmount(() => {
    clear('A')
    clear('B')
  })
}