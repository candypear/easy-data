<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import type { EChartsOption } from 'echarts'
import { dashboardApi, type DashboardStats } from '@/api/dashboard'
import { useAuthStore } from '@/core/auth'
import { useThemeStore } from '@/core/theme'
import { AppIcon, PageContainer, StatCard } from '@/core/components'
import { ProChart } from '@/core/extensions/charts'

defineOptions({ name: 'Dashboard' })

const router = useRouter()
const authStore = useAuthStore()
const themeStore = useThemeStore()

const range = ref<'today' | '7d' | '30d'>('7d')
const metricMode = ref<'visits' | 'orders'>('visits')
const loading = ref(false)
const stats = ref<DashboardStats | null>(null)

async function loadStats() {
  loading.value = true
  try {
    stats.value = await dashboardApi.getStats(range.value)
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  void loadStats()
})

function switchRange(next: 'today' | '7d' | '30d') {
  range.value = next
  void loadStats()
}

const trendOption = computed<EChartsOption>(() => {
  const dates = stats.value?.trend.dates || []
  const values =
    metricMode.value === 'visits' ? stats.value?.trend.visits || [] : stats.value?.trend.orders || []
  return {
    tooltip: { trigger: 'axis' },
    grid: { top: 20, right: 16, bottom: 24, left: 44 },
    xAxis: {
      type: 'category',
      boundaryGap: false,
      data: dates,
    },
    yAxis: {
      type: 'value',
      splitLine: { lineStyle: { type: 'dashed', opacity: 0.35 } },
    },
    series: [
      {
        name: metricMode.value === 'visits' ? 'SQL 执行次数' : '提数工单数',
        type: 'line',
        smooth: true,
        symbolSize: 6,
        itemStyle: { color: themeStore.primaryColor },
        lineStyle: { width: 2.5, color: themeStore.primaryColor },
        areaStyle: {
          color: themeStore.primarySoftColor,
        },
        data: values,
      },
    ],
  }
})

const channelOption = computed<EChartsOption>(() => {
  const channels = stats.value?.channels || []
  return {
    tooltip: { trigger: 'item' },
    series: [
      {
        type: 'pie',
        radius: ['62%', '82%'],
        avoidLabelOverlap: false,
        label: {
          show: true,
          position: 'center',
          formatter: () => '{a|100%}\n{b|总占比}',
          rich: {
            a: { fontSize: 20, fontWeight: 'bold', color: themeStore.chartTheme.textColor },
            b: { fontSize: 11, color: themeStore.chartTheme.mutedColor, padding: [4, 0, 0, 0] },
          },
        },
        data: channels.map((c, idx) => ({
          name: c.name,
          value: c.value,
          itemStyle: {
            color: themeStore.chartTheme.palette[idx % 4],
          },
        })),
      },
    ],
  }
})

const quickEntries = [
  { title: '发起提数申请', icon: 'FilePlus2', path: '/request/my', tone: 'bg-primary-soft text-primary' },
  { title: '审批待办', icon: 'ClipboardCheck', path: '/request/todo', tone: 'bg-amber-500/12 text-amber-600 dark:text-amber-400' },
  { title: '导出任务池', icon: 'Inbox', path: '/export/tasks', tone: 'bg-indigo-500/10 text-indigo-600 dark:text-indigo-400' },
  { title: 'SQL 工作台', icon: 'Terminal', path: '/export/workbench', tone: 'bg-emerald-500/10 text-emerald-600 dark:text-emerald-400' },
  { title: '归档查询记录', icon: 'Archive', path: '/archive/records', tone: 'bg-sky-500/10 text-sky-600 dark:text-sky-400' },
  { title: '审批流配置', icon: 'GitBranch', path: '/workflow/definitions', tone: 'bg-rose-500/10 text-rose-600 dark:text-rose-400' },
]

const todoToneClass: Record<string, string> = {
  warning: 'bg-amber-500/12 text-amber-600 dark:text-amber-400',
  info: 'bg-primary-soft text-primary',
  success: 'bg-emerald-500/10 text-emerald-600 dark:text-emerald-400',
}
</script>

<template>
  <PageContainer>
    <div class="space-y-4">
      <!-- 顶部欢迎栏与时间维度切换 -->
      <div class="flex flex-wrap items-center justify-between gap-3">
        <div class="flex items-center gap-2 text-sm font-semibold text-fg">
          <span>早安，{{ authStore.user?.name || '管理员' }} — 今日系统运行平稳</span>
          <span class="h-2 w-2 rounded-full bg-emerald-500" />
        </div>

        <div class="flex items-center gap-2">
          <div class="inline-flex rounded-lg border border-border bg-surface p-0.5 text-xs">
            <button
              v-for="item in [
                { key: 'today', label: '今日' },
                { key: '7d', label: '近7天' },
                { key: '30d', label: '近30天' },
              ]"
              :key="item.key"
              type="button"
              class="rounded-md px-3 py-1 font-medium transition-colors"
              :class="range === item.key ? 'bg-primary-soft text-primary' : 'text-fg-muted hover:text-fg'"
              @click="switchRange(item.key as typeof range)"
            >
              {{ item.label }}
            </button>
          </div>
          <button
            type="button"
            class="inline-flex h-8 w-8 items-center justify-center rounded-lg border border-border bg-surface text-fg-muted hover:bg-hover hover:text-fg"
            title="刷新指标"
            @click="loadStats"
          >
            <AppIcon name="RotateCw" :size="15" />
          </button>
        </div>
      </div>

      <!-- 4 列 StatCard KPI -->
      <div class="grid grid-cols-1 sm:grid-cols-2 xl:grid-cols-4 gap-4">
        <StatCard
          v-for="kpi in stats?.kpis || []"
          :key="kpi.title"
          :title="kpi.title"
          :value="kpi.value"
          :prefix="kpi.prefix"
          :trend="kpi.trend"
          :trend-type="kpi.trendType"
          :trend-label="kpi.trendLabel"
          :icon="kpi.icon"
          :tone="kpi.tone"
        />
      </div>

      <!-- 8:4 图表区 -->
      <div class="grid grid-cols-1 lg:grid-cols-12 gap-4">
        <div class="lg:col-span-8 rounded-xl border border-border bg-surface p-5">
          <div class="mb-3 flex items-center justify-between gap-2">
            <h3 class="text-sm font-semibold text-fg">数据中心业务趋势</h3>
            <div class="inline-flex rounded-lg border border-border bg-surface-subtle p-0.5 text-xs">
              <button
                type="button"
                class="rounded-md px-2.5 py-1 transition-colors"
                :class="metricMode === 'visits' ? 'bg-surface text-primary shadow-sm font-medium' : 'text-fg-muted'"
                @click="metricMode = 'visits'"
              >
                SQL 执行次数
              </button>
              <button
                type="button"
                class="rounded-md px-2.5 py-1 transition-colors"
                :class="metricMode === 'orders' ? 'bg-surface text-primary shadow-sm font-medium' : 'text-fg-muted'"
                @click="metricMode = 'orders'"
              >
                提数工单数
              </button>
            </div>
          </div>
          <ProChart :option="trendOption" :loading="loading" height="280px" />
        </div>

        <div class="lg:col-span-4 rounded-xl border border-border bg-surface p-5 flex flex-col justify-between">
          <h3 class="text-sm font-semibold text-fg">科室提数分布</h3>
          <ProChart :option="channelOption" :loading="loading" height="200px" />
          <div class="grid grid-cols-2 gap-2 pt-2 text-xs">
            <div
              v-for="(c, idx) in stats?.channels || []"
              :key="c.name"
              class="flex items-center justify-between rounded-lg bg-surface-subtle px-2.5 py-1.5"
            >
              <span class="flex items-center gap-1.5 text-fg-muted truncate">
                <span
                  class="h-2 w-2 shrink-0 rounded-full"
                  :style="{ backgroundColor: themeStore.chartTheme.palette[idx % 4] }"
                />
                {{ c.name }}
              </span>
              <span class="font-medium text-fg tabular-nums">{{ c.value }}</span>
            </div>
          </div>
        </div>
      </div>

      <!-- 7:5 待处理任务 + 6 宫格快捷入口 -->
      <div class="grid grid-cols-1 lg:grid-cols-12 gap-4">
        <div class="lg:col-span-7 rounded-xl border border-border bg-surface p-5">
          <div class="mb-3 flex items-center justify-between">
            <h3 class="text-sm font-semibold text-fg">待处理任务</h3>
            <button
              type="button"
              class="inline-flex items-center gap-1 text-xs font-medium text-primary hover:underline"
              @click="router.push('/message')"
            >
              <span>查看全部</span>
              <AppIcon name="ArrowRight" :size="13" />
            </button>
          </div>
          <div class="overflow-x-auto">
            <table class="w-full text-left text-xs">
              <thead class="border-b border-divider text-fg-muted">
                <tr>
                  <th class="py-2.5 font-medium">任务名称</th>
                  <th class="py-2.5 font-medium">类型</th>
                  <th class="py-2.5 font-medium">状态</th>
                  <th class="py-2.5 font-medium">时间</th>
                  <th class="py-2.5 text-right font-medium">操作</th>
                </tr>
              </thead>
              <tbody class="divide-y divide-divider">
                <tr v-for="todo in stats?.todos || []" :key="todo.id" class="hover:bg-hover">
                  <td class="py-3 font-medium text-fg">{{ todo.name }}</td>
                  <td class="py-3 text-fg-muted">{{ todo.type }}</td>
                  <td class="py-3">
                    <span class="rounded-md px-2 py-0.5 text-[11px] font-medium" :class="todoToneClass[todo.tone]">
                      {{ todo.status }}
                    </span>
                  </td>
                  <td class="py-3 text-fg-muted tabular-nums">{{ todo.time }}</td>
                  <td class="py-3 text-right">
                    <button
                      type="button"
                      class="text-primary font-medium hover:underline"
                      @click="router.push(todo.path)"
                    >
                      {{ todo.tone === 'success' ? '详情' : '处理' }}
                    </button>
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
        </div>

        <div class="lg:col-span-5 rounded-xl border border-border bg-surface p-5">
          <h3 class="mb-3 text-sm font-semibold text-fg">快捷入口</h3>
          <div class="grid grid-cols-3 gap-3">
            <button
              v-for="entry in quickEntries"
              :key="entry.title"
              type="button"
              class="flex flex-col items-center justify-center gap-2 rounded-xl border border-border bg-surface-subtle/50 p-4 text-xs font-medium text-fg transition-all hover:border-primary/40 hover:bg-hover cursor-pointer"
              @click="router.push(entry.path)"
            >
              <div class="flex h-9 w-9 items-center justify-center rounded-lg" :class="entry.tone">
                <AppIcon :name="entry.icon" :size="18" />
              </div>
              <span>{{ entry.title }}</span>
            </button>
          </div>
        </div>
      </div>
    </div>
  </PageContainer>
</template>
