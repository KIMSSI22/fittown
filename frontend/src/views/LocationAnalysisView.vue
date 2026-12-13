<script setup>
import InfraMap from '@/components/map/InfraMap.vue'
</script>

<template>
  <div class="tab-page">
    <aside class="panel"><h2>위치 분석</h2></aside>
    <section class="map-area"><InfraMap /></section>   
  </div>
</template>

<style scoped>
.tab-page {
  display: flex;
  height: 100%;
}
.panel {
  width: 360px;
  padding: 16px;
  border-right: 1px solid #e5e7eb;
  overflow-y: auto;
}
.map-area {
  flex: 1;
}
</style>
