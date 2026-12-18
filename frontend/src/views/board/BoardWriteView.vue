<script setup>
import { computed, reactive, ref, watch } from 'vue'
import { onBeforeRouteLeave, useRoute, useRouter } from 'vue-router'
import { createPost, fetchPost, updatePost } from '@/api/posts'
import BoardRegionSelect from '@/components/board/BoardRegionSelect.vue'
import PostEditor from '@/components/board/PostEditor.vue'
import { useAuthStore } from '@/stores/auth'
import { CATEGORIES } from '@/utils/boardCategories'

const MAX_TITLE = 100
const MAX_TEXT = 3000

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

// /board/write 는 작성, /board/:id/edit 는 수정
const isEdit = computed(() => route.params.id !== undefined)
const postId = route.params.id

const form = reactive({
  category: '',
  region: { sidoCode: '', sigunguCode: '', admCode: '' },
  title: '',
  content: '',
  notice: false,
})
const textLength = ref(0)

const isAdmin = computed(() => auth.user?.role === 'ADMIN')

const loading = ref(isEdit.value)
const loadError = ref('')
const saving = ref(false)
const error = ref('')

// 나갈 때 "작성 중인 내용이 사라져요"를 물을지 판단하려고, 처음 상태를 기억해 둔다
const snapshot = ref('')
const currentState = () =>
  JSON.stringify({
    category: form.category,
    region: form.region,
    title: form.title,
    content: form.content,
    notice: form.notice,
  })
const dirty = computed(() => currentState() !== snapshot.value)
let submitted = false

onBeforeRouteLeave(() => {
  // 글을 불러오는 중이거나 불러오지 못했을 때, 저장을 마쳤을 때, 바뀐 것이 없을 때는 묻지 않는다
  if (loading.value || loadError.value || submitted || !dirty.value) return
  return window.confirm('작성 중인 내용이 사라져요. 나갈까요?')
})

async function loadForEdit() {
  try {
    // 로그인 복원이 끝난 뒤에 불러와야 canEdit이 맞게 온다. 수정 화면이라 조회수는 올리지 않는다
    await auth.init()
    const post = await fetchPost(postId, { countView: false })
    if (!post.canEdit) {
      loadError.value = '본인이 쓴 글만 수정할 수 있어요.'
      return
    }
    form.category = post.category
    form.region = {
      sidoCode: post.sidoCode ?? '',
      sigunguCode: post.sigunguCode ?? '',
      admCode: post.admCode ?? '',
    }
    form.title = post.title
    form.content = post.content
    form.notice = post.notice
    snapshot.value = currentState()
  } catch (e) {
    loadError.value = e.status === 404 ? '삭제되었거나 없는 글이에요.' : e.message
  } finally {
    loading.value = false
  }
}

if (isEdit.value) loadForEdit()
else snapshot.value = currentState()

// 입력 중에 오류 문구를 계속 보여 주지 않는다
watch(form, () => (error.value = ''), { deep: true })

async function submit() {
  if (!form.category) return (error.value = '말머리를 선택해 주세요.')
  if (!form.title.trim()) return (error.value = '제목을 입력해 주세요.')
  if (textLength.value === 0) return (error.value = '내용을 입력해 주세요.')
  if (textLength.value > MAX_TEXT) return (error.value = `내용은 ${MAX_TEXT.toLocaleString()}자까지 쓸 수 있어요.`)

  saving.value = true
  const body = {
    category: form.category,
    sidoCode: form.region.sidoCode,
    sigunguCode: form.region.sigunguCode,
    admCode: form.region.admCode,
    title: form.title.trim(),
    content: form.content,
    notice: form.notice,
  }
  try {
    let id = postId
    if (isEdit.value) await updatePost(postId, body)
    else id = (await createPost(body)).id
    submitted = true
    router.replace(`/board/${id}`) // 뒤로 가기로 글쓰기 화면에 돌아오지 않게 한다
  } catch (e) {
    error.value = e.message
    saving.value = false
  }
}

function cancel() {
  router.push(isEdit.value ? `/board/${postId}` : '/board')
}
</script>

<template>
  <div class="write">
    <p v-if="loading" class="message">불러오는 중...</p>

    <div v-else-if="loadError" class="message">
      <p>{{ loadError }}</p>
      <RouterLink to="/board" class="btn">목록으로</RouterLink>
    </div>

    <form v-else @submit.prevent="submit">
      <nav class="crumb">
        <RouterLink to="/board">자유게시판</RouterLink>
        <span>›</span>
        <span class="current">{{ isEdit ? '글 수정' : '글쓰기' }}</span>
      </nav>
      <h2>{{ isEdit ? '글 수정' : '글쓰기' }}</h2>
      <p class="sub">궁금한 동네 이야기를 자유롭게 물어보세요.</p>

      <div class="row">
        <label class="label">말머리 <em>*</em></label>
        <div class="control cats">
          <button
            v-for="c in CATEGORIES"
            :key="c.code"
            type="button"
            class="cat"
            :class="{ active: form.category === c.code }"
            @click="form.category = c.code"
          >
            {{ c.label }}
          </button>
          <label v-if="isAdmin" class="notice-toggle">
            <input v-model="form.notice" type="checkbox" /> 공지
          </label>
        </div>
      </div>

      <div class="row">
        <label class="label">지역</label>
        <div class="control">
          <BoardRegionSelect v-model="form.region" all-label="선택 안 함" />
        </div>
      </div>

      <div class="row">
        <label class="label">제목 <em>*</em></label>
        <div class="control">
          <input
            v-model="form.title"
            type="text"
            class="title-input"
            :maxlength="MAX_TITLE"
            placeholder="제목을 입력하세요"
          />
          <p class="counter">{{ form.title.length }} / {{ MAX_TITLE }}자</p>
        </div>
      </div>

      <div class="row">
        <label class="label">내용 <em>*</em></label>
        <div class="control">
          <PostEditor v-model="form.content" v-model:text-length="textLength" :max-length="MAX_TEXT" />
        </div>
      </div>

      <p v-if="error" class="error">{{ error }}</p>

      <div class="buttons">
        <button type="button" class="btn" @click="cancel">취소</button>
        <button type="submit" class="btn primary" :disabled="saving">
          {{ saving ? '저장 중...' : isEdit ? '수정하기' : '등록하기' }}
        </button>
      </div>
    </form>
  </div>
</template>

<style scoped>
.write {
  max-width: 860px;
  margin: 0 auto;
  padding: 24px 32px 48px;
}
.message {
  padding: 64px 0;
  text-align: center;
  color: #6b7280;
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
.crumb .current {
  color: #4f46e5;
}
h2 {
  margin: 8px 0 0;
  font-size: 24px;
}
.sub {
  margin: 4px 0 20px;
  font-size: 13px;
  color: #6b7280;
}

.row {
  display: flex;
  gap: 16px;
  padding: 14px 0;
  border-top: 1px solid #f3f4f6;
}
.row:first-of-type {
  border-top: 2px solid #111827;
}
.label {
  flex: none;
  width: 72px;
  padding-top: 8px;
  font-size: 14px;
  font-weight: 600;
}
.label em {
  color: #ef4444;
  font-style: normal;
}
.control {
  flex: 1;
  min-width: 0;
}

.cats {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
}
.cat {
  padding: 6px 14px;
  border: 1px solid #d1d5db;
  border-radius: 999px;
  background: #fff;
  font-size: 13px;
  cursor: pointer;
}
.cat.active {
  border-color: #4f46e5;
  background: #eef2ff;
  color: #4f46e5;
  font-weight: 600;
}
.notice-toggle {
  margin-left: auto;
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 14px;
}

.title-input {
  width: 100%;
  height: 40px;
  padding: 0 12px;
  border: 1px solid #d1d5db;
  border-radius: 6px;
  font-size: 15px;
  box-sizing: border-box;
}
.title-input:focus {
  border-color: #4f46e5;
  outline: none;
}
.counter {
  margin: 4px 0 0;
  font-size: 12px;
  color: #9ca3af;
}

.error {
  margin: 12px 0 0;
  color: #dc2626;
  font-size: 14px;
}
.buttons {
  display: flex;
  justify-content: center;
  gap: 12px;
  margin-top: 24px;
}
.btn {
  min-width: 100px;
  padding: 10px 20px;
  border: 1px solid #d1d5db;
  border-radius: 6px;
  background: #fff;
  color: #374151;
  font-size: 14px;
  text-decoration: none;
  cursor: pointer;
}
.btn.primary {
  border-color: #4f46e5;
  background: #4f46e5;
  color: #fff;
}
.btn:disabled {
  opacity: 0.5;
  cursor: default;
}
</style>