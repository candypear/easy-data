<script setup lang="ts">
import { computed, reactive, ref, watch } from 'vue'
import { NButton, NDivider, NDrawer, NDrawerContent, NInput, NSelect, NSwitch } from 'naive-ui'
import { brandingApi } from '@/api/branding'
import { applyBranding, brandingState } from '@/config/branding'
import {
  PRESET_COLORS,
  type AppearanceMode,
  type NavLayoutMode,
  type PageTransitionMode,
  type TabStyleMode,
} from '@/config/theme.config'
import { useAuthStore } from '@/core/auth'
import { useThemeStore } from '@/core/theme'
import { discrete } from '@/core/theme/discrete'
import AppIcon from '@/core/components/AppIcon.vue'

const props = defineProps<{
  show: boolean
}>()

const emit = defineEmits<{
  (e: 'update:show', val: boolean): void
}>()

const authStore = useAuthStore()
const themeStore = useThemeStore()

const canEditBranding = computed(() => authStore.hasPermission('system:config:edit'))
const logoInputRef = ref<HTMLInputElement | null>(null)
const savingBranding = ref(false)
const uploadingLogo = ref(false)
const resettingLogo = ref(false)

const brandingForm = reactive({
  appName: brandingState.appName,
  logoText: brandingState.logoText,
  copyright: brandingState.copyright,
})

const ALLOWED_LOGO_EXTS = new Set(['png', 'jpg', 'jpeg', 'webp', 'gif', 'ico', 'svg'])
const MAX_LOGO_SIZE = 2 * 1024 * 1024

function syncBrandingForm() {
  brandingForm.appName = brandingState.appName
  brandingForm.logoText = brandingState.logoText
  brandingForm.copyright = brandingState.copyright
}

watch(
  () => props.show,
  (visible) => {
    if (visible) {
      syncBrandingForm()
    }
  },
)

function triggerLogoSelect() {
  logoInputRef.value?.click()
}

async function handleLogoFileChange(event: Event) {
  const input = event.target as HTMLInputElement
  const file = input.files?.[0]
  input.value = ''
  if (!file) return

  const ext = file.name.split('.').pop()?.toLowerCase() ?? ''
  if (!ALLOWED_LOGO_EXTS.has(ext)) {
    discrete.message.warning('仅支持 png、jpg、jpeg、webp、gif、ico、svg 格式的图片')
    return
  }
  if (file.size > MAX_LOGO_SIZE) {
    discrete.message.warning('Logo 图片大小不能超过 2MB')
    return
  }

  uploadingLogo.value = true
  try {
    const res = await brandingApi.uploadLogo(file)
    applyBranding(res)
    discrete.message.success('系统 Logo 已更新')
  } finally {
    uploadingLogo.value = false
  }
}

async function handleResetLogo() {
  resettingLogo.value = true
  try {
    const res = await brandingApi.resetLogo()
    applyBranding(res)
    discrete.message.success('已恢复默认 Logo 图标')
  } finally {
    resettingLogo.value = false
  }
}

async function handleSaveBranding() {
  const appName = brandingForm.appName.trim()
  if (!appName) {
    discrete.message.warning('系统名称不能为空')
    return
  }
  savingBranding.value = true
  try {
    const res = await brandingApi.update({
      appName,
      logoText: brandingForm.logoText.trim() || appName,
      copyright: brandingForm.copyright.trim(),
    })
    applyBranding(res)
    syncBrandingForm()
    discrete.message.success('系统名称与版权信息已保存')
  } finally {
    savingBranding.value = false
  }
}

const appearanceOptions: Array<{ key: AppearanceMode; label: string }> = [
  { key: 'light', label: '浅色' },
  { key: 'dark', label: '深色' },
  { key: 'system', label: '跟随系统' },
]

const layoutOptions: Array<{ key: NavLayoutMode; label: string }> = [
  { key: 'side', label: '左右布局' },
  { key: 'top', label: '上下布局' },
  { key: 'mixed', label: '混合顶侧' },
  { key: 'double-side', label: '双栏侧边' },
]

const tabStyleOptions: Array<{ key: TabStyleMode; label: string }> = [
  { key: 'card', label: '卡片' },
  { key: 'underline', label: '灵动下划线' },
  { key: 'pill', label: '圆角胶囊' },
]

const transitionOptions: Array<{ label: string; value: PageTransitionMode }> = [
  { label: '右侧轻滑 (fade-slide)', value: 'fade-slide' },
  { label: '淡入淡出 (fade)', value: 'fade' },
  { label: '底部上浮 (fade-bottom)', value: 'fade-bottom' },
  { label: '轻微缩放 (fade-scale)', value: 'fade-scale' },
]

async function handleCopyConfig() {
  const code = themeStore.exportConfigSnippet()
  try {
    await navigator.clipboard.writeText(code)
    discrete.message.success('已复制 theme.config.ts 配置代码到剪贴板')
  } catch {
    discrete.message.info('当前环境不支持自动复制，请检查控制台输出')
  }
}

function handleReset() {
  themeStore.resetDefault()
  discrete.message.success('已恢复默认主题偏好')
}
</script>

<template>
  <NDrawer
    :show="show"
    :width="340"
    placement="right"
    :mask-closable="true"
    @update:show="(val) => emit('update:show', val)"
  >
    <NDrawerContent title="系统偏好设置" closable>
      <div class="space-y-6 text-sm text-fg">
        <!-- 系统名称与 Logo（仅授权管理员可见） -->
        <section v-if="canEditBranding" class="space-y-3">
          <div class="text-xs font-semibold text-fg">系统名称与 Logo</div>
          <div class="flex items-center gap-3 rounded-xl border border-border bg-surface-subtle p-3">
            <div
              class="flex h-11 w-11 shrink-0 items-center justify-center overflow-hidden rounded-lg border border-border"
              :class="brandingState.logoUrl ? 'bg-surface' : 'bg-primary text-white'"
            >
              <img
                v-if="brandingState.logoUrl"
                :src="brandingState.logoUrl"
                alt="系统 Logo"
                class="h-full w-full object-contain"
              />
              <AppIcon v-else name="Hexagon" :size="22" />
            </div>
            <div class="min-w-0 flex-1 space-y-1.5">
              <div class="flex flex-wrap items-center gap-2">
                <input
                  ref="logoInputRef"
                  type="file"
                  accept=".png,.jpg,.jpeg,.webp,.gif,.ico,.svg"
                  class="hidden"
                  @change="handleLogoFileChange"
                />
                <NButton
                  size="tiny"
                  type="primary"
                  secondary
                  :loading="uploadingLogo"
                  @click="triggerLogoSelect"
                >
                  上传 Logo
                </NButton>
                <NButton
                  v-if="brandingState.hasCustomLogo"
                  size="tiny"
                  :loading="resettingLogo"
                  @click="handleResetLogo"
                >
                  恢复默认
                </NButton>
              </div>
              <div class="text-[11px] text-fg-muted">支持 png/jpg/webp/gif/ico/svg，≤ 2MB</div>
            </div>
          </div>

          <div class="space-y-2.5">
            <div>
              <label class="mb-1 block text-xs text-fg-muted">系统名称</label>
              <NInput
                v-model:value="brandingForm.appName"
                size="small"
                maxlength="64"
                placeholder="例如：中心医院数据平台"
              />
            </div>
            <div>
              <label class="mb-1 block text-xs text-fg-muted">Logo 短标题（侧边栏 / 顶栏）</label>
              <NInput
                v-model:value="brandingForm.logoText"
                type="textarea"
                :autosize="{ minRows: 1, maxRows: 2 }"
                size="small"
                maxlength="32"
                placeholder="留空同系统名称；按回车可分主/副标题两行展示"
              />
              <div class="mt-1 text-[11px] text-fg-muted">单行自动缩放字号；如需两行可按回车拆成“组织名 + 平台名”</div>
            </div>
            <div>
              <label class="mb-1 block text-xs text-fg-muted">登录页版权信息</label>
              <NInput
                v-model:value="brandingForm.copyright"
                size="small"
                maxlength="128"
                placeholder="例如：© 2026 中心医院信息中心"
              />
            </div>
            <NButton
              size="small"
              type="primary"
              block
              :loading="savingBranding"
              @click="handleSaveBranding"
            >
              保存品牌配置
            </NButton>
          </div>
          <NDivider class="!my-1" />
        </section>

        <!-- 外观模式 -->
        <section>
          <div class="mb-2.5 text-xs font-semibold text-fg">外观模式</div>
          <div class="grid grid-cols-3 gap-1 rounded-lg bg-surface-subtle p-1 border border-border">
            <button
              v-for="item in appearanceOptions"
              :key="item.key"
              type="button"
              class="rounded-md py-1.5 text-xs font-medium transition-all"
              :class="
                themeStore.state.appearance === item.key
                  ? 'bg-surface text-primary shadow-sm'
                  : 'text-fg-muted hover:text-fg'
              "
              @click="themeStore.setAppearance(item.key)"
            >
              {{ item.label }}
            </button>
          </div>
        </section>

        <!-- 预设主题色 -->
        <section>
          <div class="mb-2.5 text-xs font-semibold text-fg">预设主题色</div>
          <div class="flex items-center justify-between gap-2">
            <button
              v-for="color in PRESET_COLORS"
              :key="color.key"
              type="button"
              class="flex h-7 w-7 items-center justify-center rounded-full transition-transform hover:scale-110"
              :style="{ backgroundColor: color.primary }"
              :title="color.label"
              @click="themeStore.setPrimaryKey(color.key)"
            >
              <AppIcon
                v-if="themeStore.state.primaryKey === color.key"
                name="Check"
                :size="14"
                class="text-white"
              />
            </button>
          </div>
        </section>

        <!-- 导航布局 2x2 缩略图 -->
        <section>
          <div class="mb-2.5 text-xs font-semibold text-fg">导航布局</div>
          <div class="grid grid-cols-2 gap-3">
            <button
              v-for="item in layoutOptions"
              :key="item.key"
              type="button"
              class="flex flex-col items-center gap-1.5 rounded-xl border p-2 text-xs transition-all"
              :class="
                themeStore.state.layout === item.key
                  ? 'border-primary bg-primary-soft text-primary font-medium'
                  : 'border-border bg-surface text-fg-muted hover:border-primary/40'
              "
              @click="themeStore.setLayout(item.key)"
            >
              <!-- 缩略示意图 -->
              <div class="relative h-14 w-full overflow-hidden rounded-md border border-border bg-canvas">
                <template v-if="item.key === 'side'">
                  <div class="absolute inset-y-0 left-0 w-1/4 bg-slate-800" />
                  <div class="absolute top-0 right-0 left-1/4 h-3 bg-surface border-b border-border" />
                </template>
                <template v-else-if="item.key === 'top'">
                  <div class="absolute top-0 inset-x-0 h-3.5 bg-primary" />
                </template>
                <template v-else-if="item.key === 'mixed'">
                  <div class="absolute top-0 inset-x-0 h-3.5 bg-primary" />
                  <div class="absolute top-3.5 bottom-0 left-0 w-1/4 bg-slate-700" />
                </template>
                <template v-else>
                  <div class="absolute inset-y-0 left-0 w-2.5 bg-slate-900" />
                  <div class="absolute inset-y-0 left-2.5 w-1/5 bg-surface border-r border-border" />
                  <div class="absolute top-0 right-0 left-[28%] h-3 bg-surface border-b border-border" />
                </template>
              </div>
              <span>{{ item.label }}</span>
            </button>
          </div>
        </section>

        <!-- 多标签页风格 -->
        <section>
          <div class="mb-2.5 text-xs font-semibold text-fg">多标签页风格</div>
          <div class="grid grid-cols-3 gap-1 rounded-lg bg-surface-subtle p-1 border border-border">
            <button
              v-for="item in tabStyleOptions"
              :key="item.key"
              type="button"
              class="rounded-md py-1.5 text-xs font-medium transition-all"
              :class="
                themeStore.state.tabStyle === item.key
                  ? 'bg-surface text-primary shadow-sm'
                  : 'text-fg-muted hover:text-fg'
              "
              @click="themeStore.setTabStyle(item.key)"
            >
              {{ item.label }}
            </button>
          </div>
        </section>

        <!-- 界面显示开关 -->
        <section class="space-y-3">
          <div class="text-xs font-semibold text-fg">界面显示</div>
          <div class="flex items-center justify-between">
            <span class="text-xs text-fg-muted">显示面包屑导航</span>
            <NSwitch v-model:value="themeStore.state.showBreadcrumb" size="small" />
          </div>
          <div class="flex items-center justify-between">
            <span class="text-xs text-fg-muted">面包屑显示图标</span>
            <NSwitch v-model:value="themeStore.state.showBreadcrumbIcon" size="small" />
          </div>
          <div class="flex items-center justify-between">
            <span class="text-xs text-fg-muted">显示多标签栏</span>
            <NSwitch v-model:value="themeStore.state.showTabs" size="small" />
          </div>
          <div class="flex items-center justify-between">
            <span class="text-xs text-fg-muted">标签栏显示图标</span>
            <NSwitch v-model:value="themeStore.state.showTabIcon" size="small" />
          </div>
        </section>

        <!-- 页面切换过渡 -->
        <section class="space-y-3">
          <div class="text-xs font-semibold text-fg">页面切换过渡</div>
          <div class="flex items-center justify-between">
            <span class="text-xs text-fg-muted">开启页面过渡动画</span>
            <NSwitch v-model:value="themeStore.state.enableTransition" size="small" />
          </div>
          <div class="flex items-center justify-between gap-3">
            <span class="text-xs text-fg-muted shrink-0">过渡特效预设</span>
            <NSelect
              v-model:value="themeStore.state.transitionName"
              :options="transitionOptions"
              size="small"
              :disabled="!themeStore.state.enableTransition"
            />
          </div>
        </section>
      </div>

      <template #footer>
        <div class="flex w-full items-center gap-3">
          <NButton class="flex-1" @click="handleReset">重置默认</NButton>
          <NButton type="primary" class="flex-1" @click="handleCopyConfig">
            <template #icon><AppIcon name="Copy" :size="15" /></template>
            复制配置
          </NButton>
        </div>
      </template>
    </NDrawerContent>
  </NDrawer>
</template>
