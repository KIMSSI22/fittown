<script setup>
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { fetchPosts } from '@/api/posts'
import BoardRegionSelect from '@/components/board/BoardRegionSelect.vue'
import { CATEGORIES, categoryLabel } from '@/utils/boardCategories'
import { formatDate, isNew } from '@/utils/boardFormat'
import { useAuthStore } from '@/stores/auth'

const PAGE_SIZE = 10
const PAGE_GROUP = 5 // 페이지 번호를 한 번에 5개씩 보여 준다

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

// 검색 조건은 주소(쿼리)에 둔다. 뒤로 가기와 새로고침에도 유지된다
const first = (value) => (Array.isArray(value) ? value[0] : value) ?? ''
const query = computed(() => ({
  page: Math.max(parseInt(first(route.query.page)) || 1, 1),
  category: first(route.query.category),
  sidoCode: first(route.query.sidoCode),
  sigunguCode: first(route.query.sigunguCode),
  admCode: first(route.query.admCode),
  searchType: first(route.query.searchType) || 'ALL',
  keyword: first(route.query.keyword),
}))
const region = computed(() => ({
  sidoCode: query.value.sidoCode,
  sigunguCode: query.value.sigunguCode,
  admCode: query.value.admCode,
}))

// 검색창에 입력 중인 값. 검색 버튼(또는 Enter)을 눌러야 적용된다
const draftType = ref(query.value.searchType)
const draftKeyword = ref(query.value.keyword)
watch(query, (q) => {
  draftType.value = q.searchType
  draftKeyword.value = q.keyword
})

const result = ref(null)
const loading = ref(false)
const error = ref('')

// 조건을 바꾼다. page를 따로 넘기지 않으면 1쪽으로 돌아간다
function go(changes) {
  const next = { ...route.query, ...changes }
  if (!('page' in changes)) delete next.page
  for (const key of Object.keys(next)) {
    if (next[key] === '' || next[key] == null) delete next[key]
  }
  if (Number(next.page) === 1) delete next.page
  router.push({ query: next })
}

function search() {
  go({ searchType: draftType.value, keyword: draftKeyword.value.trim() })
}

let requestSeq = 0
async function load() {
  const mine = ++requestSeq // 먼저 보낸 요청이 늦게 도착해도 덮어쓰지 않게 한다
  loading.value = true
  error.value = ''
  try {
    const q = query.value
    const data = await fetchPosts({
      page: q.page,
      size: PAGE_SIZE,
      category: q.category,
      sidoCode: q.sidoCode,
      sigunguCode: q.sigunguCode,
      admCode: q.admCode,
      searchType: q.searchType,
      keyword: q.keyword,
    })
    if (mine === requestSeq) result.value = data
  } catch (e) {
    if (mine === requestSeq) error.value = e.message
  } finally {
    if (mine === requestSeq) loading.value = false
  }
}

// 다른 화면으로 떠날 때도 쿼리가 바뀌므로, 목록 화면일 때만 불러온다
watch(
  () => route.query,
  () => {
    if (route.name === 'board') load()
  },
  { immediate: true },
)

// 공지(번호 칸에 뱃지)와 일반 글(번호 계산)을 한 표에 그린다
const rows = computed(() => {
  if (!result.value) return []
  const { notices, posts, total, page, size } = result.value
  return [
    ...notices.map((post) => ({ post, notice: true })),
    ...posts.map((post, index) => ({ post, notice: false, number: total - (page - 1) * size - index })),
  ]
})

const pages = computed(() => {
  const totalPages = result.value?.totalPages ?? 0
  const start = Math.floor((query.value.page - 1) / PAGE_GROUP) * PAGE_GROUP + 1
  const end = Math.min(start + PAGE_GROUP - 1, totalPages)
  const list = []
  for (let p = start; p <= end; p++) list.push(p)
  return { list, start, end, totalPages }
})

const filtered = computed(
  () => !!(query.value.category || query.value.sidoCode || query.value.keyword),
)

// 목록에 보여 줄 짧은 지역 이름. 예: '유성구 관평동'
function regionShort(post) {
  if (post.sigunguName) return [post.sigunguName, post.dongName].filter(Boolean).join(' ')
  return post.sidoName ?? ''
}
</script>

<template>
  <div class="board">
    <header class="head">
      <div>
        <h2>자유게시판</h2>
        <p class="count">
          전체 게시글 <strong>{{ result?.total ?? 0 }}</strong
          >개
        </p>
      </div>
      <div class="write-area">
        <span v-if="auth.ready && !auth.isLoggedIn" class="login-hint">로그인하면 글을 쓸 수 있어요</span>
        <RouterLink to="/board/write" class="write-btn">글쓰기</RouterLink>
      </div>
    </header>

    <div class="filters">
      <BoardRegionSelect :model-value="region" @update:model-value="go($event)" />
      <select :value="query.category" @change="go({ category: $event.target.value })">
        <option value="">전체 말머리</option>
        <option v-for="c in CATEGORIES" :key="c.code" :value="c.code">{{ c.label }}</option>
      </select>
      <form class="search" @submit.prevent="search">
        <select v-model="draftType">
          <option value="ALL">제목+내용</option>
          <option value="TITLE">제목</option>
          <option value="CONTENT">내용</option>
        </select>
        <input v-model="draftKeyword" type="search" maxlength="100" placeholder="검색어를 입력하세요" />
        <button type="submit">검색</button>
      </form>
    </div>

    <p v-if="error" class="error">{{ error }}</p>
    <p v-else-if="!result" class="empty">불러오는 중...</p>

    <template v-else>
      <table class="table" :class="{ loading }">
        <thead>
          <tr>
            <th class="num">번호</th>
            <th>제목</th>
            <th class="author">작성자</th>
            <th class="date">작성일</th>
            <th class="views">조회</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="row in rows" :key="row.post.id" :class="{ notice: row.notice }">
            <td class="num">
              <span v-if="row.notice" class="badge-notice">공지</span>
              <template v-else>{{ row.number }}</template>
            </td>
            <td class="title">
              <span class="chip">{{ categoryLabel(row.post.category) }}</span>
              <RouterLink :to="`/board/${row.post.id}`">{{ row.post.title }}</RouterLink>
              <span v-if="row.post.commentCount > 0" class="comments">[{{ row.post.commentCount }}]</span>
              <span v-if="regionShort(row.post)" class="chip region">📍 {{ regionShort(row.post) }}</span>
              <span v-if="isNew(row.post.createdAt)" class="badge-new">N</span>
            </td>
            <td class="author">{{ row.post.authorNickname }}</td>
            <td class="date">{{ formatDate(row.post.createdAt) }}</td>
            <td class="views">{{ row.post.viewCount.toLocaleString() }}</td>
          </tr>
          <tr v-if="result.posts.length === 0">
            <td colspan="5" class="empty">
              {{ filtered ? '조건에 맞는 글이 없어요' : '아직 게시글이 없어요' }}
            </td>
          </tr>
        </tbody>
      </table>

      <nav v-if="pages.totalPages > 1" class="pages">
        <button :disabled="pages.start <= 1" @click="go({ page: pages.start - 1 })">‹</button>
        <button
          v-for="p in pages.list"
          :key="p"
          :class="{ current: p === query.page }"
          @click="go({ page: p })"
        >
          {{ p }}
        </button>
        <button :disabled="pages.end >= pages.totalPages" @click="go({ page: pages.end + 1 })">›</button>
      </nav>
    </template>
  </div>
</template>

<style scoped>
.board {
  max-width: 1000px;
  margin: 0 auto;
  padding: 24px 32px;
}
.head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  margin-bottom: 16px;
}
h2 {
  margin: 0;
  font-size: 24px;
}
.count {
  margin: 4px 0 0;
  font-size: 13px;
  color: #6b7280;
}
.count strong {
  color: #4f46e5;
}
.write-btn {
  padding: 9px 18px;
  border-radius: 6px;
  background: #4f46e5;
  color: #fff;
  font-size: 14px;
  text-decoration: none;
}

.filters {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 16px;
}
.filters select,
.search input {
  height: 36px;
  padding: 0 8px;
  border: 1px solid #d1d5db;
  border-radius: 6px;
  background: #fff;
  font-size: 14px;
}
.search {
  display: flex;
  gap: 8px;
  margin-left: auto;
}
.search input {
  width: 220px;
}
.search button {
  height: 36px;
  padding: 0 16px;
  border: 1px solid #d1d5db;
  border-radius: 6px;
  background: #fff;
  font-size: 14px;
  cursor: pointer;
}

.table {
  width: 100%;
  border-collapse: collapse;
  border-top: 2px solid #111827;
  font-size: 14px;
}
.table.loading {
  opacity: 0.5;
}
th,
td {
  padding: 12px 8px;
  border-bottom: 1px solid #e5e7eb;
  text-align: center;
}
th {
  font-weight: 600;
  background: #fafafa;
}
td.title {
  text-align: left;
}
.num {
  width: 64px;
}
.author {
  width: 120px;
}
.date {
  width: 100px;
  color: #6b7280;
}
.views {
  width: 64px;
  color: #6b7280;
}
tr.notice {
  background: #f5f7ff;
  font-weight: 600;
}
.title a {
  color: #111827;
  text-decoration: none;
}
.title a:hover {
  text-decoration: underline;
}
.chip {
  margin-right: 6px;
  padding: 2px 8px;
  border-radius: 999px;
  background: #eef2ff;
  color: #4f46e5;
  font-size: 12px;
  font-weight: 500;
  white-space: nowrap;
}
.chip.region {
  margin: 0 0 0 6px;
  background: #f3f4f6;
  color: #4b5563;
}
.comments {
  margin-left: 6px;
  font-size: 12px;
  font-weight: 600;
  color: #4f46e5;
}
.badge-notice {
  padding: 2px 8px;
  border-radius: 4px;
  background: #4f46e5;
  color: #fff;
  font-size: 12px;
}
.badge-new {
  margin-left: 6px;
  padding: 1px 5px;
  border-radius: 4px;
  background: #ef4444;
  color: #fff;
  font-size: 11px;
  font-weight: 700;
}
.empty,
td.empty {
  padding: 48px 0;
  text-align: center;
  color: #9ca3af;
}
.error {
  color: #dc2626;
}

.pages {
  display: flex;
  justify-content: center;
  gap: 6px;
  margin-top: 20px;
}
.pages button {
  min-width: 34px;
  height: 34px;
  border: 1px solid #d1d5db;
  border-radius: 6px;
  background: #fff;
  font-size: 14px;
  cursor: pointer;
}
.pages button.current {
  border-color: #4f46e5;
  background: #4f46e5;
  color: #fff;
}
.pages button:disabled {
  color: #d1d5db;
  cursor: default;
}

.write-area {
  display: flex;
  align-items: center;
  gap: 12px;
}
.login-hint {
  font-size: 13px;
  color: #9ca3af;
}
</style>