<script setup>
import { ref, watch } from 'vue'
import { useRoute } from 'vue-router'

import CommentForm from '@/components/board/CommentForm.vue'
import CommentItem from '@/components/board/CommentItem.vue'
import { useComments } from '@/composables/useComments'
import { useAuthStore } from '@/stores/auth'

const props = defineProps({
  postId: { type: Number, required: true },
})
const emit = defineEmits(['count-change'])

const route = useRoute()
const auth = useAuthStore()
const {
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
} = useComments(() => props.postId)

const newText = ref('') // 맨 위 입력창
const replyTo = ref(null) // 답글 입력창이 열린 댓글 id. 한 번에 하나만 연다
const replyText = ref('')
const editingId = ref(null) // 수정 중인 댓글 id. 한 번에 하나만
const editText = ref('')

// 로그인 복원이 끝나면 불러오고, 로그인 상태가 바뀌면 수정/삭제 버튼을 다시 계산하려고 다시 불러온다
watch(
  () => [auth.ready, auth.isLoggedIn],
  ([ready]) => {
    // 로그아웃하면 열려 있던 답글, 수정 입력창을 닫는다
    replyTo.value = null
    editingId.value = null
    if (ready) reload()
  },
  { immediate: true },
)

// 상세 화면 위쪽의 "댓글 N" 을 맞춘다
watch(totalCount, (count) => emit('count-change', count))

async function submitNew() {
  if (await create(newText.value)) newText.value = ''
}

// 같은 댓글의 [답글 달기]를 다시 누르면 닫는다
function toggleReply(id) {
  replyTo.value = replyTo.value === id ? null : id
  replyText.value = ''
}

async function submitReply(parentId) {
  if (await create(replyText.value, parentId)) {
    replyTo.value = null
    replyText.value = ''
  }
}

// 수정은 그 자리에서 입력창으로 바뀐다. 원래 내용을 채워서 연다
function startEdit(comment) {
  editingId.value = comment.id
  editText.value = comment.content
}

async function saveEdit(id) {
  if (await update(id, editText.value)) editingId.value = null
}

async function onDelete(id) {
  if (!window.confirm('댓글을 삭제할까요?')) return
  if (editingId.value === id) editingId.value = null
  await remove(id)
}
</script>

<template>
  <section class="comment-section">
    <h3>
      댓글 <span class="count">{{ totalCount }}</span>
    </h3>

    <!-- 로그인 복원이 끝나기 전에는 안내가 깜빡이지 않게 숨긴다 -->
    <template v-if="auth.ready">
      <CommentForm
        v-if="auth.isLoggedIn"
        v-model="newText"
        :busy="submitting"
        class="new-form"
        @submit="submitNew"
      />
      <p v-else class="login-hint">
        <RouterLink :to="{ name: 'login', query: { redirect: route.fullPath } }">로그인</RouterLink
        >하면 댓글을 작성할 수 있어요
      </p>
    </template>

    <p v-if="!loading && comments.length === 0" class="empty">아직 댓글이 없어요.</p>

    <ul class="list">
      <li v-for="comment in comments" :key="comment.id">
        <!-- 답글은 로그인한 사용자만, 삭제되지 않은 최상위 댓글에만 단다 (대댓글에는 답글 없음) -->
        <CommentItem
          v-model:draft="editText"
          :comment="comment"
          :can-reply="auth.isLoggedIn && !comment.deleted"
          :editing="editingId === comment.id"
          :busy="submitting"
          @reply="toggleReply(comment.id)"
          @edit="startEdit(comment)"
          @save="saveEdit(comment.id)"
          @cancel-edit="editingId = null"
          @delete="onDelete(comment.id)"
        />
        <ul v-if="comment.replies?.length" class="list">
          <li v-for="reply in comment.replies" :key="reply.id">
            <CommentItem
              v-model:draft="editText"
              :comment="reply"
              reply
              :editing="editingId === reply.id"
              :busy="submitting"
              @edit="startEdit(reply)"
              @save="saveEdit(reply.id)"
              @cancel-edit="editingId = null"
              @delete="onDelete(reply.id)"
            />
          </li>
        </ul>
        <CommentForm
          v-if="replyTo === comment.id"
          v-model="replyText"
          :busy="submitting"
          placeholder="답글을 입력하세요"
          submit-label="답글 등록"
          cancellable
          autofocus
          class="reply-form"
          @submit="submitReply(comment.id)"
          @cancel="replyTo = null"
        />
      </li>
    </ul>

    <button v-if="hasNext" type="button" class="more" :disabled="loading" @click="loadMore">
      댓글 더보기 ({{ remaining }})
    </button>
  </section>
</template>

<style scoped>
h3 {
  margin: 16px 0 12px;
  font-size: 16px;
}
.count {
  color: #4f46e5;
}
.new-form {
  margin-bottom: 8px;
}
.login-hint {
  margin: 0 0 8px;
  padding: 14px;
  border-radius: 6px;
  background: #f9fafb;
  color: #6b7280;
  font-size: 14px;
  text-align: center;
}
.login-hint a {
  color: #4f46e5;
}
.reply-form {
  padding: 10px 4px 14px 32px;
  background: #f9fafb;
  border-bottom: 1px solid #f3f4f6;
}
.empty {
  padding: 24px 0;
  text-align: center;
  color: #9ca3af;
  font-size: 14px;
}
.list {
  margin: 0;
  padding: 0;
  list-style: none;
}
.more {
  width: 100%;
  margin-top: 12px;
  padding: 10px;
  border: 1px solid #e5e7eb;
  border-radius: 6px;
  background: #fff;
  color: #4b5563;
  font-size: 14px;
  cursor: pointer;
}
.more:disabled {
  opacity: 0.5;
  cursor: default;
}
</style>