// 지역 비교 결과(한 지역) → 비교 팝업 표의 줄들. 위치 분석용 analysisRows 와 응답 모양이 달라 따로 둔다.

const GRADE_LABEL = { HIGH: '상', MID: '중', LOW: '하' }

// UI 시안 순서: 편의점, 정류장, 병원, 안전수준, 공원, 음식점
const ORDER = ['CONVENIENCE', 'BUS_STOP', 'HOSPITAL', 'SAFETY', 'PARK', 'RESTAURANT']

/** @returns {{ key, label, value, note, score }[]} score 는 더 나은 쪽을 가를 때 쓴다 */
export function regionRows(item) {
  const byCode = Object.fromEntries(item.categories.map((c) => [c.categoryCode, c]))

  const row = (code) => {
    if (code === 'SAFETY') {
      const s = item.safety
      return {
        key: code,
        label: '안전수준',
        value: GRADE_LABEL[s.grade],
        note: `CCTV ${s.cctvCount.toLocaleString()}대 · 경찰 ${s.policeCount}곳`,
        score: s.score,
      }
    }
    const c = byCode[code]
    if (!c) return null
    return {
      key: code,
      label: c.categoryName,
      value: `${c.count.toLocaleString()}곳`,
      note: `${c.densityPerKm2}/km²`,
      score: c.score,
    }
  }

  return ORDER.map(row).filter(Boolean)
}