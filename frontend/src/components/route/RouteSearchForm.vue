<script setup>
import { onMounted, watch } from 'vue'

import { useAuthStore } from '@/stores/auth'
import { useSavedLocationsStore } from '@/stores/savedLocations'
import { useToastStore } from '@/stores/toast'

// 출발·도착 고르기. 지도에서 누르거나 저장된 위치에서 고른다.
const picking = defineModel('picking', { type: String, default: null }) // 'start' | 'end' | null
const props = defineProps({
  start: { type: Object, default: null }, // { lat, lng, label }
  end: { type: Object, default: null },
  loading: { type: Boolean, default: false },
  canSearch: { type: Boolean, default: false },
})
const emit = defineEmits(['set', 'swap', 'search'])

const auth = useAuthStore()
const saved = useSavedLocationsStore()
const toast = useToastStore()

const ROWS = [
  { key: 'start', label: '출발' },
  { key: 'end', label: '도착' },
]

async function loadSaved() {
  if (!auth.isLoggedIn) return
  try {
    await saved.load()
  } catch (e) {
    toast.show(e.message, 'error')
  }
}
onMounted(loadSaved)
watch(() => auth.isLoggedIn, loadSaved)

// 칸에 보여 줄 글자
function fieldText(row) {
  if (picking.value === row.key) return `지도를 눌러 ${row.label} 위치를 고르세요`
  return props[row.key]?.label ?? '아직 고르지 않았어요'
}

function togglePicking(which) {
  picking.value = picking.value === which ? null : which
}

// 저장된 위치를 고르면 그 칸에 넣고, 선택 상자는 다시 비운다
function chooseSaved(which, event) {
  const item = saved.items.find((i) => i.id === Number(event.target.value))
  event.target.value = ''
  if (!item) return
  emit('set', which, { lat: item.lat, lng: item.lng, label: item.alias })
}
</script>

<template>
  <form class="route-form" @submit.prevent="emit('search')">
    <div v-for="row in ROWS" :key="row.key" class="row">
      <span class="label">{{ row.label }}</span>
      <div class="field">
        <p class="value" :class="{ picking: picking === row.key, empty: !props[row.key] }">
          {{ fieldText(row) }}
        </p>
        <div class="actions">
          <button
            type="button"
            :class="{ on: picking === row.key }"
            @click="togglePicking(row.key)"
          >
            지도에서 선택
          </button>
          <select
            v-if="auth.isLoggedIn && saved.items.length > 0"
            :aria-label="`저장된 위치를 ${row.label}로`"
            @change="chooseSaved(row.key, $event)"
          >
            <option value="">저장된 위치</option>
            <option v-for="item in saved.items" :key="item.id" :value="item.id">
              {{ item.alias }}
            </option>
          </select>
        </div>
      </div>
    </div>

    <div class="buttons">
      <button type="button" :disabled="!start && !end" @click="emit('swap')">⇅ 바꾸기</button>
      <button type="submit" class="primary" :disabled="!canSearch">
        {{ loading ? '찾는 중...' : '길 찾기' }}
      </button>
    </div>
  </form>
</template>

<style scoped>
.route-form {
  display: flex;
  flex-direction: column;
  gap: 12px;
  margin-top: 12px;
}
.row {
  display: flex;
  gap: 8px;
}
.label {
  flex: none;
  width: 32px;
  padding-top: 7px;
  font-size: 13px;
  font-weight: 600;
}
.field {
  flex: 1;
  min-width: 0;
}
.value {
  margin: 0 0 6px;
  padding: 6px 8px;
  overflow: hidden;
  border: 1px solid #d1d5db;
  border-radius: 6px;
  font-size: 13px;
  white-space: nowrap;
  text-overflow: ellipsis;
}
.value.empty {
  color: #9ca3af;
}
.value.picking {
  border-color: #2563eb;
  background: #eff6ff;
  color: #1d4ed8;
}
.actions {
  display: flex;
  gap: 6px;
}
.actions select {
  flex: 1;
  min-width: 0;
  padding: 4px;
  border: 1px solid #d1d5db;
  border-radius: 6px;
  font-size: 12px;
}
button {
  padding: 5px 10px;
  border: 1px solid #d1d5db;
  border-radius: 6px;
  background: #fff;
  font-size: 12px;
  cursor: pointer;
}
button.on {
  border-color: #2563eb;
  background: #eff6ff;
  color: #1d4ed8;
}
button:disabled {
  color: #9ca3af;
  cursor: default;
}
.buttons {
  display: flex;
  justify-content: space-between;
}
.primary {
  padding: 6px 18px;
  border-color: #2563eb;
  background: #2563eb;
  color: #fff;
  font-size: 13px;
}
.primary:disabled {
  border-color: #d1d5db;
  background: #f3f4f6;
}
</style>