import type { Router } from 'vue-router'
import { registerCommand, registerSearchProvider } from '@/core/search'
import { appConfig } from '@/config/app.config'
import { http } from '@/core/http'
import type { SearchResultItem } from '@/core/search'

let registered = false

/**
 * 业务层 Ctrl+K 快捷命令与 L3 异步检索源注册入口
 */
export function setupBusinessCommands(router: Router): void {
  if (registered) return
  registered = true

  registerCommand({
    id: 'biz:user:create',
    title: '快速新增用户',
    keywords: ['xzyh', 'xinzenghonghu', 'new user'],
    icon: 'UserPlus',
    badge: '快捷动作',
    permission: 'system:user:add',
    handler: () => router.push({ path: '/system/user', query: { action: 'create' } }),
  })

  registerCommand({
    id: 'biz:article:create',
    title: '发布新文章',
    keywords: ['fbwz', 'article', 'write'],
    icon: 'FilePlus2',
    badge: '快捷动作',
    permission: 'content:article:publish',
    handler: () => router.push('/content/article'),
  })

  registerCommand({
    id: 'biz:screen:open',
    title: '打开实时监控大屏',
    keywords: ['dp', 'screen', 'monitor'],
    icon: 'MonitorDot',
    badge: '快捷动作',
    permission: 'screen:monitor:view',
    handler: () => router.push('/screen/monitor'),
  })

  if (!appConfig.enableGlobalDataSearch) return

  registerSearchProvider({
    id: 'users',
    label: '用户',
    search: (keyword, signal) =>
      http.get<SearchResultItem[]>('/api/users/quick-search', { params: { keyword }, signal }),
  })

  registerSearchProvider({
    id: 'depts',
    label: '科室',
    search: (keyword, signal) =>
      http.get<SearchResultItem[]>('/api/depts/quick-search', { params: { keyword }, signal }),
  })

  registerSearchProvider({
    id: 'messages',
    label: '消息',
    search: (keyword, signal) =>
      http.get<SearchResultItem[]>('/api/messages/quick-search', { params: { keyword }, signal }),
  })
}
