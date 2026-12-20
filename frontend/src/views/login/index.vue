<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { NButton, NCheckbox, NForm, NFormItem, NInput, type FormInst, type FormRules } from 'naive-ui'
import { appConfig } from '@/config/app.config'
import { brandingState } from '@/config/branding'
import { useAuthStore } from '@/core/auth'
import { useThemeStore } from '@/core/theme'
import { currentLocale, toggleLocale } from '@/core/i18n'
import { discrete } from '@/core/theme/discrete'
import BlankLayout from '@/core/layouts/BlankLayout.vue'
import AppIcon from '@/core/components/AppIcon.vue'

defineOptions({ name: 'Login' })

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()
const themeStore = useThemeStore()

const formRef = ref<FormInst | null>(null)
const submitting = ref(false)

const form = reactive({
  username: 'admin',
  password: 'Admin@2026',
  remember: true,
})

const rules: FormRules = {
  username: { required: true, message: '请输入管理员账号', trigger: 'blur' },
  password: { required: true, message: '请输入登录密码', trigger: 'blur' },
}

const highlights = [
  {
    icon: 'Palette',
    title: '统一 Design Token 体系',
    desc: '明暗模式与品牌色一键切换',
  },
  {
    icon: 'ShieldCheck',
    title: '安全鉴权与 RBAC 引擎',
    desc: '双 Token 无感刷新与细粒度权限',
  },
  {
    icon: 'Boxes',
    title: '模块化开箱扩展能力',
    desc: '富文本、图表大屏、导出按需加载',
  },
]

function fillDemo(role: 'admin' | 'operator') {
  form.username = role
  form.password = role === 'admin' ? 'Admin@2026' : 'Operator@2026'
  discrete.message.info(`已填入${role === 'admin' ? '超级管理员' : '运营人员'}演示账号`)
}

async function handleLogin() {
  await formRef.value?.validate()
  submitting.value = true
  try {
    await authStore.login({
      username: form.username,
      password: form.password,
      remember: form.remember,
    })
    discrete.message.success('登录成功')
    const redirect = String(route.query.redirect || '/dashboard')
    await router.push(redirect)
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <BlankLayout>
    <div class="grid min-h-screen w-full grid-cols-1 lg:grid-cols-2">
      <!-- 左侧深色品牌介绍区（锁定 .dark 语义作用域） -->
      <div class="dark relative hidden lg:flex flex-col justify-between bg-canvas p-12 text-fg overflow-hidden">
        <!-- 网格纹理装饰 -->
        <div
          class="pointer-events-none absolute inset-0 opacity-20"
          style="background-image: radial-gradient(var(--app-border) 1px, transparent 1px); background-size: 24px 24px;"
        />
        <div class="relative z-10 flex items-center gap-3">
          <div
            class="flex h-9 w-9 shrink-0 items-center justify-center overflow-hidden rounded-xl"
            :class="brandingState.logoUrl ? 'bg-transparent' : 'bg-primary text-white shadow'"
          >
            <img
              v-if="brandingState.logoUrl"
              :src="brandingState.logoUrl"
              alt="Logo"
              class="h-full w-full object-contain"
            />
            <AppIcon v-else name="Hexagon" :size="20" />
          </div>
          <span class="min-w-0 whitespace-normal break-words text-xl font-bold leading-tight tracking-tight">{{ brandingState.appName }}</span>
        </div>

        <div class="relative z-10 max-w-md space-y-6">
          <div>
            <h1 class="text-3xl font-bold tracking-tight">现代企业级后台管理基座</h1>
            <p class="mt-2.5 text-sm text-fg-muted">
              统一视觉规范 · 高效权限架构 · 为长期演进而生
            </p>
          </div>

          <div class="space-y-3">
            <div
              v-for="item in highlights"
              :key="item.title"
              class="flex items-center gap-4 rounded-xl border border-border bg-surface/80 p-4 backdrop-blur"
            >
              <div class="flex h-10 w-10 shrink-0 items-center justify-center rounded-lg bg-primary-soft text-primary">
                <AppIcon :name="item.icon" :size="20" />
              </div>
              <div>
                <div class="text-sm font-semibold text-fg">{{ item.title }}</div>
                <div class="mt-0.5 text-xs text-fg-muted">{{ item.desc }}</div>
              </div>
            </div>
          </div>
        </div>

        <div class="relative z-10 text-xs text-fg-muted">
          {{ brandingState.copyright }}
        </div>
      </div>

      <!-- 右侧表单区 -->
      <div class="relative flex flex-col items-center justify-center bg-surface p-6 sm:p-12">
        <!-- 右上角明暗与中英文切换 -->
        <div class="absolute top-6 right-6 flex items-center gap-2">
          <button
            type="button"
            class="inline-flex h-9 w-9 items-center justify-center rounded-lg border border-border bg-surface text-fg-muted hover:bg-hover hover:text-fg"
            title="切换明暗主题"
            @click="themeStore.toggleDark()"
          >
            <AppIcon :name="themeStore.isDark ? 'Sun' : 'Moon'" :size="17" />
          </button>
          <button
            v-if="appConfig.enableI18n"
            type="button"
            class="inline-flex h-9 items-center justify-center rounded-lg border border-border bg-surface px-3 text-xs font-medium text-fg-muted hover:bg-hover hover:text-fg"
            @click="toggleLocale()"
          >
            {{ currentLocale === 'zh-CN' ? '中/En' : 'En/中' }}
          </button>
        </div>

        <div class="w-full max-w-[380px] space-y-6">
          <div class="text-center">
            <h2 class="text-2xl font-bold text-fg">{{ $t('login.title') }}</h2>
            <p class="mt-1.5 text-sm text-fg-muted">{{ $t('login.subtitle') }}</p>
          </div>

          <NForm ref="formRef" :model="form" :rules="rules" size="large">
            <NFormItem label="账号" path="username">
              <NInput
                v-model:value="form.username"
                :placeholder="$t('login.usernamePlaceholder')"
                @keydown.enter="handleLogin"
              >
                <template #prefix>
                  <AppIcon name="User" :size="16" class="text-fg-muted" />
                </template>
              </NInput>
            </NFormItem>

            <NFormItem label="密码" path="password">
              <NInput
                v-model:value="form.password"
                type="password"
                show-password-on="click"
                :placeholder="$t('login.passwordPlaceholder')"
                @keydown.enter="handleLogin"
              >
                <template #prefix>
                  <AppIcon name="Lock" :size="16" class="text-fg-muted" />
                </template>
              </NInput>
            </NFormItem>

            <div class="mb-5 flex items-center justify-between text-xs">
              <NCheckbox v-model:checked="form.remember">{{ $t('login.rememberMe') }}</NCheckbox>
              <button
                type="button"
                class="text-primary hover:underline"
                @click="discrete.message.info('演示环境可使用下方快捷体验账号直接登录')"
              >
                {{ $t('login.forgotPassword') }}
              </button>
            </div>

            <NButton type="primary" block size="large" :loading="submitting" @click="handleLogin">
              {{ $t('login.submit') }}
            </NButton>
          </NForm>

          <div class="space-y-3 pt-2">
            <div class="relative flex items-center justify-center text-xs text-fg-muted">
              <span class="h-px flex-1 bg-divider" />
              <span class="px-3">{{ $t('login.demoTitle') }}</span>
              <span class="h-px flex-1 bg-divider" />
            </div>
            <div class="grid grid-cols-2 gap-3">
              <NButton @click="fillDemo('admin')">{{ $t('login.demoAdmin') }}</NButton>
              <NButton @click="fillDemo('operator')">{{ $t('login.demoOperator') }}</NButton>
            </div>
          </div>
        </div>
      </div>
    </div>
  </BlankLayout>
</template>
