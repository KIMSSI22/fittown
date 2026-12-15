<script setup>
import { shallowRef } from 'vue'
import { storeToRefs } from 'pinia'
import InfraMap from '@/components/map/InfraMap.vue'
import AnalysisResult from '@/components/location/AnalysisResult.vue'
import PlaceSearch from '@/components/location/PlaceSearch.vue'
import { useWeightsStore } from '@/stores/weights'
import { useLocationAnalysis } from '@/composables/useLocationAnalysis'

const map = shallowRef(null)
const { weights } = storeToRefs(useWeightsStore())
const { point, result, loading, error } = useLocationAnalysis(map, weights)
</script>

<template>
  <div class="tab-page">
    <aside class="panel">
      <h2>어디 인프라를 계산할까요?</h2>
      <PlaceSearch :map="map" />

      <h3>검색한 위치의 인프라 정보</h3>
      <p v-if="!point">지도에서 분석할 위치를 눌러 주세요</p>
      <p v-else-if="loading">분석 중...</p>
      <p v-else-if="error">{{ error }}</p>
      <AnalysisResult v-else-if="result" :result="result" />
    </aside>
    <section class="map-area"><InfraMap @ready="map = $event" /></section>
  </div>
</template>

<style scoped>
.tab-page {
  display: flex;
  height: 100%;
}
.panel {
  width: 360px;
  padding: 16px;
  border-right: 1px solid #e5e7eb;
  overflow-y: auto;
}
.map-area {
  flex: 1;
}
</style>