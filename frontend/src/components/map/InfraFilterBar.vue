<script setup>
import { INFRA_CATEGORIES } from '@/constants/infra'

// v-model 로 선택된 카테고리 코드 배열을 주고받는다. 예: ['CONVENIENCE', 'POLICE']
const selected = defineModel({ type: Array, default: () => [] })

function toggle(code) {
  selected.value = selected.value.includes(code)
    ? selected.value.filter((c) => c !== code)
    : [...selected.value, code]
}
</script>

<template>
  <div class="infra-filter">
    <button
      v-for="c in INFRA_CATEGORIES"
      :key="c.code"
      type="button"
      class="chip"
      :class="{ on: selected.includes(c.code) }"
      :style="selected.includes(c.code) ? { background: c.color, borderColor: c.color } : null"
      :aria-pressed="selected.includes(c.code)"
      @click="toggle(c.code)"
    >
      <span class="dot" :style="{ background: c.color }" />
      {{ c.label }}
    </button>
  </div>
</template>

<style scoped>
.infra-filter {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}
.chip {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 6px 12px;
  border: 1px solid #d1d5db;
  border-radius: 999px;
  background: #fff;
  color: #374151;
  font-size: 13px;
  cursor: pointer;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.12);
}
.chip.on {
  color: #fff;
}
.chip.on .dot {
  background: #fff !important;
}
.dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
}
</style>