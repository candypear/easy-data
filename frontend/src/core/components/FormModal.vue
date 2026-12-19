<script setup lang="ts">
import { computed } from 'vue'
import { NButton, NModal } from 'naive-ui'

const props = withDefaults(
  defineProps<{
    show: boolean
    title: string
    width?: number | string
    loading?: boolean
    submitText?: string
    cancelText?: string
    hideFooter?: boolean
  }>(),
  {
    width: 520,
    loading: false,
    submitText: '保存',
    cancelText: '取消',
    hideFooter: false,
  },
)

const emit = defineEmits<{
  (e: 'update:show', val: boolean): void
  (e: 'submit'): void
  (e: 'close'): void
}>()

const modalStyle = computed(() => ({
  width: typeof props.width === 'number' ? `${props.width}px` : props.width,
  maxWidth: '94vw',
}))

function handleUpdateShow(val: boolean) {
  emit('update:show', val)
  if (!val) emit('close')
}
</script>

<template>
  <NModal
    :show="show"
    preset="card"
    :title="title"
    :style="modalStyle"
    :mask-closable="!loading"
    :closable="!loading"
    @update:show="handleUpdateShow"
  >
    <slot />
    <template v-if="!hideFooter" #footer>
      <div class="flex justify-end gap-2">
        <NButton :disabled="loading" @click="handleUpdateShow(false)">{{ cancelText }}</NButton>
        <NButton type="primary" :loading="loading" @click="emit('submit')">{{ submitText }}</NButton>
      </div>
    </template>
  </NModal>
</template>
