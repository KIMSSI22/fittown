<script setup>
import { DEFAULT_WEIGHTS, WEIGHT_ITEMS, WEIGHT_LEVELS } from '@/constants/weights'

// v-model 로 6개 항목 중요도 객체를 주고받는다. 예: { convenience: 2, busStop: 3, ... }
const weights = defineModel({ type: Object, default: () => ({ ...DEFAULT_WEIGHTS }) })

defineProps({
  disabled: { type: Boolean, default: false },
})

function select(key, value) {
  // 객체 안의 값만 바꾸면 부모가 모를 수 있어서, 새 객체로 바꿔 넣는다
  weights.value = { ...weights.value, [key]: value }
}
</script>

<template>
  <div class="weights-input">
    <div
      v-for="item in WEIGHT_ITEMS"
      :key="item.key"
      class="row"
      role="radiogroup"
      :aria-label="`${item.label} 중요도`"
    >
      <span class="label">{{ item.label }}</span>
      <div class="levels">
        <button
          v-for="level in WEIGHT_LEVELS"
          :key="level.value"
          type="button"
          role="radio"
          class="level"
          :class="[`lv${level.value}`, { on: weights[item.key] === level.value }]"
          :aria-checked="weights[item.key] === level.value"
          :disabled="disabled"
          @click="select(item.key, level.value)"
        >
          {{ level.label }}
        </button>
      </div>
    </div>
  </div>
</template>

<style scoped>
.weights-input {
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.row {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.label {
  font-size: 14px;
  color: #374151;
}
.levels {
  display: flex;
}
.level {
  width: 44px;
  padding: 6px 0;
  border: 1px solid #d1d5db;
  background: #fff;
  color: #6b7280;
  font-size: 13px;
  cursor: pointer;
}
.level + .level {
  border-left: none;
}
.level:first-child {
  border-radius: 6px 0 0 6px;
}
.level:last-child {
  border-radius: 0 6px 6px 0;
}
/* 고른 칸 색: 상 초록, 중 노랑, 하 회색 (지역 추천 AI 결과 화면과 같은 색) */
.level.on.lv3 {
  background: #bbf7d0;
  color: #166534;
}
.level.on.lv2 {
  background: #fef9c3;
  color: #854d0e;
}
.level.on.lv1 {
  background: #e5e7eb;
  color: #374151;
}
.level:disabled {
  cursor: default;
  opacity: 0.6;
}
</style>