<script setup lang="ts">
import AppIcon from './AppIcon.vue'

withDefaults(
  defineProps<{
    title: string
    value: string | number
    prefix?: string
    suffix?: string
    trend?: string
    trendType?: 'up' | 'down' | 'neutral'
    trendLabel?: string
    icon?: string
    tone?: 'primary' | 'indigo' | 'success' | 'warning'
  }>(),
  {
    prefix: '',
    suffix: '',
    trend: '',
    trendType: 'up',
    trendLabel: '',
    icon: 'Activity',
    tone: 'primary',
  },
)

const toneIconClass: Record<string, string> = {
  primary: 'bg-primary-soft text-primary',
  indigo: 'bg-indigo-500/10 text-indigo-600 dark:text-indigo-400',
  success: 'bg-emerald-500/10 text-emerald-600 dark:text-emerald-400',
  warning: 'bg-amber-500/12 text-amber-600 dark:text-amber-400',
}
</script>

<template>
  <div class="rounded-xl border border-border bg-surface p-5 transition-shadow hover:shadow-sm">
    <div class="flex items-start justify-between gap-3">
      <span class="text-xs font-medium text-fg-muted">{{ title }}</span>
      <div
        class="flex h-8 w-8 shrink-0 items-center justify-center rounded-lg"
        :class="toneIconClass[tone]"
      >
        <AppIcon :name="icon" :size="17" />
      </div>
    </div>

    <div class="mt-2.5 text-2xl font-bold tracking-tight text-fg tabular-nums">
      <span v-if="prefix" class="mr-0.5 text-lg font-semibold">{{ prefix }}</span>
      <span>{{ typeof value === 'number' ? value.toLocaleString() : value }}</span>
      <span v-if="suffix" class="ml-1 text-xs font-normal text-fg-muted">{{ suffix }}</span>
    </div>

    <div v-if="trend || trendLabel" class="mt-2 flex items-center gap-1.5 text-xs">
      <span
        v-if="trend"
        class="inline-flex items-center gap-0.5 font-medium tabular-nums"
        :class="
          trendType === 'up'
            ? 'text-emerald-600 dark:text-emerald-400'
            : trendType === 'down'
              ? 'text-rose-600 dark:text-rose-400'
              : 'text-fg-muted'
        "
      >
        <AppIcon
          v-if="trendType !== 'neutral'"
          :name="trendType === 'up' ? 'ArrowUp' : 'ArrowDown'"
          :size="12"
        />
        <span>{{ trend }}</span>
      </span>
      <span v-if="trendLabel" class="text-fg-muted">{{ trendLabel }}</span>
    </div>
  </div>
</template>
