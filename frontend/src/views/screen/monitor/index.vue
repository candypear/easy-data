<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useFullscreen } from '@vueuse/core'
import type { EChartsOption } from 'echarts'
import { brandingState } from '@/config/branding'
import { useThemeStore } from '@/core/theme'
import ScreenLayout from '@/core/layouts/ScreenLayout.vue'
import { AppIcon } from '@/core/components'
import { ProChart, ScaleScreen } from '@/core/extensions/charts'

defineOptions({ name: 'ScreenMonitor' })

const router = useRouter()
const themeStore = useThemeStore()
const { isFullscreen, toggle: toggleFullscreen } = useFullscreen()

const timeRange = ref<'realtime' | 'today' | '7d'>('realtime')
const nowClock = ref('')
let timer: ReturnType<typeof setInterval> | null = null

function updateClock() {
  const d = new Date()
  const pad = (n: number) => String(n).padStart(2, '0')
  nowClock.value = `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`
}

onMounted(() => {
  updateClock()
  timer = setInterval(updateClock, 1000)
})

onBeforeUnmount(() => {
  if (timer) clearInterval(timer)
})

const kpiCards = computed(() => [
  { label: '今日交易总额 (GMV)', value: timeRange.value === '7d' ? '¥18,942,100' : '¥2,846,520', delta: '+18.4% ↑', barColor: 'bg-cyan-400', spark: [18, 22, 19, 28, 25, 34, 38] },
  { label: '实时在线用户', value: '14,298', delta: '+6.2% ↑', barColor: 'bg-blue-500', spark: [10, 14, 13, 18, 17, 22, 24] },
  { label: '今日订单总量', value: timeRange.value === '7d' ? '62,410' : '8,942', delta: '+11.5% ↑', barColor: 'bg-indigo-500', spark: [12, 16, 15, 21, 19, 26, 29] },
  { label: 'API 平均响应', value: '42 ms', delta: '正常 99.98%', barColor: 'bg-emerald-500', spark: [48, 44, 46, 40, 43, 41, 42] },
])

function makeSparkOption(data: number[], color: string): EChartsOption {
  return {
    grid: { top: 4, right: 2, bottom: 4, left: 2 },
    xAxis: { type: 'category', show: false, data: data.map((_, i) => i) },
    yAxis: { type: 'value', show: false },
    series: [
      {
        type: 'line',
        smooth: true,
        symbol: 'none',
        lineStyle: { width: 2, color },
        areaStyle: { color, opacity: 0.18 },
        data,
      },
    ],
  }
}

const mainTrendOption = computed<EChartsOption>(() => ({
  tooltip: { trigger: 'axis' },
  grid: { top: 32, right: 24, bottom: 28, left: 48 },
  xAxis: {
    type: 'category',
    boundaryGap: false,
    data: ['00:00', '04:00', '08:00', '12:00', '16:00', '20:00', '24:00'],
  },
  yAxis: { type: 'value', splitLine: { lineStyle: { opacity: 0.15 } } },
  series: [
    {
      name: '交易额',
      type: 'line',
      smooth: true,
      lineStyle: { width: 2.5, color: themeStore.chartTheme.screenPalette[0] },
      itemStyle: { color: themeStore.chartTheme.screenPalette[0] },
      areaStyle: { color: themeStore.chartTheme.screenPalette[0], opacity: 0.18 },
      data: timeRange.value === '7d' ? [320, 410, 580, 520, 740, 620, 810] : [140, 290, 420, 380, 610, 440, 650],
    },
    {
      name: '访问量',
      type: 'line',
      smooth: true,
      lineStyle: { width: 2.5, color: themeStore.chartTheme.screenPalette[1] },
      itemStyle: { color: themeStore.chartTheme.screenPalette[1] },
      areaStyle: { color: themeStore.chartTheme.screenPalette[1], opacity: 0.14 },
      data: [220, 180, 490, 460, 350, 470, 330],
    },
  ],
}))

const bizShareOption = computed<EChartsOption>(() => ({
  tooltip: { trigger: 'item' },
  series: [
    {
      type: 'pie',
      radius: ['62%', '82%'],
      label: {
        show: true,
        position: 'center',
        formatter: '{a|100%}\n{b|业务总计}',
        rich: {
          a: { fontSize: 28, fontWeight: 'bold', color: themeStore.chartTheme.screenTextColor },
          b: { fontSize: 13, color: themeStore.chartTheme.screenMutedColor, padding: [6, 0, 0, 0] },
        },
      },
      data: [
        { name: '企业版', value: 45, itemStyle: { color: themeStore.chartTheme.screenPalette[0] } },
        { name: '专业版', value: 32, itemStyle: { color: themeStore.chartTheme.screenPalette[1] } },
        { name: '基础版', value: 15, itemStyle: { color: themeStore.chartTheme.screenPalette[2] } },
        { name: '增值服务', value: 8, itemStyle: { color: themeStore.chartTheme.screenPalette[3] } },
      ],
    },
  ],
}))

const regionRanks = [
  { city: '上海', value: 842100, percent: 94, color: 'bg-blue-500' },
  { city: '北京', value: 715430, percent: 82, color: 'bg-cyan-400' },
  { city: '深圳', value: 624890, percent: 72, color: 'bg-cyan-500' },
  { city: '杭州', value: 498210, percent: 58, color: 'bg-emerald-500' },
  { city: '成都', value: 365890, percent: 44, color: 'bg-emerald-400' },
]

const nodeGauges = [
  { label: 'CPU', percent: 48, borderClass: 'border-blue-500' },
  { label: '内存', percent: 62, borderClass: 'border-cyan-400' },
  { label: '存储', percent: 54, borderClass: 'border-emerald-500' },
]

const alertLogs = [
  { id: '1', level: 'success', text: '华东节点-03 自动扩容完成', time: '刚刚' },
  { id: '2', level: 'success', text: '大额企业订单 ¥128,000 支付成功', time: '1分钟前' },
  { id: '3', level: 'success', text: 'API 网关流量峰值告警已恢复', time: '3分钟前' },
  { id: '4', level: 'warning', text: '数据库主从同步延迟 12ms', time: '6分钟前' },
  { id: '5', level: 'success', text: '上海边缘节点缓存命中率 98.6%', time: '10分钟前' },
]
</script>

<template>
  <ScreenLayout>
    <ScaleScreen :width="1920" :height="1080">
      <div class="flex h-full w-full flex-col gap-5 bg-canvas p-6 text-fg">
        <!-- 顶部监控栏 -->
        <header class="flex min-h-16 shrink-0 items-center justify-between gap-4 rounded-xl border border-border bg-surface px-6 py-2">
          <div class="flex min-w-0 items-center gap-3.5">
            <div
              class="flex h-9 w-9 shrink-0 items-center justify-center overflow-hidden rounded-lg"
              :class="brandingState.logoUrl ? 'bg-transparent' : 'bg-primary text-white'"
            >
              <img
                v-if="brandingState.logoUrl"
                :src="brandingState.logoUrl"
                alt="Logo"
                class="h-full w-full object-contain"
              />
              <AppIcon v-else name="Hexagon" :size="20" />
            </div>
            <h1 class="min-w-0 whitespace-normal break-words text-xl font-bold leading-tight tracking-wide">{{ brandingState.appName }} 实时业务监控中心</h1>
            <span class="inline-flex shrink-0 items-center gap-1.5 rounded-full bg-emerald-500/15 px-3 py-1 text-xs font-medium text-emerald-400">
              <span class="h-2 w-2 rounded-full bg-emerald-400 animate-pulse" />
              实时运行中
            </span>
          </div>

          <div class="flex items-center gap-4">
            <span class="font-mono text-sm text-fg-muted tabular-nums">{{ nowClock }}</span>

            <div class="inline-flex rounded-lg border border-border bg-surface-subtle p-1 text-xs">
              <button
                v-for="item in [
                  { key: 'realtime', label: '实时' },
                  { key: 'today', label: '今日' },
                  { key: '7d', label: '近7天' },
                ]"
                :key="item.key"
                type="button"
                class="rounded-md px-3.5 py-1.5 font-medium transition-colors"
                :class="timeRange === item.key ? 'bg-primary text-white' : 'text-fg-muted hover:text-fg'"
                @click="timeRange = item.key as typeof timeRange"
              >
                {{ item.label }}
              </button>
            </div>

            <button
              type="button"
              class="inline-flex h-9 w-9 items-center justify-center rounded-lg border border-border bg-surface-subtle text-fg-muted hover:text-fg"
              title="切换全屏"
              @click="toggleFullscreen()"
            >
              <AppIcon :name="isFullscreen ? 'Minimize2' : 'Maximize'" :size="17" />
            </button>

            <button
              type="button"
              class="inline-flex items-center gap-1.5 rounded-lg border border-border bg-surface-subtle px-4 py-2 text-xs font-medium text-fg hover:bg-hover"
              @click="router.push('/dashboard')"
            >
              <AppIcon name="ArrowLeft" :size="14" />
              <span>返回后台</span>
            </button>
          </div>
        </header>

        <!-- 4 KPI 折线卡 -->
        <section class="grid grid-cols-4 gap-5">
          <div
            v-for="(kpi, idx) in kpiCards"
            :key="kpi.label"
            class="relative overflow-hidden rounded-xl border border-border bg-surface p-5"
          >
            <div class="absolute inset-x-0 top-0 h-1" :class="kpi.barColor" />
            <div class="text-xs text-fg-muted">{{ kpi.label }}</div>
            <div class="mt-2 flex items-end justify-between gap-4">
              <div>
                <div class="text-3xl font-bold tabular-nums">{{ kpi.value }}</div>
                <div class="mt-1.5 text-xs font-medium text-emerald-400 tabular-nums">{{ kpi.delta }}</div>
              </div>
              <div class="w-28 h-12">
                <ProChart
                  :option="makeSparkOption(kpi.spark, themeStore.chartTheme.screenSparkPalette[idx] || themeStore.chartTheme.screenSparkPalette[0])"
                  height="48px"
                  force-dark
                />
              </div>
            </div>
          </div>
        </section>

        <!-- 中部：8:4 趋势图 + 核心业务占比环图 -->
        <section class="grid grid-cols-12 gap-5 flex-1 min-h-0">
          <div class="col-span-8 flex flex-col rounded-xl border border-border bg-surface p-5">
            <div class="mb-2 flex items-center justify-between">
              <h2 class="text-base font-semibold">全渠道实时流量与成交趋势</h2>
              <div class="flex items-center gap-4 text-xs text-fg-muted">
                <span class="inline-flex items-center gap-1.5"><span class="h-2 w-2 rounded-full bg-blue-500" />交易额</span>
                <span class="inline-flex items-center gap-1.5"><span class="h-2 w-2 rounded-full bg-cyan-400" />访问量</span>
              </div>
            </div>
            <div class="flex-1 min-h-0">
              <ProChart :option="mainTrendOption" height="100%" force-dark />
            </div>
          </div>

          <div class="col-span-4 flex flex-col justify-between rounded-xl border border-border bg-surface p-5">
            <h2 class="text-base font-semibold">核心业务占比分析</h2>
            <div class="flex items-center gap-4 flex-1">
              <div class="w-3/5 h-64">
                <ProChart :option="bizShareOption" height="100%" force-dark />
              </div>
              <div class="w-2/5 space-y-3 text-sm">
                <div
                  v-for="item in [
                    { name: '企业版', pct: '45%', color: 'bg-blue-500' },
                    { name: '专业版', pct: '32%', color: 'bg-cyan-400' },
                    { name: '基础版', pct: '15%', color: 'bg-indigo-500' },
                    { name: '增值服务', pct: '8%', color: 'bg-emerald-500' },
                  ]"
                  :key="item.name"
                  class="flex items-center justify-between"
                >
                  <span class="inline-flex items-center gap-2 text-fg-muted">
                    <span class="h-2 w-2 rounded-full" :class="item.color" />
                    {{ item.name }}
                  </span>
                  <span class="font-semibold tabular-nums">{{ item.pct }}</span>
                </div>
              </div>
            </div>
          </div>
        </section>

        <!-- 底部三联：区域排行 + 系统节点负载 + 实时告警流 -->
        <section class="grid grid-cols-12 gap-5 h-72 shrink-0">
          <div class="col-span-4 rounded-xl border border-border bg-surface p-5 space-y-4">
            <h2 class="text-base font-semibold">区域业务热度排行</h2>
            <div class="space-y-3">
              <div v-for="(item, idx) in regionRanks" :key="item.city" class="flex items-center gap-3 text-xs">
                <span class="w-12 text-fg-muted tabular-nums">{{ idx + 1 }}. {{ item.city }}</span>
                <div class="h-2 flex-1 overflow-hidden rounded-full bg-surface-subtle">
                  <div class="h-full rounded-full" :class="item.color" :style="{ width: `${item.percent}%` }" />
                </div>
                <span class="w-16 text-right font-semibold tabular-nums">{{ item.value.toLocaleString() }}</span>
              </div>
            </div>
          </div>

          <div class="col-span-4 rounded-xl border border-border bg-surface p-5 flex flex-col justify-between">
            <h2 class="text-base font-semibold">系统节点负载状态</h2>
            <div class="grid grid-cols-3 gap-4 py-2">
              <div v-for="g in nodeGauges" :key="g.label" class="flex flex-col items-center">
                <div
                  class="flex h-20 w-20 flex-col items-center justify-center rounded-full border-4"
                  :class="g.borderClass"
                >
                  <span class="text-[11px] text-fg-muted">{{ g.label }}</span>
                  <span class="text-lg font-bold tabular-nums">{{ g.percent }}%</span>
                </div>
              </div>
            </div>
            <div class="space-y-1.5 border-t border-divider pt-3 text-xs">
              <div class="flex justify-between"><span class="text-fg-muted">在线节点</span><span class="font-semibold tabular-nums">24/24</span></div>
              <div class="flex justify-between"><span class="text-fg-muted">集群吞吐</span><span class="font-semibold tabular-nums">1.84 GB/s</span></div>
              <div class="flex justify-between"><span class="text-fg-muted">错误率</span><span class="font-semibold tabular-nums text-emerald-400">0.02%</span></div>
            </div>
          </div>

          <div class="col-span-4 rounded-xl border border-border bg-surface p-5 space-y-3">
            <h2 class="text-base font-semibold">实时告警与动态流</h2>
            <div class="space-y-2.5 text-xs">
              <div
                v-for="log in alertLogs"
                :key="log.id"
                class="flex items-center justify-between gap-3 py-1"
              >
                <div class="flex items-center gap-2 min-w-0">
                  <span
                    class="h-2 w-2 rounded-full shrink-0"
                    :class="log.level === 'warning' ? 'bg-amber-400' : 'bg-emerald-400'"
                  />
                  <span class="truncate text-fg">{{ log.text }}</span>
                </div>
                <span class="shrink-0 text-fg-muted tabular-nums">{{ log.time }}</span>
              </div>
            </div>
          </div>
        </section>
      </div>
    </ScaleScreen>
  </ScreenLayout>
</template>
