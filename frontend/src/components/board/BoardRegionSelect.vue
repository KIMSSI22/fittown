<script setup>
import { ref, watch } from 'vue'
import { fetchDongs, fetchSidos, fetchSigungus } from '@/api/regions'

// v-model: { sidoCode, sigunguCode, admCode } (선택 안 함은 빈 문자열)
const props = defineProps({
  modelValue: { type: Object, required: true },
  allLabel: { type: String, default: '전체' },
})
const emit = defineEmits(['update:modelValue'])

const sidos = ref([])
const sigungus = ref([])
const dongs = ref([])

fetchSidos()
  .then((list) => (sidos.value = list))
  .catch(() => {})

// 위 단계 값이 바뀌면(화면에서 고르거나 주소로 들어올 때) 아래 단계 목록을 다시 불러온다
watch(
  () => props.modelValue.sidoCode,
  async (code) => {
    sigungus.value = code ? await fetchSigungus(code).catch(() => []) : []
  },
  { immediate: true },
)
watch(
  () => props.modelValue.sigunguCode,
  async (code) => {
    dongs.value = code ? await fetchDongs(code).catch(() => []) : []
  },
  { immediate: true },
)

function pickSido(code) {
  emit('update:modelValue', { sidoCode: code, sigunguCode: '', admCode: '' })
}
function pickSigungu(code) {
  emit('update:modelValue', { ...props.modelValue, sigunguCode: code, admCode: '' })
}
function pickDong(code) {
  emit('update:modelValue', { ...props.modelValue, admCode: code })
}
</script>

<template>
  <div class="region-select">
    <select @change="pickSido($event.target.value)">
      <option value="" :selected="!modelValue.sidoCode">{{ allLabel }}</option>
      <option v-for="s in sidos" :key="s.code" :value="s.code" :selected="s.code === modelValue.sidoCode">
        {{ s.name }}
      </option>
    </select>

    <select :disabled="!modelValue.sidoCode" @change="pickSigungu($event.target.value)">
      <option value="" :selected="!modelValue.sigunguCode">{{ allLabel }}</option>
      <option
        v-for="g in sigungus"
        :key="g.code"
        :value="g.code"
        :selected="g.code === modelValue.sigunguCode"
      >
        {{ g.name }}
      </option>
    </select>

    <select :disabled="!modelValue.sigunguCode" @change="pickDong($event.target.value)">
      <option value="" :selected="!modelValue.admCode">{{ allLabel }}</option>
      <option v-for="d in dongs" :key="d.code" :value="d.code" :selected="d.code === modelValue.admCode">
        {{ d.name }}
      </option>
    </select>
  </div>
</template>

<style scoped>
.region-select {
  display: flex;
  gap: 8px;
}
select {
  height: 36px;
  min-width: 110px;
  padding: 0 8px;
  border: 1px solid #d1d5db;
  border-radius: 6px;
  background: #fff;
  font-size: 14px;
}
select:disabled {
  background: #f3f4f6;
  color: #9ca3af;
}
</style>