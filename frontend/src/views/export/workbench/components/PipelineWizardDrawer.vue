<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import {
  NAlert,
  NButton,
  NCheckbox,
  NDataTable,
  NDrawer,
  NDrawerContent,
  NInput,
  NModal,
  NProgress,
  NRadioButton,
  NRadioGroup,
  NSelect,
  NSpace,
  NSwitch,
  NTag,
} from 'naive-ui'
import type { DataTableColumns } from 'naive-ui'
import { AppIcon } from '@/core/components'
import { discrete } from '@/core/theme/discrete'
import {
  pipelineApi,
  type ExportJobItem,
  type MaskPresetItem,
  type PipelinePreviewResult,
  type PipelineStep,
  type PipelineStepType,
  type SensitiveWarningItem,
} from '@/api/sql-workbench'
import { exportTaskApi } from '@/api/export-task'

const props = defineProps<{
  show: boolean
  taskId: number | null
  requestTitle?: string
  sensitiveLevel?: string
}>()

const emit = defineEmits<{
  'update:show': [val: boolean]
  delivered: []
}>()

const steps = ref<PipelineStep[]>([])
const maskPresets = ref<MaskPresetItem[]>([])
const previewLoading = ref(false)
const previewData = ref<PipelinePreviewResult | null>(null)
const fileFormat = ref<'XLSX' | 'CSV'>('XLSX')

const exemptModalShow = ref(false)
const exemptConfirmed = ref(false)
const exemptReason = ref('')

const exportLoading = ref(false)
const currentJob = ref<ExportJobItem | null>(null)
const delivering = ref(false)

const stepTypeMeta: Record<PipelineStepType, { label: string; icon: string }> = {
  FILTER: { label: '条件过滤', icon: 'Filter' },
  DEDUP: { label: '去重复', icon: 'CopyMinus' },
  GROUP_AGG: { label: '分组聚合', icon: 'Sigma' },
  SORT: { label: '多字段排序', icon: 'ArrowUpDown' },
  MASK: { label: '数据脱敏', icon: 'ShieldCheck' },
  SELECT_REORDER: { label: '列裁剪排序', icon: 'Columns3' },
  RENAME: { label: '修改列名', icon: 'PencilLine' },
}

const currentColOptions = computed(() =>
  (previewData.value?.columns || []).map((c) => ({
    label: c.name !== c.originColumn ? `${c.name} (源:${c.originColumn})` : c.name,
    value: c.name,
  })),
)

const previewTableCols = computed<DataTableColumns<Record<string, unknown>>>(() =>
  (previewData.value?.columns || []).map((c) => ({
    title: c.masked ? `${c.name} [已脱敏]` : c.name,
    key: c.name,
    minWidth: 130,
    ellipsis: { tooltip: true },
  })),
)

onMounted(async () => {
  try {
    maskPresets.value = await pipelineApi.maskPresets()
  } catch {
    maskPresets.value = []
  }
})

watch(
  () => props.show,
  (visible) => {
    if (visible && props.taskId) {
      currentJob.value = null
      void runPreview()
    }
  },
)

function addStep(type: PipelineStepType) {
  const firstCol = previewData.value?.columns[0]?.name || ''
  const id = `step_${Date.now().toString(36)}`
  let config: Record<string, unknown> = {}
  if (type === 'FILTER') {
    config = { logic: 'AND', rules: [{ column: firstCol, op: 'NOT_NULL', value: '' }] }
  } else if (type === 'DEDUP') {
    config = { mode: 'COLUMNS', columns: firstCol ? [firstCol] : [], keep: 'FIRST' }
  } else if (type === 'GROUP_AGG') {
    config = { groupBy: firstCol ? [firstCol] : [], metrics: [{ column: '*', agg: 'COUNT', alias: 'row_cnt', scale: 0 }] }
  } else if (type === 'SORT') {
    config = { orders: [{ column: firstCol, dir: 'DESC', nulls: 'LAST' }] }
  } else if (type === 'MASK') {
    config = { rules: [{ column: firstCol, preset: 'PATIENT_NAME', saltScope: 'REQUEST' }] }
  } else if (type === 'SELECT_REORDER') {
    config = { columns: (previewData.value?.columns || []).map((c) => c.name) }
  } else if (type === 'RENAME') {
    config = { mappings: [{ from: firstCol, to: firstCol }] }
  }
  steps.value.push({ stepId: id, type, enabled: true, config })
}

function quickMaskWarning(w: SensitiveWarningItem) {
  const existing = steps.value.find((s) => s.type === 'MASK' && s.enabled)
  const newRule = { column: w.columnName, preset: w.recommendedPreset || 'CUSTOM_MASK', saltScope: 'REQUEST' }
  if (existing) {
    const rules = Array.isArray(existing.config.rules) ? (existing.config.rules as Array<Record<string, unknown>>) : []
    rules.push(newRule)
    existing.config.rules = rules
  } else {
    steps.value.push({
      stepId: `mask_${Date.now().toString(36)}`,
      type: 'MASK',
      enabled: true,
      config: { rules: [newRule] },
    })
  }
  void runPreview()
}

function moveStep(idx: number, delta: -1 | 1) {
  const target = idx + delta
  if (target < 0 || target >= steps.value.length) return
  const tmp = steps.value[idx]
  steps.value[idx] = steps.value[target]
  steps.value[target] = tmp
}

async function runPreview() {
  if (!props.taskId) return
  previewLoading.value = true
  try {
    previewData.value = await pipelineApi.preview({
      taskId: props.taskId,
      steps: steps.value,
      maxRows: 200,
    })
  } finally {
    previewLoading.value = false
  }
}

async function triggerExport() {
  if (!props.taskId) return
  await runPreview()
  if (previewData.value?.errors && previewData.value.errors.length > 0) {
    discrete.message.error('存在失效列或算子配置错误，请先修复')
    return
  }
  if (previewData.value?.exemptRequired && (previewData.value.sensitiveWarnings?.length || 0) > 0) {
    exemptConfirmed.value = false
    exemptReason.value = ''
    exemptModalShow.value = true
    return
  }
  await submitAsyncExport(false, '')
}

async function confirmExemptAndExport() {
  if (!exemptConfirmed.value || exemptReason.value.trim().length < 10) {
    discrete.message.warning('请勾选风险确认并填写不少于 10 字的豁免理由')
    return
  }
  exemptModalShow.value = false
  await submitAsyncExport(true, exemptReason.value.trim())
}

async function submitAsyncExport(confirmExempt: boolean, reason: string) {
  if (!props.taskId) return
  exportLoading.value = true
  try {
    const job = await pipelineApi.submitExportJob({
      taskId: props.taskId,
      fileFormat: fileFormat.value,
      steps: steps.value,
      confirmExempt,
      exemptReason: reason || undefined,
    })
    currentJob.value = job
    // 轮询异步 DuckDB 导出进度
    for (let i = 0; i < 120; i++) {
      await new Promise((r) => setTimeout(r, 500))
      const next = await pipelineApi.getExportJob(job.exportRecordId)
      currentJob.value = next
      if (next.jobStatus === 'SUCCESS') {
        discrete.message.success(`全量导出成功（共 ${next.finalRowCount} 行，已生成前 100 行快照与 SHA-256）`)
        break
      }
      if (next.jobStatus === 'FAILED') {
        discrete.message.error(`导出失败：${next.errorMsg || '未知错误'}`)
        break
      }
    }
  } finally {
    exportLoading.value = false
  }
}

async function handleDeliverComplete() {
  if (!props.taskId) return
  delivering.value = true
  try {
    await exportTaskApi.complete(props.taskId, '已完成二次加工与全量导出交付')
    discrete.message.success('导出任务已交付并推进流程')
    emit('update:show', false)
    emit('delivered')
  } finally {
    delivering.value = false
  }
}
</script>

<template>
  <NDrawer
    :show="show"
    width="85%"
    placement="right"
    :mask-closable="false"
    @update:show="(v) => emit('update:show', v)"
  >
    <NDrawerContent closable>
      <template #header>
        <div class="flex items-center gap-2.5 text-sm">
          <AppIcon name="Workflow" :size="16" class="text-primary" />
          <span class="font-semibold">嵌入式 DuckDB 二次加工流水线</span>
          <span v-if="requestTitle" class="text-xs text-fg-muted">· {{ requestTitle }}</span>
          <NTag v-if="sensitiveLevel" size="tiny" type="warning" :bordered="false">敏感级别：{{ sensitiveLevel }}</NTag>
        </div>
      </template>

      <div class="grid grid-cols-12 gap-4 h-full">
        <!-- 左侧：7 大 P0 算子步骤编排（无加工模板） -->
        <div class="col-span-5 flex flex-col gap-3 overflow-auto pr-1">
          <div class="rounded-xl border border-border bg-surface-subtle/50 p-3 space-y-2">
            <div class="text-xs font-semibold text-fg">添加 P0 加工算子（建议顺序：过滤 → 去重/聚合 → 排序 → 脱敏 → 列裁剪 → 改名）</div>
            <div class="flex flex-wrap gap-1.5">
              <NButton
                v-for="(meta, key) in stepTypeMeta"
                :key="key"
                size="tiny"
                secondary
                type="primary"
                @click="addStep(key as PipelineStepType)"
              >
                + {{ meta.label }}
              </NButton>
            </div>
          </div>

          <div v-if="steps.length === 0" class="rounded-xl border border-dashed border-border p-6 text-center text-xs text-fg-muted">
            当前未添加加工步骤，将直接输出锁定 SQL 的原始结果集。点击上方按钮追加算子。
          </div>

          <div
            v-for="(st, idx) in steps"
            :key="st.stepId"
            class="rounded-xl border border-border bg-surface p-3 space-y-2.5 text-xs"
          >
            <div class="flex items-center justify-between gap-2">
              <div class="flex items-center gap-2">
                <NTag size="tiny" type="info" :bordered="false">{{ idx + 1 }}</NTag>
                <span class="font-semibold text-fg">{{ stepTypeMeta[st.type]?.label || st.type }}</span>
              </div>
              <div class="flex items-center gap-1">
                <NSwitch v-model:value="st.enabled" size="small" />
                <NButton quaternary circle size="tiny" :disabled="idx === 0" @click="moveStep(idx, -1)">↑</NButton>
                <NButton quaternary circle size="tiny" :disabled="idx === steps.length - 1" @click="moveStep(idx, 1)">↓</NButton>
                <NButton quaternary circle size="tiny" type="error" @click="steps.splice(idx, 1)">×</NButton>
              </div>
            </div>

            <!-- FILTER -->
            <div v-if="st.type === 'FILTER'" class="space-y-1.5">
              <div v-for="(r, ri) in (st.config.rules as Array<Record<string, unknown>>)" :key="ri" class="grid grid-cols-12 gap-1.5">
                <NSelect v-model:value="(r.column as string)" size="tiny" class="col-span-4" :options="currentColOptions" filterable tag />
                <NSelect
                  v-model:value="(r.op as string)"
                  size="tiny"
                  class="col-span-4"
                  :options="['EQ','NEQ','GT','GTE','LT','LTE','CONTAINS','IN','IS_NULL','NOT_NULL'].map((x) => ({ label: x, value: x }))"
                />
                <NInput v-model:value="(r.value as string)" size="tiny" class="col-span-4" placeholder="比较值" />
              </div>
            </div>

            <!-- DEDUP -->
            <div v-else-if="st.type === 'DEDUP'" class="grid grid-cols-12 gap-2">
              <NSelect
                v-model:value="(st.config.columns as string[])"
                size="tiny"
                multiple
                class="col-span-8"
                placeholder="去重键列（留空全行去重）"
                :options="currentColOptions"
              />
              <NSelect
                v-model:value="(st.config.keep as string)"
                size="tiny"
                class="col-span-4"
                :options="[{ label: '保留首条', value: 'FIRST' }, { label: '保留末条', value: 'LAST' }]"
              />
            </div>

            <!-- GROUP_AGG -->
            <div v-else-if="st.type === 'GROUP_AGG'" class="space-y-2">
              <NSelect
                v-model:value="(st.config.groupBy as string[])"
                size="tiny"
                multiple
                placeholder="选择分组列 (GROUP BY)"
                :options="currentColOptions"
              />
              <div v-for="(m, mi) in (st.config.metrics as Array<Record<string, unknown>>)" :key="mi" class="grid grid-cols-12 gap-1.5">
                <NSelect
                  v-model:value="(m.agg as string)"
                  size="tiny"
                  class="col-span-4"
                  :options="['COUNT','COUNT_DISTINCT','SUM','AVG','MAX','MIN'].map((x) => ({ label: x, value: x }))"
                />
                <NSelect
                  v-model:value="(m.column as string)"
                  size="tiny"
                  class="col-span-4"
                  :options="[{ label: '* (全部)', value: '*' }, ...currentColOptions]"
                  filterable
                  tag
                />
                <NInput v-model:value="(m.alias as string)" size="tiny" class="col-span-4" placeholder="输出列名" />
              </div>
            </div>

            <!-- SORT -->
            <div v-else-if="st.type === 'SORT'" class="space-y-1.5">
              <div v-for="(o, oi) in (st.config.orders as Array<Record<string, unknown>>)" :key="oi" class="grid grid-cols-12 gap-1.5">
                <NSelect v-model:value="(o.column as string)" size="tiny" class="col-span-6" :options="currentColOptions" filterable tag />
                <NSelect
                  v-model:value="(o.dir as string)"
                  size="tiny"
                  class="col-span-3"
                  :options="[{ label: '升序', value: 'ASC' }, { label: '降序', value: 'DESC' }]"
                />
                <NSelect
                  v-model:value="(o.nulls as string)"
                  size="tiny"
                  class="col-span-3"
                  :options="[{ label: '空值置末', value: 'LAST' }, { label: '空值置首', value: 'FIRST' }]"
                />
              </div>
            </div>

            <!-- MASK -->
            <div v-else-if="st.type === 'MASK'" class="space-y-1.5">
              <div v-for="(r, ri) in (st.config.rules as Array<Record<string, unknown>>)" :key="ri" class="grid grid-cols-12 gap-1.5 items-center">
                <NSelect v-model:value="(r.column as string)" size="tiny" class="col-span-5" :options="currentColOptions" filterable tag />
                <NSelect
                  v-model:value="(r.preset as string)"
                  size="tiny"
                  class="col-span-5"
                  :options="maskPresets.map((p) => ({ label: p.name, value: p.code }))"
                />
                <NButton
                  quaternary
                  size="tiny"
                  type="error"
                  class="col-span-2"
                  @click="(st.config.rules as Array<unknown>).splice(ri, 1)"
                >
                  删
                </NButton>
              </div>
              <NButton
                size="tiny"
                dashed
                @click="(st.config.rules as Array<unknown>).push({ column: currentColOptions[0]?.value || '', preset: 'PATIENT_NAME', saltScope: 'REQUEST' })"
              >
                + 增加脱敏列
              </NButton>
            </div>

            <!-- SELECT_REORDER -->
            <div v-else-if="st.type === 'SELECT_REORDER'">
              <NSelect
                v-model:value="(st.config.columns as string[])"
                size="tiny"
                multiple
                placeholder="选择保留并有序输出的列"
                :options="currentColOptions"
              />
            </div>

            <!-- RENAME -->
            <div v-else-if="st.type === 'RENAME'" class="space-y-1.5">
              <div v-for="(m, mi) in (st.config.mappings as Array<Record<string, unknown>>)" :key="mi" class="grid grid-cols-12 gap-1.5 items-center">
                <NSelect v-model:value="(m.from as string)" size="tiny" class="col-span-5" :options="currentColOptions" filterable tag />
                <span class="col-span-1 text-center text-fg-muted">→</span>
                <NInput v-model:value="(m.to as string)" size="tiny" class="col-span-5" placeholder="新列名" />
                <NButton quaternary size="tiny" type="error" class="col-span-1" @click="(st.config.mappings as Array<unknown>).splice(mi, 1)">×</NButton>
              </div>
              <NButton size="tiny" dashed @click="(st.config.mappings as Array<unknown>).push({ from: '', to: '' })">
                + 增加改名映射
              </NButton>
            </div>
          </div>
        </div>

        <!-- 右侧：同源 DuckDB 实时预览、告警、导出与交付 -->
        <div class="col-span-7 flex flex-col gap-3 overflow-auto">
          <div class="flex flex-wrap items-center justify-between gap-2 rounded-xl border border-border bg-surface-subtle/40 p-3">
            <NSpace size="small" align="center">
              <NButton size="small" type="primary" secondary :loading="previewLoading" @click="runPreview">
                运行 DuckDB 预览
              </NButton>
              <NRadioGroup v-model:value="fileFormat" size="small">
                <NRadioButton value="XLSX">Excel (.xlsx)</NRadioButton>
                <NRadioButton value="CSV">CSV (UTF-8 BOM)</NRadioButton>
              </NRadioGroup>
            </NSpace>
            <NSpace size="small">
              <NButton size="small" type="primary" :loading="exportLoading" @click="triggerExport">
                确认生成全量导出文件
              </NButton>
              <NButton
                v-if="currentJob && currentJob.jobStatus === 'SUCCESS'"
                size="small"
                type="success"
                :loading="delivering"
                @click="handleDeliverComplete"
              >
                完成交付并推进流程 →
              </NButton>
            </NSpace>
          </div>

          <!-- 异步导出进度条 -->
          <div v-if="currentJob" class="rounded-xl border border-border bg-surface p-3 space-y-2 text-xs">
            <div class="flex items-center justify-between">
              <span class="font-medium text-fg">导出任务 #{{ currentJob.exportRecordId }} · {{ currentJob.stageMsg }}</span>
              <NTag
                size="tiny"
                :type="currentJob.jobStatus === 'SUCCESS' ? 'success' : currentJob.jobStatus === 'FAILED' ? 'error' : 'info'"
                :bordered="false"
              >
                {{ currentJob.jobStatus }}
              </NTag>
            </div>
            <NProgress
              type="line"
              :percentage="currentJob.progressPct"
              :status="currentJob.jobStatus === 'SUCCESS' ? 'success' : currentJob.jobStatus === 'FAILED' ? 'error' : 'default'"
            />
            <div v-if="currentJob.jobStatus === 'SUCCESS'" class="flex flex-wrap gap-4 text-fg-muted tabular-nums">
              <span>最终行数：{{ currentJob.finalRowCount }}</span>
              <span>文件大小：{{ (currentJob.fileSize / 1024).toFixed(1) }} KB</span>
              <span class="font-mono">SHA-256：{{ currentJob.fileSha256?.slice(0, 16) }}...</span>
            </div>
          </div>

          <!-- 引用错误 / 顺序风险 / 敏感探测警告 -->
          <NAlert v-if="previewData?.errors?.length" type="error" title="步骤引用校验失败">
            <div v-for="(e, i) in previewData.errors" :key="i" class="text-xs">{{ e.stepType }}: {{ e.message }}</div>
          </NAlert>
          <NAlert v-if="previewData?.orderWarnings?.length" type="warning" title="算子执行顺序风险提示">
            <div v-for="(w, i) in previewData.orderWarnings" :key="i" class="text-xs">{{ w }}</div>
          </NAlert>
          <NAlert v-if="previewData?.sensitiveWarnings?.length" type="warning" title="自动探测到疑似敏感列未脱敏（含血缘追踪）">
            <div class="space-y-1.5 mt-1">
              <div
                v-for="w in previewData.sensitiveWarnings"
                :key="w.columnName"
                class="flex items-center justify-between gap-2 text-xs"
              >
                <span>
                  <strong class="font-mono">{{ w.columnName }}</strong>（{{ w.reason }}）
                </span>
                <NButton size="tiny" type="warning" secondary @click="quickMaskWarning(w)">
                  一键补充 {{ w.recommendedPreset }} 脱敏
                </NButton>
              </div>
            </div>
          </NAlert>

          <!-- DuckDB 预览结果表 -->
          <div class="flex-1 rounded-xl border border-border bg-surface p-3">
            <div class="mb-2 flex items-center justify-between text-xs text-fg-muted tabular-nums">
              <span>DuckDB 同源加工结果预览（最多 200 行）</span>
              <span v-if="previewData">
                输入 {{ previewData.rawRowCount }} 行 → 输出 {{ previewData.finalRowCount }} 行 · 耗时 {{ previewData.durationMs }}ms
              </span>
            </div>
            <NDataTable
              size="small"
              :loading="previewLoading"
              :columns="previewTableCols"
              :data="previewData?.rows || []"
              :max-height="380"
              :scroll-x="Math.max(700, (previewData?.columns.length || 1) * 140)"
            />
          </div>
        </div>
      </div>
    </NDrawerContent>
  </NDrawer>

  <!-- 敏感漏脱敏豁免确认弹窗（>= 10 字理由留痕审计） -->
  <NModal v-model:show="exemptModalShow" preset="card" title="敏感列未脱敏风险确认与豁免留痕" class="max-w-lg">
    <div class="space-y-3 text-xs">
      <NAlert type="warning" :bordered="false">
        当前工单要求「脱敏后交付」，但系统探测到以下疑似敏感列尚未配置脱敏规则：
        <div class="mt-1 font-mono font-semibold">
          {{ (previewData?.sensitiveWarnings || []).map((w) => w.columnName).join('、') }}
        </div>
      </NAlert>
      <NCheckbox v-model:checked="exemptConfirmed">
        我已核实上述字段确无需脱敏，并知晓本次豁免理由将永久写入平台审计日志。
      </NCheckbox>
      <NInput
        v-model:value="exemptReason"
        type="textarea"
        :rows="3"
        placeholder="请填写豁免理由（不少于 10 个字，如：该列为院内科室内部核算编号，非患者个人敏感信息）"
      />
      <div class="flex justify-end gap-2">
        <NButton size="small" @click="exemptModalShow = false">返回补充脱敏</NButton>
        <NButton size="small" type="warning" @click="confirmExemptAndExport">确认豁免并生成文件</NButton>
      </div>
    </div>
  </NModal>
</template>
