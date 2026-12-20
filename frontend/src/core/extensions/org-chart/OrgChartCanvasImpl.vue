<script setup lang="ts">
import { computed, nextTick, ref, watch } from 'vue'
import {
  Background,
  Handle,
  MiniMap,
  Position,
  VueFlow,
  setupVueFlow,
  type Edge,
  type Node,
} from '@xyflow/vue'
import '@xyflow/vue/dist/style.css'
import dagre from '@dagrejs/dagre'
import { toPng } from 'html-to-image'
import { NButton } from 'naive-ui'
import { useThemeStore } from '@/core/theme'
import { discrete } from '@/core/theme/discrete'
import AppIcon from '@/core/components/AppIcon.vue'

export interface OrgTreeNode {
  id: string
  name: string
  leaderName?: string | null
  leaderAvatar?: string
  memberCount: number
  status: number
  children?: OrgTreeNode[]
}

const props = withDefaults(
  defineProps<{
    treeData: OrgTreeNode[]
    direction?: 'TB' | 'LR'
    searchKeyword?: string
    expandAllSignal?: number
    collapseAllSignal?: number
  }>(),
  {
    direction: 'TB',
    searchKeyword: '',
    expandAllSignal: 0,
    collapseAllSignal: 0,
  },
)

const emit = defineEmits<{
  (e: 'add-child', node: OrgTreeNode): void
  (e: 'edit', node: OrgTreeNode): void
  (e: 'detail', node: OrgTreeNode): void
  (e: 'member-click', node: OrgTreeNode): void
  (e: 'update:direction', dir: 'TB' | 'LR'): void
}>()

const themeStore = useThemeStore()
const { fitView, zoomIn, zoomOut, setCenter, viewport } = setupVueFlow()

const canvasRef = ref<HTMLElement | null>(null)
const currentDirection = ref<'TB' | 'LR'>(props.direction)
const collapsedIds = ref<Set<string>>(new Set())
const selectedId = ref<string | null>(null)
const hoveredId = ref<string | null>(null)

watch(
  () => props.direction,
  (val) => {
    currentDirection.value = val
  },
)

watch(
  () => props.expandAllSignal,
  () => {
    collapsedIds.value = new Set()
  },
)

watch(
  () => props.collapseAllSignal,
  () => {
    const next = new Set<string>()
    for (const root of props.treeData) {
      for (const child of root.children || []) {
        if (child.children?.length) next.add(child.id)
      }
    }
    collapsedIds.value = next
  },
)

function countDescendants(node: OrgTreeNode): number {
  if (!node.children?.length) return 0
  return node.children.reduce((sum, c) => sum + 1 + countDescendants(c), 0)
}

interface BuiltGraph {
  nodes: Node[]
  edges: Edge[]
}

const graphData = computed<BuiltGraph>(() => {
  const g = new dagre.graphlib.Graph()
  g.setDefaultEdgeLabel(() => ({}))
  const isHorizontal = currentDirection.value === 'LR'
  g.setGraph({
    rankdir: currentDirection.value,
    nodesep: isHorizontal ? 32 : 44,
    ranksep: isHorizontal ? 76 : 70,
  })

  const rawNodes: Array<{
    node: OrgTreeNode
    depth: number
    hasChildren: boolean
    collapsed: boolean
    hiddenCount: number
  }> = []
  const rawEdges: Array<{ id: string; source: string; target: string }> = []

  function walk(item: OrgTreeNode, parentId: string | null, depth: number) {
    const hasChildren = Boolean(item.children?.length)
    const collapsed = collapsedIds.value.has(item.id)
    const hiddenCount = collapsed ? countDescendants(item) : 0

    rawNodes.push({
      node: item,
      depth,
      hasChildren,
      collapsed,
      hiddenCount,
    })

    if (parentId) {
      rawEdges.push({
        id: `e-${parentId}-${item.id}`,
        source: parentId,
        target: item.id,
      })
    }

    if (hasChildren && !collapsed && item.children) {
      for (const child of item.children) {
        walk(child, item.id, depth + 1)
      }
    }
  }

  for (const root of props.treeData) {
    walk(root, null, 0)
  }

  if (rawNodes.length === 0) {
    return { nodes: [], edges: [] }
  }

  const nodeW = 224
  const nodeH = 92

  for (const item of rawNodes) {
    g.setNode(String(item.node.id), { width: nodeW, height: nodeH })
  }
  for (const edge of rawEdges) {
    g.setEdge(String(edge.source), String(edge.target))
  }

  dagre.layout(g)

  const kw = props.searchKeyword.trim().toLowerCase()
  const edgeStroke = themeStore.isDark ? '#475569' : '#CBD5E1'

  const nodes: Node[] = rawNodes.map((item) => {
    const nodeId = String(item.node.id)
    const pos = g.node(nodeId)
    const leaderText = item.node.leaderName ?? ''
    const isMatched = Boolean(
      kw && (item.node.name.toLowerCase().includes(kw) || leaderText.toLowerCase().includes(kw)),
    )
    return {
      id: nodeId,
      type: 'dept',
      position: {
        x: (pos?.x ?? 0) - nodeW / 2,
        y: (pos?.y ?? 0) - nodeH / 2,
      },
      data: {
        ...item,
        node: { ...item.node, id: nodeId },
        isMatched,
      },
    }
  })

  const edges: Edge[] = rawEdges.map((e) => ({
    ...e,
    source: String(e.source),
    target: String(e.target),
    type: 'smoothstep',
    style: { stroke: edgeStroke, strokeWidth: 1.5 },
  }))

  return { nodes, edges }
})

watch(
  () => props.treeData,
  (val) => {
    if (val.length > 0) {
      void nextTick(() => {
        setTimeout(() => void fitView({ padding: 0.2 }), 50)
      })
    }
  },
  { immediate: true },
)

watch(
  () => props.searchKeyword,
  (kw) => {
    const q = kw.trim().toLowerCase()
    if (!q) return
    const target = graphData.value.nodes.find((n) => n.data?.isMatched)
    if (target) {
      selectedId.value = target.id
      void setCenter(target.position.x + 112, target.position.y + 46, {
        zoom: 1.05,
        duration: 350,
      })
    }
  },
)

function toggleCollapse(id: string) {
  const next = new Set(collapsedIds.value)
  if (next.has(id)) next.delete(id)
  else next.add(id)
  collapsedIds.value = next
}

function toggleDirection() {
  currentDirection.value = currentDirection.value === 'TB' ? 'LR' : 'TB'
  emit('update:direction', currentDirection.value)
  setTimeout(() => void fitView({ padding: 0.2 }), 60)
}

async function exportPng() {
  if (!canvasRef.value) return
  try {
    const dataUrl = await toPng(canvasRef.value, {
      backgroundColor: themeStore.isDark ? '#161F30' : '#F8FAFC',
      pixelRatio: 2,
    })
    const a = document.createElement('a')
    a.href = dataUrl
    a.download = `组织架构图_${new Date().toISOString().slice(0, 10)}.png`
    a.click()
    discrete.message.success('组织架构高清 PNG 已导出')
  } catch {
    discrete.message.error('导出图片失败')
  }
}

defineExpose({
  exportPng,
  fitView: () => fitView({ padding: 0.2 }),
})

const zoomPercent = computed(() => Math.round((viewport.value.zoom || 1) * 100))
</script>

<template>
  <div
    ref="canvasRef"
    class="org-flow-canvas relative h-[calc(100vh-300px)] min-h-[560px] w-full rounded-xl border border-border bg-surface-subtle overflow-hidden"
  >
    <div class="absolute inset-0">
      <VueFlow
        :nodes="graphData.nodes"
        :edges="graphData.edges"
        :fit-view="true"
        :fit-view-options="{ padding: 0.24 }"
        :force-color-mode="themeStore.isDark ? 'dark' : 'light'"
        :min-zoom="0.3"
        :max-zoom="1.8"
        @pane-click="selectedId = null"
      >
        <Background
          :gap="20"
          :size="1.2"
          :color="themeStore.isDark ? '#334155' : '#CBD5E1'"
          bg-color="var(--app-surface-subtle)"
        />

        <template #node-dept="{ data }">
          <div
            class="relative w-[224px] select-none"
            @mouseenter="hoveredId = data.node.id"
            @mouseleave="hoveredId = null"
            @click.stop="selectedId = data.node.id"
          >
            <!-- 悬浮快捷操作条 -->
            <div
              v-if="hoveredId === data.node.id || selectedId === data.node.id"
              class="absolute -top-10 left-1/2 -translate-x-1/2 z-20 flex items-center gap-1 rounded-lg border border-border bg-surface px-2 py-1 shadow-lg whitespace-nowrap text-xs"
            >
              <button
                type="button"
                class="inline-flex items-center gap-1 rounded px-1.5 py-0.5 text-fg hover:bg-hover hover:text-primary"
                @click.stop="emit('add-child', data.node)"
              >
                <AppIcon name="Plus" :size="12" />
                <span>下级</span>
              </button>
              <span class="h-3 w-px bg-divider" />
              <button
                type="button"
                class="inline-flex items-center gap-1 rounded px-1.5 py-0.5 text-fg hover:bg-hover hover:text-primary"
                @click.stop="emit('edit', data.node)"
              >
                <AppIcon name="Pencil" :size="12" />
                <span>编辑</span>
              </button>
              <span class="h-3 w-px bg-divider" />
              <button
                type="button"
                class="inline-flex items-center gap-1 rounded px-1.5 py-0.5 text-fg hover:bg-hover hover:text-primary"
                @click.stop="emit('detail', data.node)"
              >
                <AppIcon name="FileText" :size="12" />
                <span>详情</span>
              </button>
            </div>

            <!-- 折叠时的底部堆叠层 -->
            <div
              v-if="data.collapsed"
              class="pointer-events-none absolute inset-x-2 -bottom-2 h-4 rounded-xl border border-border bg-surface shadow-sm"
            />

            <Handle
              type="target"
              :position="currentDirection === 'LR' ? Position.Left : Position.Top"
              class="!opacity-0"
            />

            <!-- 节点主卡片 -->
            <div
              class="relative rounded-xl border bg-surface p-3 shadow-sm transition-all"
              :class="[
                selectedId === data.node.id || data.isMatched
                  ? 'border-primary ring-2 ring-primary/20'
                  : 'border-border hover:border-primary/40',
              ]"
            >
              <!-- 顶部色条 -->
              <div
                class="absolute inset-x-0 top-0 h-1 rounded-t-xl"
                :class="
                  data.depth === 0
                    ? 'bg-primary'
                    : data.collapsed
                      ? 'bg-emerald-500'
                      : 'bg-indigo-500'
                "
              />

              <div class="flex items-center justify-between gap-2 pt-0.5">
                <span class="truncate text-sm font-semibold text-fg">{{ data.node.name }}</span>
                <span
                  v-if="data.depth === 0"
                  class="inline-flex items-center gap-1 rounded-full bg-emerald-500/10 px-2 py-0.5 text-[10px] font-medium text-emerald-600 dark:text-emerald-400 shrink-0"
                >
                  <span class="h-1.5 w-1.5 rounded-full bg-emerald-500" />
                  正常
                </span>
              </div>

              <div class="mt-2.5 flex items-center justify-between gap-2 text-xs">
                <div class="flex items-center gap-1.5 min-w-0 text-fg-muted">
                  <div
                    class="flex h-5 w-5 shrink-0 items-center justify-center rounded-full text-[10px] font-semibold"
                    :class="data.node.leaderName ? 'bg-primary-soft text-primary' : 'bg-hover text-fg-muted'"
                  >
                    {{ (data.node.leaderName || '').slice(0, 1) || '—' }}
                  </div>
                  <span class="truncate">{{ data.node.leaderName || '待指定' }}</span>
                </div>

                <button
                  type="button"
                  class="tabular-nums shrink-0 rounded-full bg-primary-soft px-2 py-0.5 text-[11px] font-medium text-primary hover:underline cursor-pointer"
                  title="点击查看该科室成员"
                  @click.stop="emit('member-click', data.node)"
                >
                  {{ data.node.memberCount }} 人
                </button>
              </div>
            </div>

            <!-- 折叠 / 展开按钮（含 +N 计数） -->
            <button
              v-if="data.hasChildren"
              type="button"
              class="tabular-nums absolute -bottom-3 left-1/2 -translate-x-1/2 z-10 inline-flex h-5 min-w-5 items-center justify-center rounded-full border border-border bg-surface px-1.5 text-[10px] font-semibold text-fg-muted shadow-sm hover:border-primary hover:text-primary cursor-pointer"
              :title="data.collapsed ? '展开下级' : '折叠下级'"
              @click.stop="toggleCollapse(data.node.id)"
            >
              {{ data.collapsed ? `+${data.hiddenCount}` : '−' }}
            </button>

            <Handle
              type="source"
              :position="currentDirection === 'LR' ? Position.Right : Position.Bottom"
              class="!opacity-0"
            />
          </div>
        </template>

        <MiniMap
          class="!rounded-xl !border !border-border !shadow-sm overflow-hidden"
          :width="156"
          :height="96"
          bg-color="var(--app-surface)"
          :mask-color="themeStore.isDark ? 'rgba(11, 15, 25, 0.65)' : 'rgba(241, 245, 249, 0.68)'"
          mask-stroke-color="var(--app-border)"
          :node-color="themeStore.isDark ? '#334155' : '#CBD5E1'"
          :node-stroke-color="themeStore.primaryColor"
          pannable
          zoomable
        />
      </VueFlow>
    </div>

    <!-- 左下角画布控制条 -->
    <div class="absolute bottom-4 left-4 z-10 flex items-center gap-1.5 rounded-xl border border-border bg-surface/95 px-2.5 py-1.5 shadow-sm backdrop-blur text-xs">
      <button
        type="button"
        class="rounded p-1 text-fg-muted hover:bg-hover hover:text-fg"
        title="缩小"
        @click="zoomOut()"
      >
        <AppIcon name="Minus" :size="14" />
      </button>
      <span class="w-10 text-center font-medium text-fg tabular-nums">{{ zoomPercent }}%</span>
      <button
        type="button"
        class="rounded p-1 text-fg-muted hover:bg-hover hover:text-fg"
        title="放大"
        @click="zoomIn()"
      >
        <AppIcon name="Plus" :size="14" />
      </button>
      <div class="mx-1 h-4 w-px bg-divider" />
      <NButton size="tiny" quaternary @click="toggleDirection">
        <template #icon><AppIcon name="ArrowLeftRight" :size="13" /></template>
        {{ currentDirection === 'TB' ? '纵向/横向' : '横向/纵向' }}
      </NButton>
      <NButton size="tiny" quaternary @click="fitView({ padding: 0.2 })">
        <template #icon><AppIcon name="Scan" :size="13" /></template>
        适配
      </NButton>
    </div>
  </div>
</template>

<style scoped>
.org-flow-canvas :deep(.vue-flow) {
  --xy-background-color: var(--app-surface-subtle);
  --xy-background-pattern-dots-color: var(--app-border);
  --xy-edge-stroke: var(--app-border);
  --xy-minimap-background-color: var(--app-surface);
  --xy-minimap-node-background-color: var(--app-hover);
  --xy-attribution-background-color: transparent;
  background-color: var(--app-surface-subtle);
}

.org-flow-canvas :deep(.vue-flow__attribution) {
  color: var(--app-fg-muted);
  opacity: 0.6;
}
</style>
