<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { NButton, NForm, NFormItem, NInput, NModal, NSelect, NSwitch } from 'naive-ui'
import { articleApi } from '@/api/article'
import { DictSelect } from '@/core/dict'
import { discrete } from '@/core/theme/discrete'
import { AppIcon, PageContainer } from '@/core/components'
import { MarkdownEditor, RichEditor } from '@/core/extensions/editor'
import { ProUpload } from '@/core/extensions/upload'
import type { ArticleForm } from './types'

defineOptions({ name: 'ContentArticle' })

const router = useRouter()
const saving = ref(false)
const previewVisible = ref(false)

const form = reactive<ArticleForm>({
  title: '',
  summary: '',
  editorMode: 'richtext',
  content: '',
  markdown: '',
  cover: null,
  category: 'tech',
  tags: ['Vue3', '设计系统', '中后台'],
  isTop: true,
  allowComment: true,
  scheduledPublish: false,
  visibility: 'all',
  status: 'draft',
  autoSavedAt: '14:20',
})

onMounted(async () => {
  const draft = await articleApi.getDraft()
  Object.assign(form, draft)
})

async function handleSave(status: 'draft' | 'published') {
  if (!form.title.trim()) {
    discrete.message.warning('请输入文章标题')
    return
  }
  saving.value = true
  try {
    const saved = await articleApi.save({ ...form, status })
    Object.assign(form, saved)
    discrete.message.success(status === 'published' ? '文章已立即发布' : '草稿保存成功')
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <PageContainer>
    <div class="flex-1 flex flex-col gap-4">
      <!-- 顶部返回与状态 -->
      <div class="flex items-center gap-3">
        <NButton size="small" @click="router.back()">
          <template #icon><AppIcon name="ArrowLeft" :size="14" /></template>
          返回列表
        </NButton>
        <h1 class="text-lg font-bold text-fg">发布文章</h1>
        <span
          class="rounded-md px-2 py-0.5 text-xs font-medium"
          :class="
            form.status === 'published'
              ? 'bg-emerald-500/10 text-emerald-600 dark:text-emerald-400'
              : 'bg-amber-500/12 text-amber-600 dark:text-amber-400'
          "
        >
          {{ form.status === 'published' ? '已发布' : '草稿' }}
        </span>
      </div>

      <!-- 8:4 主副分栏双白卡 -->
      <div class="grid grid-cols-1 lg:grid-cols-12 gap-4 items-stretch flex-1">
        <!-- 左侧 8 列主内容卡 -->
        <div class="lg:col-span-8 rounded-xl border border-border bg-surface p-6 space-y-5">
          <NForm :model="form" label-placement="top">
            <NFormItem label="文章标题" required>
              <NInput v-model:value="form.title" placeholder="请输入清晰的文章标题" />
            </NFormItem>

            <NFormItem label="文章摘要">
              <NInput
                v-model:value="form.summary"
                type="textarea"
                :rows="3"
                placeholder="请输入文章核心摘要..."
              />
            </NFormItem>

            <div class="space-y-2">
              <div class="flex items-center justify-between">
                <label class="text-xs font-medium text-fg">
                  正文内容 <span class="text-rose-500">*</span>
                </label>
                <div class="inline-flex rounded-lg border border-border bg-surface-subtle p-0.5 text-xs">
                  <button
                    type="button"
                    class="rounded-md px-3 py-1 font-medium transition-colors"
                    :class="form.editorMode === 'richtext' ? 'bg-primary text-white' : 'text-fg-muted hover:text-fg'"
                    @click="form.editorMode = 'richtext'"
                  >
                    富文本
                  </button>
                  <button
                    type="button"
                    class="rounded-md px-3 py-1 font-medium transition-colors"
                    :class="form.editorMode === 'markdown' ? 'bg-primary text-white' : 'text-fg-muted hover:text-fg'"
                    @click="form.editorMode = 'markdown'"
                  >
                    Markdown
                  </button>
                </div>
              </div>

              <RichEditor v-if="form.editorMode === 'richtext'" v-model:value="form.content" />
              <MarkdownEditor v-else v-model:value="form.markdown" />
            </div>
          </NForm>
        </div>

        <!-- 右侧 4 列发布设置卡 -->
        <div class="lg:col-span-4 rounded-xl border border-border bg-surface p-6 space-y-5">
          <h3 class="text-sm font-semibold text-fg">发布设置</h3>

          <NForm :model="form" label-placement="top">
            <NFormItem label="文章封面">
              <ProUpload v-model:value="form.cover" mode="image-card" :max-size-mb="5" />
            </NFormItem>

            <NFormItem label="文章分类" required>
              <DictSelect v-model:value="form.category" code="cms_article_cat" :clearable="false" />
            </NFormItem>

            <NFormItem label="内容标签">
              <NSelect
                v-model:value="form.tags"
                multiple
                tag
                filterable
                :options="[
                  { label: 'Vue3', value: 'Vue3' },
                  { label: '设计系统', value: '设计系统' },
                  { label: '中后台', value: '中后台' },
                  { label: 'TypeScript', value: 'TypeScript' },
                ]"
              />
            </NFormItem>

            <div class="space-y-3 border-t border-divider pt-4 text-xs">
              <div class="text-fg-muted font-medium">发布状态</div>
              <div class="flex items-center justify-between">
                <span class="text-fg">首页置顶</span>
                <NSwitch v-model:value="form.isTop" size="small" />
              </div>
              <div class="flex items-center justify-between">
                <span class="text-fg">允许评论</span>
                <NSwitch v-model:value="form.allowComment" size="small" />
              </div>
              <div class="flex items-center justify-between">
                <span class="text-fg">定时发布</span>
                <NSwitch v-model:value="form.scheduledPublish" size="small" />
              </div>
            </div>

            <NFormItem label="可见范围" class="mt-4">
              <NSelect
                v-model:value="form.visibility"
                :options="[
                  { label: '全部成员可见', value: 'all' },
                  { label: '仅内部管理员可见', value: 'admin' },
                  { label: '仅指定科室可见', value: 'dept' },
                ]"
              />
            </NFormItem>
          </NForm>
        </div>
      </div>

      <!-- 吸底操作栏 -->
      <div class="sticky bottom-0 z-20 -mx-4 -mb-4 mt-auto flex flex-wrap items-center justify-between gap-3 border-t border-border bg-surface/95 px-6 py-3.5 backdrop-blur">
        <div class="inline-flex items-center gap-2 text-xs text-fg-muted tabular-nums">
          <span class="h-2 w-2 rounded-full bg-emerald-500" />
          <span>已于 {{ form.autoSavedAt }} 自动保存草稿</span>
        </div>
        <div class="flex items-center gap-2.5">
          <NButton @click="previewVisible = true">预览</NButton>
          <NButton :loading="saving" @click="handleSave('draft')">保存草稿</NButton>
          <NButton type="primary" :loading="saving" @click="handleSave('published')">立即发布</NButton>
        </div>
      </div>
    </div>

    <!-- 预览弹窗 -->
    <NModal v-model:show="previewVisible" preset="card" :title="form.title || '文章预览'" style="width: 720px; max-width: 94vw">
      <div class="space-y-4">
        <p v-if="form.summary" class="rounded-lg bg-surface-subtle p-3 text-xs text-fg-muted">
          {{ form.summary }}
        </p>
        <div
          v-if="form.editorMode === 'richtext'"
          class="prose prose-sm max-w-none text-fg leading-7"
          v-html="form.content"
        />
        <pre v-else class="whitespace-pre-wrap rounded-lg bg-surface-subtle p-4 text-xs font-mono text-fg">{{ form.markdown }}</pre>
      </div>
    </NModal>
  </PageContainer>
</template>
