<script setup>
import { computed } from 'vue'
import { analysisRows, levelOf } from '@/utils/analysisRows'

const props = defineProps({
  result: { type: Object, required: true },
})

const rows = computed(() =>
  analysisRows(props.result).map((r) => ({ ...r, level: levelOf(r.score) })),
)
</script>

<template>
  <div class="analysis-result">
    <p class="dong">{{ result.dongName }}</p>
    <ul class="rows">
      <li v-for="r in rows" :key="r.key" class="row" :class="r.level">
        <span class="label">{{ r.label }}</span>
        <span class="value">
          {{ r.value }}
          <small v-if="r.note">{{ r.note }}</small>
        </span>
      </li>
    </ul>
    <div class="total">
      <strong>총 {{ result.totalScore }}점</strong>
      <span class="hint">도보 거리 기준, 2km 이상은 '2km 이상'으로 표시</span>
    </div>
  </div>
</template>

<style scoped>
.dong {
  margin: 0 0 8px;
  color: #6b7280;
  font-size: 13px;
}
.rows {
  display: flex;
  flex-direction: column;
  gap: 6px;
  margin: 0;
  padding: 0;
  list-style: none;
}
.row {
  display: flex;
  justify-content: space-between;
  padding: 8px 12px;
  border: 1px solid #d1d5db;
  border-radius: 6px;
  font-size: 14px;
}
.row.good {
  background: #bbf7d0;
}
.row.mid {
  background: #fef9c3;
}
.row.bad {
  background: #fecaca;
}
.value small {
  margin-left: 4px;
  color: #6b7280;
  font-size: 11px;
}
.total {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  margin-top: 12px;
}
.total strong {
  font-size: 18px;
}
.hint {
  color: #6b7280;
  font-size: 11px;
}
</style>