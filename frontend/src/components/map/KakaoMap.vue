<script setup>
import { onBeforeUnmount, onMounted, ref, shallowRef } from 'vue'
import { loadKakaoMap } from '@/utils/kakaoLoader'

const props = defineProps({
  center: { type: Object, default: () => ({ lat: 36.3504, lng: 127.3845 }) }, // 대전시청
  level: { type: Number, default: 5 },
})
const emit = defineEmits(['ready'])

const container = ref(null)
const map = shallowRef(null) // 지도 객체는 shallowRef: 깊은 반응형으로 감싸면 느려지고 오류 남

// 지도 영역 크기가 바뀌면(패널 접기, 창 크기 변경) 카카오 지도를 다시 그린다.
// 하지 않으면 늘어난 부분이 회색으로 비거나 클릭 위치가 어긋난다.
let observer = null
let frame = 0

function relayout() {
  cancelAnimationFrame(frame) // 크기가 연속으로 바뀌는 동안은 한 화면에 한 번만
  frame = requestAnimationFrame(() => {
    if (!map.value) return
    const center = map.value.getCenter()
    map.value.relayout()
    map.value.setCenter(center) // 보던 곳이 그대로 가운데에 오게
  })
}

onMounted(async () => {
  const kakao = await loadKakaoMap()
  map.value = new kakao.maps.Map(container.value, {
    center: new kakao.maps.LatLng(props.center.lat, props.center.lng),
    level: props.level,
  })
  observer = new ResizeObserver(relayout)
  observer.observe(container.value)
  emit('ready', map.value) // 부모 화면에서 마커, 폴리곤을 그릴 때 사용
})

onBeforeUnmount(() => {
  observer?.disconnect()
  cancelAnimationFrame(frame)
})

defineExpose({ map })
</script>

<template>
  <div ref="container" class="kakao-map" />
</template>

<style scoped>
.kakao-map {
  width: 100%;
  height: 100%;
}
</style>
