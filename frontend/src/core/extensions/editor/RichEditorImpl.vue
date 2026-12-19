<script setup lang="ts">
import { computed, onBeforeUnmount, ref, watch } from 'vue'
import { EditorContent, useEditor } from '@tiptap/vue-3'
import StarterKit from '@tiptap/starter-kit'
import Placeholder from '@tiptap/extension-placeholder'
import Image from '@tiptap/extension-image'
import TextAlign from '@tiptap/extension-text-align'
import { apiConfig } from '@/config/api.config'
import AppIcon from '@/core/components/AppIcon.vue'

const props = withDefaults(
  defineProps<{
    value?: string
    placeholder?: string
    uploadImage?: (file: File) => Promise<string>
  }>(),
  {
    value: '',
    placeholder: '请输入正文内容...',
    uploadImage: undefined,
  },
)

const emit = defineEmits<{
  (e: 'update:value', val: string): void
}>()

const imageInputRef = ref<HTMLInputElement | null>(null)

const editor = useEditor({
  content: props.value,
  extensions: [
    StarterKit,
    Placeholder.configure({ placeholder: props.placeholder }),
    Image,
    TextAlign.configure({ types: ['heading', 'paragraph'] }),
  ],
  onUpdate: ({ editor: instance }) => {
    emit('update:value', instance.getHTML())
  },
})

watch(
  () => props.value,
  (val) => {
    const instance = editor.value
    if (instance && instance.getHTML() !== val) {
      instance.commands.setContent(val || '', { emitUpdate: false })
    }
  },
)

onBeforeUnmount(() => {
  editor.value?.destroy()
})

const wordCount = computed(() => {
  const text = editor.value?.getText() || ''
  return text.replace(/\s+/g, '').length
})

async function handleImagePicked(e: Event) {
  const input = e.target as HTMLInputElement
  const file = input.files?.[0]
  input.value = ''
  if (!file || !editor.value) return
  const url = props.uploadImage
    ? await props.uploadImage(file)
    : (await apiConfig.uploadAdapter({ file })).url
  editor.value.chain().focus().setImage({ src: url }).run()
}
</script>

<template>
  <div class="rounded-xl border border-border bg-surface overflow-hidden">
    <input
      ref="imageInputRef"
      type="file"
      accept="image/*"
      class="hidden"
      @change="handleImagePicked"
    />

    <!-- Tiptap 工具栏 -->
    <div
      v-if="editor"
      class="flex flex-wrap items-center gap-1 border-b border-divider bg-surface-subtle px-3 py-2 text-fg"
    >
      <button
        type="button"
        class="rounded p-1.5 hover:bg-hover disabled:opacity-40"
        title="撤销"
        :disabled="!editor.can().undo()"
        @click="editor.chain().focus().undo().run()"
      >
        <AppIcon name="Undo2" :size="15" />
      </button>
      <button
        type="button"
        class="rounded p-1.5 hover:bg-hover disabled:opacity-40"
        title="重做"
        :disabled="!editor.can().redo()"
        @click="editor.chain().focus().redo().run()"
      >
        <AppIcon name="Redo2" :size="15" />
      </button>

      <div class="mx-1 h-4 w-px bg-border" />

      <button
        type="button"
        class="rounded px-2 py-1 text-xs font-medium hover:bg-hover"
        :class="editor.isActive('heading', { level: 2 }) ? 'bg-primary-soft text-primary' : ''"
        @click="editor.chain().focus().toggleHeading({ level: 2 }).run()"
      >
        H2
      </button>
      <button
        type="button"
        class="rounded px-2 py-1 text-xs font-medium hover:bg-hover"
        :class="editor.isActive('heading', { level: 3 }) ? 'bg-primary-soft text-primary' : ''"
        @click="editor.chain().focus().toggleHeading({ level: 3 }).run()"
      >
        H3
      </button>

      <div class="mx-1 h-4 w-px bg-border" />

      <button
        type="button"
        class="rounded p-1.5 hover:bg-hover"
        :class="editor.isActive('bold') ? 'bg-primary-soft text-primary' : ''"
        title="加粗"
        @click="editor.chain().focus().toggleBold().run()"
      >
        <AppIcon name="Bold" :size="15" />
      </button>
      <button
        type="button"
        class="rounded p-1.5 hover:bg-hover"
        :class="editor.isActive('italic') ? 'bg-primary-soft text-primary' : ''"
        title="斜体"
        @click="editor.chain().focus().toggleItalic().run()"
      >
        <AppIcon name="Italic" :size="15" />
      </button>
      <button
        type="button"
        class="rounded p-1.5 hover:bg-hover"
        :class="editor.isActive('strike') ? 'bg-primary-soft text-primary' : ''"
        title="删除线"
        @click="editor.chain().focus().toggleStrike().run()"
      >
        <AppIcon name="Strikethrough" :size="15" />
      </button>

      <div class="mx-1 h-4 w-px bg-border" />

      <button
        type="button"
        class="rounded p-1.5 hover:bg-hover"
        :class="editor.isActive('bulletList') ? 'bg-primary-soft text-primary' : ''"
        title="无序列表"
        @click="editor.chain().focus().toggleBulletList().run()"
      >
        <AppIcon name="List" :size="15" />
      </button>
      <button
        type="button"
        class="rounded p-1.5 hover:bg-hover"
        :class="editor.isActive('orderedList') ? 'bg-primary-soft text-primary' : ''"
        title="有序列表"
        @click="editor.chain().focus().toggleOrderedList().run()"
      >
        <AppIcon name="ListOrdered" :size="15" />
      </button>

      <div class="mx-1 h-4 w-px bg-border" />

      <button
        type="button"
        class="rounded p-1.5 hover:bg-hover"
        :class="editor.isActive({ textAlign: 'left' }) ? 'bg-primary-soft text-primary' : ''"
        title="左对齐"
        @click="editor.chain().focus().setTextAlign('left').run()"
      >
        <AppIcon name="AlignLeft" :size="15" />
      </button>
      <button
        type="button"
        class="rounded p-1.5 hover:bg-hover"
        :class="editor.isActive({ textAlign: 'center' }) ? 'bg-primary-soft text-primary' : ''"
        title="居中"
        @click="editor.chain().focus().setTextAlign('center').run()"
      >
        <AppIcon name="AlignCenter" :size="15" />
      </button>
      <button
        type="button"
        class="rounded p-1.5 hover:bg-hover"
        :class="editor.isActive('codeBlock') ? 'bg-primary-soft text-primary' : ''"
        title="代码块"
        @click="editor.chain().focus().toggleCodeBlock().run()"
      >
        <AppIcon name="Code2" :size="15" />
      </button>
      <button
        type="button"
        class="rounded p-1.5 hover:bg-hover"
        title="插入图片"
        @click="imageInputRef?.click()"
      >
        <AppIcon name="Image" :size="15" />
      </button>
    </div>

    <!-- 编辑区域 -->
    <EditorContent :editor="editor" class="tiptap-editor-body min-h-[360px] p-5 text-sm leading-7 text-fg" />

    <!-- 底部字数统计 -->
    <div class="border-t border-divider px-4 py-2 text-xs text-fg-muted tabular-nums">
      字数统计：{{ wordCount }} 字
    </div>
  </div>
</template>

<style scoped>
.tiptap-editor-body :deep(.ProseMirror) {
  min-height: 320px;
  outline: none;
}
.tiptap-editor-body :deep(.ProseMirror h2) {
  font-size: 1.25rem;
  font-weight: 700;
  margin: 0.75rem 0 0.5rem;
}
.tiptap-editor-body :deep(.ProseMirror h3) {
  font-size: 1.05rem;
  font-weight: 600;
  margin: 0.5rem 0;
}
.tiptap-editor-body :deep(.ProseMirror pre) {
  border-radius: 0.5rem;
  background-color: var(--app-surface-subtle);
  border: 1px solid var(--app-border);
  padding: 0.75rem 1rem;
  font-family: var(--font-mono);
  font-size: 0.85rem;
  overflow-x: auto;
}
.tiptap-editor-body :deep(.ProseMirror p.is-editor-empty:first-child::before) {
  color: var(--app-fg-muted);
  content: attr(data-placeholder);
  float: left;
  height: 0;
  pointer-events: none;
}
</style>
