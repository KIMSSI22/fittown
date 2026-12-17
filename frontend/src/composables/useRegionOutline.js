import { onBeforeUnmount, watch } from 'vue'
import { toPaths } from '@/composables/useRegionLayer'

const OUTLINE_STYLE = {
  strokeWeight: 3,
  strokeColor: '#4f46e5',
  strokeOpacity: 0.9,
  fillColor: '#818cf8',
  fillOpacity: 0.2,
  zIndex: 1,
}

/**
 * 지역 하나의 경계만 지도에 그린다 (말풍선, 클릭 동작 없음).
 * @param {import('vue').ShallowRef} mapRef kakao.maps.Map 이 들어 있는 ref
 * @param {import('vue').Ref<object|null>} regionRef { boundary } 가 있는 지역. null 이면 지운다
 */
export function useRegionOutline(mapRef, regionRef) {
  let polygons = []

  function clear() {
    polygons.forEach((p) => p.setMap(null))
    polygons = []
  }

  function draw() {
    clear()
    const map = mapRef.value
    const region = regionRef.value
    if (!map || !region) return

    const kakao = window.kakao
    const bounds = new kakao.maps.LatLngBounds()
    polygons = toPaths(region.boundary).map((path) => {
      path.forEach((ring) => ring.forEach((point) => bounds.extend(point)))
      return new kakao.maps.Polygon({ map, path, ...OUTLINE_STYLE })
    })
    // 위쪽은 인프라 필터 바에 가리지 않도록 여백을 더 둔다
    map.setBounds(bounds, 70, 40, 40, 40)
  }

  watch([mapRef, regionRef], draw)
  onBeforeUnmount(clear)
}