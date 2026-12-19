import { defineAsyncComponent } from 'vue'

/** 独立懒加载 Tiptap v3 富文本分包 (chunk-tiptap) */
export const RichEditor = defineAsyncComponent(() => import('./RichEditorImpl.vue'))

/** 独立懒加载 md-editor-v3 分包 (chunk-md-editor) */
export const MarkdownEditor = defineAsyncComponent(() => import('./MarkdownEditorImpl.vue'))
