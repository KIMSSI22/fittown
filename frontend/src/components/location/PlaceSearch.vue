<script setup>
import { onBeforeUnmount, ref, shallowRef } from 'vue'

const props = defineProps({
  map: { type: Object, default: null },
})

const keyword = ref('')
const message = ref('')

// 검색 결과 위치에 그리는 반투명 원. 화면에만 그리고 저장하지 않는다.
const highlight = shallowRef(null)

function clearHighlight() {
  highlight.value?.setMap(null)
  highlight.value = null
}

function showHighlight(kakao, position) {
  clearHighlight() // 이전 검색 표시 지우기
  highlight.value = new kakao.maps.Circle({
    map: props.map,
    center: position,
    radius: 80, // m. 대전역처럼 큰 장소도 대략 덮는 크기
    strokeWeight: 2,
    strokeColor: '#2563eb',
    strokeOpacity: 0.5,
    fillColor: '#2563eb',
    fillOpacity: 0.12,
  })
}

// 카카오 검색 결과는 지도를 옮기고 근처를 표시하는 데만 쓰고 저장하지 않는다.
// 분석할 위치는 사용자가 지도를 직접 눌러서 정한다. (원 중심에 핀을 자동으로 찍지 않는다)
function search() {
  const q = keyword.value.trim()
  if (!q || !props.map) return
  const kakao = window.kakao
  const { Status } = kakao.maps.services

  const moveTo = (lat, lng) => {
    const position = new kakao.maps.LatLng(lat, lng)
    props.map.setLevel(3)
    props.map.setCenter(position)
    showHighlight(kakao, position)
    message.value = '파란 원 근처에서 정확한 위치를 눌러 주세요'
  }

  // 주소로 먼저 찾고, 없으면 장소 이름(예: 대전역)으로 찾는다
  new kakao.maps.services.Geocoder().addressSearch(q, (data, status) => {
    if (status === Status.OK) return moveTo(data[0].y, data[0].x)
    new kakao.maps.services.Places().keywordSearch(q, (places, s) => {
      if (s === Status.OK) {
        moveTo(places[0].y, places[0].x)
      } else {
        clearHighlight()
        message.value = '검색 결과가 없어요'
      }
    })
  })
}

// 다른 탭으로 나가면 원 지우기
onBeforeUnmount(clearHighlight)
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