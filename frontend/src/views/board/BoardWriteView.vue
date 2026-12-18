<script setup>
import { computed } from 'vue'
import { useRoute } from 'vue-router'

const route = useRoute()
// /board/write 는 작성, /board/:id/edit 는 수정
const isEdit = computed(() => route.params.id !== undefined)
</script>

<template>
  <div class="board-page">
    <h2>{{ isEdit ? '글 수정' : '글쓰기' }} (F-4에서 구현)</h2>
    <p v-if="isEdit">수정할 글 번호: {{ route.params.id }}</p>
    <RouterLink to="/board">취소</RouterLink>
  </div>
</template>