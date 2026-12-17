import { computed, onBeforeUnmount, ref, shallowRef, watch } from 'vue'

import { compareSavedLocations } from '@/api/savedLocations'
import { useSavedLocationsStore } from '@/stores/savedLocations'
import { useToastStore } from '@/stores/toast'

// 저장된 위치 두 곳을 골라 지도에 "위치 1", "위치 2" 핀을 찍고, 비교 결과(AI 설명 포함)를 받아 온다.
// 핀 좌표는 사용자가 직접 찍어 저장한 위치만 쓴다.
export function useLocationCompare(map, weights) {
  const saved = useSavedLocationsStore()
  const toast = useToastStore()

  const idA = ref(null)
  const idB = ref(null)
  const result = ref(null) // 비교 API 응답. 팝업을 닫으면 null
  const loading = ref(false)

  // 고른 위치를 지우면 자동으로 선택이 풀린다
  const pickedA = computed(() => saved.items.find((item) => item.id === idA.value) ?? null)
  const pickedB = computed(() => saved.items.find((item) => item.id === idB.value) ?? null)
  const canCompare = computed(() => !!pickedA.value && !!pickedB.value && idA.value !== idB.value)

  // ---- 지도 핀 ----
  const pins = { A: shallowRef(null), B: shallowRef(null) } // { marker, label }

  function removePin(slot) {
    pins[slot].value?.marker.setMap(null)
    pins[slot].value?.label.setMap(null)
    pins[slot].value = null
  }

  function drawPin(slot, item, text) {
    removePin(slot)
    if (!item || !map.value) return
    const kakao = window.kakao
    const position = new kakao.maps.LatLng(item.lat, item.lng)
    const marker = new kakao.maps.Marker({ position, map: map.value })

    // 핀 위 이름표. 별칭이 아니라 "위치 1/2"만 쓴다 (textContent 라서 글자가 그대로 보인다)
    const el = document.createElement('div')
    el.textContent = text
    el.style.cssText =
      'padding:2px 8px;border-radius:10px;background:#2563eb;color:#fff;font-size:12px;font-weight:600;white-space:nowrap'
    const label = new kakao.maps.CustomOverlay({
      position,
      content: el,
      yAnchor: 2.9,
      map: map.value,
    })

    pins[slot].value = { marker, label }
  }

  // 두 곳이 다 보이게 지도 범위를 맞춘다
  function fitBoth() {
    if (!map.value || !pickedA.value || !pickedB.value) return
    const kakao = window.kakao
    const bounds = new kakao.maps.LatLngBounds()
    bounds.extend(new kakao.maps.LatLng(pickedA.value.lat, pickedA.value.lng))
    bounds.extend(new kakao.maps.LatLng(pickedB.value.lat, pickedB.value.lng))
    map.value.setBounds(bounds, 80, 80, 80, 80)
  }

  watch([pickedA, map], () => drawPin('A', pickedA.value, '위치 1'))
  watch([pickedB, map], () => drawPin('B', pickedB.value, '위치 2'))
  watch([pickedA, pickedB], fitBoth)

  // ---- 비교 ----
  async function compare() {
    if (!canCompare.value || loading.value) return
    loading.value = true
    try {
      result.value = await compareSavedLocations({
        idA: idA.value,
        idB: idB.value,
        weights: weights.value,
      })
    } catch (e) {
      toast.show(e.message, 'error') // 예: AI 응답이 늦어요. 잠시 후 다시 시도해 주세요
    } finally {
      loading.value = false
    }
  }

  function closeResult() {
    result.value = null
  }

  onBeforeUnmount(() => {
    removePin('A')
    removePin('B')
  })

  return { idA, idB, canCompare, result, loading, compare, closeResult }
}