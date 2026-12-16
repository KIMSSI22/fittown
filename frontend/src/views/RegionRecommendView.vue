<script setup>
import { ref, shallowRef } from 'vue'
import InfraMap from '@/components/map/InfraMap.vue'
import MapPageLayout from '@/components/layout/MapPageLayout.vue'
import RegionSearchForm from '@/components/region/RegionSearchForm.vue'
import RegionResultList from '@/components/region/RegionResultList.vue'
import { recommendRegions } from '@/api/regions'
import { useRegionLayer } from '@/composables/useRegionLayer'

const mode = ref('form') // 'form'(조건 설정) | 'result'(추천 결과)
const map = shallowRef(null)
const results = shallowRef([]) // 경계 좌표가 커서 깊은 반응형으로 만들지 않는다
const selectedAdmCode = ref(null)
const loading = ref(false)
const error = ref(null)
let requestSeq = 0 // 연달아 눌렀을 때 늦게 도착한 옛 응답을 버리기 위한 번호

useRegionLayer(map, results, selectedAdmCode, (admCode) => {
  selectedAdmCode.value = admCode
})

async function onSubmit(params) {
  const seq = ++requestSeq
  loading.value = true
  error.value = null
  try {
    const list = await recommendRegions(params)
    if (seq !== requestSeq) return
    results.value = list
    selectedAdmCode.value = null
    mode.value = 'result'
  } catch (e) {
    if (seq === requestSeq) error.value = e.message ?? '추천을 받지 못했습니다'
  } finally {
    if (seq === requestSeq) loading.value = false
  }
}

function backToForm() {
  mode.value = 'form'
  results.value = []
  selectedAdmCode.value = null
}
</script>

<template>
  <MapPageLayout>
    <template #panel>
      <!-- v-show: 결과를 보고 돌아와도 고른 조건이 그대로 남도록 폼은 없애지 않고 숨긴다 -->
      <RegionSearchForm v-show="mode === 'form'" :loading="loading" :error="error" @submit="onSubmit" />
      <RegionResultList
        v-if="mode === 'result'"
        :results="results"
        :selected-adm-code="selectedAdmCode"
        @select="selectedAdmCode = $event"
        @back="backToForm"
      />
    </template>
    <InfraMap @ready="map = $event" />
  </MapPageLayout>
</template>