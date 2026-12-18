// 게시글 말머리. code는 서버와 같은 값이고, label은 화면에 보이는 이름이다.
export const CATEGORIES = [
  { code: 'COMPARE', label: '동네 비교' },
  { code: 'TRANSPORT', label: '교통·소요시간' },
  { code: 'PARKING', label: '주차' },
  { code: 'SCHOOL', label: '학교·학원' },
  { code: 'LIVING', label: '생활·편의' },
  { code: 'ETC', label: '기타' },
]

export function categoryLabel(code) {
  return CATEGORIES.find((category) => category.code === code)?.label ?? code
}