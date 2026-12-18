<script setup>
import { useRoute } from 'vue-router'

const route = useRoute()
</script>

<template>
  <div class="board-page">
    <h2>게시글 상세 (F-3에서 구현)</h2>
    <p>글 번호: {{ route.params.id }}</p>
    <RouterLink to="/board">목록으로</RouterLink>
    <RouterLink :to="`/board/${route.params.id}/edit`" style="margin-left: 12px">수정 (임시)</RouterLink>
  </div>
</template>