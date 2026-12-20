<script setup lang="ts">
import { h, ref } from 'vue'
import { useRouter } from 'vue-router'
import { NButton, NPopconfirm, NSpace, NSwitch, NTag } from 'naive-ui'
import type { DataTableColumns } from 'naive-ui'
import { DetailDrawer, PageContainer, ProTable, type SearchSchema } from '@/core/components'
import { hasPermission } from '@/core/auth'
import { discrete } from '@/core/theme/discrete'
import { workflowApi, type WfDefinitionItem, type WfVersionItem } from '@/api/workflow'

defineOptions({ name: 'WorkflowDefinitions' })

const router = useRouter()
const tableRef = ref<InstanceType<typeof ProTable> | null>(null)
const versionDrawerShow = ref(false)
const currentDefName = ref('')
const versions = ref<WfVersionItem[]>([])

const searchSchemas: SearchSchema[] = [
  { key: 'keyword', label: '关键词', type: 'input', placeholder: '流程名称/编码' },
  {
    key: 'status',
    label: '状态',
    type: 'select',
    options: [
      { label: '启用', value: 1 },
      { label: '停用', value: 0 },
    ],
  },
]

async function handleToggleStatus(row: WfDefinitionItem) {
  const next = row.status === 1 ? 0 : 1
  await workflowApi.updateStatus(row.id, next)
  discrete.message.success(next === 1 ? '已启用流程' : '已停用流程')
  tableRef.value?.reload()
}

async function handlePublish(row: WfDefinitionItem) {
  const ver = await workflowApi.publishDefinition(row.id)
  discrete.message.success(`发布成功（v${ver.versionNo}）`)
  tableRef.value?.reload()
}

async function handleCopy(row: WfDefinitionItem) {
  await workflowApi.copyDefinition(row.id)
  discrete.message.success('已复制流程草稿')
  tableRef.value?.resetAndReload()
}

async function handleDelete(row: WfDefinitionItem) {
  await workflowApi.deleteDefinition(row.id)
  discrete.message.success('删除成功')
  tableRef.value?.reload()
}

async function openVersions(row: WfDefinitionItem) {
  currentDefName.value = row.name
  versions.value = await workflowApi.listVersions(row.id)
  versionDrawerShow.value = true
}

const columns: DataTableColumns<WfDefinitionItem> = [
  { title: '流程名称', key: 'name', minWidth: 180 },
  {
    title: '流程编码',
    key: 'code',
    width: 170,
    render: (row) => h('span', { class: 'font-mono text-xs text-fg-muted' }, row.code),
  },
  { title: '分组', key: 'groupName', width: 130 },
  {
    title: '已发布版本',
    key: 'publishedVersionNo',
    width: 140,
    render: (row) =>
      row.publishedVersionNo
        ? h(NSpace, { size: 4 }, () => [
            h(NTag, { size: 'small', type: 'success', bordered: false }, () => `v${row.publishedVersionNo}`),
            row.hasUnpublishedChanges
              ? h(NTag, { size: 'small', type: 'warning', bordered: false }, () => '有未发布草稿')
              : null,
          ])
        : h(NTag, { size: 'small', bordered: false }, () => '未发布'),
  },
  {
    title: '状态',
    key: 'status',
    width: 90,
    render: (row) =>
      h(NSwitch, {
        value: row.status === 1,
        disabled: !hasPermission('workflow:def:edit'),
        onUpdateValue: () => handleToggleStatus(row),
      }),
  },
  {
    title: '更新时间',
    key: 'updateTime',
    width: 170,
    render: (row) => h('span', { class: 'tabular-nums text-xs text-fg-muted' }, row.updateTime || '-'),
  },
  {
    title: '操作',
    key: 'actions',
    width: 260,
    fixed: 'right',
    render: (row) =>
      h(NSpace, { size: 4 }, () => [
        hasPermission('workflow:def:edit')
          ? h(
              NButton,
              { size: 'tiny', type: 'primary', quaternary: true, onClick: () => router.push(`/workflow/designer/${row.id}`) },
              () => '设计流程',
            )
          : null,
        hasPermission('workflow:def:publish') && row.hasUnpublishedChanges
          ? h(NButton, { size: 'tiny', type: 'success', quaternary: true, onClick: () => handlePublish(row) }, () => '发布')
          : null,
        h(NButton, { size: 'tiny', quaternary: true, onClick: () => openVersions(row) }, () => '版本'),
        hasPermission('workflow:def:add')
          ? h(NButton, { size: 'tiny', quaternary: true, onClick: () => handleCopy(row) }, () => '复制')
          : null,
        hasPermission('workflow:def:delete')
          ? h(
              NPopconfirm,
              { onPositiveClick: () => handleDelete(row) },
              {
                trigger: () => h(NButton, { size: 'tiny', type: 'error', quaternary: true }, () => '删除'),
                default: () => `确认删除流程「${row.name}」吗？`,
              },
            )
          : null,
      ]),
  },
]
</script>

<template>
  <PageContainer title="审批流配置">
    <ProTable
      ref="tableRef"
      row-key="id"
      :columns="columns"
      :search-schemas="searchSchemas"
      :request="workflowApi.listDefinitions"
    >
      <template #toolbar-left>
        <NButton
          v-permission="['workflow:def:add']"
          type="primary"
          @click="router.push('/workflow/designer')"
        >
          + 新建审批流
        </NButton>
      </template>
    </ProTable>

    <DetailDrawer v-model:show="versionDrawerShow" :title="`历史版本快照 · ${currentDefName}`" :width="560">
      <div class="space-y-3">
        <div
          v-for="v in versions"
          :key="v.id"
          class="flex items-center justify-between rounded-lg border border-border bg-surface-subtle/50 p-3 text-xs"
        >
          <div class="space-y-1">
            <div class="flex items-center gap-2">
              <span class="font-mono font-semibold text-fg">v{{ v.versionNo }}</span>
              <NTag
                size="tiny"
                :type="v.status === 1 ? 'success' : v.status === 0 ? 'warning' : 'default'"
                :bordered="false"
              >
                {{ v.status === 1 ? '当前生效' : v.status === 0 ? '草稿' : '历史快照' }}
              </NTag>
            </div>
            <div class="text-fg-muted">
              发布人：{{ v.publisherName || '-' }} · 发布时间：{{ v.publishTime || '-' }}
            </div>
          </div>
          <span class="font-mono text-fg-muted tabular-nums">ID: {{ v.id }}</span>
        </div>
      </div>
    </DetailDrawer>
  </PageContainer>
</template>
