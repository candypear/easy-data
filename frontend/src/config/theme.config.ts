export type AppearanceMode = 'light' | 'dark' | 'system'
export type NavLayoutMode = 'side' | 'top' | 'mixed' | 'double-side'
export type TabStyleMode = 'card' | 'underline' | 'pill'
export type PageTransitionMode = 'fade' | 'fade-slide' | 'fade-bottom' | 'fade-scale'

export interface PresetColor {
  key: string
  label: string
  primary: string
  darkPrimary: string
}

export const PRESET_COLORS: PresetColor[] = [
  { key: 'blue', label: '科技蓝', primary: '#2563EB', darkPrimary: '#3B82F6' },
  { key: 'indigo', label: '靛蓝 Indigo', primary: '#4F46E5', darkPrimary: '#6366F1' },
  { key: 'emerald', label: '翡翠绿 Emerald', primary: '#10B981', darkPrimary: '#34D399' },
  { key: 'cyan', label: '青碧 Cyan', primary: '#0891B2', darkPrimary: '#22D3EE' },
  { key: 'amber', label: '琥珀橙 Amber', primary: '#D97706', darkPrimary: '#FBBF24' },
  { key: 'rose', label: '玫瑰红 Rose', primary: '#E11D48', darkPrimary: '#FB7185' },
  { key: 'violet', label: '紫罗兰 Violet', primary: '#7C3AED', darkPrimary: '#A78BFA' },
]

export interface ThemeConfig {
  appearance: AppearanceMode
  primaryKey: string
  layout: NavLayoutMode
  tabStyle: TabStyleMode
  showBreadcrumb: boolean
  showBreadcrumbIcon: boolean
  showTabs: boolean
  showTabIcon: boolean
  enableTransition: boolean
  transitionName: PageTransitionMode
  sidebarCollapsed: boolean
}

export const defaultThemeConfig: ThemeConfig = {
  appearance: 'light',
  primaryKey: 'blue',
  layout: 'side',
  tabStyle: 'underline',
  showBreadcrumb: true,
  showBreadcrumbIcon: true,
  showTabs: true,
  showTabIcon: true,
  enableTransition: true,
  transitionName: 'fade-slide',
  sidebarCollapsed: false,
}
