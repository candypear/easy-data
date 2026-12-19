<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { NButton, NDataTable, NInput, NSelect } from 'naive-ui'
import { menuApi } from '@/api/menu'
import type { MenuNode } from '@/core/auth'
import { discrete } from '@/core/theme/discrete'
import { AppIcon, PageContainer } from '@/core/components'
import { createMenuColumns } from './columns'
import MenuWorkspace from './components/MenuWorkspace.vue'
import EditModal from './components/EditModal.vue'

defineOptions({ name: 'SystemMenu' })

const viewMode = ref<'workspace' | 'table'>('workspace')
const menuTree = ref<MenuNode[]>([])
const selectedMenu = ref<MenuNode | null>(null)
const expandedRowKeys = ref<string[]>([])
const loading = ref(false)

const modalVisible = ref(false)
const editingRecord = ref<MenuNode | null>(null)
const modalParentId = ref<string | null>(null)

const filterForm = reactive({
  title: '',
  type: null as string | null,
  status: null as number | null,
})

function findFirstLeaf(nodes: MenuNode[]): MenuNode | null {
  for (const n of nodes) {
    if (n.type === 'menu') return n
    if (n.children?.length) {
      const f = findFirstLeaf(n.children)
      if (f) return f
    }
  }
  return nodes[0] || null
}

function findNodeById(nodes: MenuNode[], id: string): MenuNode | null {
  for (const n of nodes) {
    if (n.id === id) return n
    if (n.children?.length) {
      const f = findNodeById(n.children, id)
      if (f) return f
    }
  }
  return null
}

async function loadMenus() {
  loading.value = true
  try {
    const tree = await menuApi.tree()
    menuTree.value = tree
    expandedRowKeys.value = tree.filter((m) => m.children?.length).map((m) => m.id)
    if (selectedMenu.value) {
      selectedMenu.value = findNodeById(tree, selectedMenu.value.id) || findFirstLeaf(tree)
    } else {
      selectedMenu.value = findFirstLeaf(tree)
    }
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  void loadMenus()
})

const filteredTableTree = computed(() => {
  const titleKw = filterForm.title.trim().toLowerCase()
  const filterWalk = (nodes: MenuNode[]): MenuNode[] => {
    const out: MenuNode[] = []
    for (const node of nodes) {
      const children = node.children ? filterWalk(node.children) : []
      const matchTitle = !titleKw || node.title.toLowerCase().includes(titleKw)
      const matchType = !filterForm.type || node.type === filterForm.type
      const matchStatus = filterForm.status === null || node.status === filterForm.status
      if ((matchTitle && matchType && matchStatus) || children.length > 0) {
        out.push({
          ...node,
          children: children.length > 0 ? children : undefined,
        })
      }
    }
    return out
  }
  return filterWalk(menuTree.value)
})

function toggleExpandAll() {
  if (expandedRowKeys.value.length > 0) {
    expandedRowKeys.value = []
  } else {
    expandedRowKeys.value = menuTree.value.filter((m) => m.children?.length).map((m) => m.id)
  }
}

function openCreate(parentId: string | null = null) {
  editingRecord.value = null
  modalParentId.value = parentId
  modalVisible.value = true
}

function openEdit(row: MenuNode) {
  editingRecord.value = row
  modalParentId.value = row.parentId
  modalVisible.value = true
}

function openPermissionInWorkspace(row: MenuNode) {
  selectedMenu.value = row
  viewMode.value = 'workspace'
}

async function handleDelete(row: MenuNode) {
  await menuApi.remove(row.id)
  discrete.message.success('菜单删除成功')
  await loadMenus()
}

const tableColumns = createMenuColumns({
  onAddChild: (row) => openCreate(row.id),
  onEdit: openEdit,
  onPermission: openPermissionInWorkspace,
  onDelete: handleDelete,
})
</script>

<template>
  <PageContainer>
    <div class="rounded-xl border border-border bg-surface text-fg overflow-hidden flex flex-col flex-1">
      <!-- 视图 A：配置工作台 -->
      <template v-if="viewMode === 'workspace'">
        <div class="flex flex-wrap items-center justify-between gap-3 px-5 py-3.5 border-b border-divider">
          <span class="text-sm font-semibold text-fg">菜单管理</span>
          <div class="inline-flex rounded-lg border border-border bg-surface-subtle p-0.5 text-xs">
            <button
              type="button"
              class="inline-flex items-center gap-1.5 rounded-md px-3 py-1.5 font-medium transition-colors bg-primary-soft text-primary"
              @click="viewMode = 'workspace'"
            >
              <AppIcon name="LayoutPanelLeft" :size="14" />
              <span>配置工作台</span>
            </button>
            <button
              type="button"
              class="inline-flex items-center gap-1.5 rounded-md px-3 py-1.5 font-medium transition-colors text-fg-muted hover:text-fg"
              @click="viewMode = 'table'"
            >
              <AppIcon name="Table2" :size="14" />
              <span>树形表格</span>
            </button>
          </div>
        </div>

        <MenuWorkspace
          :menu-tree="menuTree"
          :selected-menu="selectedMenu"
          @select="selectedMenu = $event"
          @create-root="openCreate(null)"
          @create-child="openCreate($event)"
          @reload="loadMenus"
        />
      </template>

      <!-- 视图 B：树形表格（方案 A 一体单白卡） -->
      <template v-else>
        <!-- 筛选区 -->
        <div class="p-5">
          <div class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4 items-end">
            <div class="space-y-1.5">
              <label class="block text-xs font-medium text-fg-muted">菜单名称</label>
              <NInput v-model:value="filterForm.title" placeholder="请输入菜单名称" clearable />
            </div>
            <div class="space-y-1.5">
              <label class="block text-xs font-medium text-fg-muted">类型</label>
              <NSelect
                v-model:value="filterForm.type"
                placeholder="全部类型"
                clearable
                :options="[
                  { label: '目录', value: 'catalog' },
                  { label: '菜单', value: 'menu' },
                  { label: '外链', value: 'link' },
                ]"
              />
            </div>
            <div class="space-y-1.5">
              <label class="block text-xs font-medium text-fg-muted">状态</label>
              <NSelect
                v-model:value="filterForm.status"
                placeholder="全部状态"
                clearable
                :options="[
                  { label: '正常', value: 1 },
                  { label: '停用', value: 0 },
                ]"
              />
            </div>
            <div class="flex items-center gap-2 lg:justify-end">
              <NButton type="primary" secondary @click="loadMenus">查询</NButton>
              <NButton
                @click="
                  filterForm.title = '';
                  filterForm.type = null;
                  filterForm.status = null;
                "
              >
                重置
              </NButton>
            </div>
          </div>
        </div>

        <div class="border-t border-divider" />

        <!-- 工具栏 + 树形表格 -->
        <div class="p-5 flex-1 flex flex-col gap-4">
          <div class="flex flex-wrap items-center justify-between gap-3">
            <div class="flex flex-wrap items-center gap-2">
              <NButton v-permission="['system:menu:add']" type="primary" @click="openCreate(null)">
                + 新增菜单
              </NButton>
              <NButton @click="toggleExpandAll">全部展开 / 收起</NButton>
              <span class="inline-flex items-center gap-1 rounded-md border border-border bg-surface-subtle px-2.5 py-1 text-xs text-fg-muted">
                <AppIcon name="Info" :size="13" />
                支持行拖拽排序
              </span>
            </div>

            <div class="flex items-center gap-2">
              <div class="inline-flex rounded-lg border border-border bg-surface-subtle p-0.5 text-xs">
                <button
                  type="button"
                  class="inline-flex items-center gap-1.5 rounded-md px-3 py-1.5 font-medium transition-colors text-fg-muted hover:text-fg"
                  @click="viewMode = 'workspace'"
                >
                  <AppIcon name="LayoutPanelLeft" :size="14" />
                  <span>配置工作台</span>
                </button>
                <button
                  type="button"
                  class="inline-flex items-center gap-1.5 rounded-md px-3 py-1.5 font-medium transition-colors bg-primary-soft text-primary"
                  @click="viewMode = 'table'"
                >
                  <AppIcon name="Table2" :size="14" />
                  <span>树形表格</span>
                </button>
              </div>
              <button
                type="button"
                class="inline-flex h-8 w-8 items-center justify-center rounded-lg border border-border text-fg-muted hover:bg-hover hover:text-fg"
                title="刷新"
                @click="loadMenus"
              >
                <AppIcon name="RotateCw" :size="15" />
              </button>
            </div>
          </div>

          <NDataTable
            v-model:expanded-row-keys="expandedRowKeys"
            :columns="tableColumns as any"
            :data="filteredTableTree"
            :loading="loading"
            :row-key="(row: MenuNode) => row.id"
            :scroll-x="1020"
          />
        </div>
      </template>
    </div>

    <EditModal
      v-model:show="modalVisible"
      :record="editingRecord"
      :parent-id="modalParentId"
      :menu-tree="menuTree"
      @saved="loadMenus"
    />
  </PageContainer>
</template>
