<script setup>
import { ref } from 'vue'

const props = defineProps({
  map: { type: Object, default: null },
})

const keyword = ref('')
const message = ref('')

// 카카오 검색 결과는 지도를 옮기는 데만 쓰고 저장하지 않는다.
// 분석할 위치는 사용자가 지도를 직접 눌러서 정한다.
function search() {
  const q = keyword.value.trim()
  if (!q || !props.map) return
  const kakao = window.kakao
  const { Status } = kakao.maps.services

  const moveTo = (lat, lng) => {
    props.map.setLevel(3)
    props.map.setCenter(new kakao.maps.LatLng(lat, lng))
    message.value = '지도에서 정확한 위치를 눌러 주세요'
  }

  // 주소로 먼저 찾고, 없으면 장소 이름(예: 대전역)으로 찾는다
  new kakao.maps.services.Geocoder().addressSearch(q, (data, status) => {
    if (status === Status.OK) return moveTo(data[0].y, data[0].x)
    new kakao.maps.services.Places().keywordSearch(q, (places, s) => {
      if (s === Status.OK) moveTo(places[0].y, places[0].x)
      else message.value = '검색 결과가 없어요'
    })
  })
}
</script>

<template>
  <div class="place-search">
    <form @submit.prevent="search">
      <input v-model="keyword" placeholder="주소나 장소 이름 (예: 대전역)" />
      <button type="submit">검색</button>
    </form>
    <p v-if="message" class="message">{{ message }}</p>
  </div>
</template>

<style scoped>
form {
  display: flex;
  gap: 6px;
}
input {
  flex: 1;
  padding: 8px;
  border: 1px solid #d1d5db;
  border-radius: 6px;
}
button {
  padding: 8px 12px;
  border: 1px solid #d1d5db;
  border-radius: 6px;
  background: #fff;
  cursor: pointer;
}
.message {
  margin: 6px 0 0;
  color: #2563eb;
  font-size: 12px;
}
</style>