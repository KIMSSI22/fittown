import { ref, watch } from 'vue'
import { defineStore } from 'pinia'
import { fetchMyWeights, saveMyWeights } from '@/api/users'
import { DEFAULT_WEIGHTS } from '@/constants/weights'
import { useAuthStore } from '@/stores/auth'

// weights: 지금 쓰는 중요도. 지역 추천, 위치 분석, 비교가 같은 값을 본다.
// saved: 서버에 저장한 내 가중치. 저장한 적이 없거나 아직 불러오지 않았으면 null.
// 둘은 따로 움직인다. 저장한 값을 지금 값으로 가져오려면 loadSaved()를 부른다.
export const useWeightsStore = defineStore('weights', () => {
  const weights = ref({ ...DEFAULT_WEIGHTS })
  const saved = ref(null)

  function reset() {
    weights.value = { ...DEFAULT_WEIGHTS }
  }

  // 서버에서 저장한 값을 다시 확인한다. 저장한 적이 없으면 null
  async function refreshSaved() {
    const value = await fetchMyWeights()
    saved.value = value ? { ...DEFAULT_WEIGHTS, ...value } : null
    return saved.value
  }

  // 저장한 값을 지금 값으로 가져온다. 저장한 값이 없으면 false
  async function loadSaved() {
    const value = await refreshSaved()
    if (!value) return false
    weights.value = { ...value }
    return true
  }

  // 내 가중치로 저장한다. 값을 주지 않으면 지금 값을 저장한다
  async function save(value = weights.value) {
    const body = { ...value }
    await saveMyWeights(body)
    saved.value = body
  }

  // 로그아웃하거나 세션이 만료되면 다른 사람의 설정이 남지 않게 모두 초기화한다
  const auth = useAuthStore()
  watch(
    () => auth.isLoggedIn,
    (loggedIn) => {
      if (!loggedIn) {
        reset()
        saved.value = null
      }
    },
  )

  return { weights, saved, reset, refreshSaved, loadSaved, save }
})