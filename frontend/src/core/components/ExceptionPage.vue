<script setup lang="ts">
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { NButton } from 'naive-ui'
import { discrete } from '@/core/theme/discrete'
import AppIcon from './AppIcon.vue'

const props = withDefaults(
  defineProps<{
    status: 403 | 404 | 500
    path?: string
    traceId?: string
    title?: string
    description?: string
  }>(),
  {
    path: '',
    traceId: 'req_8f2a9c41',
    title: '',
    description: '',
  },
)

const router = useRouter()

const presets: Record<403 | 404 | 500, { title: string; desc: string; icon: string }> = {
  403: {
    title: '抱歉，您暂无权限访问该页面',
    desc: '当前账号缺少访问该模块所需的角色权限，请联系系统管理员开通，或从左侧菜单切换其他页面。',
    icon: 'ShieldBan',
  },
  404: {
    title: '抱歉，您访问的页面不存在',
    desc: '请检查访问地址是否正确，或页面已被移动、下线。您可以返回上一页或回到工作台继续操作。',
    icon: 'FileSearch',
  },
  500: {
    title: '抱歉，服务器开小差了',
    desc: '系统遇到未预期的服务异常，请复制下方 Trace ID 联系技术支持排查定位，或稍后重试。',
    icon: 'ServerCrash',
  },
}

const currentPreset = computed(() => presets[props.status])

async function copyTraceId() {
  if (!props.traceId) return
  try {
    await navigator.clipboard.writeText(props.traceId)
    discrete.message.success('已复制 Trace ID')
  } catch {
    discrete.message.info(props.traceId)
  }
}
</script>

<template>
  <div class="flex flex-1 min-h-[calc(100vh-128px)] w-full flex-col items-center justify-center rounded-xl border border-border bg-surface p-8 text-center">
    <!-- 自适应轻量 SVG 插画 -->
    <div class="mb-6 flex h-32 w-44 items-center justify-center rounded-2xl bg-primary-soft text-primary">
      <AppIcon :name="currentPreset.icon" :size="60" :stroke-width="1.5" />
    </div>

    <div class="text-5xl font-bold tracking-tight text-fg tabular-nums">{{ status }}</div>
    <h2 class="mt-3 text-xl font-semibold text-fg">{{ title || currentPreset.title }}</h2>
    <p class="mt-2 max-w-lg text-sm text-fg-muted leading-6">
      {{ description || currentPreset.desc }}
    </p>

    <div
      v-if="path || traceId"
      class="mt-5 inline-flex flex-wrap items-center justify-center gap-2 rounded-full border border-border bg-surface-subtle px-4 py-1.5 text-xs text-fg-muted"
    >
      <span v-if="path">
        请求路径：<span class="font-mono text-fg">{{ path }}</span>
      </span>
      <span v-if="path && traceId">·</span>
      <span v-if="traceId" class="inline-flex items-center gap-1.5">
        <span>Trace ID: <span class="font-mono text-fg">{{ traceId }}</span></span>
        <button
          type="button"
          class="inline-flex items-center text-fg-muted hover:text-primary"
          title="复制 Trace ID"
          @click="copyTraceId"
        >
          <AppIcon name="Copy" :size="13" />
        </button>
      </span>
    </div>

    <div class="mt-6 flex items-center gap-3">
      <NButton @click="router.back()">返回上一页</NButton>
      <NButton type="primary" @click="router.push('/dashboard')">返回工作台</NButton>
    </div>

    <slot name="footer" />
  </div>
</template>
