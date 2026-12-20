<script setup lang="ts">
import { ref } from 'vue'
import { NPopover } from 'naive-ui'
import { AppIcon } from '@/core/components'

const emit = defineEmits<{
  add: [type: 'APPROVER' | 'CC' | 'ROUTE' | 'EXPORT']
}>()

const show = ref(false)

const items: Array<{ type: 'APPROVER' | 'CC' | 'ROUTE' | 'EXPORT'; label: string; icon: string; color: string }> = [
  { type: 'APPROVER', label: '审批人', icon: 'UserCheck', color: '#FF943E' },
  { type: 'CC', label: '抄送人', icon: 'Send', color: '#3296FA' },
  { type: 'ROUTE', label: '条件分支', icon: 'GitBranch', color: '#15BC83' },
  { type: 'EXPORT', label: '数据导出', icon: 'DatabaseZap', color: '#10B981' },
]

function handlePick(type: 'APPROVER' | 'CC' | 'ROUTE' | 'EXPORT') {
  show.value = false
  emit('add', type)
}
</script>

<template>
  <NPopover v-model:show="show" trigger="click" placement="right" :show-arrow="true">
    <template #trigger>
      <button
        type="button"
        class="flex h-7 w-7 items-center justify-center rounded-full bg-[#3296FA] text-white shadow-sm transition-transform hover:scale-110 cursor-pointer"
        title="添加节点"
      >
        <AppIcon name="Plus" :size="15" />
      </button>
    </template>
    <div class="flex items-center gap-4 px-2 py-1.5">
      <button
        v-for="item in items"
        :key="item.type"
        type="button"
        class="group flex flex-col items-center gap-1.5 text-xs text-fg hover:text-primary cursor-pointer"
        @click="handlePick(item.type)"
      >
        <span
          class="flex h-11 w-11 items-center justify-center rounded-full border border-border bg-surface shadow-xs transition-all group-hover:scale-105"
          :style="{ color: item.color }"
        >
          <AppIcon :name="item.icon" :size="20" />
        </span>
        <span>{{ item.label }}</span>
      </button>
    </div>
  </NPopover>
</template>
