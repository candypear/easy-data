<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { NButton, NDataTable, NInput, NSelect } from 'naive-ui'
import { deptApi } from '@/api/dept'
import { discrete } from '@/core/theme/discrete'
import { AppIcon, PageContainer } from '@/core/components'
import { OrgChartCanvas, type OrgTreeNode } from '@/core/extensions/org-chart'
import { createDeptColumns } from './columns'
import EditDrawer from './components/EditDrawer.vue'
import DetailDrawer from './components/DetailDrawer.vue'
import ImportModal from './components/ImportModal.vue'
import type { DeptItem } from './types'

defineOptions({ name: 'SystemDept' })

const route = useRoute()
const router = useRouter()

const viewMode = ref<'table' | 'canvas'>('canvas')
const depts = ref<DeptItem[]>([])
const loading = ref(false)
const expandedRowKeys = ref<string[]>([])
const canvasRef = ref<{ exportPng: () => Promise<void> } | null>(null)
const expandAllSignal = ref(0)
const collapseAllSignal = ref(0)

const editVisible = ref(false)
const detailVisible = ref(false)
const importVisible = ref(false)
const exporting = ref(false)
const editingRecord = ref<DeptItem | null>(null)
const parentIdForCreate = ref<string | null>(null)
const rootDeptId = computed(() => depts.value.find((d) => !d.parentId)?.id ?? null)

const filterForm = reactive({
  name: String(route.query.keyword || ''),
  status: null as number | null,
  leaderName: '',
})

async function loadDepts() {
  loading.value = true
  try {
    const raw = await deptApi.listAll()
    depts.value = raw.map((d) => ({
      ...d,
      id: String(d.id),
      parentId: d.parentId == null || d.parentId === '' ? null : String(d.parentId),
      leaderName: d.leaderName ?? '',
    }))
    expandedRowKeys.value = depts.value.map((d) => d.id)
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  void loadDepts()
})

const deptTree = computed<DeptItem[]>(() => {
  const map = new Map<string, DeptItem>()
  const roots: DeptItem[] = []
  for (const d of depts.value) {
    map.set(d.id, { ...d, children: [] })
  }
  for (const d of depts.value) {
    const node = map.get(d.id)!
    if (d.parentId && map.has(d.parentId)) {
      map.get(d.parentId)!.children!.push(node)
    } else {
      roots.push(node)
    }
  }
  const clean = (nodes: DeptItem[]): DeptItem[] =>
    nodes.map((n) => ({
      ...n,
      children: n.children?.length ? clean(n.children) : undefined,
    }))
  return clean(roots)
})

const filteredTree = computed<DeptItem[]>(() => {
  const nameKw = filterForm.name.trim().toLowerCase()
  const leaderKw = filterForm.leaderName.trim().toLowerCase()
  const walk = (nodes: DeptItem[]): DeptItem[] => {
    const out: DeptItem[] = []
    for (const n of nodes) {
      const children = n.children ? walk(n.children) : []
      const matchName = !nameKw || n.name.toLowerCase().includes(nameKw)
      const matchLeader = !leaderKw || (n.leaderName || '').toLowerCase().includes(leaderKw)
      const matchStatus = filterForm.status === null || n.status === filterForm.status
      if ((matchName && matchLeader && matchStatus) || children.length > 0) {
        out.push({ ...n, children: children.length ? children : undefined })
      }
    }
    return out
  }
  return walk(deptTree.value)
})

function findDeptById(id: string): DeptItem | null {
  return depts.value.find((d) => d.id === id) || null
}

function openCreate(parentId: string | null = rootDeptId.value) {
  editingRecord.value = null
  parentIdForCreate.value = parentId ?? rootDeptId.value
  editVisible.value = true
}

function openEdit(row: DeptItem) {
  editingRecord.value = row
  parentIdForCreate.value = row.parentId
  editVisible.value = true
}

function openDetail(row: DeptItem) {
  editingRecord.value = row
  detailVisible.value = true
}

async function handleDelete(row: DeptItem) {
  await deptApi.remove(row.id)
  discrete.message.success('科室删除成功')
  await loadDepts()
}

function navigateToUsers(deptId: string) {
  void router.push({ path: '/system/user', query: { deptId } })
}

async function handleExportExcel() {
  exporting.value = true
  try {
    await deptApi.exportExcel({
      name: filterForm.name.trim() || undefined,
      leaderName: filterForm.leaderName.trim() || undefined,
      status: filterForm.status,
      includeAncestors: true,
      filename: '组织架构科室',
    })
    discrete.message.success('科室 Excel 已导出')
  } finally {
    exporting.value = false
  }
}

function toggleExpandAll() {
  if (viewMode.value === 'canvas') {
    if (expandAllSignal.value <= collapseAllSignal.value) {
      expandAllSignal.value += 1
    } else {
      collapseAllSignal.value += 1
    }
    return
  }
  expandedRowKeys.value =
    expandedRowKeys.value.length > 0 ? [] : depts.value.map((d) => d.id)
}

const columns = createDeptColumns({
  onAddChild: (row) => openCreate(row.id),
  onEdit: openEdit,
  onDetail: openDetail,
  onDelete: handleDelete,
  onMemberClick: (row) => navigateToUsers(row.id),
})

function onCanvasAddChild(node: OrgTreeNode) {
  openCreate(node.id)
}

function onCanvasEdit(node: OrgTreeNode) {
  const found = findDeptById(node.id)
  if (found) openEdit(found)
}

function onCanvasDetail(node: OrgTreeNode) {
  const found = findDeptById(node.id)
  if (found) openDetail(found)
}
</script>

<template>
  <PageContainer>
    <div class="rounded-xl border border-border bg-surface text-fg flex flex-col flex-1">
      <!-- 筛选区 -->
      <div class="p-5">
        <div class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4 items-end">
          <div class="space-y-1.5">
            <label class="block text-xs font-medium text-fg-muted">科室名称</label>
            <NInput v-model:value="filterForm.name" placeholder="请输入科室名称" clearable />
          </div>
          <div class="space-y-1.5">
            <label class="block text-xs font-medium text-fg-muted">状态</label>
            <NSelect
              v-model:value="filterForm.status"
              placeholder="全部状态"
              clearable
              :options="[
                { label: '启用', value: 1 },
                { label: '停用', value: 0 },
              ]"
            />
          </div>
          <div class="space-y-1.5">
            <label class="block text-xs font-medium text-fg-muted">负责人</label>
            <NInput v-model:value="filterForm.leaderName" placeholder="请输入负责人" clearable />
          </div>
          <div class="flex items-center gap-2 lg:justify-end">
            <NButton type="primary" secondary @click="loadDepts">查询</NButton>
            <NButton
              @click="
                filterForm.name = '';
                filterForm.status = null;
                filterForm.leaderName = '';
              "
            >
              重置
            </NButton>
          </div>
        </div>
      </div>

      <div class="border-t border-divider" />

      <!-- 工具栏与视图切换 -->
      <div class="p-5 flex-1 flex flex-col gap-4">
        <div class="flex flex-wrap items-center justify-between gap-3">
          <div class="flex flex-wrap items-center gap-2">
            <NButton v-permission="['system:dept:add']" type="primary" @click="openCreate(rootDeptId)">
              + 新增科室
            </NButton>
            <NButton v-permission="['system:dept:import']" @click="importVisible = true">
              <template #icon><AppIcon name="Upload" :size="15" /></template>
              导入
            </NButton>
            <NButton
              v-permission="['system:dept:export']"
              :loading="exporting"
              @click="handleExportExcel"
            >
              <template #icon><AppIcon name="Download" :size="15" /></template>
              导出 Excel
            </NButton>
            <NButton @click="toggleExpandAll">全部展开 / 收起</NButton>
          </div>

          <div class="flex flex-wrap items-center gap-2">
            <div class="inline-flex rounded-lg border border-border bg-surface-subtle p-0.5 text-xs">
              <button
                type="button"
                class="inline-flex items-center gap-1.5 rounded-md px-3 py-1.5 font-medium transition-colors"
                :class="viewMode === 'table' ? 'bg-primary-soft text-primary' : 'text-fg-muted hover:text-fg'"
                @click="viewMode = 'table'"
              >
                <AppIcon name="Table2" :size="14" />
                <span>表格视图</span>
              </button>
              <button
                type="button"
                class="inline-flex items-center gap-1.5 rounded-md px-3 py-1.5 font-medium transition-colors"
                :class="viewMode === 'canvas' ? 'bg-primary-soft text-primary' : 'text-fg-muted hover:text-fg'"
                @click="viewMode = 'canvas'"
              >
                <AppIcon name="Network" :size="14" />
                <span>架构画布</span>
              </button>
            </div>

            <NButton v-if="viewMode === 'canvas'" @click="canvasRef?.exportPng()">
              <template #icon><AppIcon name="Download" :size="15" /></template>
              导出 PNG
            </NButton>
            <button
              type="button"
              class="inline-flex h-8 w-8 items-center justify-center rounded-lg border border-border text-fg-muted hover:bg-hover hover:text-fg"
              title="刷新"
              @click="loadDepts"
            >
              <AppIcon name="RotateCw" :size="15" />
            </button>
          </div>
        </div>

        <!-- 表格视图 -->
        <NDataTable
          v-if="viewMode === 'table'"
          v-model:expanded-row-keys="expandedRowKeys"
          :columns="columns as any"
          :data="filteredTree"
          :loading="loading"
          :row-key="(row: DeptItem) => row.id"
          :scroll-x="960"
        />

        <!-- 架构画布视图（按需懒加载 @xyflow/vue + dagre） -->
        <OrgChartCanvas
          v-else
          ref="canvasRef"
          :tree-data="deptTree"
          :search-keyword="filterForm.name || filterForm.leaderName"
          :expand-all-signal="expandAllSignal"
          :collapse-all-signal="collapseAllSignal"
          @add-child="onCanvasAddChild"
          @edit="onCanvasEdit"
          @detail="onCanvasDetail"
          @member-click="(node) => navigateToUsers(node.id)"
        />
      </div>
    </div>

    <EditDrawer
      v-model:show="editVisible"
      :record="editingRecord"
      :parent-id="parentIdForCreate"
      :all-depts="depts"
      @saved="loadDepts"
    />

    <DetailDrawer
      v-model:show="detailVisible"
      :record="editingRecord"
      @edit="
        (rec) => {
          detailVisible = false
          openEdit(rec)
        }
      "
    />

    <ImportModal
      v-model:show="importVisible"
      @imported="loadDepts"
    />
  </PageContainer>
</template>
