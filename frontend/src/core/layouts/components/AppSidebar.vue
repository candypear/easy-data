<script setup lang="ts">
import { computed, h } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { NMenu, NScrollbar, type MenuOption } from 'naive-ui'
import { brandingState, getBrandTitleClass, parseBrandLines } from '@/config/branding'
import { useAuthStore, type MenuNode } from '@/core/auth'
import { useThemeStore } from '@/core/theme'
import { useNotificationStore } from '@/core/notification'
import AppIcon from '@/core/components/AppIcon.vue'

const props = withDefaults(
  defineProps<{
    mode?: 'side' | 'mixed' | 'double-side'
    activeTopKey?: string
  }>(),
  {
    mode: 'side',
    activeTopKey: '',
  },
)

const emit = defineEmits<{
  (e: 'update:activeTopKey', key: string): void
}>()

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()
const themeStore = useThemeStore()
const notificationStore = useNotificationStore()

const brandLines = computed(() => parseBrandLines(brandingState.logoText))
const sidebarTitleClass = computed(() =>
  brandLines.value.secondary
    ? 'text-[15px] leading-tight whitespace-nowrap truncate'
    : getBrandTitleClass(brandLines.value.primary, 'sidebar'),
)
const brandTooltip = computed(() => brandingState.logoText.replace(/\s*\n\s*/g, ' ').trim())

const visibleMenus = computed(() =>
  authStore.menus.filter((m) => m.visible && m.status === 1),
)

const currentDoubleSideParent = computed(() => {
  if (props.mode !== 'double-side' && props.mode !== 'mixed') return null
  const found = visibleMenus.value.find(
    (m) => m.path === props.activeTopKey || m.children?.some((c) => route.path.startsWith(c.path)),
  )
  return found ?? visibleMenus.value[0] ?? null
})

const displayTree = computed<MenuNode[]>(() => {
  if (props.mode === 'side') return visibleMenus.value
  const parent = currentDoubleSideParent.value
  if (!parent) return []
  return parent.children?.length ? parent.children.filter((c) => c.visible && c.status === 1) : [parent]
})

function renderLabel(node: MenuNode) {
  if (node.path === '/message' && notificationStore.unreadCount > 0) {
    return h('div', { class: 'flex items-center justify-between w-full gap-2' }, [
      h('span', null, node.title),
      h(
        'span',
        {
          class:
            'tabular-nums inline-flex h-4 min-w-4 items-center justify-center rounded-full bg-rose-500 px-1.5 text-[11px] font-medium text-white',
        },
        String(notificationStore.unreadCount),
      ),
    ])
  }
  return node.title
}

function toMenuOptions(nodes: MenuNode[]): MenuOption[] {
  return nodes
    .filter((n) => n.visible && n.status === 1)
    .map((node) => {
      const visibleChildren = node.children?.filter((c) => c.visible && c.status === 1) ?? []
      return {
        label: () => renderLabel(node),
        key: node.path || node.id,
        icon: () => h(AppIcon, { name: node.icon || 'Circle', size: 17 }),
        children: visibleChildren.length > 0 ? toMenuOptions(visibleChildren) : undefined,
      }
    })
}

const menuOptions = computed(() => toMenuOptions(displayTree.value))

function handleSelect(key: string) {
  if (key.startsWith('http')) {
    window.open(key, '_blank', 'noopener')
    return
  }
  void router.push(key)
}
</script>

<template>
  <!-- 双栏侧边模式 -->
  <aside
    v-if="mode === 'double-side'"
    class="flex h-full shrink-0 border-r border-border bg-surface select-none"
  >
    <!-- 第一栏：窄一级图标栏 -->
    <div class="flex w-[64px] flex-col items-center border-r border-divider pt-3">
      <button
        type="button"
        class="mb-2 flex h-9 w-9 shrink-0 items-center justify-center rounded-xl bg-primary text-white shadow-sm cursor-pointer"
        @click="router.push('/dashboard')"
      >
        <AppIcon name="Hexagon" :size="20" />
      </button>
      <NScrollbar class="flex-1 min-h-0 w-full" content-class="flex flex-col items-center gap-2 pb-3">
        <button
          v-for="item in visibleMenus"
          :key="item.id"
          type="button"
          class="flex w-12 flex-col items-center gap-1 rounded-lg py-2 text-[11px] transition-colors"
          :class="
            currentDoubleSideParent?.id === item.id
              ? 'bg-primary-soft text-primary font-medium'
              : 'text-fg-muted hover:bg-hover hover:text-fg'
          "
          @click="
            emit('update:activeTopKey', item.path);
            if (!item.children?.length) handleSelect(item.path)
          "
        >
          <AppIcon :name="item.icon || 'Circle'" :size="18" />
          <span class="truncate max-w-[44px]">{{ item.title.slice(0, 2) }}</span>
        </button>
      </NScrollbar>
    </div>

    <!-- 第二栏：子菜单栏 -->
    <div
      v-if="!themeStore.state.sidebarCollapsed"
      class="flex w-[176px] flex-col"
    >
      <div class="flex min-h-[56px] items-center px-4 py-2 border-b border-divider font-semibold text-[15px] leading-tight text-fg [text-wrap:balance]">
        {{ currentDoubleSideParent?.title || brandTooltip }}
      </div>
      <NScrollbar class="flex-1 min-h-0" content-class="py-2">
        <NMenu
          :value="route.path"
          :options="menuOptions"
          :indent="18"
          @update:value="handleSelect"
        />
      </NScrollbar>
    </div>
  </aside>

  <!-- 标准侧边 / 混合侧边 -->
  <aside
    v-else
    class="flex h-full shrink-0 flex-col border-r border-border bg-surface transition-all duration-200 select-none"
    :style="{ width: themeStore.state.sidebarCollapsed ? '64px' : '256px' }"
  >
    <div
      v-if="mode === 'side'"
      class="flex min-h-[56px] shrink-0 items-center gap-2 py-2.5 cursor-pointer"
      :class="themeStore.state.sidebarCollapsed ? 'justify-center px-2' : 'px-3'"
      :title="brandTooltip"
      @click="router.push('/dashboard')"
    >
      <div
        class="flex h-8 w-8 shrink-0 items-center justify-center overflow-hidden rounded-lg"
        :class="brandingState.logoUrl ? 'bg-transparent' : 'bg-primary text-white shadow-sm'"
      >
        <img
          v-if="brandingState.logoUrl"
          :src="brandingState.logoUrl"
          alt="Logo"
          class="h-full w-full object-contain"
        />
        <AppIcon v-else name="Hexagon" :size="18" />
      </div>
      <div v-if="!themeStore.state.sidebarCollapsed" class="min-w-0 flex-1">
        <div class="font-bold tracking-tight text-fg" :class="sidebarTitleClass">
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
    <div
      v-else
      class="flex h-[56px] shrink-0 items-center px-4 border-b border-divider text-sm font-semibold text-fg"
    >
      <span v-if="!themeStore.state.sidebarCollapsed">{{ currentDoubleSideParent?.title || '菜单导航' }}</span>
      <AppIcon v-else :name="currentDoubleSideParent?.icon || 'Menu'" :size="18" />
    </div>

    <NScrollbar class="flex-1 min-h-0" content-class="py-2">
      <NMenu
        :value="route.path"
        :collapsed="themeStore.state.sidebarCollapsed"
        :collapsed-width="64"
        :collapsed-icon-size="18"
        :options="menuOptions"
        :indent="20"
        default-expand-all
        @update:value="handleSelect"
      />
    </NScrollbar>
  </aside>
</template>
