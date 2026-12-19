import { ref } from 'vue'
import { match } from 'pinyin-pro'
import { hasPermission } from '@/core/auth'

export interface CommandItem {
  id: string
  title: string
  keywords?: string[]
  icon?: string
  badge?: string
  permission?: string | string[]
  handler: () => void | Promise<void>
}

export interface SearchResultItem {
  id: string
  title: string
  subtitle?: string
  avatar?: string
  path: string
  query?: Record<string, string>
}

export interface SearchProvider {
  id: string
  label: string
  search: (keyword: string, signal?: AbortSignal) => Promise<SearchResultItem[]>
}

const commandRegistry = ref<CommandItem[]>([])
const providerRegistry = ref<SearchProvider[]>([])

export function registerCommand(cmd: CommandItem): void {
  const idx = commandRegistry.value.findIndex((c) => c.id === cmd.id)
  if (idx >= 0) {
    commandRegistry.value[idx] = cmd
  } else {
    commandRegistry.value.push(cmd)
  }
}

export function registerSearchProvider(provider: SearchProvider): void {
  const idx = providerRegistry.value.findIndex((p) => p.id === provider.id)
  if (idx >= 0) {
    providerRegistry.value[idx] = provider
  } else {
    providerRegistry.value.push(provider)
  }
}

export function getRegisteredCommands(): CommandItem[] {
  return commandRegistry.value.filter((cmd) => hasPermission(cmd.permission))
}

export function getSearchProviders(): SearchProvider[] {
  return providerRegistry.value
}

export function matchKeywordWithPinyin(text: string, query: string, extraKeywords: string[] = []): boolean {
  const q = query.trim().toLowerCase()
  if (!q) return true
  if (text.toLowerCase().includes(q)) return true
  if (extraKeywords.some((kw) => kw.toLowerCase().includes(q))) return true
  try {
    const matched = match(text, q, { continuous: false })
    return Array.isArray(matched) && matched.length > 0
  } catch {
    return false
  }
}

const paletteVisible = ref(false)

export function useSearchPalette() {
  function open() {
    paletteVisible.value = true
  }
  function close() {
    paletteVisible.value = false
  }
  function toggle() {
    paletteVisible.value = !paletteVisible.value
  }
  return {
    visible: paletteVisible,
    open,
    close,
    toggle,
  }
}
