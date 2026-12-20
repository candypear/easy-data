<script setup lang="ts">
import { h, ref } from 'vue'
import { NButton, NTabs, NTabPane, NTag } from 'naive-ui'
import type { DataTableColumns } from 'naive-ui'
import { PageContainer, ProTable, type SearchSchema } from '@/core/components'
import { hasPermission } from '@/core/auth'
import {
  auditLogApi,
  type AuditLoginLogItem,
  type AuditOperationLogItem,
  type DataDownloadLogItem,
} from '@/api/archive-audit'
import type { SqlExecLogItem } from '@/api/sql-workbench'

defineOptions({ name: 'AuditLogs' })

const activeTab = ref<'operation' | 'login' | 'sql' | 'download'>('operation')
const exporting = ref(false)

const opSearch: SearchSchema[] = [
  { key: 'keyword', label: '关键词', type: 'input', placeholder: '操作人/动作/摘要' },
  { key: 'module', label: '模块', type: 'input', placeholder: '如 ARCHIVE/workflow' },
  { key: 'traceId', label: 'Trace ID', type: 'input', placeholder: '精准检索 X-Trace-Id' },
]

const loginSearch: SearchSchema[] = [
  { key: 'username', label: '账号', type: 'input', placeholder: '登录用户名' },
  { key: 'clientIp', label: 'IP', type: 'input', placeholder: '客户端IP' },
]

const sqlSearch: SearchSchema[] = [
  { key: 'keyword', label: 'SQL关键词', type: 'input', placeholder: '表名或 SQL 片段' },
  {
    key: 'status',
    label: '执行状态',
    type: 'select',
    options: [
      { label: '成功 (SUCCESS)', value: 'SUCCESS' },
      { label: '只读拦截 (BLOCKED)', value: 'BLOCKED' },
      { label: '失败 (FAILED)', value: 'FAILED' },
      { label: '超时 (TIMEOUT)', value: 'TIMEOUT' },
      { label: '已取消 (CANCELED)', value: 'CANCELED' },
    ],
  },
]

const dlSearch: SearchSchema[] = [
  {
    key: 'result',
    label: '结果',
    type: 'select',
    options: [
      { label: '成功 (SUCCESS)', value: 'SUCCESS' },
      { label: '拒绝 (DENIED)', value: 'DENIED' },
    ],
  },
]

const opColumns: DataTableColumns<AuditOperationLogItem> = [
  { title: '模块', key: 'module', width: 110, render: (r) => h(NTag, { size: 'small', bordered: false }, () => r.module) },
  { title: '动作', key: 'action', width: 160, render: (r) => h('span', { class: 'font-mono text-xs' }, r.action) },
  { title: '操作人', key: 'operatorName', width: 110 },
  { title: '摘要', key: 'detailJson', minWidth: 240, ellipsis: { tooltip: true } },
  {
    title: '结果',
    key: 'result',
    width: 90,
    render: (r) => h(NTag, { size: 'small', type: r.result === 'SUCCESS' ? 'success' : 'error', bordered: false }, () => r.result),
  },
  { title: 'Trace ID', key: 'traceId', width: 140, ellipsis: { tooltip: true }, render: (r) => h('span', { class: 'font-mono text-xs text-fg-muted' }, r.traceId || '-') },
  { title: 'IP', key: 'clientIp', width: 120, render: (r) => h('span', { class: 'font-mono text-xs' }, r.clientIp || '-') },
  { title: '时间', key: 'createTime', width: 165, render: (r) => h('span', { class: 'tabular-nums text-xs text-fg-muted' }, r.createTime) },
]

const loginColumns: DataTableColumns<AuditLoginLogItem> = [
  { title: '账号', key: 'username', width: 130, render: (r) => h('span', { class: 'font-mono text-xs' }, r.username) },
  {
    title: '状态',
    key: 'status',
    width: 90,
    render: (r) => h(NTag, { size: 'small', type: r.status === 1 ? 'success' : 'error', bordered: false }, () => (r.status === 1 ? '成功' : '失败')),
  },
  { title: '提示说明', key: 'message', minWidth: 180 },
  { title: '客户端 IP', key: 'clientIp', width: 130, render: (r) => h('span', { class: 'font-mono text-xs' }, r.clientIp || '-') },
  { title: 'User-Agent', key: 'userAgent', minWidth: 220, ellipsis: { tooltip: true } },
  { title: '登录时间', key: 'createTime', width: 165, render: (r) => h('span', { class: 'tabular-nums text-xs text-fg-muted' }, r.createTime) },
]

const sqlColumns: DataTableColumns<SqlExecLogItem> = [
  { title: '执行人', key: 'userName', width: 100 },
  { title: '模式', key: 'execMode', width: 125, render: (r) => h(NTag, { size: 'small', bordered: false, type: 'info' }, () => r.execMode) },
  { title: '数据源', key: 'datasourceName', width: 150, ellipsis: { tooltip: true } },
  {
    title: '状态',
    key: 'status',
    width: 100,
    render: (r) =>
      h(
        NTag,
        { size: 'small', bordered: false, type: r.status === 'SUCCESS' ? 'success' : r.status === 'BLOCKED' ? 'error' : 'warning' },
        () => r.status,
      ),
  },
  { title: '行数/耗时', key: 'rowCount', width: 115, render: (r) => h('span', { class: 'tabular-nums text-xs' }, `${r.rowCount}行 · ${r.durationMs}ms`) },
  { title: 'SQL 语句', key: 'sqlText', minWidth: 260, ellipsis: { tooltip: true }, render: (r) => h('span', { class: 'font-mono text-xs' }, r.sqlText) },
  { title: '拦截/错误原因', key: 'errorMsg', width: 180, ellipsis: { tooltip: true } },
  { title: '时间', key: 'createTime', width: 165, render: (r) => h('span', { class: 'tabular-nums text-xs text-fg-muted' }, r.createTime) },
]

const downloadColumns: DataTableColumns<DataDownloadLogItem> = [
  { title: '归档ID', key: 'exportRecordId', width: 90, render: (r) => h('span', { class: 'font-mono text-xs' }, `#${r.exportRecordId}`) },
  { title: '工单号', key: 'requestNo', width: 150, render: (r) => h('span', { class: 'font-mono text-xs' }, r.requestNo || '-') },
  { title: '工单标题', key: 'requestTitle', minWidth: 180, ellipsis: { tooltip: true } },
  { title: '下载人', key: 'downloaderName', width: 110 },
  {
    title: '结果',
    key: 'result',
    width: 95,
    render: (r) => h(NTag, { size: 'small', type: r.result === 'SUCCESS' ? 'success' : 'error', bordered: false }, () => r.result),
  },
  { title: '拒绝原因', key: 'denyReason', minWidth: 180, ellipsis: { tooltip: true } },
  { title: 'IP', key: 'clientIp', width: 125, render: (r) => h('span', { class: 'font-mono text-xs' }, r.clientIp || '-') },
  { title: '下载时间', key: 'downloadTime', width: 165, render: (r) => h('span', { class: 'tabular-nums text-xs text-fg-muted' }, r.downloadTime) },
]

async function handleExport() {
  exporting.value = true
  try {
    await auditLogApi.exportExcel({ tab: activeTab.value })
  } finally {
    exporting.value = false
  }
}
</script>

<template>
  <PageContainer title="全维度安全审计中心">
    <template #tabs>
      <NTabs v-model:value="activeTab" type="line" size="small">
        <NTabPane name="operation" tab="全局操作日志" />
        <NTabPane name="login" tab="全站登录日志" />
        <NTabPane name="sql" tab="SQL 执行与拦截" />
        <NTabPane name="download" tab="文件下载审计" />
      </NTabs>
    </template>

    <ProTable
      v-if="activeTab === 'operation'"
      row-key="id"
      :columns="opColumns"
      :search-schemas="opSearch"
      :request="auditLogApi.operationLogs"
    >
      <template #toolbar-left>
        <NButton v-if="hasPermission('audit:log:export')" type="primary" :loading="exporting" @click="handleExport">
          导出操作日志 Excel
        </NButton>
      </template>
    </ProTable>

    <ProTable
      v-else-if="activeTab === 'login'"
      row-key="id"
      :columns="loginColumns"
      :search-schemas="loginSearch"
      :request="auditLogApi.loginLogs"
    >
      <template #toolbar-left>
        <NButton v-if="hasPermission('audit:log:export')" type="primary" :loading="exporting" @click="handleExport">
          导出登录日志 Excel
        </NButton>
      </template>
    </ProTable>

    <ProTable
      v-else-if="activeTab === 'sql'"
      row-key="id"
      :columns="sqlColumns"
      :search-schemas="sqlSearch"
      :request="auditLogApi.sqlLogs"
    >
      <template #toolbar-left>
        <NButton v-if="hasPermission('audit:log:export')" type="primary" :loading="exporting" @click="handleExport">
          导出 SQL 审计 Excel
        </NButton>
      </template>
    </ProTable>

    <ProTable
      v-else
      row-key="id"
      :columns="downloadColumns"
      :search-schemas="dlSearch"
      :request="auditLogApi.downloadLogs"
    >
      <template #toolbar-left>
        <NButton v-if="hasPermission('audit:log:export')" type="primary" :loading="exporting" @click="handleExport">
          导出下载审计 Excel
        </NButton>
      </template>
    </ProTable>
  </PageContainer>
</template>
