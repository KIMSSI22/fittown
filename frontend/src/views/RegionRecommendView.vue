<script setup>
import { onMounted } from 'vue'
import InfraMap from '@/components/map/InfraMap.vue'
import MapPageLayout from '@/components/layout/MapPageLayout.vue'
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
  <MapPageLayout>
    <template #panel>
      <h2>지역 추천</h2>
    </template>
    <InfraMap />
  </MapPageLayout>
</template>