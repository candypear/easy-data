<script setup lang="ts">
import { computed, reactive, ref, watch } from 'vue'
import { NButton, NForm, NFormItem, NInput, NInputNumber, NPopconfirm, NSwitch } from 'naive-ui'
import { menuApi } from '@/api/menu'
import { hasPermission, type MenuNode } from '@/core/auth'
import { discrete } from '@/core/theme/discrete'
import { AppIcon, FormModal, IconPicker } from '@/core/components'
import type { MenuButtonPermission, MenuFormPayload } from '../types'

const props = defineProps<{
  menuTree: MenuNode[]
  selectedMenu: MenuNode | null
}>()

const emit = defineEmits<{
  (e: 'select', node: MenuNode): void
  (e: 'create-root'): void
  (e: 'create-child', parentId: string): void
  (e: 'reload'): void
}>()

const treeSearch = ref('')
const saving = ref(false)
const permModalVisible = ref(false)
const editingPerm = ref<MenuButtonPermission | null>(null)
const permForm = reactive({ name: '', code: '', status: 1 })
const draggingId = ref<string | null>(null)

const form = reactive<MenuFormPayload>({
  parentId: null,
  type: 'menu',
  title: '',
  icon: 'User',
  path: '',
  component: '',
  sort: 1,
  visible: true,
  keepAlive: true,
  status: 1,
  permissions: [],
})

watch(
  () => props.selectedMenu,
  (node) => {
    if (!node) return
    Object.assign(form, {
      id: node.id,
      parentId: node.parentId,
      type: node.type,
      title: node.title,
      icon: node.icon || 'Circle',
      path: node.path,
      component: node.component || '',
      sort: node.sort,
      visible: node.visible,
      keepAlive: node.keepAlive,
      status: node.status,
      permissions: JSON.parse(JSON.stringify(node.permissions || [])),
    })
  },
  { immediate: true },
)

const filteredTree = computed(() => {
  const kw = treeSearch.value.trim().toLowerCase()
  if (!kw) return props.menuTree
  const filterNodes = (nodes: MenuNode[]): MenuNode[] => {
    const res: MenuNode[] = []
    for (const n of nodes) {
      const children = n.children ? filterNodes(n.children) : []
      if (n.title.toLowerCase().includes(kw) || children.length > 0) {
        res.push({ ...n, children })
      }
    }
    return res
  }
  return filterNodes(props.menuTree)
})

const quickIcons = ['User', 'Home', 'Settings', 'ShieldCheck', 'LayoutGrid', 'TrendingUp']

async function handleSaveForm() {
  if (!props.selectedMenu) return
  saving.value = true
  try {
    await menuApi.update(props.selectedMenu.id, { ...form })
    discrete.message.success('菜单与按钮权限配置已保存')
    emit('reload')
  } finally {
    saving.value = false
  }
}

async function handleDeleteCurrent() {
  if (!props.selectedMenu) return
  await menuApi.remove(props.selectedMenu.id)
  discrete.message.success('已删除菜单节点')
  emit('reload')
}

function openAddPerm() {
  editingPerm.value = null
  permForm.name = ''
  permForm.code = ''
  permForm.status = 1
  permModalVisible.value = true
}

function openEditPerm(perm: MenuButtonPermission) {
  editingPerm.value = perm
  permForm.name = perm.name
  permForm.code = perm.code
  permForm.status = perm.status
  permModalVisible.value = true
}

async function savePerm() {
  if (!permForm.name.trim() || !permForm.code.trim()) {
    discrete.message.warning('请填写权限名称与权限标识')
    return
  }
  const list = form.permissions || []
  if (editingPerm.value) {
    const target = list.find((p) => p.id === editingPerm.value?.id)
    if (target) Object.assign(target, { ...permForm })
  } else {
    list.push({
      id: `p-${Date.now()}`,
      name: permForm.name,
      code: permForm.code,
      status: permForm.status,
    })
  }
  form.permissions = [...list]
  permModalVisible.value = false
  await handleSaveForm()
}

async function deletePerm(id: string) {
  form.permissions = (form.permissions || []).filter((p) => p.id !== id)
  await handleSaveForm()
}

async function handleDropNode(targetNode: MenuNode) {
  if (!draggingId.value || draggingId.value === targetNode.id) return
  await menuApi.update(draggingId.value, { sort: targetNode.sort })
  draggingId.value = null
  discrete.message.success('已调整菜单排序')
  emit('reload')
}
</script>

<template>
  <div class="grid grid-cols-1 lg:grid-cols-12 min-h-[580px] flex-1">
    <!-- 左侧菜单树 (~30%) -->
    <div class="lg:col-span-4 border-b lg:border-b-0 lg:border-r border-divider p-5 flex flex-col justify-between gap-4">
      <div class="space-y-4">
        <div class="flex items-center justify-between">
          <span class="text-sm font-semibold text-fg">导航菜单树</span>
          <NButton
            v-permission="['system:menu:add']"
            size="small"
            type="primary"
            secondary
            @click="emit('create-root')"
          >
            + 新增
          </NButton>
        </div>

        <NInput v-model:value="treeSearch" placeholder="搜索菜单名称..." clearable>
          <template #prefix><AppIcon name="Search" :size="15" /></template>
        </NInput>

        <div class="space-y-1">
          <template v-for="node in filteredTree" :key="node.id">
            <div
              draggable="true"
              class="flex items-center justify-between rounded-lg px-3 py-2 text-sm cursor-pointer transition-colors"
              :class="selectedMenu?.id === node.id ? 'bg-primary-soft text-primary font-medium' : 'text-fg hover:bg-hover'"
              @dragstart="draggingId = node.id"
              @dragover.prevent
              @drop="handleDropNode(node)"
              @click="emit('select', node)"
            >
              <div class="flex items-center gap-2 min-w-0">
                <AppIcon name="GripVertical" :size="14" class="text-fg-muted shrink-0" />
                <AppIcon :name="node.icon || 'Circle'" :size="15" class="shrink-0" />
                <span class="truncate">{{ node.title }}</span>
                <span
                  v-if="node.type === 'catalog'"
                  class="rounded bg-surface-subtle border border-border px-1.5 py-0.5 text-[10px] text-fg-muted"
                >
                  目录
                </span>
              </div>
              <span v-if="selectedMenu?.id === node.id" class="h-2 w-2 rounded-full bg-primary shrink-0" />
            </div>

            <div v-if="node.children?.length" class="pl-5 space-y-0.5">
              <div
                v-for="child in node.children"
                :key="child.id"
                draggable="true"
                class="flex items-center justify-between rounded-lg px-3 py-2 text-sm cursor-pointer transition-colors"
                :class="selectedMenu?.id === child.id ? 'bg-primary-soft text-primary font-medium' : 'text-fg hover:bg-hover'"
                @dragstart="draggingId = child.id"
                @dragover.prevent
                @drop="handleDropNode(child)"
                @click="emit('select', child)"
              >
                <div class="flex items-center gap-2 min-w-0">
                  <AppIcon name="GripVertical" :size="14" class="text-fg-muted shrink-0" />
                  <AppIcon :name="child.icon || 'Circle'" :size="15" class="shrink-0" />
                  <span class="truncate">{{ child.title }}</span>
                </div>
                <span v-if="selectedMenu?.id === child.id" class="h-2 w-2 rounded-full bg-primary shrink-0" />
              </div>
            </div>
          </template>
        </div>
      </div>

      <div class="border-t border-divider pt-3 text-xs text-fg-muted">
        支持拖拽节点调整排序与层级
      </div>
    </div>

    <!-- 右侧路由与按钮权限配置工作台 (~70%) -->
    <div v-if="selectedMenu" class="lg:col-span-8 p-6 space-y-6">
      <div class="flex flex-wrap items-center justify-between gap-3">
        <div>
          <div class="text-xs text-fg-muted">菜单基础与路由配置</div>
          <div class="mt-1 flex items-center gap-2.5">
            <h2 class="text-lg font-bold text-fg">{{ form.title }}</h2>
            <span
              class="inline-flex items-center gap-1.5 rounded-full px-2.5 py-0.5 text-xs font-medium"
              :class="form.status === 1 ? 'bg-emerald-500/10 text-emerald-600 dark:text-emerald-400' : 'bg-surface-subtle text-fg-muted'"
            >
              <span class="h-1.5 w-1.5 rounded-full" :class="form.status === 1 ? 'bg-emerald-500' : 'bg-fg-muted'" />
              {{ form.status === 1 ? '启用' : '停用' }}
            </span>
          </div>
        </div>

        <div class="flex items-center gap-2">
          <NButton
            v-if="form.type === 'catalog'"
            v-permission="['system:menu:add']"
            @click="emit('create-child', selectedMenu.id)"
          >
            + 新增子菜单
          </NButton>
          <NPopconfirm v-if="hasPermission('system:menu:delete')" @positive-click="handleDeleteCurrent">
            <template #trigger>
              <NButton type="error" secondary>删除</NButton>
            </template>
            确认删除当前菜单节点？
          </NPopconfirm>
          <NButton
            v-permission="['system:menu:edit']"
            type="primary"
            :loading="saving"
            @click="handleSaveForm"
          >
            保存修改
          </NButton>
        </div>
      </div>

      <NForm :model="form" label-placement="top">
        <div class="grid grid-cols-1 md:grid-cols-2 gap-x-5">
          <NFormItem label="菜单类型">
            <div class="grid w-full grid-cols-3 rounded-lg bg-surface-subtle p-1 border border-border text-xs">
              <button
                v-for="t in [
                  { key: 'catalog', label: '目录' },
                  { key: 'menu', label: '菜单' },
                  { key: 'link', label: '外链' },
                ]"
                :key="t.key"
                type="button"
                class="rounded-md py-1.5 font-medium transition-all"
                :class="form.type === t.key ? 'bg-surface text-primary shadow-sm' : 'text-fg-muted hover:text-fg'"
                @click="form.type = t.key as typeof form.type"
              >
                {{ t.label }}
              </button>
            </div>
          </NFormItem>

          <NFormItem label="菜单名称" required>
            <NInput v-model:value="form.title" />
          </NFormItem>

          <NFormItem label="菜单图标">
            <div class="w-full space-y-2">
              <IconPicker v-model:value="form.icon" />
              <div class="flex items-center gap-1.5">
                <button
                  v-for="ic in quickIcons"
                  :key="ic"
                  type="button"
                  class="flex h-7 w-7 items-center justify-center rounded-md border transition-colors"
                  :class="form.icon === ic ? 'border-primary bg-primary-soft text-primary' : 'border-border bg-surface text-fg-muted hover:text-fg'"
                  :title="ic"
                  @click="form.icon = ic"
                >
                  <AppIcon :name="ic" :size="14" />
                </button>
                <span class="ml-1 text-xs text-fg-muted">点击选择图标</span>
              </div>
            </div>
          </NFormItem>

          <NFormItem label="路由路径" required>
            <NInput v-model:value="form.path" class="font-mono" />
          </NFormItem>

          <NFormItem label="组件路径">
            <NInput v-model:value="form.component" class="font-mono" />
          </NFormItem>

          <NFormItem label="显示排序">
            <NInputNumber v-model:value="form.sort" :min="1" class="w-full" />
          </NFormItem>
        </div>

        <div class="flex flex-wrap items-center gap-6 pt-1 text-xs">
          <label class="inline-flex items-center gap-2">
            <span class="text-fg-muted">显示在菜单</span>
            <NSwitch v-model:value="form.visible" size="small" />
          </label>
          <label class="inline-flex items-center gap-2">
            <span class="text-fg-muted">KeepAlive 缓存</span>
            <NSwitch v-model:value="form.keepAlive" size="small" />
          </label>
          <label class="inline-flex items-center gap-2">
            <span class="text-fg-muted">启用状态</span>
            <NSwitch :value="form.status === 1" size="small" @update:value="(v) => (form.status = v ? 1 : 0)" />
          </label>
        </div>
      </NForm>

      <!-- 本页按钮权限子表 -->
      <div class="border-t border-divider pt-5 space-y-3">
        <div class="flex items-center justify-between">
          <div class="flex items-center gap-2">
            <span class="text-sm font-semibold text-fg">本页按钮权限</span>
            <span class="rounded-full bg-surface-subtle border border-border px-2 py-0.5 text-xs tabular-nums text-fg-muted">
              {{ form.permissions?.length || 0 }}
            </span>
          </div>
          <NButton size="small" @click="openAddPerm">+ 新增权限</NButton>
        </div>

        <div class="overflow-hidden rounded-xl border border-border">
          <table class="w-full text-left text-xs">
            <thead class="bg-surface-subtle border-b border-divider text-fg-muted">
              <tr>
                <th class="px-4 py-2.5 font-medium">权限名称</th>
                <th class="px-4 py-2.5 font-medium">权限标识 (Code)</th>
                <th class="px-4 py-2.5 font-medium w-24">状态</th>
                <th class="px-4 py-2.5 font-medium w-28">操作</th>
              </tr>
            </thead>
            <tbody class="divide-y divide-divider">
              <tr v-if="!form.permissions?.length">
                <td colspan="4" class="py-6 text-center text-fg-muted">当前节点暂未配置按钮权限</td>
              </tr>
              <tr v-for="perm in form.permissions" :key="perm.id" class="hover:bg-hover">
                <td class="px-4 py-2.5 font-medium text-fg">{{ perm.name }}</td>
                <td class="px-4 py-2.5">
                  <span class="rounded border border-border bg-surface-subtle px-2 py-0.5 font-mono text-fg">
                    {{ perm.code }}
                  </span>
                </td>
                <td class="px-4 py-2.5">
                  <span class="inline-flex items-center gap-1 rounded-full bg-emerald-500/10 px-2 py-0.5 text-emerald-600 dark:text-emerald-400">
                    <span class="h-1.5 w-1.5 rounded-full bg-emerald-500" />
                    正常
                  </span>
                </td>
                <td class="px-4 py-2.5 space-x-3">
                  <button type="button" class="text-primary hover:underline" @click="openEditPerm(perm)">
                    编辑
                  </button>
                  <NPopconfirm @positive-click="deletePerm(perm.id)">
                    <template #trigger>
                      <button type="button" class="text-rose-500 hover:underline">删除</button>
                    </template>
                    确认删除该按钮权限？
                  </NPopconfirm>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>
    </div>

    <!-- 新增/编辑按钮权限弹窗 -->
    <FormModal
      v-model:show="permModalVisible"
      :title="editingPerm ? '编辑按钮权限' : '新增按钮权限'"
      :width="460"
      @submit="savePerm"
    >
      <NForm label-placement="top">
        <NFormItem label="权限名称" required>
          <NInput v-model:value="permForm.name" placeholder="例如：导出用户" />
        </NFormItem>
        <NFormItem label="权限标识 (Code)" required>
          <NInput v-model:value="permForm.code" class="font-mono" placeholder="例如：system:user:export" />
        </NFormItem>
      </NForm>
    </FormModal>
  </div>
</template>
