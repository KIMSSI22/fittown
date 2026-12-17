import { ref, watch } from 'vue'
import { defineStore } from 'pinia'

import * as api from '@/api/savedLocations'
import { useAuthStore } from '@/stores/auth'

// 한 사람이 저장할 수 있는 위치 수 (서버 SavedLocationService.MAX_COUNT 와 같게)
export const MAX_SAVED_LOCATIONS = 10

// 저장된 위치 목록. 위치 분석, 위치 비교, 길찾기(출발/도착)에서 같이 쓴다.
export const useSavedLocationsStore = defineStore('savedLocations', () => {
  const items = ref([]) // [{ id, alias, lat, lng, dongName, createdAt }] 최근 저장 순
  const loaded = ref(false)
  const loading = ref(false)

  // 이미 불러왔으면 다시 부르지 않는다 (force 로 새로고침)
  async function load(force = false) {
    if (loaded.value && !force) return
    loading.value = true
    try {
      items.value = await api.fetchSavedLocations()
      loaded.value = true
    } finally {
      loading.value = false
    }
  }

  async function save({ alias, lat, lng }) {
    const saved = await api.createSavedLocation({ alias, lat, lng })
    items.value = [saved, ...items.value]
    return saved
  }

  async function remove(id) {
    await api.deleteSavedLocation(id)
    items.value = items.value.filter((item) => item.id !== id)
  }

  function clear() {
    items.value = []
    loaded.value = false
  }

  // 로그아웃하거나 다른 계정으로 바뀌면 이전 사람의 목록을 지운다
  const auth = useAuthStore()
  watch(() => auth.user?.id, clear)

  return { items, loaded, loading, load, save, remove, clear }
})