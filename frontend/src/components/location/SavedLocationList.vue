<script setup>
import { useAuthStore } from '@/stores/auth'
import { MAX_SAVED_LOCATIONS, useSavedLocationsStore } from '@/stores/savedLocations'
import { useToastStore } from '@/stores/toast'

// 지도 오른쪽 위 "저장된 위치" 버튼과 목록. 항목을 누르면 select 로 알려 준다.
const emit = defineEmits(['select'])

const auth = useAuthStore()
const saved = useSavedLocationsStore()
const toast = useToastStore()

// 목록이 열려 있는지. 부모가 v-model:open 으로 넘기면 부모가 관리하고, 안 넘기면 이 안에서 관리한다
const open = defineModel('open', { type: Boolean, default: false })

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
  if (!window.confirm(`'${item.alias}' 위치를 삭제할까요?`)) return
  try {
    await saved.remove(item.id)
    toast.show('삭제했어요', 'success')
  } catch (e) {
    toast.show(e.message, 'error')
  }
}
</script>

<template>
  <div class="saved-locations">
    <button type="button" class="toggle" :class="{ active: open }" :aria-expanded="open" @click="toggle">
      저장된 위치
    </button>

    <div v-if="open" class="dropdown">
      <p v-if="!auth.isLoggedIn" class="empty">로그인하면 저장한 위치를 볼 수 있어요</p>
      <p v-else-if="saved.loading" class="empty">불러오는 중...</p>
      <p v-else-if="saved.items.length === 0" class="empty">
        아직 저장한 위치가 없어요. 지도에서 위치를 누르고 저장해 보세요
      </p>
      <template v-else>
        <p class="count">{{ saved.items.length }}/{{ MAX_SAVED_LOCATIONS }}</p>
        <ol>
          <li v-for="(item, i) in saved.items" :key="item.id">
            <button type="button" class="item" @click="emit('select', item)">
              <span class="alias">{{ i + 1 }}. {{ item.alias }}</span>
              <span v-if="item.dongName" class="dong">{{ item.dongName }}</span>
            </button>
            <button
              type="button"
              class="remove"
              :aria-label="`${item.alias} 삭제`"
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
.saved-locations {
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
  display: flex;
  align-items: baseline; /* 크기가 다른 이름과 동 글자의 밑선을 맞춘다 */
  gap: 6px;
  padding: 8px 10px;
  border: 1px solid #d1d5db;
  border-radius: 6px;
  background: #fff;
  text-align: left;
  cursor: pointer;
}
.item:hover {
  background: #eef2ff;
}
/* 이름이 길면 이름만 말줄임(...)하고 동 이름은 항상 보이게 한다 */
.alias {
  min-width: 0;          
  overflow: hidden;
  font-size: 14px;
  white-space: nowrap;
  text-overflow: ellipsis;
}
.dong {
  flex-shrink: 0;       
  font-size: 12px;
  color: #6b7280;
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