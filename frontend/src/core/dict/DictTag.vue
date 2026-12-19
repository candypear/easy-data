<script setup lang="ts">
import { computed } from 'vue'
import { useDict, type DictTone } from './index'

const props = withDefaults(
  defineProps<{
    code: string
    value: string | number | undefined | null
    dot?: boolean
    fallbackLabel?: string
  }>(),
  {
    dot: true,
    fallbackLabel: '-',
  },
)

const { findItem } = useDict(props.code)

const matched = computed(() => findItem(props.code, props.value))
const label = computed(() => matched.value?.label ?? (props.value !== undefined && props.value !== null ? String(props.value) : props.fallbackLabel))
const tone = computed<DictTone>(() => matched.value?.tone ?? 'default')

const toneClassMap: Record<DictTone, string> = {
  success: 'bg-emerald-500/10 text-emerald-600 dark:text-emerald-400',
  warning: 'bg-amber-500/12 text-amber-600 dark:text-amber-400',
  error: 'bg-rose-500/10 text-rose-600 dark:text-rose-400',
  info: 'bg-primary-soft text-primary',
  default: 'bg-surface-subtle text-fg-muted border border-border',
}

const dotClassMap: Record<DictTone, string> = {
  success: 'bg-emerald-500',
  warning: 'bg-amber-500',
  error: 'bg-rose-500',
  info: 'bg-primary',
  default: 'bg-fg-muted',
}
</script>

<template>
  <span
    class="inline-flex items-center gap-1.5 rounded-full px-2.5 py-0.5 text-xs font-medium leading-5 whitespace-nowrap"
    :class="toneClassMap[tone]"
  >
    <span v-if="dot" class="h-1.5 w-1.5 rounded-full shrink-0" :class="dotClassMap[tone]" />
    <span>{{ label }}</span>
  </span>
</template>
