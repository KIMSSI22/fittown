<script setup>
import { computed, onMounted, useTemplateRef } from 'vue'

const MAX_LENGTH = 500

const text = defineModel({ type: String, default: '' })
const props = defineProps({
  busy: { type: Boolean, default: false }, // 요청 중이면 버튼을 막는다
  placeholder: { type: String, default: '댓글을 입력하세요' },
  submitLabel: { type: String, default: '등록' },
  cancellable: { type: Boolean, default: false }, // 답글, 수정 입력창에만 [취소]
  autofocus: { type: Boolean, default: false },
})
const emit = defineEmits(['submit', 'cancel'])

const textarea = useTemplateRef('textarea')

// 서버와 같은 규칙: 앞뒤 공백을 뺀 1~500자
const trimmedLength = computed(() => text.value.trim().length)
const tooLong = computed(() => trimmedLength.value > MAX_LENGTH)
const canSubmit = computed(() => !props.busy && trimmedLength.value > 0 && !tooLong.value)

function onSubmit() {
  if (canSubmit.value) emit('submit')
}

onMounted(() => {
  if (props.autofocus) textarea.value.focus()
})
</script>

<template>
  <form class="comment-form" @submit.prevent="onSubmit">
    <textarea ref="textarea" v-model="text" :placeholder="placeholder" rows="3"></textarea>
    <div class="bottom">
      <span class="length" :class="{ over: tooLong }">{{ text.length }} / {{ MAX_LENGTH }}</span>
      <button v-if="cancellable" type="button" class="btn" @click="emit('cancel')">취소</button>
      <button type="submit" class="btn primary" :disabled="!canSubmit">{{ submitLabel }}</button>
    </div>
  </form>
</template>

<style scoped>
.comment-form {
  display: flex;
  flex-direction: column;
  gap: 8px;
}
textarea {
  width: 100%;
  box-sizing: border-box;
  padding: 10px 12px;
  border: 1px solid #d1d5db;
  border-radius: 6px;
  font: inherit;
  font-size: 14px;
  line-height: 1.5;
  resize: vertical;
}
textarea:focus {
  outline: none;
  border-color: #4f46e5;
}
.bottom {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 8px;
}
.length {
  margin-right: auto;
  font-size: 12px;
  color: #9ca3af;
}
.length.over {
  color: #dc2626;
}
.btn {
  padding: 6px 14px;
  border: 1px solid #d1d5db;
  border-radius: 6px;
  background: #fff;
  color: #374151;
  font-size: 13px;
  cursor: pointer;
}
.btn.primary {
  border-color: #4f46e5;
  background: #4f46e5;
  color: #fff;
}
.btn:disabled {
  opacity: 0.5;
  cursor: default;
}
</style>