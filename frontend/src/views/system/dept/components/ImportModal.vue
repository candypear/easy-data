<script setup lang="ts">
import { computed, h, ref, watch } from 'vue'
import {
  NAlert,
  NButton,
  NDataTable,
  NModal,
  NRadioButton,
  NRadioGroup,
  NTag,
  type DataTableColumns,
} from 'naive-ui'
import {
  deptApi,
  type DeptImportMode,
  type DeptImportPreview,
  type DeptImportRow,
} from '@/api/dept'
import { discrete } from '@/core/theme/discrete'
import AppIcon from '@/core/components/AppIcon.vue'

const props = defineProps<{
  show: boolean
}>()

const emit = defineEmits<{
  (e: 'update:show', val: boolean): void
  (e: 'imported'): void
}>()

const fileInputRef = ref<HTMLInputElement | null>(null)
const selectedFile = ref<File | null>(null)
const mode = ref<DeptImportMode>('UPSERT')
const preview = ref<DeptImportPreview | null>(null)
const loadingPreview = ref(false)
const committing = ref(false)
const downloadingTpl = ref(false)
const isDragging = ref(false)

watch(
  () => props.show,
  (visible) => {
    if (!visible) {
      resetState()
    }
  },
)

function resetState() {
  selectedFile.value = null
  preview.value = null
  isDragging.value = false
}

const ACTION_META: Record<
  DeptImportRow['action'],
  { label: string; type: 'success' | 'info' | 'warning' | 'default' | 'error' }
> = {
  CREATE: { label: '新增', type: 'success' },
  UPDATE: { label: '更新', type: 'info' },
  MOVE: { label: '调整上级', type: 'warning' },
  SKIP: { label: '跳过', type: 'default' },
  ERROR: { label: '错误', type: 'error' },
}

const columns = computed<DataTableColumns<DeptImportRow>>(() => [
  {
    title: '行',
    key: 'rowNum',
    width: 56,
    render: (row) => h('span', { class: 'tabular-nums text-xs text-fg-muted' }, String(row.rowNum)),
  },
  {
    title: '动作',
    key: 'action',
    width: 90,
    render: (row) => {
      const meta = ACTION_META[row.action] || { label: row.action, type: 'default' as const }
      return h(NTag, { size: 'small', type: meta.type, bordered: false }, { default: () => meta.label })
    },
  },
  {
    title: '科室编码',
    key: 'code',
    width: 120,
    ellipsis: { tooltip: true },
    render: (row) => h('span', { class: 'font-mono text-xs text-fg' }, row.code || '—'),
  },
  {
    title: '科室名称',
    key: 'name',
    width: 140,
    ellipsis: { tooltip: true },
  },
  {
    title: '上级科室编码',
    key: 'parentCode',
    width: 165,
    render: (row) => {
      if (row.action === 'MOVE') {
        const from = row.oldParentCode || '根节点'
        const to = row.parentCode || '根节点'
        return h('span', { class: 'font-mono text-xs text-amber-600 dark:text-amber-400' }, `${from} → ${to}`)
      }
      if (!row.parentCode) {
        return h('span', { class: 'text-xs text-fg-muted' }, '（根节点）')
      }
      return h(
        'span',
        { class: 'font-mono text-xs text-fg' },
        row.resolvedParentName ? `${row.parentCode} (${row.resolvedParentName})` : row.parentCode,
      )
    },
  },
  {
    title: '类型',
    key: 'deptTypeLabel',
    width: 88,
    render: (row) => row.deptTypeLabel || row.deptType || '—',
  },
  {
    title: '负责人',
    key: 'leaderName',
    width: 96,
    ellipsis: { tooltip: true },
    render: (row) => row.leaderName || row.leaderUsername || '—',
  },
  {
    title: '校验说明',
    key: 'errors',
    minWidth: 200,
    render: (row) => {
      if (row.errors?.length) {
        return h(
          'div',
          { class: 'space-y-0.5 text-xs text-rose-500' },
          row.errors.map((err) => h('div', err)),
        )
      }
      if (row.warnings?.length) {
        return h(
          'div',
          { class: 'space-y-0.5 text-xs text-amber-600 dark:text-amber-400' },
          row.warnings.map((w) => h('div', w)),
        )
      }
      return h('span', { class: 'text-xs text-fg-muted' }, '通过')
    },
  },
])

async function handleDownloadTemplate() {
  downloadingTpl.value = true
  try {
    await deptApi.downloadTemplate()
  } finally {
    downloadingTpl.value = false
  }
}

function triggerSelectFile() {
  fileInputRef.value?.click()
}

async function runPreview(file: File, targetMode: DeptImportMode) {
  loadingPreview.value = true
  try {
    preview.value = await deptApi.previewImport(file, targetMode)
  } catch {
    preview.value = null
  } finally {
    loadingPreview.value = false
  }
}

async function acceptFile(file?: File) {
  if (!file) return
  if (!file.name.toLowerCase().endsWith('.xlsx')) {
    discrete.message.warning('仅支持上传 .xlsx 格式的 Excel 文件')
    return
  }
  if (file.size > 5 * 1024 * 1024) {
    discrete.message.warning('Excel 文件大小不能超过 5MB')
    return
  }
  selectedFile.value = file
  await runPreview(file, mode.value)
}

async function handleFileChange(event: Event) {
  const input = event.target as HTMLInputElement
  const file = input.files?.[0]
  input.value = ''
  await acceptFile(file)
}

async function handleDrop(event: DragEvent) {
  isDragging.value = false
  const file = event.dataTransfer?.files?.[0]
  await acceptFile(file)
}

async function handleModeChange(nextMode: DeptImportMode) {
  mode.value = nextMode
  if (selectedFile.value) {
    await runPreview(selectedFile.value, nextMode)
  }
}

async function handleCommit() {
  if (!selectedFile.value || !preview.value?.canCommit) return
  committing.value = true
  try {
    const res = await deptApi.commitImport(selectedFile.value, mode.value)
    discrete.message.success(
      `导入完成：新增 ${res.createdCount}、更新 ${res.updatedCount}、调整上级 ${res.movedCount}、跳过 ${res.skippedCount}`,
    )
    emit('imported')
    emit('update:show', false)
  } finally {
    committing.value = false
  }
}
</script>

<template>
  <NModal
    :show="show"
    preset="card"
    title="导入科室（树状结构）"
    class="w-[960px] max-w-[94vw]"
    :mask-closable="false"
    @update:show="(val) => emit('update:show', val)"
  >
    <div class="space-y-4">
      <!-- 顶部工具栏：模板 + 重复编码策略 -->
      <div class="flex flex-wrap items-center justify-between gap-3 rounded-xl border border-border bg-surface-subtle p-3.5">
        <div class="flex flex-wrap items-center gap-3">
          <NButton size="small" :loading="downloadingTpl" @click="handleDownloadTemplate">
            <template #icon><AppIcon name="Download" :size="14" /></template>
            下载导入模板
          </NButton>
          <span class="text-xs text-fg-muted">
            以「科室编码 + 上级科室编码」构建树，子行可在父行之前
          </span>
        </div>

        <div class="flex items-center gap-2">
          <span class="text-xs text-fg-muted">重复编码策略：</span>
          <NRadioGroup :value="mode" size="small" @update:value="handleModeChange">
            <NRadioButton value="UPSERT">新增并更新</NRadioButton>
            <NRadioButton value="INSERT_ONLY">仅新增跳过已有</NRadioButton>
          </NRadioGroup>
        </div>
      </div>

      <!-- 文件选择 / 拖拽区 -->
      <input
        ref="fileInputRef"
        type="file"
        accept=".xlsx"
        class="hidden"
        @change="handleFileChange"
      />
      <div
        v-if="!preview"
        class="flex flex-col items-center justify-center gap-2 rounded-xl border border-dashed py-10 px-6 text-center transition-colors cursor-pointer"
        :class="
          isDragging
            ? 'border-primary bg-primary-soft'
            : 'border-border bg-surface hover:border-primary/60'
        "
        @click="triggerSelectFile"
        @dragover.prevent="isDragging = true"
        @dragleave="isDragging = false"
        @drop.prevent="handleDrop"
      >
        <div class="flex h-11 w-11 items-center justify-center rounded-xl bg-primary-soft text-primary">
          <AppIcon name="UploadCloud" :size="22" />
        </div>
        <div class="text-sm font-medium text-fg">
          {{ loadingPreview ? '正在解析并校验树形结构...' : '点击或拖拽 .xlsx 文件到此处上传' }}
        </div>
        <div class="text-xs text-fg-muted">
          单次最多 2000 行，≤ 5MB；导出的科室 Excel 可直接原样回导
        </div>
      </div>

      <!-- 预校验结果 -->
      <template v-else>
        <div class="flex flex-wrap items-center justify-between gap-2">
          <div class="flex flex-wrap items-center gap-2 text-xs">
            <span class="font-medium text-fg">{{ selectedFile?.name }}</span>
            <NTag size="small" :bordered="false">共 {{ preview.totalCount }} 行</NTag>
            <NTag size="small" type="success" :bordered="false">新增 {{ preview.createCount }}</NTag>
            <NTag size="small" type="info" :bordered="false">更新 {{ preview.updateCount }}</NTag>
            <NTag size="small" type="warning" :bordered="false">调整上级 {{ preview.moveCount }}</NTag>
            <NTag v-if="preview.skipCount > 0" size="small" :bordered="false">跳过 {{ preview.skipCount }}</NTag>
            <NTag v-if="preview.errorCount > 0" size="small" type="error" :bordered="false">
              错误 {{ preview.errorCount }}
            </NTag>
          </div>
          <NButton size="tiny" quaternary :loading="loadingPreview" @click="triggerSelectFile">
            重新选择文件
          </NButton>
        </div>

        <NAlert v-if="preview.errorCount > 0" type="error" :show-icon="true">
          检测到 {{ preview.errorCount }} 行错误（含不存在的上级编码、循环引用或字段异常）。本功能采用整批原子事务，请修正 Excel 后重新上传。
        </NAlert>
        <NAlert v-else-if="!preview.canCommit" type="info" :show-icon="true">
          当前文件没有需要新增或更新的科室（所有记录均被跳过）。
        </NAlert>
        <NAlert v-else type="success" :show-icon="true">
          树形结构校验通过，未检测到环引用或断链，点击「确认导入」将在单一事务内按父子顺序写入。
        </NAlert>

        <NDataTable
          :columns="columns"
          :data="preview.rows"
          :loading="loadingPreview"
          :row-key="(row: DeptImportRow) => row.rowNum"
          :max-height="360"
          :scroll-x="880"
          size="small"
          bordered
        />
      </template>
    </div>

    <template #footer>
      <div class="flex items-center justify-end gap-2">
        <NButton @click="emit('update:show', false)">取消</NButton>
        <NButton
          type="primary"
          :loading="committing"
          :disabled="!preview?.canCommit || loadingPreview"
          @click="handleCommit"
        >
          确认导入
        </NButton>
      </div>
    </template>
  </NModal>
</template>
