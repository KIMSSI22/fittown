// 위치 분석 결과 → 화면 표의 줄. 위치 분석 결과(AnalysisResult)와 위치 비교 팝업이 같이 쓴다.

const GRADE_LABEL = { HIGH: '상', MID: '중', LOW: '하' }

// 점수 → 색 (UI 시안: 초록 좋음, 노랑 보통, 빨강 나쁨)
export function levelOf(score) {
  if (score >= 80) return 'good'
  if (score >= 50) return 'mid'
  return 'bad'
}

// UI 시안 순서: 편의점, 정류장, 병원, 안전수준, 공원, 음식점
const ORDER = ['CONVENIENCE', 'BUS_STOP', 'HOSPITAL', 'SAFETY', 'PARK', 'RESTAURANT']

/** @returns {{ key, label, value, note, score }[]} */
export function analysisRows(result) {
  const byCode = Object.fromEntries(result.categories.map((c) => [c.categoryCode, c]))

  const row = (code) => {
    if (code === 'SAFETY') {
      const s = result.safety
      return {
        key: code,
        label: '안전수준',
        value: GRADE_LABEL[s.grade],
        note: `CCTV ${s.cctvCountWithin500m}대 · 경찰 ${s.policeCountWithin500m}곳`,
        score: s.score,
      }
    }
    const c = byCode[code]
    if (!c) return null
    return {
      key: code,
      label: c.categoryName,
      value: c.overTwoKm ? '2km 이상' : `${c.distanceM.toLocaleString()}m`,
      note: c.distanceType === 'STRAIGHT' ? '직선' : '',
      score: c.score,
    }
  }

  return ORDER.map(row).filter(Boolean)
}