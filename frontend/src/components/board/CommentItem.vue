<script setup>
import { formatDateTime } from '@/utils/boardFormat'

defineProps({
  comment: { type: Object, required: true },
  reply: { type: Boolean, default: false }, // 대댓글이면 들여 쓴다
})
</script>

<template>
  <div class="item" :class="{ reply }">
    <p v-if="comment.deleted" class="deleted">삭제된 댓글입니다.</p>
    <template v-else>
      <div class="head">
        <span class="nickname">{{ comment.nickname }}</span>
        <span v-if="comment.isPostAuthor" class="badge">작성자</span>
        <span class="time">{{ formatDateTime(comment.createdAt) }}</span>
      </div>
      <!-- 일반 텍스트라 {{ }} 로만 출력한다 (v-html 금지). 줄바꿈은 pre-wrap 으로 살린다 -->
      <p class="content">{{ comment.content }}</p>
    </template>
  </div>
</template>

<style scoped>
.item {
  position: relative;
  padding: 14px 4px;
  border-bottom: 1px solid #f3f4f6;
}
.item.reply {
  padding-left: 32px;
  background: #f9fafb;
}
.item.reply::before {
  content: '↳';
  position: absolute;
  top: 14px;
  left: 12px;
  color: #9ca3af;
}
.head {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
}
.nickname {
  font-weight: 600;
  color: #111827;
}
.badge {
  padding: 1px 7px;
  border-radius: 999px;
  background: #eef2ff;
  color: #4f46e5;
  font-size: 11px;
}
.time {
  color: #9ca3af;
  font-size: 12px;
}
.content {
  margin: 6px 0 0;
  font-size: 14px;
  line-height: 1.6;
  white-space: pre-wrap;
  word-break: break-word;
}
.deleted {
  margin: 0;
  color: #9ca3af;
  font-size: 14px;
}
</style>