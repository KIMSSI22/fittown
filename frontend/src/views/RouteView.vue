<script setup>
import InfraMap from '@/components/map/InfraMap.vue'
import MapPageLayout from '@/components/layout/MapPageLayout.vue'
</script>

<template>
  <MapPageLayout>
    <template #panel><h2>길찾기</h2></template>
    <InfraMap />
  </MapPageLayout>
</template>
