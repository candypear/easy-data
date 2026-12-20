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
    id: 'biz:request:create',
    title: '发起提数申请',
    keywords: ['fqsq', 'request', 'data'],
    icon: 'FilePlus2',
    badge: '快捷动作',
    permission: 'request:apply:add',
    handler: () => router.push({ path: '/request/my', query: { action: 'create' } }),
  })

  registerCommand({
    id: 'biz:workbench:open',
    title: '打开 SQL 工作台',
    keywords: ['sql', 'workbench', 'query'],
    icon: 'Terminal',
    badge: '快捷动作',
    permission: 'workbench:sql:access',
    handler: () => router.push('/export/workbench'),
  })

  registerCommand({
    id: 'biz:export:tasks',
    title: '查看导出任务池',
    keywords: ['dc', 'export', 'pool'],
    icon: 'Inbox',
    badge: '快捷动作',
    permission: 'export:task:list',
    handler: () => router.push('/export/tasks'),
  })

  registerCommand({
    id: 'biz:workflow:defs',
    title: '管理审批流定义',
    keywords: ['spl', 'workflow', 'designer'],
    icon: 'GitBranch',
    badge: '快捷动作',
    permission: 'workflow:def:list',
    handler: () => router.push('/workflow/definitions'),
  })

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
