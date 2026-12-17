<script setup>
import { shallowRef } from 'vue'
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
import { useWeightsStore } from '@/stores/weights'
import { useLocationAnalysis } from '@/composables/useLocationAnalysis'
import { useLocationCompare } from '@/composables/useLocationCompare'
import { useAuthStore } from '@/stores/auth'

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
      </details>
    </template>

    <InfraMap @ready="map = $event" />
    <SavedLocationList @select="(item) => showPoint(item.lat, item.lng)" />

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
</style>