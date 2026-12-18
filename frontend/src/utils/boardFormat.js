const pad = (n) => String(n).padStart(2, '0')

// 2026-12-10T09:42:00 → 2026.12.10
export function formatDate(iso) {
  const d = new Date(iso)
  return `${d.getFullYear()}.${pad(d.getMonth() + 1)}.${pad(d.getDate())}`
}

// 24시간 안에 쓴 글인가 (N 뱃지)
export function isNew(iso) {
  return Date.now() - new Date(iso).getTime() < 24 * 60 * 60 * 1000
}

// 2026-12-10T09:42:00 → 2026.12.10 09:42
export function formatDateTime(iso) {
  const d = new Date(iso)
  return `${formatDate(iso)} ${pad(d.getHours())}:${pad(d.getMinutes())}`
}