import { ref } from 'vue'
import { defineStore } from 'pinia'
import { DEFAULT_WEIGHTS } from '@/constants/weights'

// 지금 쓰는 중요도. 지역 추천, 위치 분석, 마이페이지가 같은 값을 본다.
// 로그인 사용자의 저장값 불러오기·저장은 마이페이지 작업 때 여기에 추가한다.
export const useWeightsStore = defineStore('weights', () => {
  const weights = ref({ ...DEFAULT_WEIGHTS })

  function reset() {
    weights.value = { ...DEFAULT_WEIGHTS }
  }

  return { weights, reset }
})