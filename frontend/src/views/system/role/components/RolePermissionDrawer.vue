<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import {
  NButton,
  NCheckbox,
  NDrawer,
  NDrawerContent,
  NInput,
  NRadio,
  NRadioGroup,
  NSwitch,
  NTabPane,
  NTabs,
  NTree,
} from 'naive-ui'
import { deptApi } from '@/api/dept'
import { menuApi } from '@/api/menu'
import { roleApi } from '@/api/role'
import type { MenuNode } from '@/core/auth'
import { discrete } from '@/core/theme/discrete'
import { AppIcon } from '@/core/components'
import type { DeptItem } from '@/views/system/dept/types'
import type { DataScopeType, RoleItem } from '../types'

const props = defineProps<{
  show: boolean
  role: RoleItem | null
}>()

const emit = defineEmits<{
  (e: 'update:show', val: boolean): void
  (e: 'saved'): void
}>()

const activeTab = ref<'functional' | 'data'>('functional')
const menuTree = ref<MenuNode[]>([])
const depts = ref<DeptItem[]>([])
const searchKeyword = ref('')
const expandedIds = ref<Set<string>>(new Set())
const linkParentChild = ref(true)
const saving = ref(false)

const selectedMenuIds = ref<Set<string>>(new Set())
const selectedPermCodes = ref<Set<string>>(new Set())
const dataScope = ref<DataScopeType>('dept_and_sub')
const customDeptIds = ref<string[]>([])

function collectAllLeafIds(nodes: MenuNode[]): { menuIds: string[]; permCodes: string[] } {
  const menuIds: string[] = []
  const permCodes: string[] = []
  for (const n of nodes) {
    if (n.children?.length) {
      const sub = collectAllLeafIds(n.children)
      menuIds.push(...sub.menuIds)
      permCodes.push(...sub.permCodes)
    } else {
      menuIds.push(n.id)
      for (const p of n.permissions || []) {
        permCodes.push(p.code)
      }
    }
  }
  return { menuIds, permCodes }
}

onMounted(async () => {
  const [menus, deptList] = await Promise.all([menuApi.tree(), deptApi.listAll()])
  menuTree.value = menus
  depts.value = deptList
  expandedIds.value = new Set(menus.filter((m) => m.children?.length).map((m) => m.id))
})

watch(
  () => props.show,
  (val) => {
    if (!val || !props.role) return
    activeTab.value = 'functional'
    searchKeyword.value = ''
    dataScope.value = props.role.dataScope
    customDeptIds.value = [...props.role.customDeptIds]

    if (props.role.isSuper || props.role.permissionCodes.includes('*:*:*')) {
      const all = collectAllLeafIds(menuTree.value)
      selectedMenuIds.value = new Set(all.menuIds)
      selectedPermCodes.value = new Set(all.permCodes)
    } else {
      // 仅基于叶子菜单反推父节点半选态，避免父节点全选 Bug
      const allLeafIds = new Set(collectAllLeafIds(menuTree.value).menuIds)
      selectedMenuIds.value = new Set(props.role.menuIds.filter((id) => allLeafIds.has(id)))
      selectedPermCodes.value = new Set(props.role.permissionCodes)
    }
  },
)

interface FlatRow {
  node: MenuNode
  depth: number
  isCatalog: boolean
}

const flatRows = computed<FlatRow[]>(() => {
  const rows: FlatRow[] = []
  const kw = searchKeyword.value.trim().toLowerCase()

  function walk(nodes: MenuNode[], depth: number) {
    for (const node of nodes) {
      const isCatalog = Boolean(node.children?.length)
      const childMatches =
        node.children?.some((c) => c.title.toLowerCase().includes(kw)) ?? false
      const selfMatches = !kw || node.title.toLowerCase().includes(kw) || childMatches
      if (selfMatches) {
        rows.push({ node, depth, isCatalog })
        if (isCatalog && (expandedIds.value.has(node.id) || kw)) {
          walk(node.children || [], depth + 1)
        }
      }
    }
  }

  walk(menuTree.value, 0)
  return rows
})

function toggleExpand(id: string) {
  const next = new Set(expandedIds.value)
  if (next.has(id)) next.delete(id)
  else next.add(id)
  expandedIds.value = next
}

function toggleExpandAll() {
  const catalogIds = menuTree.value.filter((m) => m.children?.length).map((m) => m.id)
  if (expandedIds.value.size >= catalogIds.length) {
    expandedIds.value = new Set()
  } else {
    expandedIds.value = new Set(catalogIds)
  }
}

function getLeafMenuIdsUnder(node: MenuNode): string[] {
  if (!node.children?.length) return [node.id]
  return node.children.flatMap((c) => getLeafMenuIdsUnder(c))
}

function getAllPermCodesUnder(node: MenuNode): string[] {
  if (!node.children?.length) return (node.permissions || []).map((p) => p.code)
  return node.children.flatMap((c) => getAllPermCodesUnder(c))
}

function isMenuChecked(node: MenuNode): boolean {
  if (!node.children?.length) return selectedMenuIds.value.has(node.id)
  const leaves = getLeafMenuIdsUnder(node)
  return leaves.length > 0 && leaves.every((id) => selectedMenuIds.value.has(id))
}

function isMenuIndeterminate(node: MenuNode): boolean {
  if (!node.children?.length) return false
  const leaves = getLeafMenuIdsUnder(node)
  const count = leaves.filter((id) => selectedMenuIds.value.has(id)).length
  return count > 0 && count < leaves.length
}

function toggleMenuCheck(node: MenuNode, checked: boolean) {
  if (props.role?.isSuper) return
  const nextMenus = new Set(selectedMenuIds.value)
  const nextPerms = new Set(selectedPermCodes.value)

  const targetMenuIds = getLeafMenuIdsUnder(node)
  const targetPerms = getAllPermCodesUnder(node)

  for (const id of targetMenuIds) {
    if (checked) nextMenus.add(id)
    else nextMenus.delete(id)
  }
  if (linkParentChild.value || !checked) {
    for (const code of targetPerms) {
      if (checked) nextPerms.add(code)
      else nextPerms.delete(code)
    }
  }
  selectedMenuIds.value = nextMenus
  selectedPermCodes.value = nextPerms
}

function isRowPermsAllChecked(node: MenuNode): boolean {
  const perms = node.permissions || []
  return perms.length > 0 && perms.every((p) => selectedPermCodes.value.has(p.code))
}

function isRowPermsIndeterminate(node: MenuNode): boolean {
  const perms = node.permissions || []
  const count = perms.filter((p) => selectedPermCodes.value.has(p.code)).length
  return count > 0 && count < perms.length
}

function toggleRowPermsAll(node: MenuNode, checked: boolean) {
  if (props.role?.isSuper) return
  const nextPerms = new Set(selectedPermCodes.value)
  const nextMenus = new Set(selectedMenuIds.value)
  for (const p of node.permissions || []) {
    if (checked) nextPerms.add(p.code)
    else nextPerms.delete(p.code)
  }
  if (checked) nextMenus.add(node.id)
  selectedPermCodes.value = nextPerms
  selectedMenuIds.value = nextMenus
}

function toggleSinglePerm(node: MenuNode, code: string, checked: boolean) {
  if (props.role?.isSuper) return
  const nextPerms = new Set(selectedPermCodes.value)
  const nextMenus = new Set(selectedMenuIds.value)
  if (checked) {
    nextPerms.add(code)
    nextMenus.add(node.id) // 勾选按钮自动关联对应菜单访问权限
  } else {
    nextPerms.delete(code)
  }
  selectedPermCodes.value = nextPerms
  selectedMenuIds.value = nextMenus
}

function toggleSelectAll() {
  if (props.role?.isSuper) return
  const all = collectAllLeafIds(menuTree.value)
  if (selectedMenuIds.value.size >= all.menuIds.length) {
    selectedMenuIds.value = new Set()
    selectedPermCodes.value = new Set()
  } else {
    selectedMenuIds.value = new Set(all.menuIds)
    selectedPermCodes.value = new Set(all.permCodes)
  }
}

interface DeptTreeNodeOption {
  label: string
  key: string
  children: DeptTreeNodeOption[]
}

const deptTreeData = computed<DeptTreeNodeOption[]>(() => {
  const map = new Map<string, DeptTreeNodeOption>()
  const roots: DeptTreeNodeOption[] = []
  for (const d of depts.value) {
    map.set(d.id, { label: d.name, key: d.id, children: [] })
  }
  for (const d of depts.value) {
    const item = map.get(d.id)
    if (!item) continue
    if (d.parentId && map.has(d.parentId)) map.get(d.parentId)!.children.push(item)
    else roots.push(item)
  }
  return roots
})

async function handleSave() {
  if (!props.role || props.role.isSuper) return
  saving.value = true
  try {
    await roleApi.savePermissions(props.role.id, {
      menuIds: Array.from(selectedMenuIds.value),
      permissionCodes: Array.from(selectedPermCodes.value),
      dataScope: dataScope.value,
      customDeptIds: customDeptIds.value,
    })
    discrete.message.success('角色权限配置已保存')
    emit('update:show', false)
    emit('saved')
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <NDrawer
    :show="show"
    :width="760"
    placement="right"
    @update:show="(val) => emit('update:show', val)"
  >
    <NDrawerContent closable>
      <template #header>
        <div class="flex items-center gap-2.5">
          <span class="font-semibold text-fg">权限配置</span>
          <span class="text-xs text-fg-muted">|</span>
          <span class="text-sm font-medium text-fg">{{ role?.name }}</span>
          <span class="rounded bg-surface-subtle border border-border px-2 py-0.5 text-xs font-mono text-fg-muted">
            {{ role?.code }}
          </span>
        </div>
      </template>

      <div v-if="role?.isSuper" class="mb-3 rounded-lg border border-amber-500/30 bg-amber-500/10 px-3.5 py-2 text-xs text-amber-700 dark:text-amber-300">
        超级管理员默认拥有全量系统权限并受锁定保护，不可修改。
      </div>

      <NTabs v-model:value="activeTab" type="line">
        <NTabPane name="functional" tab="功能权限 (菜单与按钮)">
          <div class="mt-3 space-y-3">
            <!-- 工具栏 -->
            <div class="flex flex-wrap items-center justify-between gap-3">
              <div class="flex flex-wrap items-center gap-2">
                <NInput
                  v-model:value="searchKeyword"
                  size="small"
                  placeholder="搜索菜单名称..."
                  clearable
                  class="w-44"
                >
                  <template #prefix><AppIcon name="Search" :size="14" /></template>
                </NInput>
                <NButton size="small" @click="toggleExpandAll">展开/折叠</NButton>
                <NButton size="small" :disabled="Boolean(role?.isSuper)" @click="toggleSelectAll">
                  全选
                </NButton>
                <label class="inline-flex items-center gap-1.5 text-xs text-fg-muted ml-1">
                  <NSwitch v-model:value="linkParentChild" size="small" />
                  <span>父子联动</span>
                </label>
              </div>
              <span class="text-xs text-fg-muted tabular-nums">
                已选 {{ selectedMenuIds.size }} 菜单 · {{ selectedPermCodes.size }} 按钮
              </span>
            </div>

            <!-- 矩阵权限树 -->
            <div class="overflow-hidden rounded-xl border border-border">
              <table class="w-full text-left text-xs border-collapse">
                <thead class="bg-surface-subtle border-b border-border text-fg-muted">
                  <tr>
                    <th class="px-3.5 py-2.5 font-medium w-52">菜单页面</th>
                    <th class="px-3.5 py-2.5 font-medium">按钮 / 操作权限</th>
                  </tr>
                </thead>
                <tbody class="divide-y divide-divider">
                  <tr v-for="row in flatRows" :key="row.node.id" class="hover:bg-hover">
                    <td class="px-3.5 py-2.5">
                      <div
                        class="flex items-center gap-2"
                        :style="{ paddingLeft: `${row.depth * 18}px` }"
                      >
                        <NCheckbox
                          :checked="isMenuChecked(row.node)"
                          :indeterminate="isMenuIndeterminate(row.node)"
                          :disabled="Boolean(role?.isSuper)"
                          @update:checked="(val) => toggleMenuCheck(row.node, val)"
                        />
                        <button
                          v-if="row.isCatalog"
                          type="button"
                          class="text-fg-muted hover:text-fg"
                          @click="toggleExpand(row.node.id)"
                        >
                          <AppIcon
                            :name="expandedIds.has(row.node.id) ? 'ChevronDown' : 'ChevronRight'"
                            :size="14"
                          />
                        </button>
                        <AppIcon :name="row.node.icon || 'Circle'" :size="15" class="text-fg-muted" />
                        <span class="font-medium text-fg">{{ row.node.title }}</span>
                      </div>
                    </td>
                    <td class="px-3.5 py-2.5">
                      <span v-if="row.isCatalog" class="text-fg-muted">目录节点</span>
                      <span v-else-if="!row.node.permissions?.length" class="text-fg-muted">—</span>
                      <div v-else class="flex flex-wrap items-center gap-x-3.5 gap-y-1.5">
                        <NCheckbox
                          :checked="isRowPermsAllChecked(row.node)"
                          :indeterminate="isRowPermsIndeterminate(row.node)"
                          :disabled="Boolean(role?.isSuper)"
                          @update:checked="(val) => toggleRowPermsAll(row.node, val)"
                        >
                          <span class="font-medium text-fg">全选</span>
                        </NCheckbox>
                        <span class="h-3.5 w-px bg-border" />
                        <NCheckbox
                          v-for="perm in row.node.permissions"
                          :key="perm.code"
                          :checked="selectedPermCodes.has(perm.code)"
                          :disabled="Boolean(role?.isSuper)"
                          @update:checked="(val) => toggleSinglePerm(row.node, perm.code, val)"
                        >
                          <span>{{ perm.name.replace(/用户|科室|角色|菜单|字典|文章|消息/g, '') || perm.name }}</span>
                        </NCheckbox>
                      </div>
                    </td>
                  </tr>
                </tbody>
              </table>
            </div>
          </div>
        </NTabPane>

        <NTabPane name="data" tab="数据权限 (科室范围)">
          <div class="mt-4 space-y-5">
            <NRadioGroup v-model:value="dataScope" :disabled="Boolean(role?.isSuper)">
              <div class="grid grid-cols-1 gap-2.5">
                <label
                  v-for="item in [
                    { value: 'all', title: '全部数据权限', desc: '可查看与操作全院所有科室的业务数据' },
                    { value: 'dept_and_sub', title: '本部门及以下数据权限', desc: '可管理所属科室及其所有下级子科室数据' },
                    { value: 'dept', title: '仅本部门数据权限', desc: '仅限所属当前科室的数据' },
                    { value: 'self', title: '仅本人数据权限', desc: '仅可访问个人创建或负责的记录' },
                    { value: 'custom', title: '自定义科室数据权限', desc: '手动勾选指定科室列表作为访问边界' },
                  ]"
                  :key="item.value"
                  class="flex items-start gap-3 rounded-xl border border-border p-3.5 cursor-pointer hover:bg-hover"
                >
                  <NRadio :value="item.value" class="mt-0.5" />
                  <div>
                    <div class="text-sm font-medium text-fg">{{ item.title }}</div>
                    <div class="mt-0.5 text-xs text-fg-muted">{{ item.desc }}</div>
                  </div>
                </label>
              </div>
            </NRadioGroup>

            <div
              v-if="dataScope === 'custom'"
              class="rounded-xl border border-border bg-surface-subtle p-4 space-y-2"
            >
              <div class="text-xs font-semibold text-fg">勾选授权科室</div>
              <NTree
                v-model:checked-keys="customDeptIds"
                :data="deptTreeData"
                checkable
                cascade
                default-expand-all
              />
            </div>
          </div>
        </NTabPane>
      </NTabs>

      <template #footer>
        <div class="flex w-full items-center justify-between gap-3">
          <span class="inline-flex items-center gap-1.5 text-xs text-fg-muted">
            <AppIcon name="Info" :size="14" />
            勾选按钮将自动关联对应菜单访问权限
          </span>
          <div class="flex items-center gap-2">
            <NButton @click="emit('update:show', false)">取消</NButton>
            <NButton
              type="primary"
              :disabled="Boolean(role?.isSuper)"
              :loading="saving"
              @click="handleSave"
            >
              保存权限
            </NButton>
          </div>
        </div>
      </template>
    </NDrawerContent>
  </NDrawer>
</template>
