<script setup>
import { useAuthStore } from '@/stores/auth'
import { MAX_SAVED_REGIONS, useSavedRegionsStore } from '@/stores/savedRegions'
import { useToastStore } from '@/stores/toast'

// 지도 오른쪽 위 "저장된 지역" 버튼과 목록. 항목을 누르면 select 로 알려 준다.
defineProps({
  activeAdmCode: { type: String, default: null }, // 지도에서 선택된 동 (목록에서 강조)
})
const emit = defineEmits(['select'])

const auth = useAuthStore()
const saved = useSavedRegionsStore()
const toast = useToastStore()

// 목록이 열려 있는지. 부모가 v-model:open 으로 넘기면 부모가 관리하고, 안 넘기면 이 안에서 관리한다
const open = defineModel('open', { type: Boolean, default: false })

// '대전광역시' → '대전'
function shortSido(name) {
  return name.replace(/(특별자치시|특별자치도|특별시|광역시)$/, '')
}

async function toggle() {
  // 부모가 관리할 때는 open 값이 다음 화면 갱신 때 바뀌므로, 바뀔 값을 따로 들고 판단한다
  const next = !open.value
  open.value = next
  if (!next || !auth.isLoggedIn) return
  try {
    await saved.load()
  } catch (e) {
    toast.show(e.message, 'error')
  }
}

async function remove(item) {
  if (!window.confirm(`'${item.dongName}' 지역을 저장 목록에서 삭제할까요?`)) return
  try {
    await saved.remove(item.admCode)
    toast.show('삭제했어요', 'success')
  } catch (e) {
    toast.show(e.message, 'error')
  }
}
</script>

<template>
  <div class="saved-regions">
    <button type="button" class="toggle" :class="{ active: open }" :aria-expanded="open" @click="toggle">
      저장된 지역
    </button>

    <div v-if="open" class="dropdown">
      <p v-if="!auth.isLoggedIn" class="empty">로그인하면 저장한 지역을 볼 수 있어요</p>
      <p v-else-if="saved.loading && !saved.loaded" class="empty">불러오는 중...</p>
      <p v-else-if="saved.items.length === 0" class="empty">
        아직 저장한 지역이 없어요. 추천 결과에서 저장해 보세요
      </p>
      <template v-else>
        <p class="count">{{ saved.items.length }}/{{ MAX_SAVED_REGIONS }}</p>
        <ol>
          <li v-for="(item, i) in saved.items" :key="item.admCode">
            <button
              type="button"
              class="item"
              :class="{ on: item.admCode === activeAdmCode }"
              @click="emit('select', item)"
            >
              {{ i + 1 }}. {{ shortSido(item.sidoName) }} {{ item.sigunguName }} {{ item.dongName }}
            </button>
            <button
              type="button"
              class="remove"
              :aria-label="`${item.dongName} 삭제`"
              @click="remove(item)"
            >
              ×
            </button>
          </li>
        </ol>
      </template>
    </div>
  </div>
</template>

<style scoped>
.saved-regions {
  position: relative; /* 목록은 버튼 바로 아래에 띄운다 */
}
.toggle {
  padding: 8px 14px;
  border: 1px solid #d1d5db;
  border-radius: 8px;
  background: #fff;
  font-size: 13px;
  cursor: pointer;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.1);
}
.toggle.active {
  background: #fef08a;
  font-weight: 600;
}
.dropdown {
  position: absolute;
  top: calc(100% + 6px);
  right: 0;
  box-sizing: border-box;
  width: 260px;
  max-height: 360px;
  padding: 8px;
  overflow-y: auto;
  border: 1px solid #d1d5db;
  border-radius: 8px;
  background: #fff;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.12);
}
.empty {
  margin: 4px;
  font-size: 13px;
  color: #6b7280;
}
.count {
  margin: 0 0 6px 4px;
  font-size: 12px;
  color: #9ca3af;
}
ol {
  margin: 0;
  padding: 0;
  list-style: none;
}
li {
  display: flex;
  align-items: stretch;
  gap: 4px;
  margin-bottom: 6px;
}
.item {
  flex: 1;
  min-width: 0;
  padding: 8px 10px;
  overflow: hidden;
  border: 1px solid #d1d5db;
  border-radius: 6px;
  background: #fff;
  font-size: 14px;
  text-align: left;
  white-space: nowrap;
  text-overflow: ellipsis;
  cursor: pointer;
}
.item:hover {
  background: #eef2ff;
}
.item.on {
  border-color: #ef4444;
  background: #eef2ff;
}
.remove {
  width: 28px;
  border: 1px solid #d1d5db;
  border-radius: 6px;
  background: #fff;
  color: #6b7280;
  font-size: 16px;
  cursor: pointer;
}
.remove:hover {
  background: #fee2e2;
  color: #b91c1c;
}
</style>