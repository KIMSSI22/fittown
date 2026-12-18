// 같은 브라우저에서 최근에 본 글을 기억해서, 다시 열어도 조회수를 올리지 않게 한다.
// 이 브라우저(localStorage)만 기준이라 다른 브라우저나 기록 삭제 뒤에는 다시 센다.
const KEY = 'fittown.viewedPosts'
const TTL_MS = 24 * 60 * 60 * 1000 // 24시간

function read() {
  try {
    const value = JSON.parse(localStorage.getItem(KEY))
    return value && typeof value === 'object' ? value : {}
  } catch {
    return {}
  }
}

function write(map) {
  try {
    localStorage.setItem(KEY, JSON.stringify(map))
  } catch {
    // 저장소를 쓸 수 없는 환경이면 기록하지 못한다 (그때는 열 때마다 센다)
  }
}

// 이 글을 열 때 조회수를 올려야 하는가 (24시간 안에 본 글이면 false)
export function shouldCountView(postId) {
  const viewedAt = read()[postId]
  return !(viewedAt && Date.now() - viewedAt < TTL_MS)
}

// 이 글을 지금 봤다고 기록한다. 오래된 기록은 함께 지운다
export function markViewed(postId) {
  const now = Date.now()
  const map = read()
  for (const key of Object.keys(map)) {
    if (now - map[key] >= TTL_MS) delete map[key]
  }
  map[postId] = now
  write(map)
}