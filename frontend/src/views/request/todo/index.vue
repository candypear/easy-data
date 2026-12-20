<script setup lang="ts">
import { h, onMounted, ref } from 'vue'
import {
  NButton,
  NDescriptions,
  NDescriptionsItem,
  NDivider,
  NInput,
  NModal,
  NSelect,
  NSpace,
  NTabs,
  NTabPane,
  NTag,
} from 'naive-ui'
import type { DataTableColumns } from 'naive-ui'
import { DetailDrawer, PageContainer, ProTable, type SearchSchema } from '@/core/components'
import { DictTag } from '@/core/dict'
import { discrete } from '@/core/theme/discrete'
import { workflowApi, type WfCcRecordItem, type WfReturnTarget, type WfTaskItem } from '@/api/workflow'
import { dataRequestApi, type DataRequestItem } from '@/api/data-request'
import { userApi } from '@/api/user'
import FlowTimeline from '@/views/workflow/definitions/components/FlowTimeline.vue'

defineOptions({ name: 'RequestTodo' })

const activeTab = ref<'todo' | 'done' | 'cc'>('todo')
const todoRef = ref<InstanceType<typeof ProTable> | null>(null)
const doneRef = ref<InstanceType<typeof ProTable> | null>(null)
const ccRef = ref<InstanceType<typeof ProTable> | null>(null)

const handleDrawerShow = ref(false)
const currentTask = ref<WfTaskItem | null>(null)
const currentReq = ref<DataRequestItem | null>(null)
const handleComment = ref('')
const acting = ref(false)

const returnModalShow = ref(false)
const returnTargets = ref<WfReturnTarget[]>([])
const returnTargetNodeId = ref('START')

const transferModalShow = ref(false)
const transferUserId = ref<number | null>(null)
const userOptions = ref<Array<{ label: string; value: number }>>([])

const searchSchemas: SearchSchema[] = [
  { key: 'keyword', label: '关键词', type: 'input', placeholder: '工单号/标题/申请人/节点' },
]

onMounted(async () => {
  try {
    const users = await userApi.options({})
    userOptions.value = (users || []).map((u) => ({
      label: `${u.name || u.username} (${u.username})`,
      value: Number(u.id),
    }))
  } catch {
    // ignore
  }
})

async function openHandle(row: WfTaskItem) {
  currentTask.value = row
  handleComment.value = ''
  currentReq.value = await dataRequestApi.detail(row.requestId)
  handleDrawerShow.value = true
}

async function handleApprove() {
  if (!currentTask.value) return
  acting.value = true
  try {
    await workflowApi.approveTask(currentTask.value.id, handleComment.value.trim() || '同意')
    discrete.message.success('审批已通过')
    handleDrawerShow.value = false
    todoRef.value?.reload()
    doneRef.value?.reload()
  } finally {
    acting.value = false
  }
}

async function handleReject() {
  if (!currentTask.value) return
  if (!handleComment.value.trim()) {
    discrete.message.warning('驳回时必须填写审批意见')
    return
  }
  acting.value = true
  try {
    await workflowApi.rejectTask(currentTask.value.id, handleComment.value.trim())
    discrete.message.success('已驳回申请')
    handleDrawerShow.value = false
    todoRef.value?.reload()
    doneRef.value?.reload()
  } finally {
    acting.value = false
  }
}

async function openReturnModal() {
  if (!currentTask.value) return
  returnTargets.value = await workflowApi.returnTargets(currentTask.value.id)
  returnTargetNodeId.value = returnTargets.value[0]?.nodeId || 'START'
  returnModalShow.value = true
}

async function confirmReturn() {
  if (!currentTask.value) return
  if (!handleComment.value.trim()) {
    discrete.message.warning('退回时必须填写退回说明')
    return
  }
  acting.value = true
  try {
    await workflowApi.returnTask(currentTask.value.id, returnTargetNodeId.value, handleComment.value.trim())
    discrete.message.success('已退回至指定节点')
    returnModalShow.value = false
    handleDrawerShow.value = false
    todoRef.value?.reload()
    doneRef.value?.reload()
  } finally {
    acting.value = false
  }
}

async function confirmTransfer() {
  if (!currentTask.value || !transferUserId.value) {
    discrete.message.warning('请选择转交目标人')
    return
  }
  acting.value = true
  try {
    await workflowApi.transferTask(currentTask.value.id, transferUserId.value, handleComment.value.trim() || '转交处理')
    discrete.message.success('任务已转交')
    transferModalShow.value = false
    handleDrawerShow.value = false
    todoRef.value?.reload()
  } finally {
    acting.value = false
  }
}

async function handleReadCc(row: WfCcRecordItem) {
  await workflowApi.markCcRead(row.id)
  discrete.message.success('已标记已读')
  ccRef.value?.reload()
}

const taskColumns = (isTodo: boolean): DataTableColumns<WfTaskItem> => [
  {
    title: '工单号',
    key: 'requestNo',
    width: 150,
    render: (row) => h('span', { class: 'font-mono text-xs text-primary' }, row.requestNo || '-'),
  },
  { title: '工单标题', key: 'requestTitle', minWidth: 200, ellipsis: { tooltip: true } },
  { title: '当前审批节点', key: 'nodeName', width: 150 },
  { title: '申请人', key: 'applicantName', width: 100 },
  { title: '申请科室', key: 'deptName', width: 120 },
  {
    title: '敏感级别',
    key: 'sensitiveLevel',
    width: 110,
    render: (row) => h(DictTag, { code: 'req_sensitive_level', value: row.sensitiveLevel || 'MASKED' }),
  },
  {
    title: '轮次',
    key: 'roundNo',
    width: 75,
    render: (row) => h(NTag, { size: 'small', bordered: false }, () => `第${row.roundNo}轮`),
  },
  {
    title: '状态',
    key: 'status',
    width: 100,
    render: (row) =>
      h(
        NTag,
        {
          size: 'small',
          bordered: false,
          type: row.status === 'APPROVED' ? 'success' : row.status === 'REJECTED' ? 'error' : 'warning',
        },
        () => row.status,
      ),
  },
  {
    title: '操作',
    key: 'actions',
    width: 100,
    fixed: 'right',
    render: (row) =>
      h(
        NButton,
        { size: 'tiny', type: 'primary', quaternary: true, onClick: () => openHandle(row) },
        () => (isTodo ? '审批处理' : '查看详情'),
      ),
  },
]

const ccColumns: DataTableColumns<WfCcRecordItem> = [
  { title: '工单号', key: 'requestNo', width: 150 },
  { title: '工单标题', key: 'requestTitle', minWidth: 200 },
  { title: '抄送节点', key: 'nodeName', width: 150 },
  { title: '申请人', key: 'applicantName', width: 110 },
  {
    title: '阅读状态',
    key: 'isRead',
    width: 100,
    render: (row) =>
      h(NTag, { size: 'small', bordered: false, type: row.isRead === 1 ? 'success' : 'warning' }, () =>
        row.isRead === 1 ? '已读' : '未读',
      ),
  },
  {
    title: '抄送时间',
    key: 'createTime',
    width: 165,
    render: (row) => h('span', { class: 'tabular-nums text-xs text-fg-muted' }, row.createTime || '-'),
  },
  {
    title: '操作',
    key: 'actions',
    width: 100,
    render: (row) =>
      row.isRead === 0
        ? h(NButton, { size: 'tiny', type: 'primary', quaternary: true, onClick: () => handleReadCc(row) }, () => '标为已读')
        : h('span', { class: 'text-xs text-fg-muted' }, '—'),
  },
]
</script>

<template>
  <PageContainer title="审批待办中心">
    <template #tabs>
      <NTabs v-model:value="activeTab" type="line" size="small">
        <NTabPane name="todo" tab="待我审批" />
        <NTabPane name="done" tab="我已审批" />
        <NTabPane name="cc" tab="抄送我的" />
      </NTabs>
    </template>

    <ProTable
      v-if="activeTab === 'todo'"
      ref="todoRef"
      row-key="id"
      :columns="taskColumns(true)"
      :search-schemas="searchSchemas"
      :request="workflowApi.todoTasks"
    />
    <ProTable
      v-else-if="activeTab === 'done'"
      ref="doneRef"
      row-key="id"
      :columns="taskColumns(false)"
      :search-schemas="searchSchemas"
      :request="workflowApi.doneTasks"
    />
    <ProTable
      v-else
      ref="ccRef"
      row-key="id"
      :columns="ccColumns"
      :search-schemas="searchSchemas"
      :request="workflowApi.ccRecords"
    />

    <!-- 审批处理抽屉 -->
    <DetailDrawer
      v-model:show="handleDrawerShow"
      :title="currentTask ? `审批处理 · ${currentTask.nodeName}` : '审批处理'"
      :width="740"
    >
      <div v-if="currentReq" class="space-y-4">
        <NDescriptions :column="2" label-placement="left" bordered size="small">
          <NDescriptionsItem label="申请编号"><span class="font-mono">{{ currentReq.requestNo }}</span></NDescriptionsItem>
          <NDescriptionsItem label="工单状态"><DictTag code="req_status" :value="currentReq.status" /></NDescriptionsItem>
          <NDescriptionsItem label="申请人">{{ currentReq.applicantName }}（{{ currentReq.deptName }}）</NDescriptionsItem>
          <NDescriptionsItem label="敏感级别"><DictTag code="req_sensitive_level" :value="currentReq.sensitiveLevel" /></NDescriptionsItem>
          <NDescriptionsItem label="时间区间" :span="2">{{ currentReq.dateStart }} ~ {{ currentReq.dateEnd }}</NDescriptionsItem>
          <NDescriptionsItem label="需求字段与口径" :span="2">{{ currentReq.fieldDesc }}</NDescriptionsItem>
        </NDescriptions>

        <div v-if="currentTask && currentTask.status === 'PENDING'" class="rounded-xl border border-border bg-surface-subtle/50 p-4 space-y-3">
          <div class="text-xs font-semibold text-fg">审批意见</div>
          <NInput
            v-model:value="handleComment"
            type="textarea"
            :rows="3"
            placeholder="请输入审批意见（驳回或退回时必填）"
          />
          <NSpace>
            <NButton type="primary" :loading="acting" @click="handleApprove">同 意</NButton>
            <NButton type="error" secondary :loading="acting" @click="handleReject">驳 回</NButton>
            <NButton type="warning" secondary :loading="acting" @click="openReturnModal">退回指定节点</NButton>
            <NButton secondary :loading="acting" @click="transferModalShow = true">转 交</NButton>
          </NSpace>
        </div>

        <NDivider class="!my-2" />
        <FlowTimeline :timeline="currentReq.timeline" />
      </div>
    </DetailDrawer>

    <!-- 退回任意历史已通过节点弹窗 -->
    <NModal v-model:show="returnModalShow" preset="card" title="退回至发起人或任意历史已通过节点" class="max-w-lg">
      <div class="space-y-3 text-xs">
        <div class="text-fg-muted">系统已自动筛选当前有效路径上所有已通过节点，退回后原轮次审计日志完整保留并开启新轮次。</div>
        <NSelect
          v-model:value="returnTargetNodeId"
          :options="
            returnTargets.map((t) => ({
              label: `${t.nodeName}${t.lastHandlerName ? ' · 最近处理人：' + t.lastHandlerName : ''}`,
              value: t.nodeId,
            }))
          "
        />
        <NInput v-model:value="handleComment" type="textarea" :rows="3" placeholder="请输入退回原因（必填）" />
        <div class="flex justify-end gap-2">
          <NButton size="small" @click="returnModalShow = false">取消</NButton>
          <NButton size="small" type="warning" :loading="acting" @click="confirmReturn">确认退回</NButton>
        </div>
      </div>
    </NModal>

    <!-- 转交弹窗 -->
    <NModal v-model:show="transferModalShow" preset="card" title="转交审批任务" class="max-w-md">
      <div class="space-y-3 text-xs">
        <NSelect v-model:value="transferUserId" :options="userOptions" filterable placeholder="选择目标审批人" />
        <NInput v-model:value="handleComment" placeholder="转交说明（可选）" />
        <div class="flex justify-end gap-2">
          <NButton size="small" @click="transferModalShow = false">取消</NButton>
          <NButton size="small" type="primary" :loading="acting" @click="confirmTransfer">确认转交</NButton>
        </div>
      </div>
    </NModal>
  </PageContainer>
</template>
