<script setup>
import { storeToRefs } from 'pinia'
import { usePanelStore } from '@/stores/panel'

// 왼쪽 패널 + 지도 화면 공통 틀. 지도를 넓게 보고 싶을 때 패널을 접을 수 있다.
// 사용: <MapPageLayout><template #panel>패널 내용</template> 지도 <template #tools>지도 오른쪽 위 버튼들</template></MapPageLayout>
// 접힘 상태는 스토어에 있어서 다른 탭으로 가도 유지된다.
const panel = usePanelStore()
const { collapsed } = storeToRefs(panel)
</script>

<template>
  <div class="map-page">
    <aside class="panel" :class="{ collapsed }" :inert="collapsed">
      <div class="panel-inner">
        <slot name="panel" />
      </div>
    </aside>

    <section class="map-area">
      <slot />
      <div v-if="$slots.tools" class="tools">
        <slot name="tools" />
      </div>
      <button
        type="button"
        class="toggle"
        :aria-expanded="!collapsed"
        :aria-label="collapsed ? '패널 펼치기' : '패널 접기'"
        :title="collapsed ? '패널 펼치기' : '패널 접기'"
        @click="panel.toggle()"
      >
        {{ collapsed ? '›' : '‹' }}
      </button>
    </section>
  </div>
</template>

<style scoped>
.map-page {
  display: flex;
  height: 100%;
}
.panel {
  flex-shrink: 0;
  width: 360px;
  overflow: hidden;
  border-right: 1px solid #e5e7eb;
  transition: width 0.2s ease;
}
.panel.collapsed {
  width: 0;
  border-right: none;
}
/* 패널이 줄어드는 동안 내용이 찌그러지지 않게 안쪽 폭은 고정 */
.panel-inner {
  box-sizing: border-box;
  width: 360px;
  height: 100%;
  padding: 16px;
  overflow-y: auto;
}
.map-area {
  position: relative;
  flex: 1;
  min-width: 0;
}
/* 지도 오른쪽 위 버튼 줄 (저장된 지역, 저장된 위치 등) */
.tools {
  position: absolute;
  top: 12px;
  right: 12px;
  z-index: 20; /* 지도와 필터 위에 */
  display: flex;
  gap: 6px;
}
.toggle {
  position: absolute;
  top: 50%;
  left: 0;
  z-index: 20; /* 지도와 필터 위에 */
  width: 22px;
  height: 56px;
  transform: translateY(-50%);
  border: 1px solid #d1d5db;
  border-left: none;
  border-radius: 0 8px 8px 0;
  background: #fff;
  color: #374151;
  font-size: 16px;
  cursor: pointer;
  box-shadow: 2px 0 4px rgba(0, 0, 0, 0.1);
}
.toggle:hover {
  background: #f3f4f6;
}
</style>