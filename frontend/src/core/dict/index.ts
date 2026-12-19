import { computed, reactive, ref, watchEffect } from 'vue'
import { http } from '@/core/http'

export type DictTone = 'success' | 'warning' | 'error' | 'info' | 'default'

export interface DictItemOption {
  id: string | number
  dictCode: string
  label: string
  value: string | number
  tone: DictTone
  sort: number
  status: number
  remark?: string
}

const dictCache = reactive<Record<string, DictItemOption[]>>({})
const inFlight = new Map<string, Promise<DictItemOption[]>>()

async function fetchDictByCode(code: string): Promise<DictItemOption[]> {
  if (dictCache[code]) return dictCache[code]
  const existingPromise = inFlight.get(code)
  if (existingPromise) return existingPromise

  const promise = http
    .get<DictItemOption[]>(`/api/dicts/items/by-code/${encodeURIComponent(code)}`)
    .then((items) => {
      dictCache[code] = items
      return items
    })
    .finally(() => {
      inFlight.delete(code)
    })

  inFlight.set(code, promise)
  return promise
}

export function clearDictCache(code?: string): void {
  if (code) {
    delete dictCache[code]
    inFlight.delete(code)
    return
  }
  for (const key of Object.keys(dictCache)) {
    delete dictCache[key]
  }
  inFlight.clear()
}

export function useDict(...codes: string[]) {
  const loading = ref(false)

  async function ensureLoaded() {
    const missing = codes.filter((code) => code && !dictCache[code])
    if (missing.length === 0) return
    loading.value = true
    try {
      await Promise.all(missing.map((code) => fetchDictByCode(code)))
    } finally {
      loading.value = false
    }
  }

  watchEffect(() => {
    void ensureLoaded()
  })

  const dicts = computed<Record<string, DictItemOption[]>>(() => {
    const result: Record<string, DictItemOption[]> = {}
    for (const code of codes) {
      result[code] = (dictCache[code] || []).filter((item) => item.status === 1)
    }
    return result
  })

  function getOptions(code: string): DictItemOption[] {
    return (dictCache[code] || []).filter((item) => item.status === 1)
  }

  function findItem(code: string, value: string | number | undefined | null): DictItemOption | undefined {
    if (value === undefined || value === null) return undefined
    const list = dictCache[code] || []
    return list.find((item) => String(item.value) === String(value))
  }

  function getLabel(code: string, value: string | number | undefined | null): string {
    return findItem(code, value)?.label ?? String(value ?? '-')
  }

  return {
    dicts,
    loading,
    getOptions,
    findItem,
    getLabel,
    reload: () => Promise.all(codes.map((c) => {
      clearDictCache(c)
      return fetchDictByCode(c)
    })),
  }
}

export { default as DictTag } from './DictTag.vue'
export { default as DictSelect } from './DictSelect.vue'
