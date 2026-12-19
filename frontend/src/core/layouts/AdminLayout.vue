<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useFullscreen } from '@vueuse/core'
import { appConfig } from '@/config/app.config'
import { setupBusinessCommands } from '@/config/commands'
import { useThemeStore } from '@/core/theme'
import { useTabsStore } from '@/core/router/tabs'
import { useNotificationStore } from '@/core/notification'
import { registerSystemCommands } from '@/core/search/systemCommands'
import CommandPalette from '@/core/search/CommandPalette.vue'
import AppIcon from '@/core/components/AppIcon.vue'
import AppSidebar from './components/AppSidebar.vue'
import AppHeader from './components/AppHeader.vue'
import TabsBar from './components/TabsBar.vue'
import SettingsDrawer from './components/SettingsDrawer.vue'

const route = useRoute()
const router = useRouter()
const themeStore = useThemeStore()
const tabsStore = useTabsStore()
const notificationStore = useNotificationStore()
const { toggle: toggleBrowserFullscreen } = useFullscreen()

const settingsVisible = ref(false)
const contentFullscreen = ref(false)
const activeTopKey = ref('')

const showSidebar = computed(
  () => !contentFullscreen.value && themeStore.state.layout !== 'top',
)
const showTabsBar = computed(
  () => !contentFullscreen.value && appConfig.enableTabs && themeStore.state.showTabs,
)

function handleEscExit(e: KeyboardEvent) {
  if (e.key === 'Escape' && contentFullscreen.value) {
    contentFullscreen.value = false
  }
}

onMounted(() => {
  window.addEventListener('keydown', handleEscExit)
  notificationStore.startPolling()
  registerSystemCommands({
    router,
    openSettings: () => {
      settingsVisible.value = true
    },
    toggleContentFullscreen: () => {
      contentFullscreen.value = !contentFullscreen.value
    },
    toggleBrowserFullscreen: () => {
      void toggleBrowserFullscreen()
    },
  })
  setupBusinessCommands(router)
})

onBeforeUnmount(() => {
  window.removeEventListener('keydown', handleEscExit)
  notificationStore.stopPolling()
})
</script>

<template>
  <div class="flex h-screen w-screen overflow-hidden bg-canvas text-fg">
    <!-- 左侧边栏（上下布局或页面全屏时隐藏） -->
    <AppSidebar
      v-if="showSidebar"
      :mode="themeStore.state.layout === 'top' ? 'side' : themeStore.state.layout"
      :active-top-key="activeTopKey"
      @update:active-top-key="activeTopKey = $event"
    />

    <!-- 右侧主列 -->
    <div class="flex min-w-0 flex-1 flex-col overflow-hidden">
      <AppHeader
        v-if="!contentFullscreen"
        :content-fullscreen="contentFullscreen"
        :active-top-key="activeTopKey"
        @open-settings="settingsVisible = true"
        @toggle-content-fullscreen="contentFullscreen = !contentFullscreen"
        @update:active-top-key="activeTopKey = $event"
      />

      <TabsBar
        v-if="showTabsBar"
        :content-fullscreen="contentFullscreen"
        @toggle-content-fullscreen="contentFullscreen = !contentFullscreen"
      />

      <!-- 内容区全屏时的悬浮退出按钮 -->
      <button
        v-if="contentFullscreen"
        type="button"
        class="fixed top-3 right-4 z-50 inline-flex items-center gap-1.5 rounded-full border border-border bg-surface/90 px-3 py-1.5 text-xs font-medium text-fg shadow-lg backdrop-blur transition-colors hover:bg-hover"
        @click="contentFullscreen = false"
      >
        <AppIcon name="Minimize2" :size="14" />
        <span>退出全屏 (ESC)</span>
      </button>

      <!-- 主内容画布 -->
      <main class="relative flex-1 flex flex-col overflow-y-auto overflow-x-hidden bg-canvas">
        <RouterView v-slot="{ Component }">
          <Transition
            :name="themeStore.state.enableTransition ? themeStore.state.transitionName : ''"
            mode="out-in"
          >
            <KeepAlive :include="tabsStore.cachedNames">
              <component
                :is="Component"
                v-if="!tabsStore.isReloading"
                :key="route.fullPath"
              />
            </KeepAlive>
          </Transition>
        </RouterView>
      </main>
    </div>

    <!-- 系统偏好设置悬浮抽屉 -->
    <SettingsDrawer v-model:show="settingsVisible" />

    <!-- 全局命令搜索面板 Ctrl+K -->
    <CommandPalette />
  </div>
</template>
