import { computed } from 'vue'
import { createI18n } from 'vue-i18n'
import { zhCN, dateZhCN, enUS, dateEnUS } from 'naive-ui'
import zhMessages from '@/locales/zh-CN'
import enMessages from '@/locales/en-US'

export type AppLocale = 'zh-CN' | 'en-US'

const STORAGE_KEY = 'adminpro-locale'

function getInitialLocale(): AppLocale {
  if (typeof localStorage !== 'undefined') {
    const saved = localStorage.getItem(STORAGE_KEY)
    if (saved === 'zh-CN' || saved === 'en-US') return saved
  }
  return 'zh-CN'
}

export const i18n = createI18n({
  legacy: false,
  locale: getInitialLocale(),
  fallbackLocale: 'zh-CN',
  messages: {
    'zh-CN': zhMessages,
    'en-US': enMessages,
  },
})

export const currentLocale = computed<AppLocale>({
  get: () => i18n.global.locale.value as AppLocale,
  set: (val) => {
    i18n.global.locale.value = val
    if (typeof localStorage !== 'undefined') {
      localStorage.setItem(STORAGE_KEY, val)
    }
  },
})

export function toggleLocale(): AppLocale {
  const next: AppLocale = currentLocale.value === 'zh-CN' ? 'en-US' : 'zh-CN'
  currentLocale.value = next
  return next
}

export const naiveLocale = computed(() => (currentLocale.value === 'zh-CN' ? zhCN : enUS))
export const naiveDateLocale = computed(() =>
  currentLocale.value === 'zh-CN' ? dateZhCN : dateEnUS,
)
