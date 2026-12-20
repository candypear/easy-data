import { reactive } from 'vue'
import { appConfig } from '@/config/app.config'
import { brandingApi, type SystemBranding } from '@/api/branding'

const FAVICON_LINK_ID = 'easy-data-dynamic-favicon'

export const brandingState = reactive<SystemBranding>({
  appName: appConfig.appName,
  logoText: appConfig.logoText,
  logoUrl: '',
  copyright: appConfig.copyright,
  hasCustomLogo: false,
})

let currentRouteTitle = ''

/**
 * 同步浏览器标题与动态 Favicon
 */
export function syncDocumentBranding(routeTitle?: string): void {
  if (typeof routeTitle === 'string') {
    currentRouteTitle = routeTitle
  }
  const appName = brandingState.appName || appConfig.appName
  document.title = currentRouteTitle ? `${currentRouteTitle} - ${appName}` : appName

  const existing = document.getElementById(FAVICON_LINK_ID) as HTMLLinkElement | null
  if (brandingState.logoUrl) {
    const link = existing ?? document.createElement('link')
    link.id = FAVICON_LINK_ID
    link.rel = 'icon'
    link.href = brandingState.logoUrl
    if (!existing) {
      document.head.appendChild(link)
    }
  } else if (existing) {
    existing.remove()
  }
}

/**
 * 应用后端返回的品牌配置并立即刷新文档标题与图标
 */
export function applyBranding(data: Partial<SystemBranding>): void {
  brandingState.appName = data.appName?.trim() || appConfig.appName
  brandingState.logoText = data.logoText?.trim() || brandingState.appName
  brandingState.logoUrl = data.logoUrl || ''
  brandingState.copyright = data.copyright ?? appConfig.copyright
  brandingState.hasCustomLogo = Boolean(data.hasCustomLogo && data.logoUrl)
  syncDocumentBranding()
}

/**
 * 启动时静默拉取系统品牌配置（失败时回退至 appConfig 默认值）
 */
export async function loadBranding(): Promise<void> {
  try {
    const data = await brandingApi.get()
    if (data) {
      applyBranding(data)
    }
  } catch {
    syncDocumentBranding()
  }
}
