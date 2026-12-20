<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { NButton, NInput, NPopconfirm, NSelect, NSwitch } from 'naive-ui'
import { dictApi } from '@/api/dict'
import { clearDictCache, type DictItemOption, type DictTone } from '@/core/dict'
import { discrete } from '@/core/theme/discrete'
import { AppIcon, PageContainer } from '@/core/components'
import DictTypeModal from './components/DictTypeModal.vue'
import DictItemModal from './components/DictItemModal.vue'
import type { DictTypeItem } from './types'

defineOptions({ name: 'SystemDict' })

const typeSearch = ref('')
const itemSearch = ref('')
const itemStatusFilter = ref<number | null>(null)
const dictTypes = ref<DictTypeItem[]>([])
const selectedType = ref<DictTypeItem | null>(null)
const dictItems = ref<DictItemOption[]>([])
const draggingItemId = ref<string | null>(null)

const typeModalVisible = ref(false)
const editingType = ref<DictTypeItem | null>(null)
const itemModalVisible = ref(false)
const editingItem = ref<DictItemOption | null>(null)

async function loadTypes() {
  const list = await dictApi.listTypes(typeSearch.value)
  dictTypes.value = list
  if (!selectedType.value || !list.some((t) => t.id === selectedType.value?.id)) {
    selectedType.value = list[0] || null
  }
}

async function loadItems() {
  if (!selectedType.value) {
    dictItems.value = []
    return
  }
  dictItems.value = await dictApi.listItems({
    dictCode: selectedType.value.code,
    keyword: itemSearch.value,
    status: itemStatusFilter.value,
  })
}

onMounted(async () => {
  await loadTypes()
  await loadItems()
})

watch([selectedType, itemSearch, itemStatusFilter], () => {
  void loadItems()
})

watch(typeSearch, () => {
  void loadTypes()
})

const snippetText = computed(
  () => `<DictTag code="${selectedType.value?.code || 'sys_user_status'}" :value="row.status" />`,
)

const toneClassMap: Record<DictTone, string> = {
  success: 'bg-emerald-500/10 text-emerald-600 dark:text-emerald-400',
  warning: 'bg-amber-500/12 text-amber-600 dark:text-amber-400',
  error: 'bg-rose-500/10 text-rose-600 dark:text-rose-400',
  info: 'bg-primary-soft text-primary',
  default: 'bg-surface-subtle text-fg-muted border border-border',
}

const dotClassMap: Record<DictTone, string> = {
  success: 'bg-emerald-500',
  warning: 'bg-amber-500',
  error: 'bg-rose-500',
  info: 'bg-primary',
  default: 'bg-fg-muted',
}

async function handleRefreshCache() {
  await dictApi.refreshCache()
  clearDictCache(selectedType.value?.code)
  await loadItems()
  discrete.message.success('全局字典缓存已刷新生效')
}

async function handleToggleItemStatus(item: DictItemOption, val: boolean) {
  const next = val ? 1 : 0
  await dictApi.updateItem(item.id, { status: next })
  item.status = next
  clearDictCache(item.dictCode)
}

async function handleDeleteItem(id: string) {
  await dictApi.removeItem(id)
  clearDictCache(selectedType.value?.code)
  discrete.message.success('字典项已删除')
  await loadItems()
}

async function handleDropItem(targetId: string) {
  if (!draggingItemId.value || draggingItemId.value === targetId) return
  const from = dictItems.value.findIndex((i) => i.id === draggingItemId.value)
  const to = dictItems.value.findIndex((i) => i.id === targetId)
  if (from === -1 || to === -1) return
  const [moved] = dictItems.value.splice(from, 1)
  if (moved) dictItems.value.splice(to, 0, moved)
  draggingItemId.value = null
  await dictApi.reorderItems(dictItems.value.map((i) => i.id))
  clearDictCache(selectedType.value?.code)
  await loadItems()
}

async function copySnippet() {
  try {
    await navigator.clipboard.writeText(snippetText.value)
    discrete.message.success('已复制组件调用代码')
  } catch {
    discrete.message.info(snippetText.value)
  }
}
</script>

<template>
  <PageContainer>
    <div class="grid grid-cols-1 lg:grid-cols-12 rounded-xl border border-border bg-surface text-fg overflow-hidden min-h-[580px] flex-1">
      <!-- 左侧字典类型栏 (~30%) -->
      <div class="lg:col-span-4 border-b lg:border-b-0 lg:border-r border-divider p-5 space-y-4">
        <div class="flex items-center justify-between">
          <div class="flex items-center gap-2">
            <span class="text-sm font-semibold text-fg">字典类型</span>
            <span class="rounded-full bg-surface-subtle border border-border px-2 py-0.5 text-xs tabular-nums text-fg-muted">
              {{ dictTypes.length }}
            </span>
          </div>
          <NButton
            v-permission="['system:dict:add']"
            size="small"
            type="primary"
            secondary
            @click="
              editingType = null;
              typeModalVisible = true;
            "
          >
            + 新增类型
          </NButton>
        </div>

        <NInput v-model:value="typeSearch" placeholder="搜索类型名称或编码..." clearable>
          <template #prefix><AppIcon name="Search" :size="15" /></template>
        </NInput>

        <div class="space-y-1.5">
          <div
            v-for="dt in dictTypes"
            :key="dt.id"
            class="group flex items-center justify-between rounded-xl px-3.5 py-2.5 cursor-pointer transition-colors"
            :class="selectedType?.id === dt.id ? 'bg-primary-soft text-primary' : 'hover:bg-hover'"
            @click="selectedType = dt"
          >
            <div class="min-w-0">
              <div class="flex items-center gap-1.5">
                <span class="truncate text-sm font-medium">{{ dt.name }}</span>
                <AppIcon v-if="dt.isBuiltIn" name="Lock" :size="12" class="text-fg-muted shrink-0" />
                <span
                  v-if="dt.isBuiltIn"
                  class="rounded bg-surface-subtle border border-border px-1.5 py-0.2 text-[10px] text-fg-muted"
                >
                  内置
                </span>
              </div>
              <div class="mt-0.5 truncate font-mono text-xs text-fg-muted">{{ dt.code }}</div>
            </div>

            <div class="flex items-center gap-2 shrink-0">
              <span class="inline-flex items-center gap-1 text-xs text-emerald-600 dark:text-emerald-400">
                <span class="h-1.5 w-1.5 rounded-full bg-emerald-500" />
                启用
              </span>
              <button
                type="button"
                class="opacity-0 group-hover:opacity-100 rounded p-1 text-fg-muted hover:text-primary transition-opacity"
                title="编辑字典类型"
                @click.stop="
                  editingType = dt;
                  typeModalVisible = true;
                "
              >
                <AppIcon name="Pencil" :size="13" />
              </button>
            </div>
          </div>
        </div>
      </div>

      <!-- 右侧字典项明细 (~70%) -->
      <div class="lg:col-span-8 p-6 flex flex-col justify-between gap-5">
        <div class="space-y-5">
          <!-- 头部 -->
          <div class="flex flex-wrap items-start justify-between gap-3">
            <div>
              <div class="flex flex-wrap items-center gap-2">
                <h2 class="text-lg font-bold text-fg">{{ selectedType?.name || '字典明细' }}</h2>
                <span class="rounded-md bg-primary-soft px-2.5 py-0.5 font-mono text-xs font-medium text-primary">
                  {{ selectedType?.code }}
                </span>
                <span
                  v-if="selectedType?.isBuiltIn"
                  class="rounded-md border border-border bg-surface-subtle px-2 py-0.5 text-xs text-fg-muted"
                >
                  系统内置
                </span>
              </div>
              <p class="mt-1 text-xs text-fg-muted">
                {{ selectedType?.remark || '用于统一管理系统枚举值与前端状态胶囊展示' }}
              </p>
            </div>

            <div class="flex items-center gap-2">
              <NButton @click="handleRefreshCache">
                <template #icon><AppIcon name="RotateCw" :size="14" /></template>
                刷新缓存
              </NButton>
              <NButton
                v-permission="['system:dict:add']"
                type="primary"
                @click="
                  editingItem = null;
                  itemModalVisible = true;
                "
              >
                + 新增字典项
              </NButton>
            </div>
          </div>

          <!-- 搜索条 -->
          <div class="flex flex-wrap items-center justify-between gap-3">
            <div class="flex items-center gap-2.5">
              <NInput v-model:value="itemSearch" placeholder="搜索标签或键值..." clearable class="w-48">
                <template #prefix><AppIcon name="Search" :size="14" /></template>
              </NInput>
              <NSelect
                v-model:value="itemStatusFilter"
                placeholder="全部状态"
                clearable
                class="w-32"
                :options="[
                  { label: '启用', value: 1 },
                  { label: '停用', value: 0 },
                ]"
              />
            </div>
            <span class="text-xs text-fg-muted">支持拖拽调整选项排序</span>
          </div>

          <!-- 字典项列表 -->
          <div class="overflow-x-auto rounded-xl border border-border">
            <table class="w-full text-left text-xs">
              <thead class="bg-surface-subtle border-b border-divider text-fg-muted">
                <tr>
                  <th class="px-3.5 py-2.5 font-medium">标签预览 (DictTag)</th>
                  <th class="px-3.5 py-2.5 font-medium">字典键值 (Value)</th>
                  <th class="px-3.5 py-2.5 font-medium">主题样式</th>
                  <th class="px-3.5 py-2.5 font-medium">排序</th>
                  <th class="px-3.5 py-2.5 font-medium">状态</th>
                  <th class="px-3.5 py-2.5 font-medium">备注</th>
                  <th class="px-3.5 py-2.5 font-medium">操作</th>
                </tr>
              </thead>
              <tbody class="divide-y divide-divider">
                <tr
                  v-for="item in dictItems"
                  :key="item.id"
                  draggable="true"
                  class="hover:bg-hover cursor-grab active:cursor-grabbing"
                  @dragstart="draggingItemId = item.id"
                  @dragover.prevent
                  @drop="handleDropItem(item.id)"
                >
                  <td class="px-3.5 py-3">
                    <div class="flex items-center gap-2">
                      <AppIcon name="GripVertical" :size="14" class="text-fg-muted" />
                      <span
                        class="inline-flex items-center gap-1.5 rounded-full px-2.5 py-0.5 text-xs font-medium"
                        :class="toneClassMap[item.tone]"
                      >
                        <span class="h-1.5 w-1.5 rounded-full" :class="dotClassMap[item.tone]" />
                        {{ item.label }}
                      </span>
                    </div>
                  </td>
                  <td class="px-3.5 py-3 font-mono text-fg tabular-nums">{{ item.value }}</td>
                  <td class="px-3.5 py-3">
                    <span class="rounded px-2 py-0.5 font-mono text-[11px]" :class="toneClassMap[item.tone]">
                      {{ item.tone }}
                    </span>
                  </td>
                  <td class="px-3.5 py-3 tabular-nums">{{ item.sort }}</td>
                  <td class="px-3.5 py-3">
                    <NSwitch
                      :value="item.status === 1"
                      size="small"
                      @update:value="(val) => handleToggleItemStatus(item, val)"
                    />
                  </td>
                  <td class="px-3.5 py-3 text-fg-muted">{{ item.remark || '-' }}</td>
                  <td class="px-3.5 py-3 space-x-3 whitespace-nowrap">
                    <button
                      type="button"
                      class="text-primary hover:underline"
                      @click="
                        editingItem = item;
                        itemModalVisible = true;
                      "
                    >
                      编辑
                    </button>
                    <NPopconfirm @positive-click="handleDeleteItem(item.id)">
                      <template #trigger>
                        <button type="button" class="text-rose-500 hover:underline">删除</button>
                      </template>
                      确认删除字典项「{{ item.label }}」？
                    </NPopconfirm>
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
        </div>

        <!-- 底部代码示例一键复制 -->
        <div class="flex items-center justify-between gap-3 rounded-xl border border-border bg-surface-subtle px-4 py-2.5 text-xs">
          <div class="truncate">
            <span class="text-fg-muted mr-2">组件调用示例：</span>
            <code class="font-mono text-fg">{{ snippetText }}</code>
          </div>
          <button
            type="button"
            class="shrink-0 rounded-md p-1.5 text-fg-muted hover:bg-hover hover:text-primary"
            title="复制调用代码"
            @click="copySnippet"
          >
            <AppIcon name="Copy" :size="14" />
          </button>
        </div>
      </div>
    </div>

    <DictTypeModal
      v-model:show="typeModalVisible"
      :record="editingType"
      @saved="loadTypes"
    />

    <DictItemModal
      v-model:show="itemModalVisible"
      :dict-code="selectedType?.code || ''"
      :record="editingItem"
      @saved="
        () => {
          clearDictCache(selectedType?.code)
          loadItems()
        }
      "
    />
  </PageContainer>
</template>
