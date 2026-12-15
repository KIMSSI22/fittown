<script setup>
import { useToastStore } from '@/stores/toast'

const toast = useToastStore()
</script>

<template>
  <Transition name="toast">
    <div
      v-if="toast.message"
      class="toast"
      :class="toast.type"
      role="status"
      @click="toast.hide()"
    >
      {{ toast.message }}
    </div>
  </Transition>
</template>

<style scoped>
.toast {
  position: fixed;
  top: 16px;
  left: 50%;
  transform: translateX(-50%);
  z-index: 1000;
  padding: 10px 18px;
  border-radius: 8px;
  background: #374151;
  color: #fff;
  font-size: 14px;
  box-shadow: 0 4px 12px rgb(0 0 0 / 0.15);
  cursor: pointer;
}
.toast.success {
  background: #16a34a;
}
.toast.error {
  background: #dc2626;
}
.toast-enter-active,
.toast-leave-active {
  transition:
    opacity 0.2s,
    transform 0.2s;
}
.toast-enter-from,
.toast-leave-to {
  opacity: 0;
  transform: translate(-50%, -8px);
}
</style>