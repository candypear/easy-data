<script setup lang="ts">
import { computed, h, ref } from 'vue'
import {
  NAlert,
  NButton,
  NDataTable,
  NDescriptions,
  NDescriptionsItem,
  NInput,
  NModal,
  NPopconfirm,
  NSpace,
  NTabs,
  NTabPane,
  NTag,
} from 'naive-ui'
import type { DataTableColumns } from 'naive-ui'
import { DetailDrawer, PageContainer, ProTable, type SearchSchema } from '@/core/components'
import { hasPermission } from '@/core/auth'
import { discrete } from '@/core/theme/discrete'
import { archiveApi, type ArchivePreviewData, type ArchiveRecordItem } from '@/api/archive-audit'
import FlowTimeline from '@/views/workflow/definitions/components/FlowTimeline.vue'

defineOptions({ name: 'ArchiveRecords' })

const tableRef = ref<InstanceType<typeof ProTable> | null>(null)
const detailShow = ref(false)
const detail = ref<ArchiveRecordItem | null>(null)
const detailTab = ref('overview')

const previewLoading = ref(false)
const previewData = ref<ArchivePreviewData | null>(null)

const sensitiveModalShow = ref(false)
const sensitiveReason = ref('')
const loadingSensitive = ref(false)

const searchSchemas: SearchSchema[] = [
  { key: 'keyword', label: '工单/标题', type: 'input', placeholder: '工单号/标题/申请人' },
  { key: 'sqlKeyword', label: 'SQL/表名检索', type: 'input', placeholder: '按历史 SQL 关键词或表名检索' },
  {
    key: 'releaseStatus',
    label: '文件状态',
    type: 'select',
    options: [
      { label: '已开放下载', value: 'RELEASED' },
      { label: '待安全复核', value: 'PENDING_REVIEW' },
      { label: '物理文件已过期', value: 'EXPIRED' },
    ],
  },
  {
    key: 'hasExempt',
    label: '敏感豁免',
    type: 'select',
    options: [
      { label: '仅看含敏感豁免', value: true },
      { label: '无敏感豁免', value: false },
    ],
  },
]

const snapshotCols = computed<DataTableColumns<Record<string, unknown>>>(() =>
  (previewData.value?.columns || []).map((c) => ({
    title: c.name,
    key: c.name,
    minWidth: 120,
    ellipsis: { tooltip: true },
  })),
)

async function openDetail(row: ArchiveRecordItem) {
  detailTab.value = 'overview'
  previewData.value = null
  detail.value = await archiveApi.detail(row.id)
  detailShow.value = true
}

async function loadPreviewSnapshot() {
  if (!detail.value) return
  previewLoading.value = true
  try {
    previewData.value = await archiveApi.preview(detail.value.id)
  } finally {
    previewLoading.value = false
  }
}

async function handleViewSensitivePlain() {
  if (!detail.value || sensitiveReason.value.trim().length < 5) {
    discrete.message.warning('请填写不少于 5 字的专项审计查看理由')
    return
  }
  loadingSensitive.value = true
  try {
    previewData.value = await archiveApi.previewSensitive(detail.value.id, sensitiveReason.value.trim())
    sensitiveModalShow.value = false
    sensitiveReason.value = ''
    discrete.message.success('已记录审计日志并临时解锁明文快照')
  } finally {
    loadingSensitive.value = false
  }
}

async function handleArchive(row: ArchiveRecordItem) {
  await archiveApi.manualArchive(row.id)
  discrete.message.success('归档成功')
  tableRef.value?.reload()
}

function handleTabSwitch(tab: string) {
  detailTab.value = tab
  if (tab === 'snapshot' && !previewData.value) {
    void loadPreviewSnapshot()
  }
}

const columns: DataTableColumns<ArchiveRecordItem> = [
  {
    title: '工单号',
    key: 'requestNo',
    width: 150,
    render: (row) =>
      h('span', { class: 'font-mono text-xs text-primary cursor-pointer hover:underline', onClick: () => openDetail(row) }, row.requestNo || `#${row.id}`),
  },
  { title: '工单标题', key: 'requestTitle', minWidth: 190, ellipsis: { tooltip: true } },
  { title: '数据源', key: 'datasourceName', width: 150, ellipsis: { tooltip: true } },
  {
    title: '格式/行数',
    key: 'finalRowCount',
    width: 120,
    render: (row) => h('span', { class: 'tabular-nums text-xs' }, `${row.fileFormat} · ${row.finalRowCount}行`),
  },
  {
    title: '文件状态',
    key: 'releaseStatus',
    width: 115,
    render: (row) =>
      h(
        NTag,
        {
          size: 'small',
          bordered: false,
          type: row.releaseStatus === 'RELEASED' ? 'success' : row.releaseStatus === 'PENDING_REVIEW' ? 'warning' : 'default',
        },
        () => (row.releaseStatus === 'RELEASED' ? '可下载' : row.releaseStatus === 'PENDING_REVIEW' ? '待复核' : '已过期清理'),
      ),
  },
  {
    title: '敏感豁免',
    key: 'hasExempt',
    width: 95,
    render: (row) =>
      row.hasExempt
        ? h(NTag, { size: 'small', type: 'warning', bordered: false }, () => '存在豁免')
        : h('span', { class: 'text-xs text-fg-muted' }, '正常'),
  },
  {
    title: '下载进度',
    key: 'downloadCount',
    width: 95,
    render: (row) => h('span', { class: 'tabular-nums text-xs' }, `${row.downloadCount}/${row.maxDownloads}`),
  },
  {
    title: '创建时间',
    key: 'createTime',
    width: 160,
    render: (row) => h('span', { class: 'tabular-nums text-xs text-fg-muted' }, row.createTime),
  },
  {
    title: '操作',
    key: 'actions',
    width: 200,
    fixed: 'right',
    render: (row) =>
      h(NSpace, { size: 4 }, () => [
        h(NButton, { size: 'tiny', type: 'primary', quaternary: true, onClick: () => openDetail(row) }, () => '详情/快照'),
        row.downloadable && hasPermission('archive:record:download')
          ? h(NButton, { size: 'tiny', type: 'success', quaternary: true, onClick: () => archiveApi.download(row.id) }, () => '下载')
          : null,
        row.requestStatus !== 'ARCHIVED' && hasPermission('export:task:archive')
          ? h(
              NPopconfirm,
              { onPositiveClick: () => handleArchive(row) },
              {
                trigger: () => h(NButton, { size: 'tiny', quaternary: true }, () => '归档'),
                default: () => '确认将关联工单手动标记为已归档吗？',
              },
            )
          : null,
      ]),
  },
]
</script>

<template>
  <PageContainer title="归档查询中心">
    <ProTable
      ref="tableRef"
      row-key="id"
      :columns="columns"
      :search-schemas="searchSchemas"
      :request="archiveApi.list"
    />

    <DetailDrawer
      v-model:show="detailShow"
      :title="detail ? `归档详情 · ${detail.requestNo || '#' + detail.id}` : '归档详情'"
      :width="780"
    >
      <div v-if="detail" class="space-y-4">
        <NAlert v-if="detail.hasExempt" type="warning" title="存在敏感漏脱敏豁免记录">
          <div class="text-xs">
            <div>豁免确认人：{{ detail.exemptOperatorName || '-' }} · 时间：{{ detail.exemptTime || '-' }}</div>
            <div class="mt-1">豁免理由：{{ detail.exemptReason }}</div>
          </div>
        </NAlert>

        <NTabs :value="detailTab" type="line" size="small" @update:value="handleTabSwitch">
          <NTabPane name="overview" tab="概览与审批轨迹">
            <div class="space-y-4 pt-2">
              <NDescriptions :column="2" label-placement="left" bordered size="small">
                <NDescriptionsItem label="工单标题" :span="2">{{ detail.requestTitle }}</NDescriptionsItem>
                <NDescriptionsItem label="申请人">{{ detail.applicantName }}（{{ detail.deptName }}）</NDescriptionsItem>
                <NDescriptionsItem label="导出执行人">{{ detail.operatorName }}</NDescriptionsItem>
                <NDescriptionsItem label="数据源">{{ detail.datasourceName }}</NDescriptionsItem>
                <NDescriptionsItem label="文件产物">{{ detail.fileFormat }} · {{ detail.finalRowCount }} 行</NDescriptionsItem>
                <NDescriptionsItem label="下载次数"><span class="tabular-nums">{{ detail.downloadCount }} / {{ detail.maxDownloads }}</span></NDescriptionsItem>
                <NDescriptionsItem label="有效期至"><span class="tabular-nums">{{ detail.expireTime || '-' }}</span></NDescriptionsItem>
                <NDescriptionsItem label="文件 SHA-256" :span="2">
                  <span class="font-mono text-xs break-all">{{ detail.fileSha256 || '-' }}</span>
                </NDescriptionsItem>
              </NDescriptions>
              <div v-if="detail.downloadable && hasPermission('archive:record:download')">
                <NButton size="small" type="primary" @click="archiveApi.download(detail.id)">
                  下载完整导出文件
                </NButton>
              </div>
              <FlowTimeline :timeline="detail.timeline" />
            </div>
          </NTabPane>

          <NTabPane name="sql" tab="原始 SQL 与加工步骤">
            <div class="space-y-3 pt-2 text-xs">
              <div>
                <div class="mb-1 font-semibold text-fg">锁定执行的原始只读 SQL</div>
                <pre class="max-h-60 overflow-auto rounded-lg border border-border bg-surface-subtle p-3 font-mono text-fg">{{ detail.sqlText }}</pre>
              </div>
              <div>
                <div class="mb-1 font-semibold text-fg">二次加工 Pipeline 步骤快照 (steps[])</div>
                <pre class="max-h-60 overflow-auto rounded-lg border border-border bg-surface-subtle p-3 font-mono text-fg">{{ detail.pipelineStepsJson || '[]' }}</pre>
              </div>
            </div>
          </NTabPane>

          <NTabPane name="snapshot" tab="前 100 行脱敏快照">
            <div class="space-y-3 pt-2">
              <NAlert v-if="previewData?.doubleMasked" type="info" :bordered="false">
                <div class="flex flex-wrap items-center justify-between gap-2 text-xs">
                  <span>该快照含敏感明文标记，常规查看已自动二次遮蔽保护。</span>
                  <NButton
                    v-if="hasPermission('archive:record:view_sensitive')"
                    size="tiny"
                    type="warning"
                    @click="sensitiveModalShow = true"
                  >
                    专项审计查看明文
                  </NButton>
                </div>
              </NAlert>
              <NDataTable
                size="small"
                :loading="previewLoading"
                :columns="snapshotCols"
                :data="previewData?.rows || []"
                :max-height="380"
                :scroll-x="Math.max(680, (previewData?.columns.length || 1) * 130)"
              />
            </div>
          </NTabPane>

          <NTabPane name="downloads" tab="下载审计日志">
            <div class="space-y-2 pt-2 text-xs">
              <div v-if="!detail.downloadLogs || detail.downloadLogs.length === 0" class="py-6 text-center text-fg-muted">
                暂无下载记录
              </div>
              <div
                v-for="dl in detail.downloadLogs || []"
                :key="dl.id"
                class="flex items-center justify-between rounded-lg border border-border bg-surface-subtle/40 p-2.5"
              >
                <div class="space-y-0.5">
                  <div class="flex items-center gap-2">
                    <span class="font-medium text-fg">{{ dl.downloaderName }}</span>
                    <NTag size="tiny" :type="dl.result === 'SUCCESS' ? 'success' : 'error'" :bordered="false">{{ dl.result }}</NTag>
                    <span class="font-mono text-fg-muted">{{ dl.clientIp }}</span>
                  </div>
                  <div v-if="dl.denyReason" class="text-rose-500">{{ dl.denyReason }}</div>
                </div>
                <span class="tabular-nums text-fg-muted">{{ dl.downloadTime }}</span>
              </div>
            </div>
          </NTabPane>
        </NTabs>
      </div>
    </DetailDrawer>

    <NModal v-model:show="sensitiveModalShow" preset="card" title="专项审计查看明文快照" class="max-w-md">
      <div class="space-y-3 text-xs">
        <div class="text-fg-muted">本次明文查看操作、操作人、IP 与 Trace ID 将永久写入平台全局安全审计日志。</div>
        <NInput v-model:value="sensitiveReason" type="textarea" :rows="3" placeholder="请输入查看理由（不少于 5 字）" />
        <div class="flex justify-end gap-2">
          <NButton size="small" @click="sensitiveModalShow = false">取消</NButton>
          <NButton size="small" type="warning" :loading="loadingSensitive" @click="handleViewSensitivePlain">确认并查看明文</NButton>
        </div>
      </div>
    </NModal>
  </PageContainer>
</template>
