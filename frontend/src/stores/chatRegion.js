import { shallowRef } from 'vue'
import { defineStore } from 'pinia'

// 챗봇 답변에서 "지도에서 보기"를 누른 동을 지역 추천 화면에 전달한다.
export const useChatRegionStore = defineStore('chatRegion', () => {
  const region = shallowRef(null) // 경계 좌표가 커서 깊은 반응형으로 만들지 않는다

  function show(value) {
    region.value = value
  }

  // 지역 추천 화면이 지도에 그린 뒤 비운다 (다른 탭에 갔다 와도 다시 뜨지 않게)
  function clear() {
    region.value = null
  }

  return { region, show, clear }
})