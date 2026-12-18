import http from './http'

// 게시글 (목록과 상세는 누구나, 작성/수정/삭제는 로그인 필요)

/**
 * 게시글 목록. page는 1부터.
 * notices(공지)는 조건과 상관없이 항상 같고, total은 조건에 맞는 일반 글 개수(공지 제외)다.
 * @param {{ page?: number, size?: number, category?: string, sidoCode?: string,
 *   sigunguCode?: string, admCode?: string, searchType?: 'ALL'|'TITLE'|'CONTENT', keyword?: string }} params
 * @returns {Promise<{
 *   notices: PostListItem[], posts: PostListItem[],
 *   total: number, page: number, size: number, totalPages: number
 * }>}
 *   PostListItem = { id, category, notice, title, authorNickname, commentCount, viewCount,
 *                    createdAt, sidoName, sigunguName, dongName }
 */
export async function fetchPosts(params = {}) {
  // 빈 값은 보내지 않는다
  const query = Object.fromEntries(
    Object.entries(params).filter(([, value]) => value !== undefined && value !== null && value !== ''),
  )
  const { data } = await http.get('/posts', { params: query })
  return data
}

/**
 * 게시글 상세. 기본은 열 때마다 조회수가 1 오른다. 없거나 삭제된 글은 404.
 * 수정 화면처럼 내용만 불러올 때는 { countView: false }로 조회수 증가를 막는다.
 * @returns {Promise<{
 *   id, category, notice, title, content, sidoCode, sigunguCode, admCode,
 *   sidoName, sigunguName, dongName, authorNickname, viewCount, commentCount,
 *   createdAt, updatedAt: string|null, canEdit: boolean, canDelete: boolean
 * }>}
 */
export async function fetchPost(id, { countView = true } = {}) {
  const { data } = await http.get(`/posts/${id}`, {
    params: countView ? {} : { countView: false },
  })
  return data
}

/**
 * 작성. 지역은 가장 낮은 단계만 보내도 된다. notice는 관리자만 true 가능(아니면 403).
 * @param {{ category: string, sidoCode?: string, sigunguCode?: string, admCode?: string,
 *   title: string, content: string, notice: boolean }} body
 * @returns {Promise<{ id: number }>}
 */
export async function createPost(body) {
  const { data } = await http.post('/posts', body)
  return data
}

// 수정 (작성자만). 요청 본문은 작성과 같다. 공지 여부를 바꾸는 것은 관리자만 가능
export async function updatePost(id, body) {
  await http.put(`/posts/${id}`, body)
}

// 삭제 (작성자 또는 관리자)
export async function deletePost(id) {
  await http.delete(`/posts/${id}`)
}