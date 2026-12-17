import { ref, shallowRef, watch } from 'vue'
import { defineStore } from 'pinia'

import * as api from '@/api/savedRegions'
import { useAuthStore } from '@/stores/auth'

export const MAX_SAVED_REGIONS = 10

// 저장 지역에 필요한 값만 남긴다. 추천 결과에 있는 score 는 저장하지 않는 값이라 뺀다.
function toSaved(region) {
  const { admCode, sidoName, sigunguName, dongName, center, facilityCounts, boundary } = region
  return { admCode, sidoName, sigunguName, dongName, center, facilityCounts, boundary }
}

// 저장된 지역 목록. 지역 추천에서 저장 버튼 상태와 "저장된 지역" 목록에 같이 쓴다.
export const useSavedRegionsStore = defineStore('savedRegions', () => {
  // 경계 좌표가 커서 깊은 반응형으로 만들지 않는다. 그래서 항상 배열을 통째로 새로 넣는다.
  const items = shallowRef([]) // [{ admCode, sidoName, sigunguName, dongName, center, facilityCounts, boundary }] 최근 저장 순
  const loaded = ref(false)
  const loading = ref(false)

  let loadSeq = 0 // 로그아웃 등으로 비운 뒤 늦게 도착한 옛 응답을 버리기 위한 번호

  // 이미 불러왔으면 다시 부르지 않는다 (force 로 새로고침)
  async function load(force = false) {
    if (loaded.value && !force) return
    const seq = ++loadSeq
    loading.value = true
    try {
      const list = await api.fetchSavedRegions()
      if (seq !== loadSeq) return
      items.value = list
      loaded.value = true
    } finally {
      if (seq === loadSeq) loading.value = false
    }
  }

  function isSaved(admCode) {
    return items.value.some((item) => item.admCode === admCode)
  }

  // region: 추천 결과나 저장 목록의 항목 ({ admCode, 이름들, center, facilityCounts, boundary })
  async function save(region) {
    try {
      await api.createSavedRegion(region.admCode)
    } catch (e) {
      // 다른 탭 등에서 이미 저장한 경우: 목록을 새로 받아 화면 상태를 맞춘 뒤 오류는 그대로 알린다
      if (e.code === 'DUPLICATE') await load(true).catch(() => {})
      throw e
    }
    items.value = [toSaved(region), ...items.value.filter((item) => item.admCode !== region.admCode)]
  }

  async function remove(admCode) {
    await api.deleteSavedRegion(admCode)
    items.value = items.value.filter((item) => item.admCode !== admCode)
  }

  function clear() {
    loadSeq++
    items.value = []
    loaded.value = false
    loading.value = false
  }

  // 로그아웃하거나 다른 계정으로 바뀌면 이전 사람의 목록을 지운다
  const auth = useAuthStore()
  watch(() => auth.user?.id, clear)

  return { items, loaded, loading, load, isSaved, save, remove, clear }
})