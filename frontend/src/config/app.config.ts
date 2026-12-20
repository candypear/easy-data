export interface AppConfig {
  /** 应用名称 */
  appName: string
  /** Logo 短标题 */
  logoText: string
  /** 版权信息 */
  copyright: string
  /** 是否开启多标签页 */
  enableTabs: boolean
  /** 是否开启国际化 */
  enableI18n: boolean
  /** 全局 Mock 总开关 */
  enableMock: boolean
  /** 模块级 Mock 开关（当 enableMock 为 true 时生效，未配置默认 true） */
  mockModules: Record<string, boolean>
  /** 是否开启 Ctrl+K L3 业务数据检索 */
  enableGlobalDataSearch: boolean
  /** 是否显示顶栏设置抽屉入口 */
  showSettingsDrawer: boolean
  /** 权限路由模式：frontend 静态过滤 | backend 动态下发 */
  authMode: 'frontend' | 'backend'
}

export const appConfig: AppConfig = {
  appName: 'Easy Data',
  logoText: 'Easy Data',
  copyright: '© 2026 Easy Data',
  enableTabs: true,
  enableI18n: true,
  enableMock: true,
  mockModules: {
    auth: false,
    user: false,
    role: false,
    dept: false,
    menu: false,
    dict: false,
    message: false,
    article: true,
    dashboard: false,
    screen: true,
  },
  enableGlobalDataSearch: true,
  showSettingsDrawer: true,
  authMode: 'frontend',
}

/**
 * 判断指定业务模块是否启用 Mock
 */
export function isModuleMockEnabled(moduleKey?: string): boolean {
  if (!appConfig.enableMock) return false
  if (!moduleKey) return true
  return appConfig.mockModules[moduleKey] ?? true
}
