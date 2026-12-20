<script setup lang="ts">
import { defineAsyncComponent, ref } from 'vue'
import type { SqlCompletionSchema } from './SqlEditorInner.vue'

const AsyncSqlEditor = defineAsyncComponent(() => import('./SqlEditorInner.vue'))

defineProps<{
  value: string
  dialect?: string
  placeholder?: string
  readonly?: boolean
  height?: string
  schema?: SqlCompletionSchema
}>()

const emit = defineEmits<{
  'update:value': [val: string]
  execute: []
}>()

const innerRef = ref<{ formatSql: () => void; insertText: (s: string) => void } | null>(null)

defineExpose({
  formatSql: () => innerRef.value?.formatSql(),
  insertText: (snippet: string) => innerRef.value?.insertText(snippet),
})
</script>

<template>
  <AsyncSqlEditor
    ref="innerRef"
    :value="value"
    :dialect="dialect"
    :placeholder="placeholder"
    :readonly="readonly"
    :height="height"
    :schema="schema"
    @update:value="emit('update:value', $event)"
    @execute="emit('execute')"
  />
</template>
