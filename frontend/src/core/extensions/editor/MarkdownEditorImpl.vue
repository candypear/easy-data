<script setup lang="ts">
import { MdEditor } from 'md-editor-v3'
import 'md-editor-v3/lib/style.css'
import { useThemeStore } from '@/core/theme'
import { apiConfig } from '@/config/api.config'

const props = withDefaults(
  defineProps<{
    value?: string
    height?: string
    uploadImage?: (file: File) => Promise<string>
  }>(),
  {
    value: '',
    height: '440px',
    uploadImage: undefined,
  },
)

const emit = defineEmits<{
  (e: 'update:value', val: string): void
}>()

const themeStore = useThemeStore()

async function handleUploadImg(files: File[], callback: (urls: string[]) => void) {
  const urls = await Promise.all(
    files.map((file) =>
      props.uploadImage
        ? props.uploadImage(file)
        : apiConfig.uploadAdapter({ file }).then((r) => r.url),
    ),
  )
  callback(urls)
}
</script>

<template>
  <div class="rounded-xl border border-border overflow-hidden">
    <MdEditor
      :model-value="value"
      :theme="themeStore.isDark ? 'dark' : 'light'"
      :style="{ height }"
      @update:model-value="(val) => emit('update:value', val)"
      @on-upload-img="handleUploadImg"
    />
  </div>
</template>
