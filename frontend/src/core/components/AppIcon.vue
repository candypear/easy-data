<script setup lang="ts">
import { computed, type Component } from 'vue'
import * as LucideIcons from 'lucide-vue-next'

const props = withDefaults(
  defineProps<{
    name?: string
    size?: number
    strokeWidth?: number
  }>(),
  {
    name: 'Circle',
    size: 16,
    strokeWidth: 1.75,
  },
)

const iconMap = LucideIcons as unknown as Record<string, Component>

const iconComponent = computed<Component>(() => {
  if (!props.name) return iconMap.Circle ?? LucideIcons.Circle
  return iconMap[props.name] ?? iconMap.Circle ?? LucideIcons.Circle
})
</script>

<template>
  <component :is="iconComponent" :size="size" :stroke-width="strokeWidth" class="shrink-0" />
</template>
