<script setup>
import { watch } from 'vue'

import CommentItem from '@/components/board/CommentItem.vue'
import { useComments } from '@/composables/useComments'
import { useAuthStore } from '@/stores/auth'

const props = defineProps({
  postId: { type: Number, required: true },
})
const emit = defineEmits(['count-change'])

const auth = useAuthStore()
const { comments, totalCount, hasNext, loading, remaining, reload, loadMore } = useComments(
  () => props.postId,
)

// 로그인 복원이 끝나면 불러오고, 로그인 상태가 바뀌면 수정/삭제 버튼을 다시 계산하려고 다시 불러온다
watch(
  () => [auth.ready, auth.isLoggedIn],
  ([ready]) => {
    if (ready) reload()
  },
  { immediate: true },
)

// 상세 화면 위쪽의 "댓글 N" 을 맞춘다
watch(totalCount, (count) => emit('count-change', count))
</script>

<template>
  <section class="comment-section">
    <h3>
      댓글 <span class="count">{{ totalCount }}</span>
    </h3>

    <p v-if="!loading && comments.length === 0" class="empty">아직 댓글이 없어요.</p>

    <ul class="list">
      <li v-for="comment in comments" :key="comment.id">
        <CommentItem :comment="comment" />
        <ul v-if="comment.replies?.length" class="list">
          <li v-for="reply in comment.replies" :key="reply.id">
            <CommentItem :comment="reply" reply />
          </li>
        </ul>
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