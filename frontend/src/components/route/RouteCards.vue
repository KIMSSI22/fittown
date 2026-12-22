<script setup>
// 지도 아래쪽 경로 카드 3개 (안전 우선, 거리 우선, 큰 길 우선). 누르면 그 경로를 고른다.
const selectedType = defineModel({ type: String, default: 'SAFE' })
defineProps({
  routes: { type: Array, required: true },
})

const TITLE = { SAFE: '안전 우선', SHORTEST: '거리 우선', MAIN_ROAD: '큰 길 우선' }

function minutes(sec) {
  return Math.max(1, Math.round(sec / 60))
}

function distance(m) {
  return m >= 1000 ? `${(m / 1000).toFixed(1)}km` : `${m}m`
}
</script>

<template>
  <div class="route-cards">
    <button
      v-for="route in routes"
      :key="route.type"
      type="button"
      class="card"
      :class="{ on: route.type === selectedType }"
      :aria-pressed="route.type === selectedType"
      @click="selectedType = route.type"
    >
      <span class="title">{{ TITLE[route.type] }}</span>
      <span class="time">{{ minutes(route.timeSec) }}분</span>
      <span class="dist">{{ distance(route.distanceM) }}</span>
      <span class="detail">안전 {{ route.safetyScore }}점</span>
      <span class="detail">주변 CCTV {{ route.cctvCount }}대 · 경찰 {{ route.policeCount }}곳</span>
      <span class="detail">
        횡단보도 {{ route.crosswalkCount }} · 계단 {{ route.stairsCount }}
        <template v-if="route.underpassCount"> · 지하보도 {{ route.underpassCount }}</template>
      </span>
    </button>
  </div>
</template>

<style scoped>
.route-cards {
  position: absolute;
  right: 16px;
  bottom: 16px;
  left: 40px; /* 패널 접기 버튼을 피한다 */
  z-index: 20; /* 지도 위에 */
  display: flex;
  justify-content: center;
  gap: 12px;
  pointer-events: none; /* 카드 사이 빈 곳은 지도를 누를 수 있게 */
}
.card {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 2px;
  width: 170px;
  padding: 12px 14px;
  border: 1px solid #d1d5db;
  border-radius: 12px;
  background: #f3f4f6;
  text-align: left;
  cursor: pointer;
  pointer-events: auto;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.15);
}
.card.on {
  border-color: #2563eb;
  background: #bfdbfe;
}
.title {
  font-size: 13px;
  font-weight: 600;
}
.time {
  font-size: 22px;
  font-weight: 700;
}
.dist {
  font-size: 12px;
  color: #374151;
}
.detail {
  margin-top: 2px;
  font-size: 11px;
  color: #4b5563;
}
</style>