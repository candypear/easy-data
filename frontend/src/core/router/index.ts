import { createRouter, createWebHistory } from 'vue-router'
import { appConfig } from '@/config/app.config'
import { useAuthStore } from '@/core/auth'
import { discrete } from '@/core/theme/discrete'
import { staticRoutes } from './routes'
import { useTabsStore } from './tabs'

const RECENT_PAGES_KEY = 'adminpro-recent-pages'

export function recordRecentPage(path: string, title: string, icon?: string) {
  if (typeof localStorage === 'undefined' || !path || path === '/login') return
  try {
    const raw = localStorage.getItem(RECENT_PAGES_KEY)
    const list: Array<{ path: string; title: string; icon?: string }> = raw ? JSON.parse(raw) : []
    const filtered = list.filter((item) => item.path !== path)
    filtered.unshift({ path, title, icon })
    localStorage.setItem(RECENT_PAGES_KEY, JSON.stringify(filtered.slice(0, 5)))
  } catch {
    // ignore storage errors
  }
}

export function getRecentPages(): Array<{ path: string; title: string; icon?: string }> {
  if (typeof localStorage === 'undefined') return []
  try {
    const raw = localStorage.getItem(RECENT_PAGES_KEY)
    return raw ? JSON.parse(raw) : []
  } catch {
    return []
  }
}

export const router = createRouter({
  history: createWebHistory(),
  routes: staticRoutes,
})

router.beforeEach(async (to) => {
  try {
    discrete.loadingBar.start()
  } catch {
    // ignore loading bar errors so navigation never stalls
  }
  const authStore = useAuthStore()

  if (to.meta?.public) {
    if (to.path === '/login' && authStore.isAuthenticated) {
      return '/dashboard'
    }
    return true
  }

  if (!authStore.isAuthenticated) {
    return {
      path: '/login',
      query: { redirect: to.fullPath },
    }
  }

  if (!authStore.routesLoaded) {
    try {
      await authStore.fetchProfileAndMenus()
    } catch {
      authStore.clearAuth()
      return {
        path: '/login',
        query: { redirect: to.fullPath },
      }
    }
  }

  const requiredPerm = to.meta?.permission as string | string[] | undefined
  if (requiredPerm && !authStore.hasPermission(requiredPerm)) {
    return {
      path: '/403',
      query: { from: to.fullPath },
    }
  }

  return true
})

router.afterEach((to) => {
  discrete.loadingBar.finish()
  const title = String(to.meta?.title || '')
  document.title = title ? `${title} - ${appConfig.appName}` : appConfig.appName

  if (!to.meta?.public) {
    const tabsStore = useTabsStore()
    tabsStore.addTab(to)
    if (!to.meta?.hideInTabs && to.path !== '/403' && to.path !== '/404') {
      recordRecentPage(to.path, title || to.path, to.meta?.icon as string | undefined)
    }
  }
})

router.onError(() => {
  discrete.loadingBar.error()
})
