<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { NModal, NScrollbar } from 'naive-ui'
import AppIcon from '@/core/components/AppIcon.vue'
import { useAuthStore, type MenuNode } from '@/core/auth'
import { getRecentPages } from '@/core/router'
import {
  getRegisteredCommands,
  getSearchProviders,
  matchKeywordWithPinyin,
  useSearchPalette,
} from './index'

interface PaletteEntry {
  uid: string
  group: 'recent' | 'menu' | 'command' | 'data'
  title: string
  subtitle?: string
  icon?: string
  avatar?: string
  badge?: string
  actionLabel?: string
  run: () => void | Promise<void>
}

const router = useRouter()
const authStore = useAuthStore()
const { visible, open, close } = useSearchPalette()

const keyword = ref('')
const activeCategory = ref<'all' | 'menu' | 'command' | 'data'>('all')
const activeIndex = ref(0)
const inputRef = ref<HTMLInputElement | null>(null)
const loadingData = ref(false)
const dataEntries = ref<PaletteEntry[]>([])

let debounceTimer: ReturnType<typeof setTimeout> | null = null
let activeController: AbortController | null = null

function flattenMenus(nodes: MenuNode[], parentPath = ''): Array<{ title: string; breadcrumb: string; path: string; icon?: string }> {
  const result: Array<{ title: string; breadcrumb: string; path: string; icon?: string }> = []
  for (const node of nodes) {
    if (!node.visible || node.status !== 1) continue
    const crumb = parentPath ? `${parentPath} / ${node.title}` : node.title
    if (node.type === 'menu' && node.path) {
      result.push({
        title: node.title,
        breadcrumb: crumb,
        path: node.path,
        icon: node.icon,
      })
    }
    if (node.children?.length) {
      result.push(...flattenMenus(node.children, crumb))
    }
  }
  return result
}

const menuEntries = computed<PaletteEntry[]>(() => {
  const flat = flattenMenus(authStore.menus)
  return flat
    .filter((m) => !keyword.value.trim() || matchKeywordWithPinyin(m.title, keyword.value, [m.path, m.breadcrumb]))
    .map((m) => ({
      uid: `menu:${m.path}`,
      group: 'menu',
      title: m.title,
      subtitle: m.breadcrumb,
      icon: m.icon || 'FileText',
      run: () => router.push(m.path),
    }))
})

const commandEntries = computed<PaletteEntry[]>(() =>
  getRegisteredCommands()
    .filter((cmd) => !keyword.value.trim() || matchKeywordWithPinyin(cmd.title, keyword.value, cmd.keywords))
    .map((cmd) => ({
      uid: `cmd:${cmd.id}`,
      group: 'command',
      title: cmd.title,
      icon: cmd.icon || 'Zap',
      badge: cmd.badge || '系统命令',
      run: cmd.handler,
    })),
)

const recentEntries = computed<PaletteEntry[]>(() =>
  getRecentPages().map((page) => ({
    uid: `recent:${page.path}`,
    group: 'recent',
    title: page.title,
    subtitle: page.path,
    icon: page.icon || 'Clock',
    badge: '最近访问',
    run: () => router.push(page.path),
  })),
)

watch(keyword, (val) => {
  if (debounceTimer) clearTimeout(debounceTimer)
  if (activeController) {
    activeController.abort()
    activeController = null
  }
  const q = val.trim()
  if (!q) {
    dataEntries.value = []
    loadingData.value = false
    return
  }

  const providers = getSearchProviders()
  if (providers.length === 0) return

  loadingData.value = true
  debounceTimer = setTimeout(async () => {
    const controller = new AbortController()
    activeController = controller
    try {
      const results = await Promise.all(
        providers.map(async (provider) => {
          try {
            const list = await provider.search(q, controller.signal)
            return list.map<PaletteEntry>((item) => ({
              uid: `data:${provider.id}:${item.id}`,
              group: 'data',
              title: item.title,
              subtitle: item.subtitle,
              avatar: item.avatar,
              icon: 'Search',
              actionLabel: '查看详情',
              run: () => router.push({ path: item.path, query: item.query }),
            }))
          } catch {
            return []
          }
        }),
      )
      if (!controller.signal.aborted) {
        dataEntries.value = results.flat()
      }
    } finally {
      if (!controller.signal.aborted) {
        loadingData.value = false
      }
    }
  }, 300)
})

const groupedSections = computed(() => {
  const q = keyword.value.trim()
  if (!q) {
    const sections: Array<{ key: string; label: string; items: PaletteEntry[] }> = []
    if (recentEntries.value.length > 0 && (activeCategory.value === 'all' || activeCategory.value === 'menu')) {
      sections.push({ key: 'recent', label: '最近访问', items: recentEntries.value })
    }
    if (activeCategory.value === 'all' || activeCategory.value === 'command') {
      sections.push({ key: 'command', label: '快捷命令', items: commandEntries.value.slice(0, 6) })
    }
    return sections
  }

  const sections: Array<{ key: string; label: string; items: PaletteEntry[] }> = []
  if ((activeCategory.value === 'all' || activeCategory.value === 'menu') && menuEntries.value.length > 0) {
    sections.push({ key: 'menu', label: '页面菜单', items: menuEntries.value })
  }
  if ((activeCategory.value === 'all' || activeCategory.value === 'command') && commandEntries.value.length > 0) {
    sections.push({ key: 'command', label: '快捷命令', items: commandEntries.value })
  }
  if ((activeCategory.value === 'all' || activeCategory.value === 'data') && dataEntries.value.length > 0) {
    sections.push({ key: 'data', label: '业务数据 · 实时检索', items: dataEntries.value })
  }
  return sections
})

const flatEntries = computed(() => groupedSections.value.flatMap((s) => s.items))

watch(flatEntries, () => {
  activeIndex.value = 0
})

watch(visible, async (val) => {
  if (val) {
    keyword.value = ''
    activeCategory.value = 'all'
    activeIndex.value = 0
    await nextTick()
    inputRef.value?.focus()
  } else {
    activeController?.abort()
  }
})

async function executeEntry(entry?: PaletteEntry) {
  if (!entry) return
  close()
  await entry.run()
}

function handleKeydown(e: KeyboardEvent) {
  if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === 'k') {
    e.preventDefault()
    if (visible.value) close()
    else open()
    return
  }
  if (!visible.value) return
  if (e.key === 'ArrowDown') {
    e.preventDefault()
    if (flatEntries.value.length > 0) {
      activeIndex.value = (activeIndex.value + 1) % flatEntries.value.length
    }
  } else if (e.key === 'ArrowUp') {
    e.preventDefault()
    if (flatEntries.value.length > 0) {
      activeIndex.value = (activeIndex.value - 1 + flatEntries.value.length) % flatEntries.value.length
    }
  } else if (e.key === 'Enter') {
    e.preventDefault()
    void executeEntry(flatEntries.value[activeIndex.value])
  } else if (e.key === 'Tab') {
    e.preventDefault()
    const order: Array<'all' | 'menu' | 'command' | 'data'> = ['all', 'menu', 'command', 'data']
    const nextIdx = (order.indexOf(activeCategory.value) + 1) % order.length
    activeCategory.value = order[nextIdx] ?? 'all'
  }
}

onMounted(() => window.addEventListener('keydown', handleKeydown))
onBeforeUnmount(() => window.removeEventListener('keydown', handleKeydown))

function getEntryFlatIndex(uid: string): number {
  return flatEntries.value.findIndex((i) => i.uid === uid)
}
</script>

<template>
  <NModal v-model:show="visible" :mask-closable="true" transform-origin="center">
    <div class="w-[620px] max-w-[94vw] rounded-[14px] border border-border bg-surface text-fg shadow-2xl overflow-hidden">
      <!-- 顶部输入框 -->
      <div class="flex items-center gap-3 px-4 py-3.5 border-b border-divider">
        <AppIcon name="Search" :size="18" class="text-fg-muted" />
        <input
          ref="inputRef"
          v-model="keyword"
          type="text"
          placeholder="搜索菜单、拼音首字母 (如 yhgl)、快捷命令或业务数据..."
          class="flex-1 bg-transparent text-sm text-fg outline-none placeholder:text-fg-muted"
        />
        <button
          v-if="keyword"
          type="button"
          class="rounded p-1 text-fg-muted hover:bg-hover hover:text-fg"
          @click="keyword = ''"
        >
          <AppIcon name="X" :size="14" />
        </button>
        <kbd class="rounded border border-border bg-surface-subtle px-1.5 py-0.5 text-[11px] font-mono text-fg-muted">
          ESC
        </kbd>
      </div>

      <!-- 分类过滤胶囊 -->
      <div class="flex items-center gap-2 px-4 py-2.5 border-b border-divider">
        <button
          v-for="cat in [
            { key: 'all', label: '全部' },
            { key: 'menu', label: '页面菜单' },
            { key: 'command', label: '快捷命令' },
            { key: 'data', label: '业务数据' },
          ]"
          :key="cat.key"
          type="button"
          class="rounded-full px-3 py-1 text-xs font-medium transition-colors"
          :class="
            activeCategory === cat.key
              ? 'bg-primary text-white'
              : 'bg-surface-subtle text-fg-muted hover:bg-hover hover:text-fg'
          "
          @click="activeCategory = cat.key as typeof activeCategory"
        >
          {{ cat.label }}
        </button>
        <span v-if="loadingData" class="ml-auto text-xs text-fg-muted">检索中...</span>
      </div>

      <!-- 结果列表 -->
      <NScrollbar style="max-height: 380px">
        <div v-if="groupedSections.length === 0" class="py-12 text-center text-sm text-fg-muted">
          未找到匹配的菜单、命令或数据
        </div>
        <div v-else class="p-2 space-y-3">
          <div v-for="section in groupedSections" :key="section.key">
            <div class="px-3 py-1 text-[11px] font-medium text-fg-muted">{{ section.label }}</div>
            <div class="space-y-0.5">
              <button
                v-for="item in section.items"
                :key="item.uid"
                type="button"
                class="flex w-full items-center justify-between gap-3 rounded-lg px-3 py-2 text-left transition-colors"
                :class="
                  getEntryFlatIndex(item.uid) === activeIndex
                    ? 'bg-primary-soft text-primary'
                    : 'text-fg hover:bg-hover'
                "
                @mouseenter="activeIndex = getEntryFlatIndex(item.uid)"
                @click="executeEntry(item)"
              >
                <div class="flex min-w-0 items-center gap-3">
                  <div
                    v-if="item.avatar"
                    class="flex h-7 w-7 shrink-0 items-center justify-center rounded-full bg-primary-soft text-xs font-semibold text-primary"
                  >
                    {{ item.title.slice(0, 1) }}
                  </div>
                  <AppIcon v-else :name="item.icon || 'Circle'" :size="16" />
                  <div class="min-w-0">
                    <div class="truncate text-sm font-medium">{{ item.title }}</div>
                    <div v-if="item.subtitle" class="truncate text-xs text-fg-muted">
                      {{ item.subtitle }}
                    </div>
                  </div>
                </div>
                <div class="flex shrink-0 items-center gap-2">
                  <span
                    v-if="item.badge"
                    class="rounded px-2 py-0.5 text-[11px]"
                    :class="
                      item.badge === '快捷动作'
                        ? 'bg-primary-soft text-primary'
                        : 'bg-surface-subtle text-fg-muted border border-border'
                    "
                  >
                    {{ item.badge }}
                  </span>
                  <span v-if="item.actionLabel" class="text-xs text-primary font-medium">
                    {{ item.actionLabel }} →
                  </span>
                  <kbd
                    v-if="getEntryFlatIndex(item.uid) === activeIndex && !item.actionLabel"
                    class="rounded border border-border bg-surface px-1.5 py-0.5 text-[11px] text-fg-muted"
                  >
                    ↵
                  </kbd>
                </div>
              </button>
            </div>
          </div>
        </div>
      </NScrollbar>

      <!-- 底部快捷键提示 -->
      <div class="flex items-center justify-between px-4 py-2.5 border-t border-divider bg-surface-subtle text-[11px] text-fg-muted">
        <div class="flex items-center gap-3">
          <span><kbd class="rounded border border-border bg-surface px-1">↑</kbd> <kbd class="rounded border border-border bg-surface px-1">↓</kbd> 切换</span>
          <span><kbd class="rounded border border-border bg-surface px-1">↵</kbd> 确认</span>
          <span><kbd class="rounded border border-border bg-surface px-1">Tab</kbd> 分类</span>
          <span><kbd class="rounded border border-border bg-surface px-1">ESC</kbd> 关闭</span>
        </div>
        <span>支持拼音首字母检索 (如 yhgl)</span>
      </div>
    </div>
  </NModal>
</template>
