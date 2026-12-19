<script setup lang="ts">
import { computed, h, nextTick, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { NDropdown, NScrollbar, type DropdownOption } from 'naive-ui'
import { useThemeStore } from '@/core/theme'
import { useTabsStore, type TabItem } from '@/core/router/tabs'
import AppIcon from '@/core/components/AppIcon.vue'

defineProps<{
  contentFullscreen: boolean
}>()

const emit = defineEmits<{
  (e: 'toggle-content-fullscreen'): void
}>()

const route = useRoute()
const router = useRouter()
const themeStore = useThemeStore()
const tabsStore = useTabsStore()

const tabStyle = computed(() => themeStore.state.tabStyle)

const contextMenuVisible = ref(false)
const contextMenuX = ref(0)
const contextMenuY = ref(0)
const contextTargetTab = ref<TabItem | null>(null)

function buildMenuOptions(targetPath: string): DropdownOption[] {
  const tabs = tabsStore.tabs
  const targetIdx = tabs.findIndex((t) => t.path === targetPath)
  const targetTab = targetIdx >= 0 ? tabs[targetIdx] : null
  const hasClosableOther = tabs.some((t) => !t.affix && t.path !== targetPath)
  const hasClosableLeft = targetIdx > 0 && tabs.slice(0, targetIdx).some((t) => !t.affix)
  const hasClosableRight =
    targetIdx >= 0 && tabs.slice(targetIdx + 1).some((t) => !t.affix)
  const hasClosableAny = tabs.some((t) => !t.affix)

  return [
    {
      label: '刷新当前页',
      key: 'refresh',
      icon: () => h(AppIcon, { name: 'RotateCw', size: 15 }),
    },
    {
      label: '关闭当前标签',
      key: 'close-current',
      disabled: !targetTab || Boolean(targetTab.affix),
      icon: () => h(AppIcon, { name: 'X', size: 15 }),
    },
    { type: 'divider', key: 'd1' },
    {
      label: '关闭其他标签',
      key: 'close-other',
      disabled: !hasClosableOther,
      icon: () => h(AppIcon, { name: 'XCircle', size: 15 }),
    },
    {
      label: '关闭左侧标签',
      key: 'close-left',
      disabled: !hasClosableLeft,
      icon: () => h(AppIcon, { name: 'ArrowLeftToLine', size: 15 }),
    },
    {
      label: '关闭右侧标签',
      key: 'close-right',
      disabled: !hasClosableRight,
      icon: () => h(AppIcon, { name: 'ArrowRightToLine', size: 15 }),
    },
    {
      label: '关闭全部标签',
      key: 'close-all',
      disabled: !hasClosableAny,
      icon: () => h(AppIcon, { name: 'Trash2', size: 15 }),
    },
  ]
}

const moreOptions = computed(() => buildMenuOptions(route.path))
const contextMenuOptions = computed(() =>
  buildMenuOptions(contextTargetTab.value?.path || route.path),
)

async function handleActionForTab(key: string, target: TabItem | null) {
  const targetPath = target?.path || route.path
  if (key === 'refresh') {
    if (target && target.path !== route.path) {
      await router.push(target.fullPath)
    }
    await tabsStore.refreshCurrentPage(router.currentRoute.value)
  } else if (key === 'close-current') {
    await tabsStore.closeTab(targetPath, router)
  } else if (key === 'close-other') {
    await tabsStore.closeOtherTabs(targetPath, router)
  } else if (key === 'close-left') {
    await tabsStore.closeLeftTabs(targetPath, router)
  } else if (key === 'close-right') {
    await tabsStore.closeRightTabs(targetPath, router)
  } else if (key === 'close-all') {
    await tabsStore.closeAllTabs(router)
  }
}

function handleMoreAction(key: string) {
  const current = tabsStore.tabs.find((t) => t.path === route.path) || null
  void handleActionForTab(key, current)
}

async function handleContextMenu(e: MouseEvent, tab: TabItem) {
  contextMenuVisible.value = false
  await nextTick()
  contextTargetTab.value = tab
  contextMenuX.value = e.clientX
  contextMenuY.value = e.clientY
  contextMenuVisible.value = true
}

function handleContextMenuSelect(key: string) {
  contextMenuVisible.value = false
  void handleActionForTab(key, contextTargetTab.value)
}

function getTabClass(path: string): string {
  const isActive = route.path === path
  if (tabStyle.value === 'card') {
    return isActive
      ? 'bg-surface text-primary border border-border border-b-surface rounded-t-lg font-medium'
      : 'text-fg-muted hover:text-fg hover:bg-hover rounded-t-lg border border-transparent'
  }
  if (tabStyle.value === 'pill') {
    return isActive
      ? 'bg-primary-soft text-primary rounded-full font-medium'
      : 'text-fg-muted hover:text-fg hover:bg-hover rounded-full'
  }
  // underline 默认
  return isActive
    ? 'text-primary border-b-2 border-primary font-medium'
    : 'text-fg-muted hover:text-fg border-b-2 border-transparent'
}
</script>

<template>
  <div class="flex h-[40px] shrink-0 items-center justify-between gap-2 border-b border-border bg-surface px-4 select-none">
    <!-- 左侧多标签滚动区 -->
    <NScrollbar x-scrollable class="flex-1">
      <div class="flex h-[40px] items-center gap-1.5">
        <div
          v-for="tab in tabsStore.tabs"
          :key="tab.path"
          class="group inline-flex h-[32px] shrink-0 cursor-pointer items-center gap-1.5 px-3 text-xs transition-colors"
          :class="getTabClass(tab.path)"
          @click="router.push(tab.fullPath)"
          @contextmenu.prevent="handleContextMenu($event, tab)"
        >
          <AppIcon
            v-if="themeStore.state.showTabIcon && tab.icon"
            :name="tab.icon"
            :size="14"
          />
          <span class="whitespace-nowrap">{{ tab.title }}</span>
          <button
            v-if="!tab.affix"
            type="button"
            class="ml-0.5 rounded p-0.5 text-fg-muted opacity-70 transition-colors hover:bg-hover hover:text-fg hover:opacity-100"
            @click.stop="tabsStore.closeTab(tab.path, router)"
          >
            <AppIcon name="X" :size="12" />
          </button>
        </div>
      </div>
    </NScrollbar>

    <!-- 右侧固定：方式 A 当前页面全屏 + 标签更多操作 -->
    <div class="flex shrink-0 items-center gap-1 border-l border-divider pl-2">
      <button
        type="button"
        class="inline-flex h-7 w-7 items-center justify-center rounded-md border border-border text-fg-muted transition-colors hover:bg-hover hover:text-fg"
        :title="contentFullscreen ? '退出页面全屏 (ESC)' : '当前页面全屏 (内容区最大化)'"
        @click="emit('toggle-content-fullscreen')"
      >
        <AppIcon :name="contentFullscreen ? 'Minimize2' : 'Maximize2'" :size="14" />
      </button>

      <NDropdown trigger="click" :options="moreOptions" @select="handleMoreAction">
        <button
          type="button"
          class="inline-flex h-7 w-7 items-center justify-center rounded-md border border-border text-fg-muted transition-colors hover:bg-hover hover:text-fg"
          title="标签更多操作"
        >
          <AppIcon name="ChevronDown" :size="14" />
        </button>
      </NDropdown>
    </div>

    <!-- 标签页右键菜单 -->
    <NDropdown
      placement="bottom-start"
      trigger="manual"
      :x="contextMenuX"
      :y="contextMenuY"
      :options="contextMenuOptions"
      :show="contextMenuVisible"
      @clickoutside="contextMenuVisible = false"
      @select="handleContextMenuSelect"
    />
  </div>
</template>
