import http from './http'

// 댓글 (목록은 누구나, 작성/수정/삭제는 로그인 필요)

/**
 * 댓글 목록. 최상위 댓글을 오래된 순으로 size 개씩, 각자의 대댓글(replies)을 함께 준다. page는 1부터.
 * 삭제된 최상위 댓글은 대댓글이 남아 있을 때만 { deleted: true, nickname: null, content: null } 로 온다.
 * @returns {Promise<{
 *   totalCount: number, topLevelTotal: number, page: number, size: number, hasNext: boolean,
 *   comments: Comment[]
 * }>}
 *   Comment = { id, nickname, isPostAuthor, content, deleted, createdAt, canEdit, canDelete,
 *               replies?: Comment[] }  (replies 는 최상위 댓글에만 있다)
 */
export async function fetchComments(postId, { page = 1, size = 10 } = {}) {
  const { data } = await http.get(`/posts/${postId}/comments`, { params: { page, size } })
  return data
}

/**
 * 작성. 대댓글이면 parentId 에 부모 댓글 id. 내용은 앞뒤 공백을 뺀 1~500자.
 * @returns {Promise<{ id: number }>}
 */
export async function createComment(postId, { content, parentId = null }) {
  const { data } = await http.post(`/posts/${postId}/comments`, { content, parentId })
  return data
}

// 수정 (작성자만)
export async function updateComment(id, content) {
  await http.put(`/comments/${id}`, { content })
}

// 삭제 (작성자 또는 관리자). 이미 삭제된 댓글이어도 성공(204)
export async function deleteComment(id) {
  await http.delete(`/comments/${id}`)
}