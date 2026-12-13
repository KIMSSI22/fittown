<script setup>
import { onMounted } from 'vue'
import InfraMap from '@/components/map/InfraMap.vue'
import http from '@/api/http'

// 백엔드 연결 확인용.
onMounted(async () => {
  try {
    const { data } = await http.get('/health')
    console.log('백엔드 연결:', data)
  } catch {
    console.warn('백엔드가 아직 실행되지 않았습니다')
  }
})
</script>

<template>
  <div class="tab-page">
    <aside class="panel"><h2>지역 추천</h2></aside>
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
