<script setup lang="ts">
import { computed, h, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  NButton,
  NCheckbox,
  NCheckboxGroup,
  NDatePicker,
  NDescriptions,
  NDescriptionsItem,
  NDivider,
  NEmpty,
  NForm,
  NFormItem,
  NInput,
  NInputNumber,
  NPopconfirm,
  NRadio,
  NRadioGroup,
  NSelect,
  NSpace,
  NSwitch,
  NTabs,
  NTabPane,
  NTag,
} from 'naive-ui'
import type { DataTableColumns } from 'naive-ui'
import { AppIcon, DetailDrawer, FormDrawer, PageContainer, ProTable, type SearchSchema } from '@/core/components'
import { DictSelect, DictTag } from '@/core/dict'
import { hasPermission } from '@/core/auth'
import { discrete } from '@/core/theme/discrete'
import { dataRequestApi, type DataRequestItem } from '@/api/data-request'
import { workflowApi, type WfDefinitionItem, type WfPreviewNode } from '@/api/workflow'
import { datasourceApi, type DatasourceItem } from '@/api/datasource'
import { archiveApi } from '@/api/archive-audit'
import FlowTimeline from '@/views/workflow/definitions/components/FlowTimeline.vue'
import type { FormFieldDef } from '@/views/workflow/definitions/formSchema'

defineOptions({ name: 'RequestMy' })

const route = useRoute()
const router = useRouter()
const tableRef = ref<InstanceType<typeof ProTable> | null>(null)
const statusTab = ref('ALL')

const availableFlows = ref<WfDefinitionItem[]>([])
const availableDatasources = ref<DatasourceItem[]>([])
const optionsLoading = ref(false)

const editShow = ref(false)
const submitting = ref(false)
const editingId = ref<number | null>(null)
const submitImmediately = ref(true)

const todayStr = new Date().toISOString().slice(0, 10)
const form = ref({
  definitionId: null as number | null,
  title: '',
  purposeType: 'RESEARCH',
  datasourceId: null as number | null,
  dateRange: [todayStr, todayStr] as [string, string],
  objectDesc: '',
  fieldDesc: '',
  sensitiveLevel: 'MASKED' as 'NONE' | 'MASKED' | 'PLAIN',
  exportFormat: 'XLSX' as 'XLSX' | 'CSV',
})

const extraFormValues = ref<Record<string, unknown>>({})

const selectedFlow = computed<WfDefinitionItem | null>(
  () => availableFlows.value.find((wf) => wf.id === form.value.definitionId) || null,
)

const extraFormFields = computed<FormFieldDef[]>(() => {
  const raw = selectedFlow.value?.formJson
  if (!raw) return []
  try {
    const parsed = JSON.parse(raw)
    if (!Array.isArray(parsed)) return []
    return parsed.filter(
      (f): f is FormFieldDef => Boolean(f && typeof f.key === 'string' && f.key.trim()),
    )
  } catch {
    return []
  }
})

const detailExtraEntries = computed<Array<[string, string]>>(() => {
  const raw = detail.value?.extraFormJson
  if (!raw) return []
  try {
    const parsed = JSON.parse(raw) as Record<string, unknown>
    if (!parsed || typeof parsed !== 'object') return []
    return Object.entries(parsed)
      .filter(([, v]) => {
        if (v === null || v === undefined) return false
        if (Array.isArray(v)) return v.length > 0
        if (typeof v === 'boolean') return true
        return String(v).trim() !== ''
      })
      .map(([k, v]) => {
        if (Array.isArray(v)) return [k, v.join(' / ')]
        if (typeof v === 'boolean') return [k, v ? '是' : '否']
        return [k, String(v)]
      })
  } catch {
    return []
  }
})

const previewNodes = ref<WfPreviewNode[]>([])
const previewLoading = ref(false)
const selectedAssignees = ref<Record<string, number[]>>({})

const detailShow = ref(false)
const detail = ref<DataRequestItem | null>(null)

const searchSchemas: SearchSchema[] = [
  { key: 'keyword', label: '关键词', type: 'input', placeholder: '工单号/标题/需求说明' },
  { key: 'purposeType', label: '用途分类', type: 'dict', dictCode: 'req_purpose_type' },
]

async function fetchList(params: Record<string, unknown>) {
  return dataRequestApi.list({ ...params, statusTab: statusTab.value })
}

async function loadOptions() {
  optionsLoading.value = true
  try {
    const [flows, dss] = await Promise.all([
      workflowApi.availableDefinitions(),
      datasourceApi.available('request'),
    ])
    availableFlows.value = flows || []
    availableDatasources.value = dss || []
  } catch {
    availableFlows.value = []
    availableDatasources.value = []
  } finally {
    optionsLoading.value = false
  }
}

onMounted(async () => {
  await loadOptions()
  if (route.query.action === 'create' && hasPermission('request:apply:add')) {
    await openCreate()
  }
})

async function refreshPreviewNodes() {
  if (!form.value.definitionId) {
    previewNodes.value = []
    return
  }
  previewLoading.value = true
  try {
    const nodes = await workflowApi.previewNodes({
      definitionId: form.value.definitionId,
      formValues: {
        ...extraFormValues.value,
        purposeType: form.value.purposeType,
        datasourceId: form.value.datasourceId,
        sensitiveLevel: form.value.sensitiveLevel,
        exportFormat: form.value.exportFormat,
      },
    })
    previewNodes.value = nodes || []
    // 清理不再位于命中路径上的自选节点
    const activeIds = new Set(previewNodes.value.filter((n) => n.initiatorSelect).map((n) => n.nodeId))
    for (const key of Object.keys(selectedAssignees.value)) {
      if (!activeIds.has(key)) {
        delete selectedAssignees.value[key]
      }
    }
  } finally {
    previewLoading.value = false
  }
}

watch(
  () => [
    form.value.definitionId,
    form.value.purposeType,
    form.value.datasourceId,
    form.value.sensitiveLevel,
    form.value.exportFormat,
  ],
  () => {
    if (editShow.value && form.value.definitionId) {
      void refreshPreviewNodes()
    }
  },
)

watch(
  () => form.value.definitionId,
  () => {
    if (!editShow.value || editingId.value) return
    extraFormValues.value = {}
  },
)

function parseExtraValues(raw?: string): Record<string, unknown> {
  if (!raw) return {}
  try {
    const parsed = JSON.parse(raw) as Record<string, unknown>
    if (!parsed || typeof parsed !== 'object') return {}
    return { ...parsed }
  } catch {
    return {}
  }
}

function asStringArray(val: unknown): string[] {
  return Array.isArray(val) ? (val as string[]) : []
}

async function openCreate() {
  editingId.value = null
  submitImmediately.value = true
  selectedAssignees.value = {}
  extraFormValues.value = {}
  previewNodes.value = []
  editShow.value = true
  await loadOptions()
  form.value = {
    definitionId: availableFlows.value[0]?.id || null,
    title: '',
    purposeType: 'RESEARCH',
    datasourceId: availableDatasources.value[0]?.id || null,
    dateRange: [todayStr, todayStr],
    objectDesc: '',
    fieldDesc: '',
    sensitiveLevel: 'MASKED',
    exportFormat: 'XLSX',
  }
  if (form.value.definitionId) void refreshPreviewNodes()
}

async function openEdit(row: DataRequestItem) {
  editingId.value = row.id
  submitImmediately.value = false
  selectedAssignees.value = {}
  extraFormValues.value = parseExtraValues(row.extraFormJson)
  editShow.value = true
  await loadOptions()
  form.value = {
    definitionId: row.definitionId,
    title: row.title,
    purposeType: row.purposeType,
    datasourceId: row.datasourceId || null,
    dateRange: [row.dateStart, row.dateEnd],
    objectDesc: row.objectDesc || '',
    fieldDesc: row.fieldDesc,
    sensitiveLevel: row.sensitiveLevel,
    exportFormat: row.exportFormat,
  }
  void refreshPreviewNodes()
}

function goWorkflowDefinitions() {
  editShow.value = false
  void router.push('/workflow/definitions')
}

async function openDetail(row: DataRequestItem) {
  detail.value = await dataRequestApi.detail(row.id)
  detailShow.value = true
}

function validateSelfSelect(): boolean {
  for (const node of previewNodes.value) {
    if (!node.initiatorSelect || node.selectRequired === false) continue
    const picked = selectedAssignees.value[node.nodeId] || []
    if (picked.length === 0) {
      discrete.message.warning(`请为自选节点【${node.nodeName}】指定处理人`)
      return false
    }
  }
  return true
}

async function handleSave(doSubmit: boolean) {
  if (!form.value.definitionId) {
    discrete.message.warning('请先选择审批流程')
    return
  }
  if (!form.value.title.trim() || !form.value.fieldDesc.trim()) {
    discrete.message.warning('请填写工单标题与需求字段口径说明')
    return
  }
  if (doSubmit) {
    for (const field of extraFormFields.value) {
      if (!field.required) continue
      const val = extraFormValues.value[field.key]
      const empty =
        val === null
        || val === undefined
        || (Array.isArray(val) && val.length === 0)
        || (typeof val === 'string' && !val.trim())
      if (empty) {
        discrete.message.warning(`请填写扩展字段【${field.label || field.key}】`)
        return
      }
    }
    if (!validateSelfSelect()) return
  }

  submitting.value = true
  try {
    const payload = {
      definitionId: form.value.definitionId,
      title: form.value.title.trim(),
      purposeType: form.value.purposeType,
      datasourceId: form.value.datasourceId,
      dateStart: form.value.dateRange[0],
      dateEnd: form.value.dateRange[1],
      objectDesc: form.value.objectDesc,
      fieldDesc: form.value.fieldDesc.trim(),
      sensitiveLevel: form.value.sensitiveLevel,
      exportFormat: form.value.exportFormat,
      extraForm: extraFormFields.value.length > 0 ? extraFormValues.value : undefined,
      selectedAssignees: selectedAssignees.value,
      submit: doSubmit,
    }
    if (editingId.value) {
      await dataRequestApi.update(editingId.value, payload)
      discrete.message.success(doSubmit ? '修改并重新提交成功' : '草稿更新成功')
    } else {
      await dataRequestApi.create(payload)
      discrete.message.success(doSubmit ? '提数申请已提交审批' : '草稿已保存')
    }
    editShow.value = false
    tableRef.value?.resetAndReload()
  } finally {
    submitting.value = false
  }
}

async function handleWithdraw(row: DataRequestItem) {
  await dataRequestApi.withdraw(row.id, '申请人主动撤回')
  discrete.message.success('已撤回申请')
  tableRef.value?.reload()
}

async function handleUrge(row: DataRequestItem) {
  await dataRequestApi.urge(row.id)
  discrete.message.success('已向当前待办处理人发送催办提醒')
}

async function handleCopy(row: DataRequestItem) {
  await dataRequestApi.copy(row.id)
  discrete.message.success('已复制为新草稿')
  tableRef.value?.resetAndReload()
}

async function handleDelete(row: DataRequestItem) {
  await dataRequestApi.remove(row.id)
  discrete.message.success('已删除草稿')
  tableRef.value?.reload()
}

function handleTabChange(val: string) {
  statusTab.value = val
  tableRef.value?.resetAndReload()
}

const columns: DataTableColumns<DataRequestItem> = [
  {
    title: '申请编号',
    key: 'requestNo',
    width: 155,
    render: (row) => h('span', { class: 'font-mono text-xs text-primary cursor-pointer hover:underline', onClick: () => openDetail(row) }, row.requestNo),
  },
  { title: '工单标题', key: 'title', minWidth: 200, ellipsis: { tooltip: true } },
  {
    title: '用途分类',
    key: 'purposeType',
    width: 110,
    render: (row) => h(DictTag, { code: 'req_purpose_type', value: row.purposeType }),
  },
  {
    title: '敏感级别',
    key: 'sensitiveLevel',
    width: 115,
    render: (row) => h(DictTag, { code: 'req_sensitive_level', value: row.sensitiveLevel }),
  },
  { title: '所属审批流', key: 'definitionName', width: 150, ellipsis: { tooltip: true } },
  { title: '申请科室', key: 'deptName', width: 120 },
  {
    title: '状态',
    key: 'status',
    width: 110,
    render: (row) => h(DictTag, { code: 'req_status', value: row.status }),
  },
  {
    title: '创建时间',
    key: 'createTime',
    width: 165,
    render: (row) => h('span', { class: 'tabular-nums text-xs text-fg-muted' }, row.createTime || '-'),
  },
  {
    title: '操作',
    key: 'actions',
    width: 240,
    fixed: 'right',
    render: (row) =>
      h(NSpace, { size: 4 }, () => [
        h(NButton, { size: 'tiny', type: 'primary', quaternary: true, onClick: () => openDetail(row) }, () => '详情'),
        ['DRAFT', 'RETURNED', 'REJECTED', 'WITHDRAWN'].includes(row.status) && hasPermission('request:apply:edit')
          ? h(NButton, { size: 'tiny', quaternary: true, onClick: () => openEdit(row) }, () => '编辑')
          : null,
        row.status === 'APPROVING' && hasPermission('request:apply:withdraw')
          ? h(
              NPopconfirm,
              { onPositiveClick: () => handleWithdraw(row) },
              {
                trigger: () => h(NButton, { size: 'tiny', type: 'warning', quaternary: true }, () => '撤回'),
                default: () => '确认撤回本条申请吗？',
              },
            )
          : null,
        ['APPROVING', 'WAIT_EXPORT'].includes(row.status)
          ? h(NButton, { size: 'tiny', quaternary: true, onClick: () => handleUrge(row) }, () => '催办')
          : null,
        hasPermission('request:apply:add')
          ? h(NButton, { size: 'tiny', quaternary: true, onClick: () => handleCopy(row) }, () => '复制')
          : null,
        row.status === 'DRAFT' && hasPermission('request:apply:delete')
          ? h(
              NPopconfirm,
              { onPositiveClick: () => handleDelete(row) },
              {
                trigger: () => h(NButton, { size: 'tiny', type: 'error', quaternary: true }, () => '删除'),
                default: () => '确认删除此草稿吗？',
              },
            )
          : null,
      ]),
  },
]
</script>

<template>
  <PageContainer title="我的提数申请">
    <template #tabs>
      <NTabs :value="statusTab" type="line" size="small" @update:value="handleTabChange">
        <NTabPane name="ALL" tab="全部工单" />
        <NTabPane name="MINE" tab="我发起的" />
        <NTabPane name="DRAFT" tab="草稿" />
        <NTabPane name="APPROVING" tab="审批中" />
        <NTabPane name="EXPORTING" tab="导出处理中" />
        <NTabPane name="WAIT_DOWNLOAD" tab="待下载" />
        <NTabPane name="RETURNED" tab="已退回/驳回" />
        <NTabPane name="DONE" tab="已办结/归档" />
      </NTabs>
    </template>

    <ProTable
      ref="tableRef"
      row-key="id"
      :columns="columns"
      :search-schemas="searchSchemas"
      :request="fetchList"
    >
      <template #toolbar-left>
        <NButton v-permission="['request:apply:add']" type="primary" @click="openCreate">
          + 发起提数申请
        </NButton>
      </template>
    </ProTable>

    <!-- 发起 / 编辑提数申请抽屉 -->
    <FormDrawer
      v-model:show="editShow"
      :title="editingId ? '编辑提数申请' : '发起数据查询申请'"
      :width="740"
      :loading="submitting"
      :hide-footer="!form.definitionId || availableFlows.length === 0"
      :submit-text="submitImmediately ? '提交审批' : '保存草稿'"
      @submit="handleSave(submitImmediately)"
    >
      <div class="space-y-4">
        <!-- 1. 发起人自行选择有权限的已发布流程卡片 -->
        <div>
          <div class="mb-2 text-xs font-semibold text-fg">1. 选择审批流程（仅展示您有权限发起的已发布流程）</div>
          <div v-if="optionsLoading" class="py-8 text-center text-xs text-fg-muted">
            正在加载可用审批流...
          </div>
          <div
            v-else-if="availableFlows.length === 0"
            class="rounded-xl border border-border bg-surface-subtle/50 px-6 py-10 text-center"
          >
            <NEmpty description="当前暂无可发起的已发布审批流，无法填写申请单">
              <template #extra>
                <div class="space-y-3">
                  <div class="text-xs text-fg-muted">
                    请先由管理员在「审批流配置」中创建并发布流程，再返回发起提数申请。
                  </div>
                  <NButton
                    v-if="hasPermission('workflow:def:list')"
                    type="primary"
                    size="small"
                    @click="goWorkflowDefinitions"
                  >
                    去审批流配置
                  </NButton>
                </div>
              </template>
            </NEmpty>
          </div>
          <div v-else class="grid grid-cols-2 gap-2.5">
            <button
              v-for="wf in availableFlows"
              :key="wf.id"
              type="button"
              class="flex items-start gap-2.5 rounded-lg border p-3 text-left transition-all cursor-pointer"
              :class="
                form.definitionId === wf.id
                  ? 'border-primary bg-primary-soft/50 ring-1 ring-primary'
                  : 'border-border bg-surface hover:border-primary/50'
              "
              @click="form.definitionId = wf.id"
            >
              <div class="flex h-8 w-8 shrink-0 items-center justify-center rounded-lg bg-primary text-white">
                <AppIcon :name="wf.icon || 'Database'" :size="16" />
              </div>
              <div class="min-w-0 flex-1">
                <div class="truncate text-xs font-semibold text-fg">{{ wf.name }}</div>
                <div class="mt-0.5 line-clamp-1 text-[11px] text-fg-muted">{{ wf.description || wf.groupName }}</div>
              </div>
            </button>
          </div>
        </div>

        <template v-if="form.definitionId && availableFlows.length > 0">
          <NDivider class="!my-2" />

          <!-- 2. 申请表单 -->
          <NForm label-placement="top" size="small">
            <NFormItem label="工单标题" required>
              <NInput v-model:value="form.title" placeholder="如：2026年Q1心内科住院患者费用与诊断统计" />
            </NFormItem>
            <div class="grid grid-cols-3 gap-3">
              <NFormItem label="用途分类" required>
                <DictSelect v-model:value="form.purposeType" code="req_purpose_type" />
              </NFormItem>
              <NFormItem label="敏感数据级别" required>
                <DictSelect v-model:value="form.sensitiveLevel" code="req_sensitive_level" />
              </NFormItem>
              <NFormItem label="期望导出格式">
                <NSelect
                  v-model:value="form.exportFormat"
                  :options="[
                    { label: 'Excel (.xlsx)', value: 'XLSX' },
                    { label: 'CSV (.csv)', value: 'CSV' },
                  ]"
                />
              </NFormItem>
            </div>
            <div class="grid grid-cols-2 gap-3">
              <NFormItem label="目标数据源（可选）">
                <NSelect
                  v-model:value="form.datasourceId"
                  clearable
                  filterable
                  placeholder="不指定则由信息科导出时确定"
                  :options="availableDatasources.map((d) => ({ label: `${d.name} (${d.dbType})`, value: d.id }))"
                />
              </NFormItem>
              <NFormItem label="数据时间区间" required>
                <NDatePicker
                  v-model:formatted-value="form.dateRange"
                  type="daterange"
                  value-format="yyyy-MM-dd"
                  class="w-full"
                />
              </NFormItem>
            </div>
            <NFormItem label="涉及数据对象/表范围说明">
              <NInput v-model:value="form.objectDesc" placeholder="如：住院就诊记录、收费明细、出院诊断" />
            </NFormItem>
            <NFormItem label="需求字段与统计口径说明" required>
              <NInput
                v-model:value="form.fieldDesc"
                type="textarea"
                :rows="3"
                placeholder="请明确所需字段清单、筛选口径、去重规则及脱敏要求..."
              />
            </NFormItem>

            <!-- 流程专属动态扩展字段（来自流程设计器第 2 步 formJson） -->
            <template v-if="extraFormFields.length > 0">
              <NDivider class="!my-2" />
              <div class="mb-2 text-xs font-semibold text-fg">流程专属扩展字段</div>
              <div class="grid grid-cols-2 gap-3">
                <NFormItem
                  v-for="ef in extraFormFields"
                  :key="ef.key"
                  :label="ef.label || ef.key"
                  :required="Boolean(ef.required)"
                  :class="
                    ef.span === 2 || ef.type === 'textarea' || ef.type === 'radio' || ef.type === 'checkbox' || ef.type === 'daterange'
                      ? 'col-span-2'
                      : ''
                  "
                >
                  <div class="w-full space-y-1">
                    <NDatePicker
                      v-if="ef.type === 'date'"
                      :formatted-value="(extraFormValues[ef.key] as string | null) || null"
                      type="date"
                      value-format="yyyy-MM-dd"
                      clearable
                      class="w-full"
                      :placeholder="ef.placeholder || `请选择${ef.label || ef.key}`"
                      @update:formatted-value="(v) => (extraFormValues[ef.key] = v)"
                    />
                    <NDatePicker
                      v-else-if="ef.type === 'daterange'"
                      :formatted-value="(extraFormValues[ef.key] as [string, string] | null) || null"
                      type="daterange"
                      value-format="yyyy-MM-dd"
                      clearable
                      class="w-full"
                      @update:formatted-value="(v) => (extraFormValues[ef.key] = v)"
                    />
                    <NInputNumber
                      v-else-if="ef.type === 'number'"
                      :value="(extraFormValues[ef.key] as number | null) ?? null"
                      class="w-full"
                      :placeholder="ef.placeholder || `请输入${ef.label || ef.key}`"
                      @update:value="(v) => (extraFormValues[ef.key] = v)"
                    />
                    <NSelect
                      v-else-if="ef.type === 'select'"
                      :value="(extraFormValues[ef.key] as string | null) ?? null"
                      :options="ef.options || []"
                      clearable
                      filterable
                      :placeholder="ef.placeholder || `请选择${ef.label || ef.key}`"
                      @update:value="(v) => (extraFormValues[ef.key] = v)"
                    />
                    <NRadioGroup
                      v-else-if="ef.type === 'radio'"
                      :value="(extraFormValues[ef.key] as string | null) ?? null"
                      @update:value="(v) => (extraFormValues[ef.key] = v)"
                    >
                      <NSpace>
                        <NRadio v-for="opt in ef.options || []" :key="opt.value" :value="opt.value">
                          {{ opt.label }}
                        </NRadio>
                      </NSpace>
                    </NRadioGroup>
                    <NCheckboxGroup
                      v-else-if="ef.type === 'checkbox'"
                      :value="asStringArray(extraFormValues[ef.key])"
                      @update:value="(v) => (extraFormValues[ef.key] = v)"
                    >
                      <NSpace>
                        <NCheckbox v-for="opt in ef.options || []" :key="opt.value" :value="opt.value">
                          {{ opt.label }}
                        </NCheckbox>
                      </NSpace>
                    </NCheckboxGroup>
                    <NSwitch
                      v-else-if="ef.type === 'switch'"
                      :value="Boolean(extraFormValues[ef.key])"
                      @update:value="(v) => (extraFormValues[ef.key] = v)"
                    />
                    <NInput
                      v-else-if="ef.type === 'textarea'"
                      :value="String(extraFormValues[ef.key] ?? '')"
                      type="textarea"
                      :rows="2"
                      :placeholder="ef.placeholder || `请输入${ef.label || ef.key}`"
                      @update:value="(v) => (extraFormValues[ef.key] = v)"
                    />
                    <NInput
                      v-else
                      :value="String(extraFormValues[ef.key] ?? '')"
                      :placeholder="ef.placeholder || `请输入${ef.label || ef.key}`"
                      @update:value="(v) => (extraFormValues[ef.key] = v)"
                    />
                    <div v-if="ef.tip" class="text-[11px] text-fg-muted">{{ ef.tip }}</div>
                  </div>
                </NFormItem>
              </div>
            </template>
          </NForm>

          <!-- 3. 实时命中审批路径与发起人自选审批人 -->
          <div class="rounded-xl border border-border bg-surface-subtle/40 p-4 space-y-3">
            <div class="flex items-center justify-between">
              <span class="text-xs font-semibold text-fg">审批路径实时预览与指定处理人</span>
              <NSpace size="small">
                <NButton size="tiny" :type="submitImmediately ? 'primary' : 'default'" secondary @click="submitImmediately = true">
                  直接提交
                </NButton>
                <NButton size="tiny" :type="!submitImmediately ? 'primary' : 'default'" secondary @click="submitImmediately = false">
                  仅存草稿
                </NButton>
              </NSpace>
            </div>

            <div v-if="previewLoading" class="py-3 text-center text-xs text-fg-muted">正在演算命中分支...</div>
            <template v-else>
              <!-- 发起人自选节点选人框 -->
              <div
                v-for="node in previewNodes.filter((n) => n.initiatorSelect)"
                :key="node.nodeId"
                class="rounded-lg border border-amber-500/30 bg-amber-500/5 p-3 space-y-1.5"
              >
                <div class="flex items-center justify-between text-xs">
                  <span class="font-medium text-fg">
                    指定【{{ node.nodeName }}】处理人
                    <span v-if="node.selectRequired !== false" class="text-rose-500">*</span>
                  </span>
                  <NTag size="tiny" type="warning" :bordered="false">
                    {{ node.selectMode === 'MULTIPLE' ? '支持多选' : '单选' }}
                  </NTag>
                </div>
                <NSelect
                  :multiple="node.selectMode === 'MULTIPLE'"
                  filterable
                  size="small"
                  placeholder="请在限定候选范围内选择处理人"
                  :value="
                    node.selectMode === 'MULTIPLE'
                      ? selectedAssignees[node.nodeId] || []
                      : selectedAssignees[node.nodeId]?.[0] ?? null
                  "
                  :options="
                    (node.candidates || []).map((c) => ({
                      label: `${c.realName} (${c.username})${c.deptName ? ' · ' + c.deptName : ''}`,
                      value: c.id,
                    }))
                  "
                  @update:value="
                    (v) => {
                      selectedAssignees[node.nodeId] = Array.isArray(v) ? v : v != null ? [Number(v)] : []
                    }
                  "
                />
              </div>

              <FlowTimeline :preview-nodes="previewNodes" />
            </template>
          </div>
        </template>
      </div>
    </FormDrawer>

    <!-- 工单详情抽屉 -->
    <DetailDrawer v-model:show="detailShow" :title="detail ? `${detail.requestNo} · ${detail.title}` : '工单详情'" :width="720">
      <div v-if="detail" class="space-y-4">
        <NDescriptions :column="2" label-placement="left" bordered size="small">
          <NDescriptionsItem label="工单状态"><DictTag code="req_status" :value="detail.status" /></NDescriptionsItem>
          <NDescriptionsItem label="所属流程">{{ detail.definitionName }}</NDescriptionsItem>
          <NDescriptionsItem label="申请人">{{ detail.applicantName }}（{{ detail.deptName }}）</NDescriptionsItem>
          <NDescriptionsItem label="用途分类"><DictTag code="req_purpose_type" :value="detail.purposeType" /></NDescriptionsItem>
          <NDescriptionsItem label="敏感级别"><DictTag code="req_sensitive_level" :value="detail.sensitiveLevel" /></NDescriptionsItem>
          <NDescriptionsItem label="目标数据源">{{ detail.datasourceName || '由信息科确定' }}</NDescriptionsItem>
          <NDescriptionsItem label="数据时间范围" :span="2">
            <span class="tabular-nums">{{ detail.dateStart }} ~ {{ detail.dateEnd }}</span>
          </NDescriptionsItem>
          <NDescriptionsItem label="需求字段与口径" :span="2">{{ detail.fieldDesc }}</NDescriptionsItem>
          <NDescriptionsItem v-for="[k, v] in detailExtraEntries" :key="k" :label="k">
            {{ v }}
          </NDescriptionsItem>
        </NDescriptions>

        <!-- 导出交付文件区（防 PENDING_REVIEW 提前下载） -->
        <div v-if="detail.exportFiles && detail.exportFiles.length > 0" class="space-y-2">
          <div class="text-xs font-semibold text-fg">导出交付产物</div>
          <div
            v-for="f in detail.exportFiles"
            :key="f.exportRecordId"
            class="flex items-center justify-between rounded-lg border border-border bg-surface-subtle/50 p-3 text-xs"
          >
            <div class="space-y-0.5">
              <div class="font-medium text-fg">
                导出文件 #{{ f.exportRecordId }} ({{ f.fileFormat }} · {{ f.finalRowCount }} 行)
              </div>
              <div class="text-fg-muted tabular-nums">
                已下载 {{ f.downloadCount }}/{{ f.maxDownloads }} 次 · 有效期至 {{ f.expireTime || '-' }}
              </div>
            </div>
            <div>
              <NButton
                v-if="f.downloadable"
                size="small"
                type="primary"
                @click="archiveApi.download(f.exportRecordId)"
              >
                下载文件
              </NButton>
              <NTag v-else-if="f.releaseStatus === 'PENDING_REVIEW'" size="small" type="warning" :bordered="false">
                待安全复核（暂不可下载）
              </NTag>
              <NTag v-else size="small" :bordered="false">已过期/不可下载</NTag>
            </div>
          </div>
        </div>

        <!-- 完整多轮次审批时间线 -->
        <div>
          <div class="mb-2 text-xs font-semibold text-fg">审批与导出流转轨迹</div>
          <FlowTimeline :timeline="detail.timeline" />
        </div>
      </div>
    </DetailDrawer>
  </PageContainer>
</template>
