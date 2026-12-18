<script setup>
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { deletePost, fetchPost } from '@/api/posts'
import { useAuthStore } from '@/stores/auth'
import { categoryLabel } from '@/utils/boardCategories'
import { formatDateTime } from '@/utils/boardFormat'
import { markViewed, shouldCountView } from '@/utils/viewedPosts'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const post = ref(null)
const loading = ref(true)
const notFound = ref(false)
const error = ref('')
const deleting = ref(false)
const copied = ref(false)

let requestSeq = 0
async function load(id) {
  const mine = ++requestSeq
  loading.value = true
  notFound.value = false
  error.value = ''
  post.value = null
  try {
    // 로그인 복원이 끝난 뒤에 불러와야 수정/삭제 가능 여부(canEdit, canDelete)가 맞게 온다.
    // 글을 열 때마다 조회수가 오르므로, 이 함수는 글을 열 때 한 번만 부른다
    await auth.init()
    // 이 브라우저에서 24시간 안에 본 글이면 조회수를 올리지 않는다
    const countView = shouldCountView(id)
    const data = await fetchPost(id, { countView })
    if (countView) markViewed(id)
    if (mine === requestSeq) post.value = data
  } catch (e) {
    if (mine !== requestSeq) return
    if (e.status === 404) notFound.value = true
    else error.value = e.message
  } finally {
    if (mine === requestSeq) loading.value = false
  }
}

// 다른 화면으로 떠날 때도 params가 바뀌므로, 상세 화면일 때만 불러온다
watch(
  () => route.params.id,
  (id) => {
    if (route.name === 'board-detail') load(id)
  },
  { immediate: true },
)

const regionText = computed(() =>
  post.value ? [post.value.sidoName, post.value.sigunguName, post.value.dongName].filter(Boolean).join(' ') : '',
)

// 목록에서 왔으면 보던 목록(페이지, 검색 조건)으로 돌아가고, 아니면 첫 목록으로 간다
function goList() {
  if (/^\/board(\?|$)/.test(window.history.state?.back ?? '')) router.back()
  else router.push('/board')
}

async function onDelete() {
  if (!window.confirm('이 글을 삭제할까요? 삭제한 글은 되돌릴 수 없어요.')) return
  deleting.value = true
  try {
    await deletePost(post.value.id)
    router.replace('/board') // 뒤로 가기로 삭제된 글에 돌아오지 않게 한다
  } catch (e) {
    window.alert(e.message)
    deleting.value = false
  }
}

async function copyLink() {
  try {
    await navigator.clipboard.writeText(window.location.href)
    copied.value = true
    setTimeout(() => (copied.value = false), 2000)
  } catch {
    // 복사가 막힌 환경에서는 조용히 넘어간다
  }
}
</script>

<template>
  <div class="detail">
    <p v-if="loading" class="message">불러오는 중...</p>

    <div v-else-if="notFound" class="message">
      <p>삭제되었거나 없는 글이에요.</p>
      <RouterLink to="/board" class="btn">목록으로</RouterLink>
    </div>

    <p v-else-if="error" class="message error">{{ error }}</p>

    <article v-else-if="post">
      <nav class="crumb">
        <RouterLink to="/board">자유게시판</RouterLink>
        <span>›</span>
        <RouterLink :to="{ path: '/board', query: { category: post.category } }">
          {{ categoryLabel(post.category) }}
        </RouterLink>
      </nav>

      <div class="chips">
        <span v-if="post.notice" class="chip notice">공지</span>
        <span class="chip">{{ categoryLabel(post.category) }}</span>
        <span v-if="regionText" class="chip">📍 {{ regionText }}</span>
      </div>

      <h2 class="title">{{ post.title }}</h2>

      <div class="meta">
        <span class="avatar">{{ post.authorNickname.charAt(0) }}</span>
        <div class="who">
          <strong>{{ post.authorNickname }}</strong>
          <span class="time">
            {{ formatDateTime(post.createdAt) }}
            <template v-if="post.updatedAt"> · 수정일: {{ formatDateTime(post.updatedAt) }}</template>
          </span>
        </div>
        <div class="stats">
          <span>조회 {{ post.viewCount.toLocaleString() }}</span>
          <span>댓글 {{ post.commentCount }}</span>
        </div>
      </div>

      <!-- 본문은 서버에서 허용된 태그만 남기고 정리해서 저장한 HTML이다 -->
      <!-- eslint-disable-next-line vue/no-v-html -->
      <div class="content" v-html="post.content"></div>

      <div class="share">
        <button type="button" class="btn" @click="copyLink">
          {{ copied ? '✓ 링크를 복사했어요' : '🔗 공유하기' }}
        </button>
      </div>

      <div class="actions">
        <button type="button" class="btn" @click="goList">≡ 목록으로</button>
        <div class="owner">
          <RouterLink v-if="post.canEdit" :to="`/board/${post.id}/edit`" class="btn">수정</RouterLink>
          <button v-if="post.canDelete" type="button" class="btn danger" :disabled="deleting" @click="onDelete">
            삭제
          </button>
        </div>
      </div>

      <section class="comments">
        <h3>댓글 <span class="count">{{ post.commentCount }}</span></h3>
        <!-- 댓글 영역: 담당 B의 <CommentSection :post-id="post.id" />가 들어올 자리 -->
        <p class="placeholder">댓글 기능은 준비 중이에요.</p>
      </section>
    </article>
  </div>
</template>

<style scoped>
.detail {
  max-width: 860px;
  margin: 0 auto;
  padding: 24px 32px 48px;
}
.message {
  padding: 64px 0;
  text-align: center;
  color: #6b7280;
}
.message.error {
  color: #dc2626;
}

.crumb {
  display: flex;
  gap: 6px;
  font-size: 13px;
  color: #9ca3af;
}
.crumb a {
  color: #6b7280;
  text-decoration: none;
}
.crumb a:last-child {
  color: #4f46e5;
}

.chips {
  display: flex;
  gap: 6px;
  margin-top: 12px;
}
.chip {
  padding: 3px 10px;
  border-radius: 999px;
  background: #eef2ff;
  color: #4f46e5;
  font-size: 12px;
}
.chip.notice {
  background: #4f46e5;
  color: #fff;
}

.title {
  margin: 12px 0 16px;
  font-size: 24px;
  line-height: 1.4;
  word-break: break-word;
}

.meta {
  display: flex;
  align-items: center;
  gap: 10px;
  padding-bottom: 16px;
  border-bottom: 1px solid #e5e7eb;
}
.avatar {
  display: grid;
  place-items: center;
  width: 36px;
  height: 36px;
  border-radius: 50%;
  background: #e0e7ff;
  color: #4f46e5;
  font-weight: 700;
}
.who {
  display: flex;
  flex-direction: column;
  font-size: 14px;
}
.time {
  font-size: 12px;
  color: #6b7280;
}
.stats {
  margin-left: auto;
  display: flex;
  gap: 12px;
  font-size: 13px;
  color: #6b7280;
}

.content {
  min-height: 160px;
  padding: 24px 0;
  font-size: 15px;
  line-height: 1.8;
  word-break: break-word;
}
.content :deep(p) {
  margin: 0 0 12px;
}
.content :deep(ul),
.content :deep(ol) {
  margin: 0 0 12px;
  padding-left: 24px;
}
.content :deep(a) {
  color: #4f46e5;
  text-decoration: underline;
}
.content :deep(li > p) {
  margin: 0;
}

.share {
  display: flex;
  justify-content: center;
  padding-bottom: 24px;
  border-bottom: 1px solid #e5e7eb;
}
.actions {
  display: flex;
  justify-content: space-between;
  padding: 16px 0;
}
.owner {
  display: flex;
  gap: 8px;
}
.btn {
  padding: 8px 16px;
  border: 1px solid #d1d5db;
  border-radius: 6px;
  background: #fff;
  color: #374151;
  font-size: 14px;
  text-decoration: none;
  cursor: pointer;
}
.btn.danger {
  border-color: #fca5a5;
  color: #dc2626;
}
.btn:disabled {
  opacity: 0.5;
  cursor: default;
}

.comments h3 {
  margin: 16px 0 12px;
  font-size: 16px;
}
.count {
  color: #4f46e5;
}
.placeholder {
  padding: 32px 0;
  text-align: center;
  color: #9ca3af;
  font-size: 14px;
}
</style>