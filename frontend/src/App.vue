<script setup>
import { useRoute } from 'vue-router'

import AppSidebar from '@/components/layout/AppSidebar.vue'
import ToastMessage from '@/components/common/ToastMessage.vue'
import ChatWidget from '@/components/chat/ChatWidget.vue'

const route = useRoute()
</script>

<template>
  <div class="app">
    <AppSidebar v-if="!route.meta.hideAppSidebar" />
    <main class="content"><RouterView /></main>
    <ToastMessage />
    <ChatWidget v-if="route.name !== 'login' && route.name !== 'signup'" />
  </div>
</template>

<style>
html,
body,
#app {
  margin: 0;
  height: 100%;
}
.app {
  display: flex;
  height: 100vh;
}
.content {
  flex: 1;
  min-width: 0;
  overflow-y: auto; /* 내용이 길면 이 영역만 스크롤. 사이드바는 화면에 고정된다 */
}
</style>
