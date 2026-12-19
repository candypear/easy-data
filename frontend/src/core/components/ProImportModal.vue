<script setup lang="ts">
import { computed, onBeforeUnmount, ref, watch } from 'vue'
import { NButton, NCheckbox, NModal, NProgress, NRadio, NRadioGroup, NSwitch, NTooltip } from 'naive-ui'
import { discrete } from '@/core/theme/discrete'
import type { ExcelColumn } from '@/core/extensions/excel'
import AppIcon from './AppIcon.vue'

export interface ImportRowValidation {
  valid: boolean
  errors: Record<string, string>
}

export interface ImportTaskProgress {
  taskId: string
  status: 'running' | 'completed' | 'failed'
  total: number
  processed: number
  successCount: number
  failCount: number
  percent: number
  logs: Array<{ id: string; level: 'success' | 'error' | 'info'; message: string; time: string }>
  failedRows?: Array<Record<string, unknown> & { errorReason?: string }>
}

export interface ProImportConfig {
  title?: string
  columns: ExcelColumn[]
  sampleRow?: Record<string, unknown>
  validateRow?: (row: Record<string, string>, index: number) => ImportRowValidation
  submitTask: (payload: {
    rows: Record<string, string>[]
    duplicateStrategy: 'skip' | 'overwrite'
  }) => Promise<{ taskId: string }>
  pollTask: (taskId: string) => Promise<ImportTaskProgress>
}

const props = defineProps<{
  show: boolean
  config: ProImportConfig
}>()

const emit = defineEmits<{
  (e: 'update:show', val: boolean): void
  (e: 'completed'): void
}>()

interface ParsedPreviewRow {
  rowNum: number
  data: Record<string, string>
  valid: boolean
  errors: Record<string, string>
}

const step = ref<1 | 2 | 3>(1)
const fileName = ref('')
const fileSizeLabel = ref('')
const parsedRows = ref<ParsedPreviewRow[]>([])
const onlyShowInvalid = ref(false)
const duplicateStrategy = ref<'skip' | 'overwrite'>('skip')
const autoSkipInvalid = ref(true)
const parsing = ref(false)
const submitting = ref(false)
const taskProgress = ref<ImportTaskProgress | null>(null)
const fileInputRef = ref<HTMLInputElement | null>(null)

let pollTimer: ReturnType<typeof setInterval> | null = null

function stopPolling() {
  if (pollTimer) {
    clearInterval(pollTimer)
    pollTimer = null
  }
}

function resetState() {
  stopPolling()
  step.value = 1
  fileName.value = ''
  fileSizeLabel.value = ''
  parsedRows.value = []
  onlyShowInvalid.value = false
  duplicateStrategy.value = 'skip'
  autoSkipInvalid.value = true
  taskProgress.value = null
}

watch(
  () => props.show,
  (val) => {
    if (!val) stopPolling()
    else resetState()
  },
)

onBeforeUnmount(stopPolling)

const validRows = computed(() => parsedRows.value.filter((r) => r.valid))
const invalidRows = computed(() => parsedRows.value.filter((r) => !r.valid))
const displayRows = computed(() => (onlyShowInvalid.value ? invalidRows.value : parsedRows.value))

async function handleDownloadTemplate() {
  const { downloadExcelTemplate } = await import('@/core/extensions/excel')
  await downloadExcelTemplate(
    `${props.config.title || '数据导入'}_模板`,
    props.config.columns,
    props.config.sampleRow,
  )
  discrete.message.success('模板下载成功')
}

function runValidation(rawRows: Record<string, string>[]): ParsedPreviewRow[] {
  return rawRows.map((row, idx) => {
    const res = props.config.validateRow
      ? props.config.validateRow(row, idx)
      : { valid: true, errors: {} }
    return {
      rowNum: idx + 2,
      data: row,
      valid: res.valid,
      errors: res.errors,
    }
  })
}

async function processSelectedFile(file: File) {
  parsing.value = true
  try {
    const { parseExcelFile } = await import('@/core/extensions/excel')
    const rawRows = await parseExcelFile(file, props.config.columns)
    if (rawRows.length === 0) {
      discrete.message.warning('未解析到有效数据行，请确认模板表头是否正确')
      return
    }
    fileName.value = file.name
    fileSizeLabel.value = `${Math.max(1, Math.round(file.size / 1024))} KB`
    parsedRows.value = runValidation(rawRows)
    step.value = 2
  } finally {
    parsing.value = false
  }
}

/** 一键填充演示 Excel 解析结果（方便无本地文件时直接体验 3 步预览与异步进度） */
function loadDemoSample() {
  fileName.value = 'users_demo_import.xlsx'
  fileSizeLabel.value = '42 KB'
  const colKeys = props.config.columns.map((c) => c.key)
  const sampleData: Record<string, string>[] = [
    { [colKeys[0] || 'name']: '张明', [colKeys[1] || 'phone']: '13800138011', [colKeys[2] || 'deptName']: '心血管内科', [colKeys[3] || 'roleCode']: 'ROLE_USER' },
    { [colKeys[0] || 'name']: '李芳', [colKeys[1] || 'phone']: '13900138', [colKeys[2] || 'deptName']: '医学影像科', [colKeys[3] || 'roleCode']: 'ROLE_OPERATOR' },
    { [colKeys[0] || 'name']: '王浩', [colKeys[1] || 'phone']: '13600136003', [colKeys[2] || 'deptName']: '临床检验科', [colKeys[3] || 'roleCode']: 'ROLE_USER' },
    { [colKeys[0] || 'name']: '', [colKeys[1] || 'phone']: '13700137004', [colKeys[2] || 'deptName']: '神经外科', [colKeys[3] || 'roleCode']: 'ROLE_USER' },
    { [colKeys[0] || 'name']: '赵雪', [colKeys[1] || 'phone']: '13500135005', [colKeys[2] || 'deptName']: '行政后勤部', [colKeys[3] || 'roleCode']: 'ROLE_FINANCE' },
  ]
  parsedRows.value = runValidation(sampleData)
  step.value = 2
}

async function handleFileChange(e: Event) {
  const input = e.target as HTMLInputElement
  const file = input.files?.[0]
  if (file) {
    await processSelectedFile(file)
  }
  input.value = ''
}

async function handleStartImport() {
  const rowsToSubmit = (autoSkipInvalid.value ? validRows.value : parsedRows.value).map((r) => r.data)
  if (rowsToSubmit.length === 0) {
    discrete.message.warning('没有可导入的有效数据')
    return
  }
  submitting.value = true
  try {
    const { taskId } = await props.config.submitTask({
      rows: rowsToSubmit,
      duplicateStrategy: duplicateStrategy.value,
    })
    step.value = 3
    taskProgress.value = {
      taskId,
      status: 'running',
      total: rowsToSubmit.length,
      processed: 0,
      successCount: 0,
      failCount: 0,
      percent: 0,
      logs: [{ id: 'init', level: 'info', message: `任务 ${taskId} 已创建，正在后台执行...`, time: '刚刚' }],
    }

    pollTimer = setInterval(async () => {
      try {
        const res = await props.config.pollTask(taskId)
        taskProgress.value = res
        if (res.status !== 'running') {
          stopPolling()
          emit('completed')
        }
      } catch {
        stopPolling()
      }
    }, 450)
  } finally {
    submitting.value = false
  }
}

async function handleDownloadFailed() {
  if (!taskProgress.value?.failedRows?.length) return
  const { exportTableToFile } = await import('@/core/extensions/excel')
  await exportTableToFile({
    filename: `导入失败明细_${taskProgress.value.taskId}`,
    format: 'xlsx',
    columns: [
      ...props.config.columns,
      { key: 'errorReason', title: '失败原因', width: 28 },
    ],
    rows: taskProgress.value.failedRows,
  })
}
</script>

<template>
  <NModal
    :show="show"
    :mask-closable="step !== 3"
    transform-origin="center"
    @update:show="(val) => emit('update:show', val)"
  >
    <div class="w-[820px] max-w-[95vw] rounded-[14px] border border-border bg-surface text-fg shadow-2xl overflow-hidden">
      <!-- 头部 -->
      <div class="flex items-center justify-between px-6 py-4 border-b border-divider">
        <div class="flex items-center gap-3">
          <span class="text-base font-semibold">{{ config.title || '批量导入' }}</span>
          <span
            v-if="fileName && step >= 2"
            class="inline-flex items-center gap-1.5 rounded-full bg-emerald-500/10 px-2.5 py-0.5 text-xs font-medium text-emerald-600 dark:text-emerald-400"
          >
            <AppIcon name="FileSpreadsheet" :size="13" />
            <span>{{ fileName }} ({{ fileSizeLabel }})</span>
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

      <!-- 3 步向导条 -->
      <div class="flex items-center justify-center gap-4 px-6 py-4 border-b border-divider bg-surface-subtle text-xs">
        <div class="flex items-center gap-2">
          <span
            class="flex h-6 w-6 items-center justify-center rounded-full font-semibold"
            :class="step > 1 ? 'bg-emerald-500 text-white' : 'bg-primary text-white'"
          >
            <AppIcon v-if="step > 1" name="Check" :size="14" />
            <span v-else>1</span>
          </span>
          <span class="font-medium">1. 上传文件</span>
        </div>
        <div class="h-px w-12 bg-border" />
        <div class="flex items-center gap-2">
          <span
            class="flex h-6 w-6 items-center justify-center rounded-full font-semibold"
            :class="step > 2 ? 'bg-emerald-500 text-white' : step === 2 ? 'bg-primary text-white' : 'border border-border bg-surface text-fg-muted'"
          >
            <AppIcon v-if="step > 2" name="Check" :size="14" />
            <span v-else>2</span>
          </span>
          <span :class="step >= 2 ? 'font-medium text-fg' : 'text-fg-muted'">2. 数据预览与校验</span>
        </div>
        <div class="h-px w-12 bg-border" />
        <div class="flex items-center gap-2">
          <span
            class="flex h-6 w-6 items-center justify-center rounded-full font-semibold"
            :class="step === 3 ? 'bg-primary text-white' : 'border border-border bg-surface text-fg-muted'"
          >
            3
          </span>
          <span :class="step === 3 ? 'font-medium text-fg' : 'text-fg-muted'">3. 执行导入</span>
        </div>
      </div>

      <!-- Step 1: 下载模板与上传 -->
      <div v-if="step === 1" class="p-6 space-y-5">
        <div class="flex items-center justify-between rounded-xl border border-border bg-surface-subtle px-4 py-3 text-xs">
          <div>
            <div class="font-medium text-fg">第一步：下载标准导入模板</div>
            <div class="mt-0.5 text-fg-muted">请严格保留标准模板表头，避免解析列映射失败。</div>
          </div>
          <NButton size="small" @click="handleDownloadTemplate">
            <template #icon><AppIcon name="Download" :size="14" /></template>
            下载模板 (.xlsx)
          </NButton>
        </div>

        <div
          class="flex flex-col items-center justify-center rounded-xl border-2 border-dashed border-border bg-surface-subtle/50 py-12 px-6 text-center transition-colors hover:border-primary/50 cursor-pointer"
          @click="fileInputRef?.click()"
        >
          <input
            ref="fileInputRef"
            type="file"
            accept=".xlsx,.xls"
            class="hidden"
            @change="handleFileChange"
          />
          <div class="mb-3 flex h-12 w-12 items-center justify-center rounded-full bg-primary-soft text-primary">
            <AppIcon name="UploadCloud" :size="24" />
          </div>
          <div class="text-sm font-medium text-fg">
            {{ parsing ? '正在解析 Excel 数据...' : '点击选择 Excel 文件上传 (.xlsx)' }}
          </div>
          <p class="mt-1 text-xs text-fg-muted">支持单次最高 5,000 行记录导入，上传前将本地自动预校验格式</p>
          <NButton size="small" type="primary" secondary class="mt-4" @click.stop="loadDemoSample">
            一键加载演示样本数据（含异常校验）
          </NButton>
        </div>
      </div>

      <!-- Step 2: 数据预览与异常标红 -->
      <div v-else-if="step === 2" class="p-6 space-y-4">
        <div class="flex flex-wrap items-center justify-between gap-3 text-xs">
          <div class="flex items-center gap-4 tabular-nums">
            <span>共解析 <b>{{ parsedRows.length }}</b> 条</span>
            <span class="inline-flex items-center gap-1 text-emerald-600 dark:text-emerald-400">
              <span class="h-1.5 w-1.5 rounded-full bg-emerald-500" />
              校验通过 {{ validRows.length }} 条
            </span>
            <span class="inline-flex items-center gap-1 text-rose-600 dark:text-rose-400">
              <span class="h-1.5 w-1.5 rounded-full bg-rose-500" />
              格式异常 {{ invalidRows.length }} 条
            </span>
          </div>
          <div class="flex items-center gap-3">
            <label class="inline-flex items-center gap-1.5 text-fg-muted">
              <NSwitch v-model:value="onlyShowInvalid" size="small" />
              <span>仅看异常行</span>
            </label>
            <button type="button" class="text-primary hover:underline" @click="step = 1">
              重新上传
            </button>
          </div>
        </div>

        <div class="max-h-64 overflow-auto rounded-xl border border-border">
          <table class="w-full text-left text-xs border-collapse">
            <thead class="bg-surface-subtle text-fg-muted border-b border-border">
              <tr>
                <th class="px-3 py-2.5 font-medium w-14">行号</th>
                <th v-for="col in config.columns" :key="col.key" class="px-3 py-2.5 font-medium">
                  {{ col.title }}
                </th>
                <th class="px-3 py-2.5 font-medium w-24">校验状态</th>
              </tr>
            </thead>
            <tbody class="divide-y divide-divider">
              <tr v-for="row in displayRows" :key="row.rowNum" class="hover:bg-hover">
                <td class="px-3 py-2.5 tabular-nums text-fg-muted">{{ row.rowNum }}</td>
                <td v-for="col in config.columns" :key="col.key" class="px-3 py-2">
                  <NTooltip v-if="row.errors[col.key]" trigger="hover">
                    <template #trigger>
                      <div class="rounded border border-rose-500 bg-rose-500/8 px-2 py-1 text-rose-600 dark:text-rose-400">
                        {{ row.data[col.key] || '必填项为空' }}
                      </div>
                    </template>
                    {{ row.errors[col.key] }}
                  </NTooltip>
                  <span v-else class="text-fg">{{ row.data[col.key] || '-' }}</span>
                </td>
                <td class="px-3 py-2.5">
                  <span
                    v-if="row.valid"
                    class="inline-flex items-center gap-1 rounded bg-emerald-500/10 px-2 py-0.5 text-emerald-600 dark:text-emerald-400"
                  >
                    ✓ 通过
                  </span>
                  <span
                    v-else
                    class="inline-flex items-center gap-1 rounded bg-rose-500/10 px-2 py-0.5 text-rose-600 dark:text-rose-400"
                  >
                    ✕ 异常
                  </span>
                </td>
              </tr>
            </tbody>
          </table>
        </div>

        <div class="flex flex-wrap items-center justify-between gap-3 pt-1 text-xs">
          <div class="flex items-center gap-3">
            <span class="text-fg-muted">重复数据处理：</span>
            <NRadioGroup v-model:value="duplicateStrategy" size="small">
              <NRadio value="skip">跳过重复数据</NRadio>
              <NRadio value="overwrite">覆盖更新已有数据</NRadio>
            </NRadioGroup>
          </div>
          <NCheckbox v-model:checked="autoSkipInvalid">
            <span class="text-xs text-fg-muted tabular-nums">
              自动跳过 {{ invalidRows.length }} 条校验异常行，仅导入 {{ validRows.length }} 条有效数据
            </span>
          </NCheckbox>
        </div>
      </div>

      <!-- Step 3: 异步轮询实时进度 -->
      <div v-else-if="step === 3 && taskProgress" class="p-6 space-y-5">
        <div class="text-center space-y-2">
          <div class="mx-auto flex h-12 w-12 items-center justify-center rounded-full bg-primary-soft text-primary">
            <AppIcon
              :name="taskProgress.status === 'running' ? 'CloudUpload' : 'CheckCircle2'"
              :size="24"
            />
          </div>
          <div class="text-base font-semibold">
            {{ taskProgress.status === 'running' ? '正在后台执行数据导入...' : '批量导入任务已执行完成' }}
          </div>
          <div class="text-xs text-fg-muted">
            任务编号：<span class="font-mono">{{ taskProgress.taskId }}</span> · 请勿刷新页面
          </div>
        </div>

        <div class="flex items-center gap-3">
          <NProgress
            type="line"
            :percentage="taskProgress.percent"
            :status="taskProgress.status === 'failed' ? 'error' : taskProgress.status === 'completed' ? 'success' : 'info'"
            :show-indicator="false"
          />
          <span class="w-12 text-right text-sm font-semibold tabular-nums">
            {{ taskProgress.percent }}%
          </span>
        </div>

        <div class="grid grid-cols-3 gap-3">
          <div class="rounded-xl border border-border bg-surface-subtle p-3.5">
            <div class="text-xs text-fg-muted">已处理 / 总数</div>
            <div class="mt-1 text-xl font-bold tabular-nums">
              {{ taskProgress.processed }} / {{ taskProgress.total }}
            </div>
          </div>
          <div class="rounded-xl border border-border bg-surface-subtle p-3.5">
            <div class="text-xs text-fg-muted">导入成功</div>
            <div class="mt-1 text-xl font-bold text-emerald-600 dark:text-emerald-400 tabular-nums">
              {{ taskProgress.successCount }}
            </div>
          </div>
          <div class="rounded-xl border border-border bg-surface-subtle p-3.5">
            <div class="text-xs text-fg-muted">导入失败</div>
            <div class="mt-1 text-xl font-bold text-rose-600 dark:text-rose-400 tabular-nums">
              {{ taskProgress.failCount }}
            </div>
          </div>
        </div>

        <div class="rounded-xl border border-border bg-surface-subtle p-4 space-y-2">
          <div class="flex items-center justify-between text-xs">
            <span class="font-semibold text-fg">实时处理动态</span>
            <button
              v-if="taskProgress.status !== 'running' && taskProgress.failedRows?.length"
              type="button"
              class="text-primary hover:underline font-medium"
              @click="handleDownloadFailed"
            >
              下载失败明细 Excel
            </button>
            <span v-else class="text-fg-muted">完成后可下载失败明细 Excel</span>
          </div>
          <div class="max-h-32 overflow-y-auto space-y-1.5 text-xs">
            <div
              v-for="log in taskProgress.logs"
              :key="log.id"
              class="flex items-center justify-between gap-2"
            >
              <div class="flex items-center gap-2 min-w-0">
                <span
                  class="h-1.5 w-1.5 rounded-full shrink-0"
                  :class="
                    log.level === 'success'
                      ? 'bg-emerald-500'
                      : log.level === 'error'
                        ? 'bg-rose-500'
                        : 'bg-primary'
                  "
                />
                <span class="truncate text-fg">{{ log.message }}</span>
              </div>
              <span class="shrink-0 text-fg-muted">{{ log.time }}</span>
            </div>
          </div>
        </div>
      </div>

      <!-- 底部按钮栏 -->
      <div class="flex items-center justify-between px-6 py-4 border-t border-divider bg-surface-subtle">
        <div class="text-xs text-fg-muted">
          <NButton v-if="step === 2" size="small" @click="step = 1">上一步</NButton>
          <span v-else-if="step === 3">支持异步任务轮询，大文件导入稳定不超时</span>
        </div>
        <div class="flex items-center gap-2">
          <template v-if="step === 1">
            <NButton @click="emit('update:show', false)">取消</NButton>
          </template>
          <template v-else-if="step === 2">
            <NButton @click="emit('update:show', false)">取消</NButton>
            <NButton type="primary" :loading="submitting" @click="handleStartImport">
              确认开始导入 ({{ autoSkipInvalid ? validRows.length : parsedRows.length }}条)
            </NButton>
          </template>
          <template v-else>
            <NButton @click="emit('update:show', false)">
              {{ taskProgress?.status === 'running' ? '后台继续运行' : '关闭' }}
            </NButton>
            <NButton
              v-if="taskProgress?.status === 'running'"
              type="primary"
              disabled
              loading
            >
              导入中 {{ taskProgress.percent }}%...
            </NButton>
            <NButton
              v-else
              type="primary"
              @click="emit('update:show', false)"
            >
              完成
            </NButton>
          </template>
        </div>
      </div>
    </div>
  </NModal>
</template>
