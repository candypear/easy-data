import { computed, reactive, watchEffect } from 'vue'
import { defineStore } from 'pinia'
import { darkTheme, type GlobalThemeOverrides } from 'naive-ui'
import { usePreferredDark } from '@vueuse/core'
import {
  defaultThemeConfig,
  PRESET_COLORS,
  type AppearanceMode,
  type NavLayoutMode,
  type PageTransitionMode,
  type TabStyleMode,
  type ThemeConfig,
} from '@/config/theme.config'

const UI_FONT_FAMILY =
  '"PingFang SC", "HarmonyOS_Regular", "Helvetica Neue", "Microsoft YaHei", sans-serif'

function hexToRgb(hex: string): [number, number, number] {
  const clean = hex.replace('#', '')
  const num = parseInt(clean, 16)
  return [(num >> 16) & 255, (num >> 8) & 255, num & 255]
}

function adjustHex(hex: string, amount: number): string {
  const [r, g, b] = hexToRgb(hex)
  const clamp = (v: number) => Math.max(0, Math.min(255, v))
  const toHex = (v: number) => clamp(Math.round(v)).toString(16).padStart(2, '0')
  return `#${toHex(r + amount)}${toHex(g + amount)}${toHex(b + amount)}`
}

export const useThemeStore = defineStore(
  'admin-theme',
  () => {
    const preferredDark = usePreferredDark()

    const appearance = computed({
      get: () => state.appearance,
      set: (val: AppearanceMode) => {
        state.appearance = val
      },
    })

    const state = reactive<ThemeConfig>({ ...defaultThemeConfig })

    const isDark = computed(() => {
      if (state?.appearance === 'system') return preferredDark.value
      return state?.appearance === 'dark'
    })

    const currentPreset = computed(() => {
      return PRESET_COLORS.find((item) => item.key === state?.primaryKey) ?? PRESET_COLORS[0]!
    })

    const primaryColor = computed(() =>
      isDark.value ? currentPreset.value.darkPrimary : currentPreset.value.primary,
    )

    const primarySoftColor = computed(() => {
      const [r, g, b] = hexToRgb(primaryColor.value)
      return `rgba(${r}, ${g}, ${b}, ${isDark.value ? 0.16 : 0.08})`
    })

    const naiveTheme = computed(() => (isDark.value ? darkTheme : null))

    const naiveThemeOverrides = computed<GlobalThemeOverrides>(() => {
      const primary = primaryColor.value
      const hover = adjustHex(primary, isDark.value ? 18 : 16)
      const pressed = adjustHex(primary, isDark.value ? -18 : -16)

      return {
        common: {
          primaryColor: primary,
          primaryColorHover: hover,
          primaryColorPressed: pressed,
          primaryColorSuppl: primary,
          borderRadius: '8px',
          borderRadiusSmall: '6px',
          fontFamily: UI_FONT_FAMILY,
          ...(isDark.value
            ? {
                bodyColor: '#0B0F19',
                cardColor: '#111827',
                modalColor: '#111827',
                popoverColor: '#111827',
                tableColor: '#111827',
                inputColor: '#161F30',
                actionColor: '#161F30',
                borderColor: '#1F2937',
                dividerColor: '#1F2937',
              }
            : {
                bodyColor: '#F8FAFC',
                cardColor: '#FFFFFF',
                modalColor: '#FFFFFF',
                popoverColor: '#FFFFFF',
                tableColor: '#FFFFFF',
                borderColor: '#E2E8F0',
                dividerColor: '#F1F5F9',
              }),
        },
        Card: {
          borderRadius: '12px',
        },
        Dialog: {
          borderRadius: '14px',
        },
        Modal: {
          borderRadius: '14px',
        },
        DataTable: {
          thColor: isDark.value ? '#161F30' : '#F8FAFC',
          thTextColor: isDark.value ? '#94A3B8' : '#64748B',
          tdColor: isDark.value ? '#111827' : '#FFFFFF',
          tdColorHover: isDark.value ? '#1E293B' : '#F8FAFC',
          borderColor: isDark.value ? '#1F2937' : '#F1F5F9',
        },
      }
    })

    function applyDomTokens() {
      if (typeof document === 'undefined') return
      const root = document.documentElement
      root.classList.toggle('dark', isDark.value)
      root.style.setProperty('--app-primary', primaryColor.value)
      root.style.setProperty('--app-primary-soft', primarySoftColor.value)
    }

    watchEffect(() => {
      applyDomTokens()
    })

    function toggleDark() {
      state.appearance = isDark.value ? 'light' : 'dark'
    }

    function setAppearance(mode: AppearanceMode) {
      state.appearance = mode
    }

    function setPrimaryKey(key: string) {
      state.primaryKey = key
    }

    function setLayout(mode: NavLayoutMode) {
      state.layout = mode
    }

    function setTabStyle(style: TabStyleMode) {
      state.tabStyle = style
    }

    function setTransition(name: PageTransitionMode) {
      state.transitionName = name
    }

    function resetDefault() {
      Object.assign(state, defaultThemeConfig)
    }

    function exportConfigSnippet(): string {
      return `import type { ThemeConfig } from './theme.config'\n\nexport const defaultThemeConfig: ThemeConfig = ${JSON.stringify(state, null, 2)}\n`
    }

    const chartTheme = computed(() => ({
      textColor: isDark.value ? '#F8FAFC' : '#0F172A',
      mutedColor: isDark.value ? '#94A3B8' : '#64748B',
      palette: [primaryColor.value, '#6366F1', '#10B981', '#F59E0B'] as const,
      screenTextColor: '#F8FAFC',
      screenMutedColor: '#94A3B8',
      screenPalette: ['#3B82F6', '#22D3EE', '#6366F1', '#10B981'] as const,
      screenSparkPalette: ['#22D3EE', '#3B82F6', '#6366F1', '#10B981'] as const,
    }))

    return {
      state,
      appearance,
      isDark,
      currentPreset,
      primaryColor,
      primarySoftColor,
      chartTheme,
      naiveTheme,
      naiveThemeOverrides,
      toggleDark,
      setAppearance,
      setPrimaryKey,
      setLayout,
      setTabStyle,
      setTransition,
      resetDefault,
      exportConfigSnippet,
    }
  },
  {
    persist: {
      key: 'adminpro-theme',
      pick: ['state'],
      afterHydrate: (ctx) => {
        const s = ctx.store.state as Partial<ThemeConfig> | undefined
        if (!s || typeof s !== 'object') {
          ctx.store.state = { ...defaultThemeConfig }
        } else {
          ctx.store.state = { ...defaultThemeConfig, ...s }
        }
      },
    },
  },
)
