<script setup>
defineProps({
  results: { type: Array, required: true },
  selectedAdmCode: { type: String, default: null },
})
const emit = defineEmits(['select', 'back'])

// '대전광역시' → '대전' (정의서의 "1. 대전 유성구 탄방동" 표기)
function shortSido(name) {
  return name.replace(/(특별자치시|특별자치도|특별시|광역시)$/, '')
}
</script>

<template>
  <section class="result">
    <button type="button" class="back" @click="emit('back')">‹ 조건 설정으로</button>
    <h2 class="title">설정한 조건에 맞는 추천 리스트</h2>

    <p v-if="results.length === 0" class="empty">조건에 맞는 지역이 없어요</p>
    <ol v-else class="list">
      <li v-for="r in results" :key="r.admCode">
        <button
          type="button"
          class="item"
          :class="{ on: r.admCode === selectedAdmCode }"
          @click="emit('select', r.admCode)"
        >
          <span class="name">{{ r.rank }}. {{ shortSido(r.sidoName) }} {{ r.sigunguName }} {{ r.dongName }}</span>
          <span class="score">{{ r.score }}점</span>
        </button>
      </li>
    </ol>
  </section>
</template>

<style scoped>
.back {
  padding: 0;
  border: none;
  background: none;
  color: #6b7280;
  font-size: 13px;
  cursor: pointer;
}
.title {
  margin: 8px 0 16px;
  font-size: 16px;
}
.empty {
  color: #6b7280;
  font-size: 14px;
}
.list {
  display: flex;
  flex-direction: column;
  gap: 8px;
  margin: 0;
  padding: 0;
  list-style: none;
}
.item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  width: 100%;
  padding: 10px 12px;
  border: 1px solid transparent;
  border-radius: 6px;
  background: #e5e7eb;
  font-size: 14px;
  text-align: left;
  cursor: pointer;
}
.item:hover {
  background: #d1d5db;
}
.item.on {
  border-color: #ef4444;
  background: #c7d2fe;
}
.score {
  color: #4f46e5;
  font-weight: 600;
}
</style>