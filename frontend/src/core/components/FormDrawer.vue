<script setup lang="ts">
import { computed } from 'vue'
import { NButton, NDrawer, NDrawerContent } from 'naive-ui'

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
    width: 640,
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

const drawerWidth = computed(() =>
  typeof props.width === 'string' && props.width.endsWith('px')
    ? parseInt(props.width, 10)
    : props.width,
)

function handleUpdateShow(val: boolean) {
  emit('update:show', val)
  if (!val) emit('close')
}
</script>

<template>
  <NDrawer
    :show="show"
    :width="drawerWidth"
    placement="right"
    :mask-closable="!loading"
    @update:show="handleUpdateShow"
  >
    <NDrawerContent :title="title" :closable="!loading">
      <slot />
      <template v-if="!hideFooter" #footer>
        <div class="flex justify-end gap-2 w-full">
          <NButton :disabled="loading" @click="handleUpdateShow(false)">{{ cancelText }}</NButton>
          <NButton type="primary" :loading="loading" @click="emit('submit')">{{ submitText }}</NButton>
        </div>
      </template>
    </NDrawerContent>
  </NDrawer>
</template>
