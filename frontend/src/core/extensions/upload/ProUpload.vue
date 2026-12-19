<script setup lang="ts">
import { computed, ref } from 'vue'
import { NProgress } from 'naive-ui'
import { apiConfig } from '@/config/api.config'
import { discrete } from '@/core/theme/discrete'
import AppIcon from '@/core/components/AppIcon.vue'

export type UploadMode = 'avatar' | 'image-card' | 'file-list' | 'dragger'

const props = withDefaults(
  defineProps<{
    value?: string | string[] | null
    mode?: UploadMode
    accept?: string
    maxSizeMb?: number
    hint?: string
    disabled?: boolean
  }>(),
  {
    value: null,
    mode: 'image-card',
    accept: 'image/png,image/jpeg,image/webp',
    maxSizeMb: 5,
    hint: '',
    disabled: false,
  },
)

const emit = defineEmits<{
  (e: 'update:value', val: string | string[] | null): void
}>()

const uploading = ref(false)
const progress = ref(0)
const fileInputRef = ref<HTMLInputElement | null>(null)

const singleUrl = computed(() =>
  typeof props.value === 'string' ? props.value : Array.isArray(props.value) ? (props.value[0] ?? '') : '',
)

const fileList = computed(() =>
  Array.isArray(props.value) ? props.value : props.value ? [props.value] : [],
)

function triggerSelect() {
  if (props.disabled || uploading.value) return
  fileInputRef.value?.click()
}

async function handleFileChange(e: Event) {
  const input = e.target as HTMLInputElement
  const file = input.files?.[0]
  input.value = ''
  if (!file) return

  const sizeMb = file.size / (1024 * 1024)
  if (sizeMb > props.maxSizeMb) {
    discrete.message.warning(`文件大小不能超过 ${props.maxSizeMb} MB`)
    return
  }

  uploading.value = true
  progress.value = 10
  try {
    const res = await apiConfig.uploadAdapter({
      file,
      onProgress: (p) => {
        progress.value = p
      },
    })
    if (props.mode === 'file-list' || props.mode === 'dragger') {
      emit('update:value', [...fileList.value, res.url])
    } else {
      emit('update:value', res.url)
    }
    discrete.message.success('上传成功')
  } catch (err) {
    discrete.message.error((err as Error).message || '上传失败')
  } finally {
    uploading.value = false
    progress.value = 0
  }
}

function removeSingle() {
  emit('update:value', null)
}

function removeAt(idx: number) {
  const next = [...fileList.value]
  next.splice(idx, 1)
  emit('update:value', next)
}
</script>

<template>
  <div class="w-full">
    <input
      ref="fileInputRef"
      type="file"
      :accept="accept"
      class="hidden"
      @change="handleFileChange"
    />

    <!-- 模式 1: avatar 圆形头像 -->
    <div v-if="mode === 'avatar'" class="relative inline-block">
      <div
        class="h-24 w-24 overflow-hidden rounded-full border-2 border-border bg-surface-subtle flex items-center justify-center cursor-pointer"
        @click="triggerSelect"
      >
        <img v-if="singleUrl" :src="singleUrl" alt="avatar" class="h-full w-full object-cover" />
        <AppIcon v-else name="User" :size="32" class="text-fg-muted" />
      </div>
      <button
        type="button"
        class="absolute right-0 bottom-0 flex h-7 w-7 items-center justify-center rounded-full border-2 border-surface bg-primary text-white shadow cursor-pointer"
        title="更换头像"
        @click="triggerSelect"
      >
        <AppIcon name="Camera" :size="14" />
      </button>
    </div>

    <!-- 模式 2: image-card 封面卡片 -->
    <div
      v-else-if="mode === 'image-card'"
      class="group relative flex flex-col items-center justify-center rounded-xl border border-dashed border-border bg-surface-subtle/60 p-4 transition-colors hover:border-primary/50"
    >
      <div v-if="singleUrl" class="relative w-full aspect-video overflow-hidden rounded-lg border border-border">
        <img :src="singleUrl" alt="cover" class="h-full w-full object-cover" />
        <div class="absolute inset-0 flex items-center justify-center gap-2 bg-slate-900/45 opacity-0 transition-opacity group-hover:opacity-100">
          <button
            type="button"
            class="flex h-8 w-8 items-center justify-center rounded-lg bg-surface/90 text-fg hover:text-primary"
            title="重新上传"
            @click="triggerSelect"
          >
            <AppIcon name="RefreshCw" :size="15" />
          </button>
          <button
            type="button"
            class="flex h-8 w-8 items-center justify-center rounded-lg bg-surface/90 text-rose-600 hover:bg-rose-50"
            title="移除图片"
            @click="removeSingle"
          >
            <AppIcon name="Trash2" :size="15" />
          </button>
        </div>
      </div>

      <button
        v-else
        type="button"
        class="flex w-full aspect-video flex-col items-center justify-center gap-2 text-fg-muted cursor-pointer"
        @click="triggerSelect"
      >
        <div class="flex h-10 w-10 items-center justify-center rounded-full bg-primary-soft text-primary">
          <AppIcon name="ImagePlus" :size="20" />
        </div>
        <span class="text-xs font-medium text-fg">点击上传封面图片</span>
      </button>

      <NProgress
        v-if="uploading"
        type="line"
        :percentage="progress"
        :show-indicator="false"
        class="mt-2"
      />
      <p class="mt-2 text-center text-[11px] text-fg-muted">
        {{ hint || `支持 PNG/JPG，建议 16:9，不超过 ${maxSizeMb}MB` }}
      </p>
    </div>

    <!-- 模式 3 & 4: file-list / dragger -->
    <div v-else class="space-y-2.5">
      <div
        class="flex flex-col items-center justify-center rounded-xl border border-dashed border-border bg-surface-subtle/60 px-4 py-6 text-center cursor-pointer hover:border-primary/50"
        @click="triggerSelect"
      >
        <AppIcon name="UploadCloud" :size="24" class="text-primary mb-1.5" />
        <div class="text-xs font-medium text-fg">点击上传附件</div>
        <div class="mt-0.5 text-[11px] text-fg-muted">单文件不超过 {{ maxSizeMb }}MB</div>
      </div>
      <div v-if="fileList.length > 0" class="space-y-1.5">
        <div
          v-for="(item, idx) in fileList"
          :key="idx"
          class="flex items-center justify-between rounded-lg border border-border bg-surface px-3 py-1.5 text-xs"
        >
          <span class="truncate font-mono text-fg-muted max-w-[220px]">{{ item.slice(0, 48) }}</span>
          <button type="button" class="text-rose-500 hover:underline" @click="removeAt(idx)">
            移除
          </button>
        </div>
      </div>
    </div>
  </div>
</template>
