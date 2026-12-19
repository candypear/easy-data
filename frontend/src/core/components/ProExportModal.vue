<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import type { AxiosResponse } from 'axios'
import { NButton, NCheckbox, NInput, NModal } from 'naive-ui'
import { triggerBlobDownload } from '@/core/http/download'
import { discrete } from '@/core/theme/discrete'
import AppIcon from './AppIcon.vue'

export interface ExportFieldOption {
  key: string
  title: string
  checked?: boolean
}

const props = withDefaults(
  defineProps<{
    show: boolean
    moduleTitle?: string
    defaultFilename?: string
    fields: ExportFieldOption[]
    currentPageRows: Record<string, unknown>[]
    selectedRows: Record<string, unknown>[]
    totalCount: number
    queryParams?: Record<string, unknown>
    serverExport?: (payload: Record<string, unknown>) => Promise<AxiosResponse<Blob>>
  }>(),
  {
    moduleTitle: '数据导出',
    defaultFilename: '导出列表',
    queryParams: () => ({}),
    serverExport: undefined,
  },
)

const emit = defineEmits<{
  (e: 'update:show', val: boolean): void
}>()

const filename = ref('')
const format = ref<'xlsx' | 'csv'>('xlsx')
const scope = ref<'page' | 'selected' | 'all'>('all')
const orderedFields = ref<Array<{ key: string; title: string; checked: boolean }>>([])
const exporting = ref(false)
const draggingKey = ref<string | null>(null)

function initFields() {
  const dateSuffix = new Date().toISOString().slice(0, 10).replace(/-/g, '')
  filename.value = `${props.defaultFilename}_${dateSuffix}`
  scope.value = props.selectedRows.length > 0 ? 'selected' : 'all'
  orderedFields.value = props.fields.map((f) => ({
    key: f.key,
    title: f.title,
    checked: f.checked ?? true,
  }))
}

watch(
  () => props.show,
  (val) => {
    if (val) initFields()
  },
)

const checkedFields = computed(() => orderedFields.value.filter((f) => f.checked))

const exportCount = computed(() => {
  if (scope.value === 'page') return props.currentPageRows.length
  if (scope.value === 'selected') return props.selectedRows.length
  return props.totalCount
})

function toggleAll(checked: boolean) {
  orderedFields.value.forEach((f) => {
    f.checked = checked
  })
}

function onDragStart(key: string) {
  draggingKey.value = key
}

function onDrop(targetKey: string) {
  if (!draggingKey.value || draggingKey.value === targetKey) return
  const fromIdx = orderedFields.value.findIndex((f) => f.key === draggingKey.value)
  const toIdx = orderedFields.value.findIndex((f) => f.key === targetKey)
  if (fromIdx === -1 || toIdx === -1) return
  const [moved] = orderedFields.value.splice(fromIdx, 1)
  if (moved) orderedFields.value.splice(toIdx, 0, moved)
  draggingKey.value = null
}

async function handleExport() {
  if (checkedFields.value.length === 0) {
    discrete.message.warning('请至少勾选一个导出字段')
    return
  }
  if (scope.value === 'selected' && props.selectedRows.length === 0) {
    discrete.message.warning('当前未勾选任何数据行')
    return
  }

  exporting.value = true
  try {
    const cleanName = filename.value.trim() || props.defaultFilename
    if (scope.value === 'all' && props.serverExport) {
      const res = await props.serverExport({
        filename: cleanName,
        format: format.value,
        columns: checkedFields.value.map((f) => ({ key: f.key, title: f.title })),
        query: props.queryParams,
      })
      triggerBlobDownload(res.data, `${cleanName}.${format.value}`)
    } else {
      const rows = scope.value === 'selected' ? props.selectedRows : props.currentPageRows
      const { exportTableToFile } = await import('@/core/extensions/excel')
      await exportTableToFile({
        filename: cleanName,
        format: format.value,
        columns: checkedFields.value.map((f) => ({ key: f.key, title: f.title })),
        rows,
      })
    }
    discrete.message.success('导出任务已完成')
    emit('update:show', false)
  } finally {
    exporting.value = false
  }
}
</script>

<template>
  <NModal
    :show="show"
    :mask-closable="!exporting"
    transform-origin="center"
    @update:show="(val) => emit('update:show', val)"
  >
    <div class="w-[620px] max-w-[94vw] rounded-[14px] border border-border bg-surface text-fg shadow-2xl overflow-hidden">
      <!-- 头部 -->
      <div class="flex items-center justify-between px-6 py-4 border-b border-divider">
        <div class="flex items-center gap-2.5">
          <span class="text-base font-semibold">导出数据配置</span>
          <span class="rounded-md bg-surface-subtle border border-border px-2 py-0.5 text-xs text-fg-muted">
            {{ moduleTitle }}
          </span>
        </div>
        <button
          type="button"
          class="rounded-lg p-1 text-fg-muted hover:bg-hover hover:text-fg"
          @click="emit('update:show', false)"
        >
          <AppIcon name="X" :size="18" />
        </button>
      </div>

      <!-- 主体配置 -->
      <div class="p-6 space-y-5">
        <div>
          <label class="mb-1.5 block text-xs font-medium text-fg">
            导出文件名 <span class="text-rose-500">*</span>
          </label>
          <NInput v-model:value="filename" placeholder="请输入导出文件名">
            <template #suffix>
              <span class="text-xs font-mono text-fg-muted">.{{ format }}</span>
            </template>
          </NInput>
        </div>

        <div class="grid grid-cols-1 sm:grid-cols-2 gap-4">
          <div>
            <label class="mb-1.5 block text-xs font-medium text-fg">导出格式</label>
            <div class="grid grid-cols-2 rounded-lg border border-border overflow-hidden text-xs">
              <button
                type="button"
                class="py-2 font-medium transition-colors"
                :class="format === 'xlsx' ? 'bg-primary-soft text-primary' : 'bg-surface text-fg-muted hover:bg-hover'"
                @click="format = 'xlsx'"
              >
                Excel (.xlsx)
              </button>
              <button
                type="button"
                class="py-2 font-medium border-l border-border transition-colors"
                :class="format === 'csv' ? 'bg-primary-soft text-primary' : 'bg-surface text-fg-muted hover:bg-hover'"
                @click="format = 'csv'"
              >
                CSV (.csv)
              </button>
            </div>
          </div>

          <div>
            <label class="mb-1.5 block text-xs font-medium text-fg">导出范围</label>
            <div class="grid grid-cols-3 rounded-lg border border-border overflow-hidden text-xs tabular-nums">
              <button
                type="button"
                class="py-2 font-medium transition-colors"
                :class="scope === 'page' ? 'bg-primary-soft text-primary' : 'bg-surface text-fg-muted hover:bg-hover'"
                @click="scope = 'page'"
              >
                当前页 ({{ currentPageRows.length }})
              </button>
              <button
                type="button"
                class="py-2 font-medium border-l border-border transition-colors"
                :class="scope === 'selected' ? 'bg-primary-soft text-primary' : 'bg-surface text-fg-muted hover:bg-hover'"
                @click="scope = 'selected'"
              >
                已勾选 ({{ selectedRows.length }})
              </button>
              <button
                type="button"
                class="py-2 font-medium border-l border-border transition-colors"
                :class="scope === 'all' ? 'bg-primary-soft text-primary' : 'bg-surface text-fg-muted hover:bg-hover'"
                @click="scope = 'all'"
              >
                全部 ({{ totalCount }})
              </button>
            </div>
          </div>
        </div>

        <!-- 字段勾选与拖拽排序 -->
        <div>
          <div class="mb-2 flex items-center justify-between text-xs">
            <span class="font-medium text-fg">选择导出字段 (拖拽调整列顺序)</span>
            <div class="flex items-center gap-2 text-primary">
              <button type="button" class="hover:underline" @click="toggleAll(true)">全选</button>
              <span class="text-border">·</span>
              <button type="button" class="hover:underline" @click="initFields()">恢复默认</button>
            </div>
          </div>

          <div class="max-h-60 overflow-y-auto rounded-xl border border-border divide-y divide-divider">
            <div
              v-for="(field, index) in orderedFields"
              :key="field.key"
              draggable="true"
              class="flex items-center justify-between px-3.5 py-2.5 text-sm transition-colors hover:bg-hover cursor-grab active:cursor-grabbing"
              @dragstart="onDragStart(field.key)"
              @dragover.prevent
              @drop="onDrop(field.key)"
            >
              <div class="flex items-center gap-2.5">
                <AppIcon name="GripVertical" :size="15" class="text-fg-muted" />
                <NCheckbox v-model:checked="field.checked">
                  <span class="text-sm text-fg">{{ field.title }}</span>
                </NCheckbox>
              </div>
              <div class="flex items-center gap-4 text-xs text-fg-muted">
                <span class="font-mono">{{ field.key }}</span>
                <span class="w-4 text-right tabular-nums">{{ index + 1 }}</span>
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- 底部栏 -->
      <div class="flex items-center justify-between px-6 py-4 border-t border-divider bg-surface-subtle">
        <span class="text-xs text-fg-muted tabular-nums">
          已选 {{ checkedFields.length }} / {{ orderedFields.length }} 个字段 · 将导出 {{ exportCount }} 条数据
        </span>
        <div class="flex items-center gap-2">
          <NButton :disabled="exporting" @click="emit('update:show', false)">取消</NButton>
          <NButton type="primary" :loading="exporting" @click="handleExport">
            <template #icon><AppIcon name="Download" :size="15" /></template>
            确认导出
          </NButton>
        </div>
      </div>
    </div>
  </NModal>
</template>
