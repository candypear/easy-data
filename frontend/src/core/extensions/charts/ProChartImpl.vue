<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import * as echarts from 'echarts'
import type { EChartsOption } from 'echarts'
import { useThemeStore } from '@/core/theme'

const props = withDefaults(
  defineProps<{
    option: EChartsOption
    height?: string
    loading?: boolean
    forceDark?: boolean
  }>(),
  {
    height: '320px',
    loading: false,
    forceDark: false,
  },
)

const containerRef = ref<HTMLElement | null>(null)
const themeStore = useThemeStore()

let chartInstance: echarts.ECharts | null = null
let resizeObserver: ResizeObserver | null = null

function initChart() {
  if (!containerRef.value) return
  chartInstance?.dispose()
  const isDarkTheme = props.forceDark || themeStore.isDark
  chartInstance = echarts.init(containerRef.value, isDarkTheme ? 'dark' : undefined)
  chartInstance.setOption({
    backgroundColor: 'transparent',
    ...props.option,
  })
  if (props.loading) chartInstance.showLoading()
}

onMounted(() => {
  initChart()
  if (containerRef.value) {
    resizeObserver = new ResizeObserver(() => {
      chartInstance?.resize()
    })
    resizeObserver.observe(containerRef.value)
  }
})

watch(
  () => props.option,
  (opt) => {
    chartInstance?.setOption({ backgroundColor: 'transparent', ...opt }, true)
  },
  { deep: true },
)

watch(
  () => [themeStore.isDark, props.forceDark],
  () => {
    initChart()
  },
)

watch(
  () => props.loading,
  (val) => {
    if (!chartInstance) return
    if (val) chartInstance.showLoading()
    else chartInstance.hideLoading()
  },
)

onBeforeUnmount(() => {
  resizeObserver?.disconnect()
  chartInstance?.dispose()
  chartInstance = null
})
</script>

<template>
  <div ref="containerRef" class="w-full" :style="{ height }" />
</template>
