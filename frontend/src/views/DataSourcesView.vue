<script setup>
import { DATA_SOURCES, SERVICE_SOURCES } from '@/constants/dataSources'
</script>

<template>
  <section class="page">
    <h2>데이터 출처</h2>
    <p class="desc">
      FitTown의 지역 점수와 지도 시설 정보는 아래 공공데이터에서 대전 지역만 골라 가공하고 집계한
      것입니다. 원본과 시점이 달라 실제와 차이가 있을 수 있습니다.
    </p>

    <h3>공공데이터</h3>
    <table>
      <thead>
        <tr>
          <th>항목</th>
          <th>데이터</th>
          <th>제공</th>
          <th>자료 시점</th>
        </tr>
      </thead>
      <tbody>
        <tr v-for="source in DATA_SOURCES" :key="source.item">
          <td class="item">{{ source.item }}</td>
          <td>
            <a v-if="source.url" :href="source.url" target="_blank" rel="noopener noreferrer">
              {{ source.name }}
            </a>
            <template v-else>{{ source.name }}</template>
            <span v-if="source.license" class="license">{{ source.license }}</span>
            <p v-if="source.note" class="note">{{ source.note }}</p>
          </td>
          <td>{{ source.provider }}</td>
          <td class="date">{{ source.date || '-' }}</td>
        </tr>
      </tbody>
    </table>

    <h3>외부 서비스</h3>
    <table>
      <thead>
        <tr>
          <th>기능</th>
          <th>서비스</th>
          <th>제공</th>
        </tr>
      </thead>
      <tbody>
        <tr v-for="source in SERVICE_SOURCES" :key="source.item">
          <td class="item">{{ source.item }}</td>
          <td>
            <a v-if="source.url" :href="source.url" target="_blank" rel="noopener noreferrer">
              {{ source.name }}
            </a>
            <template v-else>{{ source.name }}</template>
          </td>
          <td>{{ source.provider }}</td>
        </tr>
      </tbody>
    </table>
    <p class="desc">AI가 만든 리포트는 참고용이며 틀릴 수 있습니다.</p>
  </section>
</template>

<style scoped>
.page {
  max-width: 880px;
  padding: 24px 32px;
}
h2 {
  margin: 0 0 8px;
  font-size: 20px;
}
h3 {
  margin: 24px 0 8px;
  font-size: 15px;
}
.desc {
  margin: 8px 0 0;
  font-size: 13px;
  color: #6b7280;
}
table {
  width: 100%;
  border-collapse: collapse;
  font-size: 13px;
}
th,
td {
  padding: 8px 10px;
  border-bottom: 1px solid #e5e7eb;
  text-align: left;
  vertical-align: top;
}
th {
  background: #f9fafb;
  color: #374151;
  font-weight: 600;
}
.item,
.date {
  white-space: nowrap;
}
a {
  color: #4f46e5;
}
.license {
  margin-left: 6px;
  padding: 1px 6px;
  border-radius: 4px;
  background: #f3f4f6;
  color: #6b7280;
  font-size: 11px;
}
.note {
  margin: 4px 0 0;
  font-size: 12px;
  color: #6b7280;
}
</style>