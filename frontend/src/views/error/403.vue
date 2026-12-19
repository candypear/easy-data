<script setup lang="ts">
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ExceptionPage, PageContainer } from '@/core/components'

defineOptions({ name: 'Forbidden' })

const route = useRoute()
const router = useRouter()

const targetPath = computed(() => String(route.query.from || route.fullPath))
</script>

<template>
  <PageContainer full-height>
    <ExceptionPage :status="403" :path="targetPath" trace-id="req_8f2a9c41">
      <template #footer>
        <div class="mt-10 flex flex-wrap items-center justify-center gap-2 text-xs text-fg-muted">
          <span>异常页规范预览：</span>
          <button
            type="button"
            class="inline-flex items-center gap-1 rounded-full bg-primary-soft px-2.5 py-1 font-medium text-primary"
            @click="router.push('/403')"
          >
            <span class="h-1.5 w-1.5 rounded-full bg-primary" />
            403 无权访问
          </button>
          <button
            type="button"
            class="rounded-full bg-surface-subtle border border-border px-2.5 py-1 hover:bg-hover hover:text-fg"
            @click="router.push('/404')"
          >
            404 页面不存在
          </button>
          <button
            type="button"
            class="rounded-full bg-surface-subtle border border-border px-2.5 py-1 hover:bg-hover hover:text-fg"
            @click="router.push('/500')"
          >
            500 服务异常
          </button>
        </div>
      </template>
    </ExceptionPage>
  </PageContainer>
</template>
