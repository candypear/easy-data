<script setup lang="ts">
import { computed, ref } from 'vue'
import { NInput, NPopover } from 'naive-ui'
import AppIcon from './AppIcon.vue'

const props = withDefaults(
  defineProps<{
    value?: string
    placeholder?: string
  }>(),
  {
    value: '',
    placeholder: '点击选择图标',
  },
)

const emit = defineEmits<{
  (e: 'update:value', val: string): void
}>()

const LUCIDE_ICON_PRESETS = [
  'LayoutDashboard', 'Home', 'Settings', 'User', 'Users', 'UserPlus', 'UserCheck',
  'Shield', 'ShieldCheck', 'ShieldAlert', 'KeyRound', 'Lock', 'Network', 'Building2',
  'FolderTree', 'LayoutGrid', 'Menu', 'ListTree', 'BookOpen', 'Bookmark', 'Tag',
  'Bell', 'Megaphone', 'Mail', 'MessageSquare', 'FileText', 'FilePenLine', 'FilePlus2',
  'Newspaper', 'MonitorDot', 'BarChart3', 'PieChart', 'TrendingUp', 'Activity',
  'Database', 'Server', 'Cloud', 'Globe', 'Search', 'Filter', 'Download', 'Upload',
  'Calendar', 'Clock', 'CheckCircle2', 'AlertCircle', 'Briefcase', 'Package',
]

const show = ref(false)
const keyword = ref('')

const filteredIcons = computed(() => {
  const q = keyword.value.trim().toLowerCase()
  if (!q) return LUCIDE_ICON_PRESETS
  return LUCIDE_ICON_PRESETS.filter((name) => name.toLowerCase().includes(q))
})

function selectIcon(name: string) {
  emit('update:value', name)
  show.value = false
}
</script>

<template>
  <NPopover v-model:show="show" trigger="click" placement="bottom-start" :width="340">
    <template #trigger>
      <div class="w-full cursor-pointer">
        <NInput
          :value="value"
          :placeholder="placeholder"
          readonly
          class="cursor-pointer"
        >
          <template #prefix>
            <AppIcon :name="value || 'Smile'" :size="16" class="text-fg-muted" />
          </template>
          <template #suffix>
            <AppIcon name="LayoutGrid" :size="15" class="text-fg-muted" />
          </template>
        </NInput>
      </div>
    </template>

    <div class="space-y-3 p-1">
      <NInput v-model:value="keyword" size="small" placeholder="搜索 lucide 图标名..." clearable>
        <template #prefix><AppIcon name="Search" :size="14" /></template>
      </NInput>
      <div class="grid max-h-56 grid-cols-6 gap-1.5 overflow-y-auto">
        <button
          v-for="name in filteredIcons"
          :key="name"
          type="button"
          class="flex h-9 w-full items-center justify-center rounded-lg border transition-colors"
          :class="
            props.value === name
              ? 'border-primary bg-primary-soft text-primary'
              : 'border-border bg-surface text-fg hover:bg-hover'
          "
          :title="name"
          @click="selectIcon(name)"
        >
          <AppIcon :name="name" :size="17" />
        </button>
      </div>
    </div>
  </NPopover>
</template>
