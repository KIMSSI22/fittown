<script setup>
import { computed } from 'vue'

const props = defineProps({
  result: { type: Object, required: true },
})

const GRADE_LABEL = { HIGH: '상', MID: '중', LOW: '하' }

// 점수 → 색 (UI 시안: 초록 좋음, 노랑 보통, 빨강 나쁨)
function levelOf(score) {
  if (score >= 80) return 'good'
  if (score >= 50) return 'mid'
  return 'bad'
}

// UI 시안 순서: 편의점, 정류장, 병원, 안전수준, 공원, 음식점
const rows = computed(() => {
  const byCode = Object.fromEntries(props.result.categories.map((c) => [c.categoryCode, c]))

  const distanceRow = (code) => {
    const c = byCode[code]
    if (!c) return null
    return {
      key: code,
      label: c.categoryName,
      value: c.overTwoKm ? '2km 이상' : `${c.distanceM.toLocaleString()}m`,
      note: c.distanceType === 'STRAIGHT' ? '직선' : '',
      level: levelOf(c.score),
    }
  }

  const s = props.result.safety
  const safetyRow = {
    key: 'SAFETY',
    label: '안전수준',
    value: GRADE_LABEL[s.grade],
    note: `CCTV ${s.cctvCountWithin500m}대`,
    level: levelOf(s.score),
  }

  return [
    distanceRow('CONVENIENCE'),
    distanceRow('BUS_STOP'),
    distanceRow('HOSPITAL'),
    safetyRow,
    distanceRow('PARK'),
    distanceRow('RESTAURANT'),
  ].filter(Boolean)
})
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