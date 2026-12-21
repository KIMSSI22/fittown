<script setup>
import { computed, ref, shallowRef, watch } from 'vue'
import { storeToRefs } from 'pinia'
import InfraMap from '@/components/map/InfraMap.vue'
import AnalysisResult from '@/components/location/AnalysisResult.vue'
import PlaceSearch from '@/components/location/PlaceSearch.vue'
import SaveLocationForm from '@/components/location/SaveLocationForm.vue'
import SavedLocationList from '@/components/location/SavedLocationList.vue'
import CompareLocationPicker from '@/components/location/CompareLocationPicker.vue'
import CompareResultModal from '@/components/location/CompareResultModal.vue'
import WeightsInput from '@/components/weights/WeightsInput.vue'
import MapPageLayout from '@/components/layout/MapPageLayout.vue'
import SavedRegionList from '@/components/region/SavedRegionList.vue'
import { useRegionOutline } from '@/composables/useRegionOutline'
import { useSavedRegionsStore } from '@/stores/savedRegions'
import { useWeightsStore } from '@/stores/weights'
import { useLocationAnalysis } from '@/composables/useLocationAnalysis'
import { useLocationCompare } from '@/composables/useLocationCompare'
import { useAuthStore } from '@/stores/auth'
import MyWeightsActions from '@/components/weights/MyWeightsActions.vue'

const map = shallowRef(null)
const { weights } = storeToRefs(useWeightsStore())
const { point, result, loading, error, showPoint } = useLocationAnalysis(map, weights)
// 저장된 위치 두 곳 비교 (위의 result, loading 과 이름이 겹치지 않게 바꿔 받는다)
const {
  idA,
  idB,
  canCompare,
  result: compareResult,
  loading: comparing,
  compare,
  closeResult,
} = useLocationCompare(map, weights)
const auth = useAuthStore()
// 저장된 지역: 누르면 경계만 그리고, 같은 지역을 한 번 더 누르면 지운다
const savedRegions = useSavedRegionsStore()
const shownRegion = shallowRef(null)
function toggleRegion(item) {
  shownRegion.value = shownRegion.value?.admCode === item.admCode ? null : item
}
// 목록에서 삭제하거나 로그아웃해서 목록에 없어지면 지도에서도 지운다
watch(
  () => savedRegions.items,
  (items) => {
    if (shownRegion.value && !items.some((i) => i.admCode === shownRegion.value.admCode)) {
      shownRegion.value = null
    }
  },
)
useRegionOutline(map, shownRegion)
// 저장된 위치 / 저장된 지역 목록은 한 번에 하나만 연다
const openList = ref(null) // 'location' | 'region' | null
function listOpen(name) {
  return computed({
    get: () => openList.value === name,
    set: (value) => (openList.value = value ? name : null),
  })
}
const locationListOpen = listOpen('location')
const regionListOpen = listOpen('region')
</script>

<template>
  <MapPageLayout>
    <template #panel>
      <h2>어디 인프라를 계산할까요?</h2>
      <PlaceSearch :map="map" />

      <h3>검색한 위치의 인프라 정보</h3>
      <p v-if="!point">지도에서 분석할 위치를 눌러 주세요</p>
      <p v-else-if="loading">분석 중...</p>
      <p v-else-if="error">{{ error }}</p>
      <AnalysisResult v-else-if="result" :result="result" />
      <SaveLocationForm v-if="result && !loading" :point="point" />

      <CompareLocationPicker
        v-model:id-a="idA"
        v-model:id-b="idB"
        :can-compare="canCompare"
        :loading="comparing"
        @compare="compare"
      />
      <details class="weights">
        <summary>중요도 설정</summary>
        <WeightsInput v-model="weights" />
        <div class="my-weights-actions">
          <MyWeightsActions />
        </div>
      </details>
    </template>

    <InfraMap @ready="map = $event" />
    <template #tools>
      <SavedLocationList
        v-model:open="locationListOpen"
        @select="(item) => showPoint(item.lat, item.lng)"
      />
      <SavedRegionList
        v-model:open="regionListOpen"
        :active-adm-code="shownRegion?.admCode ?? null"
        @select="toggleRegion"
      />
    </template>

    <CompareResultModal
      v-if="compareResult"
      :result="compareResult"
      :nickname="auth.user?.nickname ?? ''"
      @close="closeResult"
    />
  </MapPageLayout>
</template>

<style scoped>
.weights {
  margin-top: 16px;
  padding-top: 12px;
  border-top: 1px solid #e5e7eb;
}
.weights summary {
  margin-bottom: 8px;
  cursor: pointer;
  font-size: 14px;
}
.my-weights-actions {
  margin-top: 12px;
}
</style>