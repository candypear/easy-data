<script setup lang="ts">
withDefaults(
  defineProps<{
    title?: string
    subtitle?: string
    fullHeight?: boolean
  }>(),
  {
    title: '',
    subtitle: '',
    fullHeight: true,
  },
)
</script>

<template>
  <div class="p-4 flex flex-col gap-4" :class="fullHeight ? 'grow shrink-0' : ''">
    <!-- 可选顶部标题或状态 Tabs -->
    <div
      v-if="title || $slots.tabs || $slots.headerExtra"
      class="flex flex-wrap items-center justify-between gap-3"
    >
      <div>
        <h1 v-if="title" class="text-base font-semibold text-fg">{{ title }}</h1>
        <p v-if="subtitle" class="mt-0.5 text-xs text-fg-muted">{{ subtitle }}</p>
      </div>
      <div v-if="$slots.tabs" class="flex-1">
        <slot name="tabs" />
      </div>
      <div v-if="$slots.headerExtra">
        <slot name="headerExtra" />
      </div>
    </div>

    <!-- 主内容区（支持左树右表 aside 插槽） -->
    <div
      v-if="$slots.aside"
      class="flex flex-col lg:flex-row gap-4 items-stretch"
      :class="fullHeight ? 'flex-1' : ''"
    >
      <div class="w-full lg:w-64 shrink-0 rounded-xl border border-border bg-surface p-4">
        <slot name="aside" />
      </div>
      <div class="min-w-0 flex-1 flex flex-col">
        <slot />
      </div>
    </div>

    <div v-else class="flex flex-col" :class="fullHeight ? 'flex-1' : ''">
      <slot />
    </div>
  </div>
</template>
