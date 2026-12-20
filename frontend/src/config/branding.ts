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
 * 估算文本视觉宽度（中文等全角字符记 2，ASCII 记 1.15，空格记 0.6）
 */
export function estimateTextUnits(text: string): number {
  let units = 0
  for (const ch of text) {
    if (ch === ' ') units += 0.6
    else if (ch.charCodeAt(0) > 127) units += 2
    else units += 1.15
  }
  return units
}

/**
 * 拆分品牌短标题（支持手动换行呈现“主标题 + 副标题”层级）
 */
export function parseBrandLines(text: string): { primary: string; secondary: string } {
  const normalized = text.replace(/\r\n/g, '\n').trim()
  const idx = normalized.indexOf('\n')
  if (idx < 0) {
    return { primary: normalized, secondary: '' }
  }
  return {
    primary: normalized.slice(0, idx).trim(),
    secondary: normalized.slice(idx + 1).replace(/\n+/g, ' ').trim(),
  }
}

/**
 * 根据标题长度自适应侧边栏/顶栏字号，优先单行清晰展示，超长时均衡两行折行
 */
export function getBrandTitleClass(text: string, variant: 'sidebar' | 'header' = 'sidebar'): string {
  const units = estimateTextUnits(text)
  if (variant === 'header') {
    if (units <= 14) return 'text-[16px] leading-none whitespace-nowrap'
    if (units <= 26) return 'text-[15px] leading-tight whitespace-nowrap'
    return 'text-[13px] leading-[1.3] [text-wrap:balance] line-clamp-2'
  }
  if (units <= 12) return 'text-[17px] leading-none whitespace-nowrap'
  if (units <= 18) return 'text-[15px] leading-tight whitespace-nowrap'
  if (units <= 25) return 'text-[13.5px] leading-tight whitespace-nowrap'
  return 'text-[12.5px] leading-[1.35] [text-wrap:balance] line-clamp-2'
}

/**
 * 同步浏览器标题与动态 Favicon
 */
export function syncDocumentBranding(routeTitle?: string): void {
  if (typeof routeTitle === 'string') {
    currentRouteTitle = routeTitle
  }
  const appName = (brandingState.appName || appConfig.appName).replace(/\s*\n\s*/g, ' ').trim()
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
