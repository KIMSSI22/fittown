import { computed, ref, toValue } from 'vue'

import { createComment, deleteComment, fetchComments, updateComment } from '@/api/comments'
import { useToastStore } from '@/stores/toast'

const PAGE_SIZE = 10

// 한 게시글의 댓글 목록 상태. postId 는 숫자, ref, getter 중 무엇이든 된다.
// comments 는 최상위 댓글 배열이고, 대댓글은 각 댓글의 replies 에 들어 있다.
export function useComments(postId) {
  const toast = useToastStore()

  const comments = ref([])
  const totalCount = ref(0) // 화면의 "댓글 N" (대댓글 포함)
  const topLevelTotal = ref(0) // 더보기 남은 개수 계산용 (삭제 자리표시 포함)
  const page = ref(0) // 지금까지 불러온 마지막 페이지. 0 이면 아직 안 불러옴
  const hasNext = ref(false)
  const loading = ref(false)
  const submitting = ref(false) // 작성, 수정, 삭제 요청 중
  let seq = 0 // 늦게 도착한 옛 응답을 버리기 위한 번호

  // 더보기 버튼에 보여 줄 남은 최상위 댓글 수
  const remaining = computed(() => Math.max(topLevelTotal.value - comments.value.length, 0))

  function applyMeta(data, lastPage) {
    totalCount.value = data.totalCount
    topLevelTotal.value = data.topLevelTotal
    hasNext.value = data.hasNext
    page.value = lastPage
  }

  // 1페이지부터 다시 불러온다.
  // all 이면 끝까지 (작성, 삭제 뒤. 오래된 순이라 새 댓글이 맨 끝에 있다),
  // 아니면 지금까지 펼친 페이지까지 (로그인 상태가 바뀌어 수정/삭제 버튼만 다시 계산할 때)
  async function reload({ all = false } = {}) {
    const mySeq = ++seq
    const lastPage = all ? Infinity : Math.max(page.value, 1)
    loading.value = true
    try {
      const list = []
      let current = 0
      let data
      do {
        current += 1
        data = await fetchComments(toValue(postId), { page: current, size: PAGE_SIZE })
        if (mySeq !== seq) return
        list.push(...data.comments)
      } while (data.hasNext && current < lastPage)
      comments.value = list
      applyMeta(data, current)
    } catch (e) {
      if (mySeq === seq) toast.show(e.message, 'error')
    } finally {
      if (mySeq === seq) loading.value = false
    }
  }

  // 다음 페이지를 목록 뒤에 붙인다
  async function loadMore() {
    if (!hasNext.value || loading.value) return
    const mySeq = ++seq
    const next = page.value + 1
    loading.value = true
    try {
      const data = await fetchComments(toValue(postId), { page: next, size: PAGE_SIZE })
      if (mySeq !== seq) return
      // 그사이 다른 사람이 댓글을 지워 페이지 경계가 밀리면 같은 댓글이 다시 올 수 있다
      const known = new Set(comments.value.map((c) => c.id))
      comments.value = [...comments.value, ...data.comments.filter((c) => !known.has(c.id))]
      applyMeta(data, next)
    } catch (e) {
      if (mySeq === seq) toast.show(e.message, 'error')
    } finally {
      if (mySeq === seq) loading.value = false
    }
  }

  // 작성, 수정, 삭제 요청을 보내고 목록을 다시 불러온다.
  // 성공하면 true (입력창을 비우거나 닫을 수 있게), 실패하면 토스트를 띄우고 false
  async function mutate(request, reloadOptions) {
    if (submitting.value) return false
    submitting.value = true
    try {
      await request()
      await reload(reloadOptions)
      return true
    } catch (e) {
      toast.show(e.message, 'error')
      return false
    } finally {
      submitting.value = false
    }
  }

  // 작성. 대댓글이면 parentId. 오래된 순이라 새 댓글은 맨 끝에 있어서 끝까지 다시 불러온다
  function create(content, parentId = null) {
    return mutate(() => createComment(toValue(postId), { content, parentId }), { all: true })
  }

  // 수정. 자리는 그대로라 펼쳐 둔 페이지까지만 다시 불러온다
  function update(id, content) {
    return mutate(() => updateComment(id, content), {})
  }

  // 삭제. 자리표시가 생기거나 사라지면서 뒤 페이지가 당겨질 수 있어 끝까지 다시 불러온다
  function remove(id) {
    return mutate(() => deleteComment(id), { all: true })
  }

  return {
    comments,
    totalCount,
    hasNext,
    loading,
    submitting,
    remaining,
    reload,
    loadMore,
    create,
    update,
    remove,
  }
}