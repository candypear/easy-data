<script setup lang="ts">
import { AppIcon } from '@/core/components'
import type { FlowNode } from '@/api/workflow'
import AddNodePopover from './AddNodePopover.vue'

defineOptions({ name: 'NodeWrap' })

defineProps<{
  node: FlowNode
  selectedId?: string
}>()

const emit = defineEmits<{
  select: [node: FlowNode]
  addChild: [parentNode: FlowNode, type: 'APPROVER' | 'CC' | 'ROUTE' | 'EXPORT']
  deleteNode: [nodeId: string]
  addBranch: [routeNode: FlowNode]
  deleteBranch: [routeNode: FlowNode, branchIdx: number]
  moveBranch: [routeNode: FlowNode, branchIdx: number, delta: -1 | 1]
}>()

const headerColors: Record<string, string> = {
  START: '#576A95',
  APPROVER: '#FF943E',
  CC: '#3296FA',
  EXPORT: '#10B981',
}

const headerIcons: Record<string, string> = {
  START: 'User',
  APPROVER: 'UserCheck',
  CC: 'Send',
  EXPORT: 'DatabaseZap',
}

function summarizeNode(n: FlowNode): string {
  const cfg = n.config || {}
  if (n.nodeType === 'START') {
    const scope = String(cfg.scopeType || 'ALL')
    return scope === 'ALL' ? '全院人员可发起' : `限定发起范围 (${scope})`
  }
  if (n.nodeType === 'APPROVER') {
    const map: Record<string, string> = {
      USERS: '指定成员审批',
      INITIATOR_SELECT: '发起人自选审批人',
      ROLE: '指定角色审批',
      DEPT: '指定科室审批',
      DEPT_LEADER: '本科室负责人审批',
      DIRECT_LEADER: '直属主管审批',
      DATASOURCE_OWNER: '数据源负责人审批',
    }
    const base = map[String(cfg.assigneeType || '')] || '请设置审批人'
    const modeMap: Record<string, string> = { OR: '或签', AND: '会签', SEQ: '依次' }
    return `${base} · ${modeMap[String(cfg.multiMode || 'OR')] || '或签'}`
  }
  if (n.nodeType === 'CC') {
    const ccType = String(cfg.ccType || 'USERS')
    return ccType === 'ROLE' ? '按角色抄送' : ccType === 'STARTER' ? '抄送发起人' : '指定人员抄送'
  }
  if (n.nodeType === 'EXPORT') {
    const dMap: Record<string, string> = {
      CLAIM_POOL: '导出任务认领池',
      ASSIGNED: '指定导出执行人',
      DATASOURCE_OWNER: '数据源负责人导出',
      INITIATOR_SELECT: '发起人自选导出人',
    }
    const timing = cfg.releaseTiming === 'ON_FLOW_END' ? '复核通过后放行' : '完成即开放下载'
    return `${dMap[String(cfg.dispatchMode || 'CLAIM_POOL')] || '认领池'} · ${timing}`
  }
  return '点击配置'
}

function summarizeCondition(branch: FlowNode): string {
  if (branch.isDefault) return '其他情况进入此默认分支'
  const rules = Array.isArray(branch.config?.rules)
    ? (branch.config.rules as Array<{ field: string; op: string; value?: unknown }>)
    : []
  if (rules.length === 0) return '请设置条件规则'
  return rules.map((r) => `${r.field} ${r.op} ${r.value ?? ''}`.trim()).join(branch.config?.logic === 'OR' ? ' 或 ' : ' 且 ')
}
</script>

<template>
  <div class="flex flex-col items-center">
    <!-- 情况 A：普通节点（START / APPROVER / CC / EXPORT） -->
    <template v-if="node.nodeType !== 'ROUTE'">
      <div
        class="group relative w-[220px] rounded-lg border bg-surface shadow-xs transition-all cursor-pointer"
        :class="selectedId === node.nodeId ? 'border-primary ring-2 ring-primary/25' : 'border-border hover:border-primary/60'"
        @click.stop="emit('select', node)"
      >
        <!-- 钉钉色条头部 -->
        <div
          class="flex items-center justify-between rounded-t-[7px] px-3 py-1.5 text-xs font-medium text-white"
          :style="{ backgroundColor: headerColors[node.nodeType] || '#576A95' }"
        >
          <span class="flex items-center gap-1.5 truncate">
            <AppIcon :name="headerIcons[node.nodeType] || 'Circle'" :size="13" />
            <span class="truncate">{{ node.nodeName }}</span>
          </span>
          <button
            v-if="node.nodeType !== 'START'"
            type="button"
            class="opacity-0 group-hover:opacity-100 rounded p-0.5 hover:bg-black/15 transition-opacity cursor-pointer"
            title="删除节点"
            @click.stop="emit('deleteNode', node.nodeId)"
          >
            <AppIcon name="X" :size="12" />
          </button>
        </div>

        <!-- 节点摘要主体 -->
        <div class="flex items-center justify-between gap-2 px-3 py-3 text-xs text-fg">
          <span class="line-clamp-2 leading-relaxed text-fg-muted">{{ summarizeNode(node) }}</span>
          <AppIcon name="ChevronRight" :size="14" class="shrink-0 text-fg-muted" />
        </div>
      </div>

      <!-- 下方 1px 连接线 + 蓝色圆形 + 按钮 -->
      <div class="flex flex-col items-center">
        <div class="h-4 w-px bg-border" />
        <AddNodePopover @add="(t) => emit('addChild', node, t)" />
        <div class="h-4 w-px bg-border" />
        <div class="text-[10px] leading-none text-fg-muted/70 -mt-1.5 mb-0.5 select-none">▾</div>
      </div>
    </template>

    <!-- 情况 B：条件路由节点（ROUTE） -->
    <template v-else>
      <div class="relative flex flex-col items-center pt-4">
        <!-- 顶部居中白底胶囊：添加条件 -->
        <button
          type="button"
          class="z-10 -mb-3 rounded-full border border-border bg-surface px-3.5 py-1 text-xs font-medium text-[#15BC83] shadow-xs hover:border-[#15BC83] transition-colors cursor-pointer"
          @click.stop="emit('addBranch', node)"
        >
          添加条件
        </button>

        <!-- 多条并排条件分支列 -->
        <div class="flex items-stretch justify-center pt-3">
          <div
            v-for="(branch, idx) in node.conditionNodes || []"
            :key="branch.nodeId"
            class="relative flex flex-col items-center px-6 pt-5"
          >
            <!-- 顶部横向汇流线（首尾列半截断） -->
            <div
              class="absolute top-0 h-px bg-border"
              :style="{
                left: idx === 0 ? '50%' : '0',
                right: idx === (node.conditionNodes?.length || 1) - 1 ? '50%' : '0',
              }"
            />
            <!-- 分支顶部垂直连线 -->
            <div class="absolute top-0 left-1/2 h-5 w-px -translate-x-1/2 bg-border" />

            <!-- 条件白底卡片 -->
            <div
              class="group relative w-[220px] rounded-lg border bg-surface p-3 shadow-xs transition-all cursor-pointer"
              :class="selectedId === branch.nodeId ? 'border-[#15BC83] ring-2 ring-[#15BC83]/20' : 'border-border hover:border-[#15BC83]/70'"
              @click.stop="emit('select', branch)"
            >
              <!-- 左右边缘悬停调序箭头（非默认分支） -->
              <button
                v-if="!branch.isDefault && idx > 0"
                type="button"
                class="absolute left-0.5 top-1/2 -translate-y-1/2 opacity-0 group-hover:opacity-100 rounded bg-surface-subtle px-1 py-1 text-fg-muted hover:text-primary cursor-pointer"
                title="左移提高优先级"
                @click.stop="emit('moveBranch', node, idx, -1)"
              >
                ‹
              </button>
              <button
                v-if="!branch.isDefault && idx < (node.conditionNodes?.length || 1) - 2"
                type="button"
                class="absolute right-0.5 top-1/2 -translate-y-1/2 opacity-0 group-hover:opacity-100 rounded bg-surface-subtle px-1 py-1 text-fg-muted hover:text-primary cursor-pointer"
                title="右移降低优先级"
                @click.stop="emit('moveBranch', node, idx, 1)"
              >
                ›
              </button>

              <div class="flex items-center justify-between gap-2 text-xs">
                <span class="font-medium text-[#15BC83] truncate">{{ branch.nodeName }}</span>
                <div class="flex items-center gap-1 shrink-0">
                  <span class="text-[11px] text-fg-muted tabular-nums">优先级{{ idx + 1 }}</span>
                  <button
                    v-if="!branch.isDefault"
                    type="button"
                    class="opacity-0 group-hover:opacity-100 text-fg-muted hover:text-rose-500 cursor-pointer"
                    title="删除分支"
                    @click.stop="emit('deleteBranch', node, idx)"
                  >
                    <AppIcon name="X" :size="12" />
                  </button>
                </div>
              </div>
              <div class="mt-2 line-clamp-2 text-xs text-fg-muted">
                {{ summarizeCondition(branch) }}
              </div>
            </div>

            <!-- 条件卡片下方 + 按钮 -->
            <div class="flex flex-col items-center">
              <div class="h-4 w-px bg-border" />
              <AddNodePopover @add="(t) => emit('addChild', branch, t)" />
              <div class="h-4 w-px bg-border" />
            </div>

            <!-- 递归渲染分支内子节点 -->
            <NodeWrap
              v-if="branch.childNode"
              :node="branch.childNode"
              :selected-id="selectedId"
              @select="(n) => emit('select', n)"
              @add-child="(p, t) => emit('addChild', p, t)"
              @delete-node="(id) => emit('deleteNode', id)"
              @add-branch="(r) => emit('addBranch', r)"
              @delete-branch="(r, i) => emit('deleteBranch', r, i)"
              @move-branch="(r, i, d) => emit('moveBranch', r, i, d)"
            />

            <!-- 分支底部拉长垂直填充线（对齐等高汇流） -->
            <div class="flex-1 min-h-4 w-px bg-border" />

            <!-- 底部横向汇流线（首尾列半截断） -->
            <div
              class="absolute bottom-0 h-px bg-border"
              :style="{
                left: idx === 0 ? '50%' : '0',
                right: idx === (node.conditionNodes?.length || 1) - 1 ? '50%' : '0',
              }"
            />
          </div>
        </div>

        <!-- 路由汇聚后主干连接线与 + 按钮 -->
        <div class="flex flex-col items-center">
          <div class="h-4 w-px bg-border" />
          <AddNodePopover @add="(t) => emit('addChild', node, t)" />
          <div class="h-4 w-px bg-border" />
          <div class="text-[10px] leading-none text-fg-muted/70 -mt-1.5 mb-0.5 select-none">▾</div>
        </div>
      </div>
    </template>

    <!-- 递归渲染后续主干 childNode -->
    <NodeWrap
      v-if="node.childNode"
      :node="node.childNode"
      :selected-id="selectedId"
      @select="(n) => emit('select', n)"
      @add-child="(p, t) => emit('addChild', p, t)"
      @delete-node="(id) => emit('deleteNode', id)"
      @add-branch="(r) => emit('addBranch', r)"
      @delete-branch="(r, i) => emit('deleteBranch', r, i)"
      @move-branch="(r, i, d) => emit('moveBranch', r, i, d)"
    />
  </div>
</template>
