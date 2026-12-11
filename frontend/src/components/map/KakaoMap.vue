<script setup>
import { onMounted, ref, shallowRef } from 'vue'
import { loadKakaoMap } from '@/utils/kakaoLoader'

const props = defineProps({
  center: { type: Object, default: () => ({ lat: 36.3504, lng: 127.3845 }) }, // 대전시청
  level: { type: Number, default: 5 },
})
const emit = defineEmits(['ready'])

const container = ref(null)
const map = shallowRef(null) // 지도 객체는 shallowRef: 깊은 반응형으로 감싸면 느려지고 오류 남

onMounted(async () => {
  const kakao = await loadKakaoMap()
  map.value = new kakao.maps.Map(container.value, {
    center: new kakao.maps.LatLng(props.center.lat, props.center.lng),
    level: props.level,
  })
  emit('ready', map.value) // 부모 화면에서 마커, 폴리곤을 그릴 때 사용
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
