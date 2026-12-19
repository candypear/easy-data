import type { Router } from 'vue-router'
import { useThemeStore } from '@/core/theme'
import { useTabsStore } from '@/core/router/tabs'
import { clearDictCache } from '@/core/dict'
import { discrete } from '@/core/theme/discrete'
import { registerCommand } from './index'

export function registerSystemCommands(options: {
  router: Router
  openSettings: () => void
  toggleContentFullscreen: () => void
  toggleBrowserFullscreen: () => void
}) {
  const themeStore = useThemeStore()
  const tabsStore = useTabsStore()

  registerCommand({
    id: 'sys:refresh-page',
    title: '刷新当前页面',
    keywords: ['sxdqym', 'refresh', 'reload'],
    icon: 'RotateCw',
    badge: '系统命令',
    handler: () => tabsStore.refreshCurrentPage(options.router.currentRoute.value),
  })

  registerCommand({
    id: 'sys:browser-fullscreen',
    title: '切换浏览器全屏',
    keywords: ['llqqp', 'fullscreen', 'f11'],
    icon: 'Maximize',
    badge: '系统命令',
    handler: () => options.toggleBrowserFullscreen(),
  })

  registerCommand({
    id: 'sys:content-fullscreen',
    title: '切换当前页全屏',
    keywords: ['dqyqp', 'maximize', 'content'],
    icon: 'Maximize2',
    badge: '系统命令',
    handler: () => options.toggleContentFullscreen(),
  })

  registerCommand({
    id: 'sys:toggle-dark',
    title: '切换暗黑模式',
    keywords: ['qhahms', 'dark', 'theme'],
    icon: 'Moon',
    badge: '系统命令',
    handler: () => themeStore.toggleDark(),
  })

  registerCommand({
    id: 'sys:open-settings',
    title: '打开系统偏好设置',
    keywords: ['xtsz', 'settings', 'theme'],
    icon: 'Settings',
    badge: '系统命令',
    handler: () => options.openSettings(),
  })

  registerCommand({
    id: 'sys:clear-dict-cache',
    title: '刷新全局字典缓存',
    keywords: ['zdhc', 'dict', 'cache'],
    icon: 'BookOpen',
    badge: '系统命令',
    handler: () => {
      clearDictCache()
      discrete.message.success('已清空全局字典缓存，将在下次访问时自动重新拉取')
    },
  })
}
