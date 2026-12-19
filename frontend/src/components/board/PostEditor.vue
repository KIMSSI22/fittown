<script setup>
import { watch } from 'vue'
import { EditorContent, useEditor } from '@tiptap/vue-3'
import StarterKit from '@tiptap/starter-kit'

// v-model: 본문 HTML (비어 있으면 빈 문자열)
// v-model:text-length: 글자 수 (서식 태그는 빼고 세며, 부모가 등록 가능 여부를 판단하는 데 쓴다)
const props = defineProps({
  modelValue: { type: String, default: '' },
  textLength: { type: Number, default: 0 },
  maxLength: { type: Number, default: 3000 },
})
const emit = defineEmits(['update:modelValue', 'update:textLength'])

// 서버도 글자 수를 문단 사이에 공백 하나를 두고 세므로, 같은 방식으로 센다
function countText(editor) {
  return editor.getText({ blockSeparator: ' ' }).trim().length
}

const editor = useEditor({
  content: props.modelValue,
  extensions: [
    StarterKit.configure({
      // 서버가 허용하지 않는 서식은 만들 수 없게 끈다 (붙여넣은 것은 일반 문단이 된다)
      heading: false,
      blockquote: false,
      codeBlock: false,
      code: false,
      strike: false,
      horizontalRule: false,
      trailingNode: false,
      link: {
        openOnClick: false,
        autolink: false,
        HTMLAttributes: { rel: 'noopener noreferrer', target: '_blank' },
      },
    }),
  ],
  onCreate: ({ editor }) => emit('update:textLength', countText(editor)),
  onUpdate: ({ editor }) => {
    emit('update:modelValue', editor.isEmpty ? '' : editor.getHTML())
    emit('update:textLength', countText(editor))
  },
})

// 부모가 값을 바꿨을 때(수정 화면이 기존 글을 불러온 뒤 등) 입력칸에 반영한다
watch(
  () => props.modelValue,
  (value) => {
    const current = editor.value
    if (!current) return
    const same = value === (current.isEmpty ? '' : current.getHTML())
    if (same) return
    current.commands.setContent(value || '')
    emit('update:textLength', countText(current))
  },
)

function toggleLink() {
  const current = editor.value
  if (!current.isActive('link') && current.state.selection.empty) {
    window.alert('링크로 만들 글자를 먼저 선택해 주세요.')
    return
  }
  const previous = current.getAttributes('link').href ?? ''
  const input = window.prompt('링크 주소를 입력하세요. 비워 두면 링크가 해제돼요.', previous)
  if (input === null) return
  const url = input.trim()
  if (url === '') {
    current.chain().focus().extendMarkRange('link').unsetLink().run()
    return
  }
  const href = /^(https?:\/\/|mailto:)/i.test(url) ? url : `https://${url}`
  current.chain().focus().extendMarkRange('link').setLink({ href }).run()
}
</script>

<template>
  <div v-if="editor" class="post-editor">
    <div class="toolbar">
      <button
        type="button"
        title="굵게"
        :class="{ active: editor.isActive('bold') }"
        @click="editor.chain().focus().toggleBold().run()"
      >
        <b>B</b>
      </button>
      <button
        type="button"
        title="기울임"
        :class="{ active: editor.isActive('italic') }"
        @click="editor.chain().focus().toggleItalic().run()"
      >
        <i>I</i>
      </button>
      <button
        type="button"
        title="밑줄"
        :class="{ active: editor.isActive('underline') }"
        @click="editor.chain().focus().toggleUnderline().run()"
      >
        <u>U</u>
      </button>
      <span class="divider"></span>
      <button
        type="button"
        title="글머리 목록"
        :class="{ active: editor.isActive('bulletList') }"
        @click="editor.chain().focus().toggleBulletList().run()"
      >
        •≡
      </button>
      <button
        type="button"
        title="번호 목록"
        :class="{ active: editor.isActive('orderedList') }"
        @click="editor.chain().focus().toggleOrderedList().run()"
      >
        1.
      </button>
      <span class="divider"></span>
      <button type="button" title="링크" :class="{ active: editor.isActive('link') }" @click="toggleLink">
        🔗
      </button>
    </div>

    <EditorContent :editor="editor" class="body" />

    <div class="foot">
      <span class="hint">※ 개인정보(전화번호, 상세 주소 등)는 적지 말아주세요.</span>
      <span class="count" :class="{ over: textLength > maxLength }">
        {{ textLength.toLocaleString() }} / {{ maxLength.toLocaleString() }}자
      </span>
    </div>
  </div>
</template>

<style scoped>
.post-editor {
  border: 1px solid #d1d5db;
  border-radius: 6px;
  background: #fff;
}
.post-editor:focus-within {
  border-color: #4f46e5;
}
.toolbar {
  display: flex;
  align-items: center;
  gap: 2px;
  padding: 6px 8px;
  border-bottom: 1px solid #e5e7eb;
}
.toolbar button {
  min-width: 32px;
  height: 30px;
  padding: 0 8px;
  border: 0;
  border-radius: 4px;
  background: transparent;
  font-size: 14px;
  cursor: pointer;
}
.toolbar button:hover {
  background: #f3f4f6;
}
.toolbar button.active {
  background: #e0e7ff;
  color: #4f46e5;
}
.divider {
  width: 1px;
  height: 18px;
  margin: 0 6px;
  background: #e5e7eb;
}
.body :deep(.ProseMirror) {
  min-height: 240px;
  padding: 14px 16px;
  font-size: 15px;
  line-height: 1.8;
  outline: none;
}
.body :deep(.ProseMirror p) {
  margin: 0 0 8px;
}
.body :deep(.ProseMirror ul),
.body :deep(.ProseMirror ol) {
  margin: 0 0 8px;
  padding-left: 24px;
}
.body :deep(.ProseMirror li > p) {
  margin: 0;
}
.body :deep(.ProseMirror a) {
  color: #4f46e5;
  text-decoration: underline;
}
.foot {
  display: flex;
  justify-content: space-between;
  padding: 8px 12px;
  border-top: 1px solid #f3f4f6;
  font-size: 12px;
  color: #9ca3af;
}
.count.over {
  color: #dc2626;
  font-weight: 600;
}
</style>