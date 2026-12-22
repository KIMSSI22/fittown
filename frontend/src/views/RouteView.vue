<script setup>
import { shallowRef } from 'vue'

import InfraMap from '@/components/map/InfraMap.vue'
import MapPageLayout from '@/components/layout/MapPageLayout.vue'
import PlaceSearch from '@/components/location/PlaceSearch.vue'
import RouteCards from '@/components/route/RouteCards.vue'
import RouteSearchForm from '@/components/route/RouteSearchForm.vue'
import { useWalkRoutes } from '@/composables/useWalkRoutes'

const map = shallowRef(null)
const { start, end, picking, routes, selectedType, loading, canSearch, setPoint, swap, search } =
  useWalkRoutes(map)
</script>

<template>
  <MapPageLayout>
    <template #panel>
      <h2>안전한 길을 찾아드립니다</h2>
      <PlaceSearch :map="map" />
      <RouteSearchForm
        v-model:picking="picking"
        :start="start"
        :end="end"
        :loading="loading"
        :can-search="canSearch"
        @set="setPoint"
        @swap="swap"
        @search="search"
      />
      <p class="note">
        안전 우선은 경로 30m 안의 CCTV 밀도와 큰길 비율에, 경로 200m 안의 경찰을 더해 고른 경로예요.
        주황색 점은 CCTV, 청록색 '경' 표시는 경찰이에요.
      </p>
    </template>

    <InfraMap @ready="map = $event" />
    <RouteCards v-if="routes.length > 0" v-model="selectedType" :routes="routes" />
  </MapPageLayout>
</template>

<style scoped>
h2 {
  margin-top: 0;
}
.note {
  margin-top: 16px;
  font-size: 12px;
  color: #6b7280;
}
</style>