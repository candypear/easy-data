<script setup lang="ts">
import { computed } from 'vue'
import { NButton, NDrawer, NDrawerContent } from 'naive-ui'
import AppIcon from './AppIcon.vue'

const props = withDefaults(
  defineProps<{
    show: boolean
    title: string
    width?: number | string
    editable?: boolean
    editText?: string
  }>(),
  {
    width: 680,
    editable: true,
    editText: '编辑',
  },
)

const emit = defineEmits<{
  (e: 'update:show', val: boolean): void
  (e: 'edit'): void
}>()

const drawerWidth = computed(() =>
  typeof props.width === 'string' && props.width.endsWith('px')
    ? parseInt(props.width, 10)
    : props.width,
)
</script>

<template>
  <NDrawer
    :show="show"
    :width="drawerWidth"
    placement="right"
    @update:show="(val) => emit('update:show', val)"
  >
    <NDrawerContent closable>
      <template #header>
        <div class="flex items-center justify-between gap-3 w-full pr-4">
          <span class="font-semibold text-fg">{{ title }}</span>
          <NButton
            v-if="editable"
            size="small"
            type="primary"
            secondary
            @click="emit('edit')"
          >
            <template #icon><AppIcon name="Pencil" :size="14" /></template>
            {{ editText }}
          </NButton>
        </div>
      </template>
      <slot />
    </NDrawerContent>
  </NDrawer>
</template>
