<script setup>
import { ref, shallowRef } from 'vue'
import KakaoMap from './KakaoMap.vue'
import InfraFilterBar from './InfraFilterBar.vue'
import { useInfraLayer } from '@/composables/useInfraLayer'

// 카카오 지도 + 위쪽 인프라 필터 + 시설 마커. 지역 추천, 위치 분석, 길찾기 탭에서 같이 쓴다.
const props = defineProps({
  center: { type: Object, default: undefined },
  level: { type: Number, default: undefined },
})
const emit = defineEmits(['ready'])

const map = shallowRef(null)
const selected = ref([])
const { loading, tooWide, error } = useInfraLayer(map, selected)

function onReady(m) {
  map.value = m
  emit('ready', m) // 각 화면에서 자기 마커, 폴리곤을 따로 그릴 때 사용
}

defineExpose({ map })
</script>

<template>
  <div class="infra-map">
    <KakaoMap v-bind="props" @ready="onReady" />
    <div class="overlay">
      <InfraFilterBar v-model="selected" />
      <p v-if="tooWide" class="status">지도를 확대하면 시설이 보여요</p>
      <p v-else-if="error" class="status error">{{ error }}</p>
      <p v-else-if="loading" class="status">불러오는 중...</p>
    </div>
  </div>
</template>

<style scoped>
.infra-map {
  position: relative;
  width: 100%;
  height: 100%;
}
.overlay {
  position: absolute;
  top: 12px;
  left: 12px;
  right: 12px;
  z-index: 10; /* 지도 위에 보이도록 */
  pointer-events: none; /* 빈 곳은 지도를 그대로 드래그할 수 있게 */
}
.overlay > * {
  pointer-events: auto;
}
.status {
  display: inline-block;
  margin: 8px 0 0;
  padding: 4px 10px;
  border-radius: 6px;
  background: rgba(17, 24, 39, 0.75);
  color: #fff;
  font-size: 12px;
}
.status.error {
  background: rgba(220, 38, 38, 0.85);
}
</style>