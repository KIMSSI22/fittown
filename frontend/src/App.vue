<script setup>
import AppSidebar from '@/components/layout/AppSidebar.vue'
</script>

<template>
  <div class="app">
    <AppSidebar />
    <main class="content"><RouterView /></main>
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
}
</style>
