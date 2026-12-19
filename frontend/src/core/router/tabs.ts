import { computed, nextTick, ref } from 'vue'
import { defineStore } from 'pinia'
import type { RouteLocationNormalizedLoaded, Router } from 'vue-router'
import { discrete } from '@/core/theme/discrete'

export interface TabItem {
  path: string
  fullPath: string
  name: string
  title: string
  icon?: string
  affix?: boolean
  keepAlive?: boolean
}

export const useTabsStore = defineStore(
  'admin-tabs',
  () => {
    const tabs = ref<TabItem[]>([
      {
        path: '/dashboard',
        fullPath: '/dashboard',
        name: 'Dashboard',
        title: '工作台',
        icon: 'LayoutDashboard',
        affix: true,
        keepAlive: true,
      },
    ])

    const isReloading = ref(false)
    const excludedKeepAlive = ref<string[]>([])

    const cachedNames = computed(() =>
      tabs.value
        .filter((t) => t.keepAlive !== false && t.name && !excludedKeepAlive.value.includes(t.name))
        .map((t) => t.name),
    )

    function addTab(route: RouteLocationNormalizedLoaded) {
      if (route.meta?.hideInTabs) return
      const name = String(route.name || '')
      if (!name) return
      const existing = tabs.value.find((t) => t.path === route.path)
      const item: TabItem = {
        path: route.path,
        fullPath: route.fullPath,
        name,
        title: String(route.meta?.title || name),
        icon: route.meta?.icon as string | undefined,
        affix: Boolean(route.meta?.affix),
        keepAlive: route.meta?.keepAlive !== false,
      }
      if (existing) {
        existing.fullPath = item.fullPath
        existing.title = item.title
        existing.icon = item.icon
      } else {
        tabs.value.push(item)
      }
    }

    async function closeTab(path: string, router: Router) {
      const idx = tabs.value.findIndex((t) => t.path === path)
      if (idx === -1) return
      const target = tabs.value[idx]
      if (target?.affix) return

      const currentPath = router.currentRoute.value.path
      tabs.value.splice(idx, 1)

      if (currentPath === path) {
        const nextTab = tabs.value[idx] || tabs.value[idx - 1] || tabs.value[0]
        if (nextTab) {
          await router.push(nextTab.fullPath)
        }
      }
    }

    async function closeOtherTabs(path: string, router: Router) {
      tabs.value = tabs.value.filter((t) => t.affix || t.path === path)
      if (router.currentRoute.value.path !== path) {
        const target = tabs.value.find((t) => t.path === path)
        if (target) await router.push(target.fullPath)
      }
    }

    async function closeLeftTabs(path: string, router?: Router) {
      const idx = tabs.value.findIndex((t) => t.path === path)
      if (idx <= 0) return
      const target = tabs.value[idx]
      tabs.value = tabs.value.filter((t, i) => t.affix || i >= idx)
      if (router && target && !tabs.value.some((t) => t.path === router.currentRoute.value.path)) {
        await router.push(target.fullPath)
      }
    }

    async function closeRightTabs(path: string, router?: Router) {
      const idx = tabs.value.findIndex((t) => t.path === path)
      if (idx === -1) return
      const target = tabs.value[idx]
      tabs.value = tabs.value.filter((t, i) => t.affix || i <= idx)
      if (router && target && !tabs.value.some((t) => t.path === router.currentRoute.value.path)) {
        await router.push(target.fullPath)
      }
    }

    async function closeAllTabs(router: Router) {
      tabs.value = tabs.value.filter((t) => t.affix)
      if (tabs.value.length === 0) {
        tabs.value.push({
          path: '/dashboard',
          fullPath: '/dashboard',
          name: 'Dashboard',
          title: '工作台',
          icon: 'LayoutDashboard',
          affix: true,
          keepAlive: true,
        })
      }
      const fallback = tabs.value[0]
      if (fallback && router.currentRoute.value.path !== fallback.path) {
        await router.push(fallback.fullPath)
      }
    }

    async function refreshCurrentPage(route: RouteLocationNormalizedLoaded) {
      const name = String(route.name || '')
      discrete.loadingBar.start()
      if (name && !excludedKeepAlive.value.includes(name)) {
        excludedKeepAlive.value.push(name)
      }
      isReloading.value = true
      await nextTick()
      await new Promise((r) => setTimeout(r, 120))
      isReloading.value = false
      excludedKeepAlive.value = excludedKeepAlive.value.filter((item) => item !== name)
      discrete.loadingBar.finish()
    }

    function resetTabs() {
      tabs.value = tabs.value.filter((t) => t.affix)
    }

    return {
      tabs,
      isReloading,
      cachedNames,
      addTab,
      closeTab,
      closeOtherTabs,
      closeLeftTabs,
      closeRightTabs,
      closeAllTabs,
      refreshCurrentPage,
      resetTabs,
    }
  },
  {
    persist: {
      key: 'adminpro-tabs',
      pick: ['tabs'],
    },
  },
)
