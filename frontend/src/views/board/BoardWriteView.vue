<script setup>
import { ref } from 'vue'
import PostEditor from '@/components/board/PostEditor.vue'

const html = ref('')
const textLength = ref(0)
</script>

<template>
  <div style="max-width: 860px; margin: 0 auto; padding: 24px 32px">
    <h2>에디터 확인 (임시)</h2>
    <PostEditor v-model="html" v-model:text-length="textLength" />
    <h4>저장될 HTML (글자 수 {{ textLength }})</h4>
    <pre style="white-space: pre-wrap">{{ html }}</pre>
  </div>
</template>