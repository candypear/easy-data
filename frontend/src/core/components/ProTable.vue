<script setup lang="ts" generic="T extends object = Record<string, unknown>">
import { computed, h, onMounted, reactive, ref, useSlots, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import type { AxiosResponse } from 'axios'
import {
  NButton,
  NCheckbox,
  NDataTable,
  NDatePicker,
  NDropdown,
  NInput,
  NPagination,
  NPopover,
  NSelect,
  type DataTableColumns,
  type DataTableRowKey,
} from 'naive-ui'
import type { PageResult } from '@/core/http'
import { DictSelect } from '@/core/dict'
import AppIcon from './AppIcon.vue'
import ProExportModal, { type ExportFieldOption } from './ProExportModal.vue'
import ProImportModal, { type ProImportConfig } from './ProImportModal.vue'

export interface SearchSchema {
  key: string
  label: string
  type: 'input' | 'select' | 'dict' | 'daterange'
  placeholder?: string
  dictCode?: string
  options?: Array<{ label: string; value: string | number }>
}

export interface ProTableColumn<T = Record<string, unknown>> {
  key: string
  title: string
  width?: number
  minWidth?: number
  fixed?: 'left' | 'right'
  align?: 'left' | 'center' | 'right'
  ellipsis?: boolean | { tooltip: boolean }
  exportable?: boolean
  hiddenByDefault?: boolean
  render?: (row: T, index: number) => unknown
}

export interface EnableExportConfig {
  filename?: string
  moduleTitle?: string
  serverExport?: (payload: Record<string, unknown>) => Promise<AxiosResponse<Blob>>
}

const props = withDefaults(
  defineProps<{
    rowKey?: string | ((row: T) => string | number)
    columns: ProTableColumn<T>[]
    searchSchemas?: SearchSchema[]
    request: (params: Record<string, unknown>) => Promise<PageResult<T>>
    initialParams?: Record<string, unknown>
    enableExport?: boolean | EnableExportConfig
    enableImport?: ProImportConfig
    selectable?: boolean
    syncUrl?: boolean
    pagination?: boolean
  }>(),
  {
    rowKey: 'id',
    searchSchemas: () => [],
    initialParams: () => ({}),
    enableExport: false,
    enableImport: undefined,
    selectable: true,
    syncUrl: false,
    pagination: true,
  },
)

const slots = useSlots()
const route = useRoute()
const router = useRouter()

const loading = ref(false)
const rows = ref<T[]>([]) as { value: T[] }
const total = ref(0)
const current = ref(1)
const size = ref(20)
const density = ref<'small' | 'medium' | 'large'>('medium')
const searchExpanded = ref(false)
const checkedRowKeys = ref<DataTableRowKey[]>([])
const hiddenColKeys = ref<string[]>(
  props.columns.filter((c) => c.hiddenByDefault).map((c) => c.key),
)

const exportModalVisible = ref(false)
const importModalVisible = ref(false)

type QueryFieldValue = string | number | [number, number] | Array<string | number> | null
const queryForm = reactive<Record<string, QueryFieldValue>>({})

function setQueryField(key: string, val: QueryFieldValue) {
  queryForm[key] = val
}

function initQueryForm() {
  for (const schema of props.searchSchemas) {
    const urlVal = props.syncUrl ? route.query[schema.key] : undefined
    if (urlVal !== undefined && !Array.isArray(urlVal)) {
      queryForm[schema.key] = urlVal
    } else if (props.initialParams[schema.key] !== undefined) {
      queryForm[schema.key] = props.initialParams[schema.key] as QueryFieldValue
    } else {
      queryForm[schema.key] = null
    }
  }
  if (props.syncUrl) {
    const urlCurrent = Number(route.query.current ?? route.query.page)
    const urlSize = Number(route.query.size ?? route.query.pageSize)
    if (urlCurrent > 0) current.value = urlCurrent
    if (urlSize > 0) size.value = urlSize
  }
}

initQueryForm()

watch(
  () => props.initialParams,
  (next) => {
    Object.assign(queryForm, next)
  },
  { deep: true },
)

const visibleSearchSchemas = computed(() => {
  if (searchExpanded.value || props.searchSchemas.length <= 3) {
    return props.searchSchemas
  }
  return props.searchSchemas.slice(0, 3)
})

const hasSelectionColumn = computed(() => props.selectable && Boolean(slots['batch-actions']))

const computedColumns = computed<DataTableColumns<Record<string, unknown>>>(() => {
  const cols: DataTableColumns<Record<string, unknown>> = []
  if (hasSelectionColumn.value) {
    cols.push({ type: 'selection', fixed: 'left' })
  }
  for (const col of props.columns) {
    if (hiddenColKeys.value.includes(col.key)) continue
    cols.push({
      key: col.key,
      title: col.title,
      width: col.width,
      minWidth: col.minWidth,
      fixed: col.fixed,
      align: col.align,
      ellipsis: col.ellipsis ?? { tooltip: true },
      render: col.render as DataTableColumns<Record<string, unknown>>[number] extends infer U
        ? U extends { render?: infer R }
          ? R
          : never
        : never,
    })
  }
  return cols
})

const computedScrollX = computed(() => {
  let total = 0
  for (const col of computedColumns.value) {
    const record = col as { type?: string; width?: number | string; minWidth?: number | string }
    if (record.type === 'selection') {
      total += 48
      continue
    }
    total += Number(record.width) || Number(record.minWidth) || 120
  }
  return Math.max(900, total)
})

const exportFields = computed<ExportFieldOption[]>(() =>
  props.columns
    .filter((c) => c.key !== 'actions' && c.exportable !== false)
    .map((c) => ({
      key: c.key,
      title: c.title,
      checked: !hiddenColKeys.value.includes(c.key),
    })),
)

const exportConfig = computed<EnableExportConfig>(() =>
  typeof props.enableExport === 'object' ? props.enableExport : {},
)

const selectedRows = computed(() => {
  const keyFn =
    typeof props.rowKey === 'function'
      ? props.rowKey
      : (row: T) => (row as Record<string, unknown>)[props.rowKey as string] as string | number
  return rows.value.filter((row) => checkedRowKeys.value.includes(keyFn(row)))
})

function buildParams() {
  const params: Record<string, unknown> = {
    ...props.initialParams,
    current: current.value,
    size: size.value,
  }
  for (const [k, v] of Object.entries(queryForm)) {
    if (v !== null && v !== undefined && v !== '') {
      params[k] = v
    }
  }
  return params
}

function syncUrlQuery() {
  if (!props.syncUrl) return
  const nextQuery: Record<string, string> = {}
  if (current.value > 1) nextQuery.current = String(current.value)
  if (size.value !== 20) nextQuery.size = String(size.value)
  for (const schema of props.searchSchemas) {
    const val = queryForm[schema.key]
    if (val !== null && val !== undefined && val !== '' && !Array.isArray(val)) {
      nextQuery[schema.key] = String(val)
    }
  }
  void router.replace({ query: nextQuery })
}

async function fetchData() {
  loading.value = true
  try {
    syncUrlQuery()
    const res = await props.request(buildParams())
    // 防空页回退逻辑：删除当前页最后一条后若页码>1且列表为空，自动回退上一页
    if (res.records.length === 0 && current.value > 1 && res.total > 0) {
      current.value = Math.max(1, current.value - 1)
      const retry = await props.request(buildParams())
      rows.value = retry.records
      total.value = retry.total
    } else {
      rows.value = res.records
      total.value = res.total
    }
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  current.value = 1
  void fetchData()
}

function handleReset() {
  for (const schema of props.searchSchemas) {
    queryForm[schema.key] = null
  }
  current.value = 1
  void fetchData()
}

function clearSelection() {
  checkedRowKeys.value = []
}

function reload() {
  void fetchData()
}

function resetAndReload() {
  current.value = 1
  clearSelection()
  void fetchData()
}

const densityOptions = [
  { label: '紧凑', key: 'small', icon: () => h(AppIcon, { name: 'AlignJustify', size: 14 }) },
  { label: '适中 (默认)', key: 'medium', icon: () => h(AppIcon, { name: 'Menu', size: 14 }) },
  { label: '宽松', key: 'large', icon: () => h(AppIcon, { name: 'Rows3', size: 14 }) },
]

function toggleColumnVisible(key: string, checked: boolean) {
  if (checked) {
    hiddenColKeys.value = hiddenColKeys.value.filter((k) => k !== key)
  } else if (!hiddenColKeys.value.includes(key)) {
    hiddenColKeys.value.push(key)
  }
}

function resolveRowKey(row: Record<string, unknown>): string | number {
  return typeof props.rowKey === 'function'
    ? props.rowKey(row as T)
    : (row[props.rowKey] as string | number)
}

onMounted(() => {
  void fetchData()
})

defineExpose({
  reload,
  resetAndReload,
  clearSelection,
  getQueryParams: buildParams,
})
</script>

<template>
  <!-- 方案 A：一体单白卡 -->
  <div class="rounded-xl border border-border bg-surface text-fg flex flex-col flex-1">
    <!-- 筛选区 -->
    <div v-if="searchSchemas.length > 0" class="p-5">
      <div class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4 items-end">
        <div v-for="schema in visibleSearchSchemas" :key="schema.key" class="space-y-1.5">
          <label class="block text-xs font-medium text-fg-muted">{{ schema.label }}</label>
          <NInput
            v-if="schema.type === 'input'"
            :value="(queryForm[schema.key] as string | null)"
            :placeholder="schema.placeholder || `请输入${schema.label}`"
            clearable
            @update:value="(v) => setQueryField(schema.key, v)"
            @keydown.enter="handleSearch"
          />
          <DictSelect
            v-else-if="schema.type === 'dict'"
            :value="(queryForm[schema.key] as string | number | null)"
            :code="schema.dictCode || ''"
            :placeholder="schema.placeholder || `全部${schema.label}`"
            clearable
            @update:value="(v) => setQueryField(schema.key, v)"
          />
          <NSelect
            v-else-if="schema.type === 'select'"
            :value="(queryForm[schema.key] as string | number | null)"
            :options="schema.options || []"
            :placeholder="schema.placeholder || `全部${schema.label}`"
            clearable
            @update:value="(v) => setQueryField(schema.key, v)"
          />
          <NDatePicker
            v-else-if="schema.type === 'daterange'"
            :value="(queryForm[schema.key] as [number, number] | null)"
            type="daterange"
            clearable
            class="w-full"
            @update:value="(v) => setQueryField(schema.key, v)"
          />
        </div>

        <!-- 筛选动作（查询用 secondary 次主按钮） -->
        <div class="flex items-center gap-2 lg:justify-end">
          <NButton type="primary" secondary @click="handleSearch">查询</NButton>
          <NButton @click="handleReset">重置</NButton>
          <button
            v-if="searchSchemas.length > 3"
            type="button"
            class="inline-flex items-center gap-1 px-1.5 py-1 text-xs font-medium text-primary hover:underline whitespace-nowrap"
            @click="searchExpanded = !searchExpanded"
          >
            <span>{{ searchExpanded ? '收起' : '展开' }}</span>
            <AppIcon :name="searchExpanded ? 'ChevronUp' : 'ChevronDown'" :size="14" />
          </button>
        </div>
      </div>
    </div>

    <!-- 1px 细分割线 -->
    <div v-if="searchSchemas.length > 0" class="border-t border-divider" />

    <!-- 工具栏 + 表格主区 -->
    <div class="p-5 flex-1 flex flex-col gap-4">
      <div class="flex flex-wrap items-center justify-between gap-3">
        <!-- 左侧：未勾选展示主按钮，勾选后平滑切为批量操作条 -->
        <div
          v-if="checkedRowKeys.length > 0 && $slots['batch-actions']"
          class="flex flex-wrap items-center gap-2.5 rounded-lg border border-primary/25 bg-primary-soft px-3 py-1.5"
        >
          <span class="text-xs font-medium text-primary tabular-nums">
            已选 {{ checkedRowKeys.length }} 项
          </span>
          <div class="h-3.5 w-px bg-primary/25" />
          <slot
            name="batch-actions"
            :selected-row-keys="checkedRowKeys"
            :selected-rows="selectedRows"
            :clear-selection="clearSelection"
          />
          <button
            type="button"
            class="text-xs text-fg-muted hover:text-fg ml-1"
            @click="clearSelection"
          >
            取消选择
          </button>
        </div>
        <div v-else class="flex flex-wrap items-center gap-2">
          <slot name="toolbar-left" />
        </div>

        <!-- 右侧工具集：导入 / 导出 / 刷新 / 密度 / 列设置 -->
        <div class="flex items-center gap-2">
          <slot name="toolbar-right" />
          <NButton v-if="enableImport" @click="importModalVisible = true">
            <template #icon><AppIcon name="Upload" :size="15" /></template>
            导入
          </NButton>
          <NButton v-if="enableExport" @click="exportModalVisible = true">
            <template #icon><AppIcon name="Download" :size="15" /></template>
            导出
          </NButton>

          <div class="flex items-center gap-1.5">
            <button
              type="button"
              class="inline-flex h-8 w-8 items-center justify-center rounded-lg border border-border bg-surface text-fg-muted transition-colors hover:bg-hover hover:text-fg"
              title="刷新"
              @click="reload"
            >
              <AppIcon name="RotateCw" :size="15" />
            </button>

            <NDropdown
              trigger="click"
              :options="densityOptions"
              @select="(key) => (density = key as typeof density)"
            >
              <button
                type="button"
                class="inline-flex h-8 w-8 items-center justify-center rounded-lg border border-border bg-surface text-fg-muted transition-colors hover:bg-hover hover:text-fg"
                title="表格密度"
              >
                <AppIcon name="SlidersHorizontal" :size="15" />
              </button>
            </NDropdown>

            <NPopover trigger="click" placement="bottom-end" :width="220">
              <template #trigger>
                <button
                  type="button"
                  class="inline-flex h-8 w-8 items-center justify-center rounded-lg border border-border bg-surface text-fg-muted transition-colors hover:bg-hover hover:text-fg"
                  title="列显隐设置"
                >
                  <AppIcon name="Columns3" :size="15" />
                </button>
              </template>
              <div class="space-y-2 py-1">
                <div class="flex items-center justify-between text-xs font-semibold text-fg pb-1.5 border-b border-divider">
                  <span>列显示设置</span>
                  <button type="button" class="text-primary font-normal hover:underline" @click="hiddenColKeys = []">
                    重置
                  </button>
                </div>
                <div class="max-h-56 space-y-1.5 overflow-y-auto">
                  <div v-for="col in columns" :key="col.key" class="flex items-center">
                    <NCheckbox
                      :checked="!hiddenColKeys.includes(col.key)"
                      @update:checked="(val) => toggleColumnVisible(col.key, val)"
                    >
                      <span class="text-xs">{{ col.title }}</span>
                    </NCheckbox>
                  </div>
                </div>
              </div>
            </NPopover>
          </div>
        </div>
      </div>

      <!-- 数据表格 -->
      <NDataTable
        v-model:checked-row-keys="checkedRowKeys"
        :columns="computedColumns"
        :data="(rows as Record<string, unknown>[])"
        :loading="loading"
        :row-key="resolveRowKey"
        :size="density"
        :scroll-x="computedScrollX"
      />

      <!-- 分页 -->
      <div v-if="pagination" class="flex flex-wrap items-center justify-between gap-3 pt-1 mt-auto">
        <span class="text-xs text-fg-muted tabular-nums">共 {{ total }} 条</span>
        <NPagination
          v-model:page="current"
          v-model:page-size="size"
          :item-count="total"
          :page-sizes="[10, 20, 50, 100]"
          show-size-picker
          class="tabular-nums"
          @update:page="fetchData()"
          @update:page-size="
            () => {
              current = 1
              fetchData()
            }
          "
        />
      </div>
    </div>

    <!-- 内置高级导出弹窗 -->
    <ProExportModal
      v-if="enableExport"
      v-model:show="exportModalVisible"
      :module-title="exportConfig.moduleTitle"
      :default-filename="exportConfig.filename"
      :fields="exportFields"
      :current-page-rows="(rows as Record<string, unknown>[])"
      :selected-rows="(selectedRows as Record<string, unknown>[])"
      :total-count="total"
      :query-params="buildParams()"
      :server-export="exportConfig.serverExport"
    />

    <!-- 内置三步导入弹窗 -->
    <ProImportModal
      v-if="enableImport"
      v-model:show="importModalVisible"
      :config="enableImport"
      @completed="resetAndReload"
    />
  </div>
</template>
