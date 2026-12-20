<script setup lang="ts">
import { NTag } from 'naive-ui'
import { AppIcon } from '@/core/components'
import type { WfPreviewNode, WfTimeline } from '@/api/workflow'

defineProps<{
  timeline?: WfTimeline | null
  previewNodes?: WfPreviewNode[]
}>()

const actionLabels: Record<string, { text: string; type: 'default' | 'info' | 'success' | 'warning' | 'error' }> = {
  SUBMIT: { text: '发起申请', type: 'info' },
  RESUBMIT: { text: '修改重提', type: 'info' },
  APPROVE: { text: '审批通过', type: 'success' },
  REJECT: { text: '审批驳回', type: 'error' },
  RETURN: { text: '退回节点', type: 'warning' },
  TRANSFER: { text: '转交处理', type: 'info' },
  ADD_SIGN: { text: '加签', type: 'info' },
  CLAIM: { text: '认领导出', type: 'info' },
  RELEASE: { text: '释放任务', type: 'default' },
  COMPLETE_EXPORT: { text: '完成导出交付', type: 'success' },
  WITHDRAW: { text: '撤回申请', type: 'default' },
  SKIP: { text: '自动抄送', type: 'default' },
  AUTO_PASS: { text: '自动跳过', type: 'default' },
  FINISH: { text: '流程办结', type: 'success' },
}

const nodeTypeColors: Record<string, string> = {
  START: '#576A95',
  APPROVER: '#FF943E',
  CC: '#3296FA',
  EXPORT: '#10B981',
}
</script>

<template>
  <div class="space-y-4">
    <!-- 模式 A：提单路径预览 -->
    <div v-if="previewNodes && previewNodes.length > 0" class="relative pl-5 space-y-3">
      <div class="absolute left-2 top-2 bottom-2 w-px bg-border" />
      <div v-for="node in previewNodes" :key="node.nodeId" class="relative flex items-start gap-3">
        <span
          class="absolute -left-5 mt-1 h-3.5 w-3.5 rounded-full border-2 border-surface shrink-0"
          :style="{ backgroundColor: nodeTypeColors[node.nodeType] || '#3296FA' }"
        />
        <div class="flex-1 rounded-lg border border-border bg-surface-subtle/50 px-3 py-2 text-xs">
          <div class="flex items-center justify-between gap-2">
            <span class="font-medium text-fg">{{ node.nodeName }}</span>
            <NTag v-if="node.initiatorSelect" size="tiny" type="warning" :bordered="false">发起人自选</NTag>
            <NTag v-else-if="node.nodeType === 'EXPORT'" size="tiny" type="success" :bordered="false">
              {{ node.releaseTiming === 'ON_FLOW_END' ? '复核后开放下载' : '完成即开放下载' }}
            </NTag>
          </div>
          <div class="mt-1 text-fg-muted">{{ node.summary || '按节点规则自动分派' }}</div>
        </div>
      </div>
    </div>

    <!-- 模式 B：运行时完整多轮次轨迹 -->
    <div v-else-if="timeline" class="space-y-3">
      <div class="flex flex-wrap items-center justify-between gap-2 rounded-lg border border-border bg-surface-subtle/60 px-3 py-2 text-xs">
        <div class="flex items-center gap-2">
          <AppIcon name="GitBranch" :size="14" class="text-primary" />
          <span class="font-medium text-fg">{{ timeline.definitionName }}</span>
          <span v-if="timeline.versionNo" class="font-mono text-fg-muted">v{{ timeline.versionNo }}</span>
          <NTag size="tiny" type="info" :bordered="false">第 {{ timeline.roundNo }} 轮</NTag>
        </div>
        <span class="text-fg-muted">当前停留：{{ timeline.currentNodeName || timeline.status }}</span>
      </div>

      <div v-if="timeline.activeTasks && timeline.activeTasks.length > 0" class="rounded-lg border border-amber-500/30 bg-amber-500/5 px-3 py-2 text-xs">
        <div class="font-medium text-amber-600 dark:text-amber-400">当前待处理任务</div>
        <div v-for="t in timeline.activeTasks" :key="t.id" class="mt-1 flex items-center justify-between text-fg-muted">
          <span>{{ t.nodeName }} · {{ t.assigneeName || '导出认领池（待认领）' }}</span>
          <NTag size="tiny" type="warning" :bordered="false">{{ t.status }}</NTag>
        </div>
      </div>

      <div class="relative pl-5 space-y-3">
        <div class="absolute left-2 top-2 bottom-2 w-px bg-border" />
        <div v-for="item in timeline.logs" :key="item.id" class="relative">
          <span class="absolute -left-5 mt-1.5 h-3 w-3 rounded-full bg-primary border-2 border-surface" />
          <div class="rounded-lg border border-border bg-surface p-2.5 text-xs">
            <div class="flex flex-wrap items-center justify-between gap-2">
              <div class="flex items-center gap-1.5">
                <span class="font-medium text-fg">{{ item.nodeName || item.nodeId }}</span>
                <NTag size="tiny" :type="actionLabels[item.action]?.type || 'default'" :bordered="false">
                  {{ actionLabels[item.action]?.text || item.action }}
                </NTag>
                <span v-if="item.targetNodeName" class="text-amber-600 dark:text-amber-400">
                  → {{ item.targetNodeName }}
                </span>
              </div>
              <span class="text-fg-muted tabular-nums">{{ item.createTime }}</span>
            </div>
            <div class="mt-1 text-fg-muted">
              <span>操作人：{{ item.operatorName }}</span>
              <span class="ml-2">（第 {{ item.roundNo }} 轮）</span>
            </div>
            <div v-if="item.comment" class="mt-1 rounded bg-surface-subtle px-2 py-1 text-fg">
              {{ item.comment }}
            </div>
          </div>
        </div>
      </div>
    </div>

    <div v-else class="py-6 text-center text-xs text-fg-muted">暂无审批轨迹</div>
  </div>
</template>
