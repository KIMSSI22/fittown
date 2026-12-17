import { ref } from 'vue'
import { defineStore } from 'pinia'

// 지도 화면 왼쪽 패널의 접힘 상태. 탭을 옮겨도 그대로 유지되도록 화면 밖(스토어)에 둔다.
export const usePanelStore = defineStore('panel', () => {
  const collapsed = ref(false)

  function toggle() {
    collapsed.value = !collapsed.value
  }

  return { collapsed, toggle }
})