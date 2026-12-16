import { onBeforeUnmount, ref, shallowRef, watch } from 'vue'
import { analyzeLocation } from '@/api/location'

// 지도 클릭 → 핀 → 위치 분석. 중요도가 바뀌면 같은 위치를 다시 분석한다.
export function useLocationAnalysis(map, weights) {
  const point = ref(null) // { lat, lng } 사용자가 지도에서 고른 위치
  const result = ref(null)
  const loading = ref(false)
  const error = ref('')
  const marker = shallowRef(null)
  let seq = 0 // 빨리 여러 번 클릭하면 마지막 요청 결과만 쓰기 위한 번호
  let clickHandler = null

  async function analyze() {
    if (!point.value) return
    const mySeq = ++seq
    loading.value = true
    error.value = ''
    try {
      const data = await analyzeLocation({ ...point.value, weights: weights.value })
      if (mySeq === seq) result.value = data
    } catch (e) {
      if (mySeq === seq) {
        result.value = null
        error.value = e.message // 예: "대전 안의 위치만 분석할 수 있습니다"
      }
    } finally {
      if (mySeq === seq) loading.value = false
    }
  }

  function placePin(lat, lng) {
    const kakao = window.kakao
    const position = new kakao.maps.LatLng(lat, lng)
    if (marker.value) marker.value.setPosition(position)
    else marker.value = new kakao.maps.Marker({ position, map: map.value })
    point.value = { lat, lng }
    analyze()
  }

  // 저장된 위치를 눌렀을 때: 지도를 그곳으로 옮기고 핀을 찍어 분석한다
  function showPoint(lat, lng) {
    if (!map.value) return
    map.value.setCenter(new window.kakao.maps.LatLng(lat, lng))
    placePin(lat, lng)
  }

  // 지도가 준비되면 클릭 이벤트 연결
  watch(map, (m) => {
    if (!m) return
    clickHandler = (e) => placePin(e.latLng.getLat(), e.latLng.getLng())
    window.kakao.maps.event.addListener(m, 'click', clickHandler)
  })

  // 중요도가 바뀌면 다시 분석 (TMAP 도보 거리는 캐시라 호출 수를 쓰지 않음)
  watch(weights, analyze, { deep: true })

  onBeforeUnmount(() => {
    if (map.value && clickHandler) {
      window.kakao.maps.event.removeListener(map.value, 'click', clickHandler)
    }
    marker.value?.setMap(null)
  })

    return { point, result, loading, error, showPoint }
}