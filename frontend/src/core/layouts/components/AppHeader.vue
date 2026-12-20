<script setup lang="ts">
import { computed, h } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useFullscreen } from '@vueuse/core'
import { NDropdown, NMenu, type MenuOption } from 'naive-ui'
import { appConfig } from '@/config/app.config'
import { brandingState, getBrandTitleClass, parseBrandLines } from '@/config/branding'
import { useAuthStore, type MenuNode } from '@/core/auth'
import { useThemeStore } from '@/core/theme'
import { toggleLocale, currentLocale } from '@/core/i18n'
import { useTabsStore } from '@/core/router/tabs'
import { useSearchPalette } from '@/core/search'
import NotificationPopover from '@/core/notification/NotificationPopover.vue'
import AppIcon from '@/core/components/AppIcon.vue'

const props = defineProps<{
  contentFullscreen: boolean
  activeTopKey?: string
}>()

const emit = defineEmits<{
  (e: 'open-settings'): void
  (e: 'toggle-content-fullscreen'): void
  (e: 'update:activeTopKey', key: string): void
}>()

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()
const themeStore = useThemeStore()
const tabsStore = useTabsStore()
const searchPalette = useSearchPalette()
const { isFullscreen: isBrowserFullscreen, toggle: toggleBrowserFullscreen } = useFullscreen()

const showTabsBar = computed(() => appConfig.enableTabs && themeStore.state.showTabs)
const brandLines = computed(() => parseBrandLines(brandingState.logoText))
const headerTitleClass = computed(() =>
  brandLines.value.secondary
    ? 'text-[15.5px] leading-tight whitespace-nowrap truncate'
    : getBrandTitleClass(brandLines.value.primary, 'header'),
)
const brandTooltip = computed(() => brandingState.logoText.replace(/\s*\n\s*/g, ' ').trim())

const visibleTopMenus = computed(() =>
  authStore.menus.filter((m) => m.visible && m.status === 1),
)

function toTopMenuOptions(nodes: MenuNode[]): MenuOption[] {
  return nodes.map((node) => ({
    label: node.title,
    key: node.path || node.id,
    icon: () => h(AppIcon, { name: node.icon || 'Circle', size: 16 }),
    children:
      themeStore.state.layout === 'top' && node.children?.length
        ? toTopMenuOptions(node.children.filter((c) => c.visible && c.status === 1))
        : undefined,
  }))
}

const topMenuOptions = computed(() => toTopMenuOptions(visibleTopMenus.value))

const activeTopMenuKey = computed(() => {
  if (themeStore.state.layout === 'mixed') {
    if (props.activeTopKey) return props.activeTopKey
    const match = visibleTopMenus.value.find(
      (m) => m.path === route.path || m.children?.some((c) => route.path.startsWith(c.path)),
    )
    return match?.path || visibleTopMenus.value[0]?.path || ''
  }
  return route.path
})

function handleTopMenuSelect(key: string) {
  if (themeStore.state.layout === 'mixed') {
    emit('update:activeTopKey', key)
    const target = visibleTopMenus.value.find((m) => m.path === key)
    const firstChild = target?.children?.find((c) => c.visible && c.status === 1)
    if (firstChild) {
      void router.push(firstChild.path)
      return
    }
  }
  void router.push(key)
}

const breadcrumbs = computed(() => {
  const items: Array<{ title: string; icon?: string }> = []
  const parentTitle = route.meta?.parentTitle as string | undefined
  if (parentTitle) {
    items.push({ title: parentTitle, icon: 'Settings' })
  }
  const title = route.meta?.title as string | undefined
  if (title) {
    items.push({ title, icon: route.meta?.icon as string | undefined })
  }
  return items
})

const fullscreenDropdownOptions = [
  { label: '浏览器全屏 (F11)', key: 'browser', icon: () => h(AppIcon, { name: 'Maximize', size: 15 }) },
  { label: '当前页面全屏 (内容最大化)', key: 'content', icon: () => h(AppIcon, { name: 'Expand', size: 15 }) },
]

function handleFullscreenSelect(key: string) {
  if (key === 'browser') {
    void toggleBrowserFullscreen()
  } else if (key === 'content') {
    emit('toggle-content-fullscreen')
  }
}

const userMenuOptions = computed(() => [
  { label: '个人中心', key: 'profile', icon: () => h(AppIcon, { name: 'User', size: 15 }) },
  { label: '修改密码', key: 'password', icon: () => h(AppIcon, { name: 'KeyRound', size: 15 }) },
  { type: 'divider', key: 'd1' },
  { label: '模拟 Token 过期 (401并发刷新)', key: 'expire-token', icon: () => h(AppIcon, { name: 'RefreshCw', size: 15 }) },
  { type: 'divider', key: 'd2' },
  { label: '退出登录', key: 'logout', icon: () => h(AppIcon, { name: 'LogOut', size: 15 }) },
])

async function handleUserMenuSelect(key: string) {
  if (key === 'profile') {
    await router.push('/profile')
  } else if (key === 'password') {
    await router.push({ path: '/profile', query: { tab: 'security' } })
  } else if (key === 'expire-token') {
    authStore.simulateAccessTokenExpired()
    // 触发一次并行请求以演示并发 401 自动无感刷新队列
    await authStore.fetchProfileAndMenus()
  } else if (key === 'logout') {
    await authStore.logout()
    tabsStore.resetTabs()
    await router.push('/login')
  }
}
</script>

<template>
  <header class="flex min-h-[56px] shrink-0 items-center justify-between gap-4 border-b border-border bg-surface px-4 select-none">
    <!-- 左侧：Logo(上下/混合模式) + 折叠按钮 + 面包屑 / 顶栏菜单 -->
    <div class="flex min-w-0 flex-1 items-center gap-3">
      <div
        v-if="themeStore.state.layout === 'top' || themeStore.state.layout === 'mixed'"
        class="flex shrink-0 max-w-[420px] items-center gap-2 mr-2 py-1.5 cursor-pointer"
        :title="brandTooltip"
        @click="router.push('/dashboard')"
      >
        <div
          class="flex h-8 w-8 shrink-0 items-center justify-center overflow-hidden rounded-lg"
          :class="brandingState.logoUrl ? 'bg-transparent' : 'bg-primary text-white'"
        >
          <img
            v-if="brandingState.logoUrl"
            :src="brandingState.logoUrl"
            alt="Logo"
            class="h-full w-full object-contain"
          />
          <AppIcon v-else name="Hexagon" :size="18" />
        </div>
        <div class="min-w-0">
          <div class="font-bold tracking-tight text-fg" :class="headerTitleClass">
            {{ brandLines.primary }}
          </div>
          <div
            v-if="brandLines.secondary"
            class="mt-0.5 truncate text-[12px] font-medium leading-tight tracking-wide text-fg-muted"
          >
            {{ brandLines.secondary }}
          </div>
        </div>
      </div>

      <button
        v-if="themeStore.state.layout !== 'top'"
        type="button"
        class="inline-flex h-8 w-8 shrink-0 items-center justify-center rounded-lg text-fg-muted transition-colors hover:bg-hover hover:text-fg"
        title="展开/收起侧边栏"
        @click="themeStore.state.sidebarCollapsed = !themeStore.state.sidebarCollapsed"
      >
        <AppIcon :name="themeStore.state.sidebarCollapsed ? 'PanelLeftOpen' : 'PanelLeftClose'" :size="18" />
      </button>

      <!-- 上下/混合模式横向菜单 -->
      <div
        v-if="themeStore.state.layout === 'top' || themeStore.state.layout === 'mixed'"
        class="min-w-0 flex-1 overflow-x-auto"
      >
        <NMenu
          mode="horizontal"
          :value="activeTopMenuKey"
          :options="topMenuOptions"
          @update:value="handleTopMenuSelect"
        />
      </div>

      <!-- 面包屑导航 -->
      <nav
        v-else-if="themeStore.state.showBreadcrumb"
        class="flex items-center gap-2 text-sm overflow-hidden"
      >
        <template v-for="(item, idx) in breadcrumbs" :key="item.title">
          <span v-if="idx > 0" class="text-fg-muted">/</span>
          <span
            class="inline-flex items-center gap-1.5 truncate"
            :class="idx === breadcrumbs.length - 1 ? 'font-medium text-fg' : 'text-fg-muted'"
          >
            <AppIcon
              v-if="themeStore.state.showBreadcrumbIcon && item.icon"
              :name="item.icon"
              :size="15"
            />
            <span>{{ item.title }}</span>
          </span>
        </template>
      </nav>
    </div>

    <!-- 右侧固定 8 项顺序：[搜索 Ctrl+K] → ↻ 刷新 → ⛶ 浏览器全屏 → ◐ 明暗 → 中/En → 🔔 消息 → ⚙️ 设置 → 👤 头像 -->
    <div class="flex shrink-0 items-center gap-1.5">
      <!-- 1. 搜索 Ctrl+K -->
      <button
        type="button"
        class="hidden sm:inline-flex h-8 w-44 items-center justify-between rounded-lg border border-border bg-surface-subtle px-2.5 text-xs text-fg-muted transition-colors hover:border-primary/40 hover:text-fg"
        @click="searchPalette.open()"
      >
        <span class="inline-flex items-center gap-1.5">
          <AppIcon name="Search" :size="14" />
          <span>搜索菜单...</span>
        </span>
        <kbd class="rounded border border-border bg-surface px-1.5 py-0.5 text-[10px] font-mono">Ctrl K</kbd>
      </button>
      <button
        type="button"
        class="sm:hidden inline-flex h-8 w-8 items-center justify-center rounded-lg text-fg-muted hover:bg-hover hover:text-fg"
        title="搜索 Ctrl+K"
        @click="searchPalette.open()"
      >
        <AppIcon name="Search" :size="17" />
      </button>

      <!-- 2. 刷新当前页 -->
      <button
        type="button"
        class="inline-flex h-8 w-8 items-center justify-center rounded-lg text-fg-muted transition-colors hover:bg-hover hover:text-fg"
        title="刷新当前页"
        @click="tabsStore.refreshCurrentPage(route)"
      >
        <AppIcon name="RotateCw" :size="17" />
      </button>

      <!-- 3. 浏览器全屏（当多标签栏关闭时合并显示双全屏下拉） -->
      <NDropdown
        v-if="!showTabsBar"
        trigger="hover"
        :options="fullscreenDropdownOptions"
        @select="handleFullscreenSelect"
      >
        <button
          type="button"
          class="inline-flex h-8 w-8 items-center justify-center rounded-lg text-fg-muted transition-colors hover:bg-hover hover:text-fg"
          title="全屏选项"
          @click="toggleBrowserFullscreen()"
        >
          <AppIcon :name="isBrowserFullscreen ? 'Minimize2' : 'Maximize'" :size="17" />
        </button>
      </NDropdown>
      <button
        v-else
        type="button"
        class="inline-flex h-8 w-8 items-center justify-center rounded-lg text-fg-muted transition-colors hover:bg-hover hover:text-fg"
        title="浏览器全屏"
        @click="toggleBrowserFullscreen()"
      >
        <AppIcon :name="isBrowserFullscreen ? 'Minimize2' : 'Maximize'" :size="17" />
      </button>

      <!-- 4. 明暗切换 -->
      <button
        type="button"
        class="inline-flex h-8 w-8 items-center justify-center rounded-lg text-fg-muted transition-colors hover:bg-hover hover:text-fg"
        title="切换明暗主题"
        @click="themeStore.toggleDark()"
      >
        <AppIcon :name="themeStore.isDark ? 'Sun' : 'Moon'" :size="17" />
      </button>

      <!-- 5. 中/En 国际化 -->
      <button
        v-if="appConfig.enableI18n"
        type="button"
        class="inline-flex h-8 items-center justify-center rounded-lg px-2 text-xs font-medium text-fg-muted transition-colors hover:bg-hover hover:text-fg"
        title="切换语言"
        @click="toggleLocale()"
      >
        {{ currentLocale === 'zh-CN' ? '中/En' : 'En/中' }}
      </button>

      <!-- 6. 消息铃铛浮层 -->
      <NotificationPopover />

      <!-- 7. 设置齿轮 -->
      <button
        v-if="appConfig.showSettingsDrawer"
        type="button"
        class="inline-flex h-8 w-8 items-center justify-center rounded-lg text-fg-muted transition-colors hover:bg-hover hover:text-fg"
        title="系统偏好设置"
        @click="emit('open-settings')"
      >
        <AppIcon name="Settings" :size="17" />
      </button>

      <!-- 8. 头像下拉 -->
      <NDropdown trigger="click" :options="userMenuOptions" @select="handleUserMenuSelect">
        <button
          type="button"
          class="flex items-center gap-2 rounded-lg py-1 pl-1.5 pr-2 text-sm text-fg transition-colors hover:bg-hover"
        >
          <img
            v-if="authStore.user?.avatar"
            :src="authStore.user.avatar"
            alt="avatar"
            class="h-7 w-7 rounded-full object-cover border border-border"
          />
          <div
            v-else
            class="flex h-7 w-7 items-center justify-center rounded-full bg-primary-soft text-xs font-semibold text-primary"
          >
            {{ authStore.user?.name?.slice(0, 1) || '管' }}
          </div>
          <span class="hidden md:inline max-w-24 truncate font-medium">
            {{ authStore.user?.name || '管理员' }}
          </span>
          <AppIcon name="ChevronDown" :size="14" class="text-fg-muted" />
        </button>
      </NDropdown>
    </div>
  </header>
</template>
