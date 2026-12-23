<script setup>
import { ref, shallowRef, watch } from 'vue'
import InfraMap from '@/components/map/InfraMap.vue'
import MapPageLayout from '@/components/layout/MapPageLayout.vue'
import RegionSearchForm from '@/components/region/RegionSearchForm.vue'
import RegionResultList from '@/components/region/RegionResultList.vue'
import SavedRegionList from '@/components/region/SavedRegionList.vue'
import { recommendRegions } from '@/api/regions'
import { useRegionLayer } from '@/composables/useRegionLayer'
import { useAuthStore } from '@/stores/auth'
import { useSavedRegionsStore } from '@/stores/savedRegions'
import { useChatRegionStore } from '@/stores/chatRegion'
import { useToastStore } from '@/stores/toast'
import { storeToRefs } from 'pinia'
import RegionComparePicker from '@/components/region/RegionComparePicker.vue'
import { useRegionCompare } from '@/composables/useRegionCompare'
import { useWeightsStore } from '@/stores/weights'
import RegionCompareModal from '@/components/region/RegionCompareModal.vue'
import { useCompareHighlight } from '@/composables/useCompareHighlight'

const auth = useAuthStore()
const savedRegions = useSavedRegionsStore()
const toast = useToastStore()

const mode = ref('form') // 'form'(조건 설정) | 'result'(추천 결과)
const map = shallowRef(null)
const results = shallowRef([]) // 경계 좌표가 커서 깊은 반응형으로 만들지 않는다
const extraRegion = shallowRef(null) // 저장된 지역에서 불러온, 추천 결과에 없는 동 (선택된 동일 때만 둔다)
const selectedAdmCode = ref(null)
const loading = ref(false)
const error = ref(null)
const pendingAdmCode = ref(null) // 저장·해제 요청 중인 동. 한 번에 하나만 처리한다
let requestSeq = 0 // 연달아 눌렀을 때 늦게 도착한 옛 응답을 버리기 위한 번호

// 로그인한 상태면 저장 목록을 미리 불러서 "저장됨" 표시가 처음부터 맞게 한다.
// flush: 'post' → 저장 스토어가 사용자 변경 때 목록을 비우는 일이 끝난 뒤에 불러온다.
watch(
  () => auth.isLoggedIn,
  (loggedIn) => {
    if (loggedIn) savedRegions.load().catch(() => {})
  },
  { immediate: true, flush: 'post' },
)

// 저장 버튼 상태 (목록과 말풍선이 같이 쓴다)
function saveAction(region) {
  if (!auth.isLoggedIn) return { visible: false }
  const saved = savedRegions.isSaved(region.admCode)
  const busy = pendingAdmCode.value !== null
  return {
    visible: true,
    saved,
    disabled: busy,
    label: pendingAdmCode.value === region.admCode ? '처리 중...' : saved ? '저장됨' : '저장',
    title: saved ? '눌러서 저장 해제' : '이 지역 저장',
  }
}

async function toggleSave(region) {
  if (pendingAdmCode.value !== null) return
  pendingAdmCode.value = region.admCode
  try {
    if (savedRegions.isSaved(region.admCode)) {
      await savedRegions.remove(region.admCode)
      toast.show('저장을 해제했어요', 'success')
    } else {
      await savedRegions.save(region)
      toast.show(`'${region.dongName}'을(를) 저장했어요`, 'success')
    }
  } catch (e) {
    toast.show(e.message, 'error') // 예: 저장은 최대 10개까지 할 수 있어요 / 이미 저장한 지역이에요
  } finally {
    pendingAdmCode.value = null
  }
}

// 목록이나 지도에서 동을 고르거나(null 이면 선택 해제) 말풍선을 닫을 때.
// 추가 지역은 그 동이 선택돼 있는 동안만 보여 준다.
function selectRegion(admCode) {
  selectedAdmCode.value = admCode
  if (extraRegion.value && extraRegion.value.admCode !== admCode) extraRegion.value = null
}

// "저장된 지역" 목록에서 항목을 눌렀을 때
function onSavedSelect(item) {
  const inResults = results.value.some((r) => r.admCode === item.admCode)
  extraRegion.value = inResults ? null : item // 이미 추천 결과에 있으면 그 결과를 그대로 선택한다
  selectedAdmCode.value = item.admCode
}

// 챗봇 답변에서 "지도에서 보기"를 눌렀을 때. 저장된 지역을 누른 것과 똑같이 보여 준다
const chatRegion = useChatRegionStore()
watch(
  () => chatRegion.region,
  (region) => {
    if (!region) return
    onSavedSelect(region)
    chatRegion.clear()
  },
  { immediate: true },
)

const { weights } = storeToRefs(useWeightsStore())
const {
  codeA,
  codeB,
  pickedA,
  pickedB,
  canCompare,
  result: compareResult,
  loading: compareLoading,
  compare,
  closeResult,
} = useRegionCompare(weights)

useCompareHighlight(map, pickedA, pickedB)

useRegionLayer(map, results, selectedAdmCode, selectRegion, {
  extraRef: extraRegion,
  saveAction,
  onToggleSave: toggleSave,
})

async function onSubmit(params) {
  const seq = ++requestSeq
  loading.value = true
  error.value = null
  try {
    const list = await recommendRegions(params)
    if (seq !== requestSeq) return
    results.value = list
    extraRegion.value = null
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
  extraRegion.value = null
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
        :pending-adm-code="pendingAdmCode"
        @select="selectRegion"
        @back="backToForm"
        @toggle-save="toggleSave"
      />
      <RegionComparePicker
        v-model:code-a="codeA"
        v-model:code-b="codeB"
        :can-compare="canCompare"
        :loading="compareLoading"
        @compare="compare"
      />
    </template>
    <InfraMap @ready="map = $event" />
    <template #tools>
      <SavedRegionList :active-adm-code="selectedAdmCode" @select="onSavedSelect" />
    </template>
    <RegionCompareModal
      v-if="compareResult"
      :result="compareResult"
      :nickname="auth.user?.nickname ?? ''"
      @close="closeResult"
    />
  </MapPageLayout>
</template>