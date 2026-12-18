import { computed, ref } from 'vue'

import { compareSavedRegions } from '@/api/savedRegions'
import { useSavedRegionsStore } from '@/stores/savedRegions'
import { useToastStore } from '@/stores/toast'
import { watch } from 'vue' // 기존 import { computed, ref } from 'vue' 를 { computed, ref, watch } 로
import { useAuthStore } from '@/stores/auth'

// 저장된 지역 두 곳을 골라 비교 결과(AI 설명 포함)를 받아 온다.
// weights 는 지역 추천에서 쓰는 것과 같은 중요도 값(ref/computed).
export function useRegionCompare(weights) {
  const saved = useSavedRegionsStore()
  const toast = useToastStore()
  const auth = useAuthStore()

  const codeA = ref(null)
  const codeB = ref(null)
  const result = ref(null) // 비교 API 응답. 팝업을 닫으면 null
  const loading = ref(false)

  // 고른 지역을 저장 목록에서 지우면 자동으로 선택이 풀린다
  const pickedA = computed(() => saved.items.find((item) => item.admCode === codeA.value) ?? null)
  const pickedB = computed(() => saved.items.find((item) => item.admCode === codeB.value) ?? null)
  const canCompare = computed(
    () => !!pickedA.value && !!pickedB.value && codeA.value !== codeB.value,
  )

  async function compare() {
    if (!canCompare.value || loading.value) return
    loading.value = true
    try {
      const data = await compareSavedRegions({
        admCodeA: codeA.value,
        admCodeB: codeB.value,
        weights: weights.value,
      })
      if (auth.isLoggedIn) result.value = data // 기다리는 사이 로그아웃됐다면 결과를 버린다
    } catch (e) {
      toast.show(e.message, 'error') // 예: AI 응답이 늦어요. 잠시 후 다시 시도해 주세요
    } finally {
      loading.value = false
    }
  }

  function closeResult() {
    result.value = null
  }

  // 로그아웃(직접 또는 세션 만료)되면 선택과 결과를 비운다
  watch(
    () => auth.isLoggedIn,
    (loggedIn) => {
      if (loggedIn) return
      codeA.value = null
      codeB.value = null
      result.value = null
    },
  )

  return { codeA, codeB, pickedA, pickedB, canCompare, result, loading, compare, closeResult }
}