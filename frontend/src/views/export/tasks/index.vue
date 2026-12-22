<script setup lang="ts">
import { h, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { NButton, NInput, NModal, NPopconfirm, NSelect, NSpace, NTab, NTabs, NTag } from 'naive-ui'
import type { DataTableColumns } from 'naive-ui'
import { PageContainer, ProTable, type SearchSchema } from '@/core/components'
import { DictTag } from '@/core/dict'
import { hasPermission } from '@/core/auth'
import { discrete } from '@/core/theme/discrete'
import { exportTaskApi } from '@/api/export-task'
import { workflowApi, type WfReturnTarget, type WfTaskItem } from '@/api/workflow'
import { userApi } from '@/api/user'

defineOptions({ name: 'ExportTasks' })

const router = useRouter()
const activeTab = ref<'pool' | 'mine' | 'done'>('pool')
const tableRef = ref<InstanceType<typeof ProTable> | null>(null)

const transferShow = ref(false)
const transferTaskId = ref<number | null>(null)
const transferUserId = ref<number | null>(null)
const transferComment = ref('')
const userOptions = ref<Array<{ label: string; value: number }>>([])

const returnShow = ref(false)
const returnTaskId = ref<number | null>(null)
const returnTargets = ref<WfReturnTarget[]>([])
const returnTargetNodeId = ref('START')
const returnComment = ref('')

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

async function fetchTasks(params: Record<string, unknown>) {
  return exportTaskApi.list({ ...params, tab: activeTab.value })
}

function handleTabChange(val: 'pool' | 'mine' | 'done') {
  activeTab.value = val
  tableRef.value?.resetAndReload()
}

async function handleClaim(row: WfTaskItem) {
  await exportTaskApi.claim(row.id)
  discrete.message.success('认领成功，已自动切换至「我处理中」')
  activeTab.value = 'mine'
  tableRef.value?.resetAndReload()
}

async function handleRelease(row: WfTaskItem) {
  await exportTaskApi.release(row.id, '释放回任务池')
  discrete.message.success('已释放任务回任务池')
  tableRef.value?.reload()
}

async function handleComplete(row: WfTaskItem) {
  await exportTaskApi.complete(row.id, '已完成数据导出与交付')
  discrete.message.success('已交付并推进流程')
  tableRef.value?.reload()
}

function openWorkbench(row: WfTaskItem) {
  router.push({
    path: '/export/workbench',
    query: {
      taskId: String(row.id),
      requestId: String(row.requestId),
      datasourceId: row.lockedDsId || row.datasourceId ? String(row.lockedDsId || row.datasourceId) : undefined,
    },
  })
}

function openTransfer(row: WfTaskItem) {
  transferTaskId.value = row.id
  transferUserId.value = null
  transferComment.value = ''
  transferShow.value = true
}

async function confirmTransfer() {
  if (!transferTaskId.value || !transferUserId.value) {
    discrete.message.warning('请选择转派目标导出人')
    return
  }
  await exportTaskApi.transfer(transferTaskId.value, transferUserId.value, transferComment.value.trim() || '转派导出任务')
  discrete.message.success('已转派导出任务')
  transferShow.value = false
  tableRef.value?.reload()
}

async function openReturn(row: WfTaskItem) {
  returnTaskId.value = row.id
  returnComment.value = ''
  returnTargets.value = await workflowApi.returnTargets(row.id)
  returnTargetNodeId.value = returnTargets.value[0]?.nodeId || 'START'
  returnShow.value = true
}

async function confirmReturn() {
  if (!returnTaskId.value || !returnComment.value.trim()) {
    discrete.message.warning('请填写退回原因')
    return
  }
  await exportTaskApi.returnTask(returnTaskId.value, returnTargetNodeId.value, returnComment.value.trim())
  discrete.message.success('已退回至指定节点')
  returnShow.value = false
  tableRef.value?.reload()
}

const columns: DataTableColumns<WfTaskItem> = [
  {
    title: '工单号',
    key: 'requestNo',
    width: 150,
    render: (row) => h('span', { class: 'font-mono text-xs text-primary' }, row.requestNo || '-'),
  },
  { title: '工单标题', key: 'requestTitle', minWidth: 200, ellipsis: { tooltip: true } },
  { title: '导出节点', key: 'nodeName', width: 140 },
  { title: '申请人', key: 'applicantName', width: 100 },
  { title: '科室', key: 'deptName', width: 115 },
  {
    title: '敏感级别',
    key: 'sensitiveLevel',
    width: 145,
    render: (row) => h(DictTag, { code: 'req_sensitive_level', value: row.sensitiveLevel || 'MASKED' }),
  },
  {
    title: '当前执行人',
    key: 'assigneeName',
    width: 110,
    render: (row) =>
      row.assigneeName
        ? h('span', row.assigneeName)
        : h(NTag, { size: 'small', type: 'warning', bordered: false }, () => '待认领'),
  },
  {
    title: '创建时间',
    key: 'createTime',
    width: 160,
    render: (row) => h('span', { class: 'tabular-nums text-xs text-fg-muted' }, row.createTime || '-'),
  },
  {
    title: '操作',
    key: 'actions',
    width: 290,
    fixed: 'right',
    render: (row) =>
      h(NSpace, { size: 4 }, () => {
        if (activeTab.value === 'pool') {
          return [
            hasPermission('export:task:claim')
              ? h(NButton, { size: 'tiny', type: 'primary', onClick: () => handleClaim(row) }, () => '认领任务')
              : null,
          ]
        }
        if (activeTab.value === 'mine') {
          return [
            h(NButton, { size: 'tiny', type: 'primary', quaternary: true, onClick: () => openWorkbench(row) }, () => '去取数加工'),
            hasPermission('export:task:deliver')
              ? h(
                  NPopconfirm,
                  { onPositiveClick: () => handleComplete(row) },
                  {
                    trigger: () => h(NButton, { size: 'tiny', type: 'success', quaternary: true }, () => '交付完成'),
                    default: () => '确认已完成导出加工并推进下一审批/办结节点？',
                  },
                )
              : null,
            hasPermission('export:task:release')
              ? h(NButton, { size: 'tiny', quaternary: true, onClick: () => handleRelease(row) }, () => '释放')
              : null,
            hasPermission('export:task:transfer')
              ? h(NButton, { size: 'tiny', quaternary: true, onClick: () => openTransfer(row) }, () => '转派')
              : null,
            h(NButton, { size: 'tiny', type: 'warning', quaternary: true, onClick: () => openReturn(row) }, () => '退回'),
          ]
        }
        return [h(NTag, { size: 'small', type: 'success', bordered: false }, () => row.status)]
      }),
  },
]
</script>

<template>
  <PageContainer title="导出任务池">
    <template #tabs>
      <NTabs :value="activeTab" type="line" size="small" @update:value="(v) => handleTabChange(v as 'pool' | 'mine' | 'done')">
        <NTab name="pool">待认领任务池</NTab>
        <NTab name="mine">我处理中</NTab>
        <NTab name="done">已完成记录</NTab>
      </NTabs>
    </template>

    <ProTable
      ref="tableRef"
      row-key="id"
      :columns="columns"
      :search-schemas="searchSchemas"
      :request="fetchTasks"
    />

    <NModal v-model:show="transferShow" preset="card" title="转派导出任务" class="max-w-md">
      <div class="space-y-3 text-xs">
        <NSelect v-model:value="transferUserId" :options="userOptions" filterable placeholder="选择目标导出人员" />
        <NInput v-model:value="transferComment" placeholder="转派说明（可选）" />
        <div class="flex justify-end gap-2">
          <NButton size="small" @click="transferShow = false">取消</NButton>
          <NButton size="small" type="primary" @click="confirmTransfer">确认转派</NButton>
        </div>
      </div>
    </NModal>

    <NModal v-model:show="returnShow" preset="card" title="退回导出任务" class="max-w-md">
      <div class="space-y-3 text-xs">
        <NSelect
          v-model:value="returnTargetNodeId"
          :options="returnTargets.map((t) => ({ label: t.nodeName, value: t.nodeId }))"
        />
        <NInput v-model:value="returnComment" type="textarea" :rows="3" placeholder="请输入退回原因（如口径不清、缺少字段说明）" />
        <div class="flex justify-end gap-2">
          <NButton size="small" @click="returnShow = false">取消</NButton>
          <NButton size="small" type="warning" @click="confirmReturn">确认退回</NButton>
        </div>
      </div>
    </NModal>
  </PageContainer>
</template>
