import { createApp } from 'vue'
import { createPinia } from 'pinia'
import piniaPluginPersistedstate from 'pinia-plugin-persistedstate'
import { appConfig } from '@/config/app.config'
import { loadBranding } from '@/config/branding'
import '@/core/theme/tokens.css'
import { i18n } from '@/core/i18n'
import { setMockHandler } from '@/core/http'
import { getDiscreteApi } from '@/core/theme/discrete'
import { useAuthStore } from '@/core/auth'
import { setupPermissionDirective } from '@/core/auth/permission'
import { router } from '@/core/router'
import App from './App.vue'

async function bootstrap() {
  const app = createApp(App)

  const pinia = createPinia()
  pinia.use(piniaPluginPersistedstate)
  app.use(pinia)
  app.use(i18n)
  setupPermissionDirective(app)

  // 在 router.beforeEach（runWithContext）触发前初始化 Naive UI discrete API，
  // 避免 Vue 3.5+ inject() 优先读取 currentApp._context.provides 导致找不到 Provider
  getDiscreteApi()

  if (appConfig.enableMock) {
    const { mockRequestHandler } = await import('@/mock/handler')
    setMockHandler(mockRequestHandler)
  }

  const authStore = useAuthStore()
  authStore.onSessionExpired(() => {
    const current = router.currentRoute.value
    if (current.path !== '/login') {
      void router.push({ path: '/login', query: { redirect: current.fullPath } })
    }
  })

  app.use(router)
  app.mount('#app')
  void loadBranding()
}

void bootstrap()
