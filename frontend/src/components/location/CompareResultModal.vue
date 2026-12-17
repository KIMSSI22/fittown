<script setup>
import { computed, nextTick, onMounted, ref } from 'vue'

import { analysisRows } from '@/utils/analysisRows'

// 위치 비교 결과 팝업 (UI 시안 "위치 비교 클릭").
// 위: 위치별 AI 설명 / 가운데: 6개 항목 표 (더 나은 쪽 초록) / 아래: 결론
const props = defineProps({
  result: { type: Object, required: true }, // 비교 API 응답 { a, b, better, report }
  nickname: { type: String, default: '' },
})
const emit = defineEmits(['close'])

const dialog = ref(null)
onMounted(async () => {
  await nextTick()
  dialog.value?.focus() // Esc 로 바로 닫을 수 있게
})

// 같은 항목끼리 점수를 비교해 더 높은 쪽을 표시 (같으면 둘 다 표시 안 함)
const table = computed(() => {
  const rowsA = analysisRows(props.result.a.analysis)
  const rowsB = Object.fromEntries(analysisRows(props.result.b.analysis).map((r) => [r.key, r]))
  return rowsA
    .filter((a) => rowsB[a.key])
    .map((a) => {
      const b = rowsB[a.key]
      return { key: a.key, a, b, aWins: a.score > b.score, bWins: b.score > a.score }
    })
})

// 결론 문장은 우리 총점으로 만든다. 닉네임과 별칭은 AI 에 보내지 않고 화면에서만 붙인다
const verdict = computed(() => {
  const { a, b, better } = props.result
  if (better === 'TIE') return '두 후보의 총점이 같아요.'
  const winner = better === 'A' ? a.alias : b.alias
  const who = props.nickname ? `${props.nickname}님에게는` : '설정한 중요도로는'
  return `두 후보를 비교해 보았을 때, ${who} '${winner}' 쪽이 더 잘 맞아요.`
})
</script>

<template>
  <Teleport to="body">
    <div class="backdrop" @click.self="emit('close')">
      <div
        ref="dialog"
        class="dialog"
        role="dialog"
        aria-modal="true"
        aria-labelledby="compare-title"
        tabindex="-1"
        @keydown.esc="emit('close')"
      >
        <button type="button" class="close" aria-label="닫기" @click="emit('close')">×</button>
        <h3 id="compare-title">인프라 점수 기반 AI 분석 결과</h3>

        <div class="columns">
          <section v-for="(side, i) in [result.a, result.b]" :key="side.id" class="summary">
            <h4>위치 {{ i + 1 }} : {{ side.alias }}</h4>
            <p class="score">총 {{ side.analysis.totalScore }}점 · {{ side.analysis.dongName }}</p>
            <p>{{ i === 0 ? result.report.summaryA : result.report.summaryB }}</p>
          </section>
        </div>

        <table>
          <thead>
            <tr>
              <th scope="col">항목</th>
              <th scope="col">위치 1</th>
              <th scope="col">위치 2</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="row in table" :key="row.key">
              <th scope="row">{{ row.a.label }}</th>
              <td :class="{ win: row.aWins }">
                {{ row.a.value }} <small v-if="row.a.note">{{ row.a.note }}</small>
              </td>
              <td :class="{ win: row.bWins }">
                {{ row.b.value }} <small v-if="row.b.note">{{ row.b.note }}</small>
              </td>
            </tr>
          </tbody>
        </table>
        <p class="hint">도보 거리 기준, 2km 이상은 '2km 이상'으로 표시 · 초록은 더 나은 쪽</p>

        <div class="conclusion">
          <strong>{{ verdict }}</strong>
          <p>{{ result.report.conclusion }}</p>
          <p class="ai-note">
            AI가 위 점수를 바탕으로 쓴 설명이에요. 숫자는 표를 기준으로 봐 주세요.
          </p>
        </div>
      </div>
    </div>
  </Teleport>
</template>

<style scoped>
.backdrop {
  position: fixed;
  inset: 0;
  z-index: 900; /* 알림(1000)보다 아래 */
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgb(0 0 0 / 0.4);
}
.dialog {
  position: relative;
  box-sizing: border-box;
  width: 680px;
  max-width: calc(100vw - 32px);
  max-height: calc(100vh - 32px);
  padding: 24px;
  overflow-y: auto;
  border-radius: 10px;
  background: #fff;
  outline: none;
}
.close {
  position: absolute;
  top: 12px;
  right: 12px;
  width: 32px;
  height: 32px;
  border: none;
  background: none;
  font-size: 22px;
  cursor: pointer;
}
h3 {
  margin: 0 0 16px;
  text-align: center;
}
.columns {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
}
.summary {
  padding: 12px 14px;
  border-radius: 8px;
  background: #f3f4f6;
  font-size: 14px;
  line-height: 1.6;
}
.summary h4 {
  margin: 0 0 4px;
  font-size: 15px;
}
.summary p {
  margin: 0;
}
.summary .score {
  margin-bottom: 6px;
  color: #6b7280;
  font-size: 12px;
}
table {
  width: 100%;
  margin-top: 16px;
  border-collapse: separate;
  border-spacing: 0 4px;
  font-size: 14px;
}
th,
td {
  padding: 6px 10px;
  text-align: center;
}
tbody th {
  font-weight: 500;
  text-align: left;
}
td {
  border: 1px solid #d1d5db;
  border-radius: 6px;
}
td.win {
  background: #bbf7d0;
}
td small {
  color: #6b7280;
  font-size: 11px;
}
.hint {
  margin: 4px 0 0;
  color: #6b7280;
  font-size: 11px;
  text-align: center;
}
.conclusion {
  margin-top: 16px;
  font-size: 15px;
  line-height: 1.6;
}
.conclusion p {
  margin: 4px 0 0;
}
.ai-note {
  color: #9ca3af;
  font-size: 11px;
}
</style>