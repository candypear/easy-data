<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { NButton, NForm, NFormItem, NInput, NTabPane, NTabs, type FormInst, type FormRules } from 'naive-ui'
import { useAuthStore } from '@/core/auth'
import { useNotificationStore } from '@/core/notification'
import { http } from '@/core/http'
import { discrete } from '@/core/theme/discrete'
import { AppIcon, PageContainer } from '@/core/components'
import { ProUpload } from '@/core/extensions/upload'

defineOptions({ name: 'PersonalCenter' })

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()
const notificationStore = useNotificationStore()

const activeTab = ref<'basic' | 'security' | 'logs'>('security')
const savingProfile = ref(false)
const savingPwd = ref(false)

watch(
  () => route.query.tab,
  (val) => {
    if (val === 'basic' || val === 'security' || val === 'logs') {
      activeTab.value = val
    }
  },
  { immediate: true },
)

const profileForm = reactive({
  name: authStore.user?.name || '陈明远',
  phone: authStore.user?.phone || '13800138001',
  email: authStore.user?.email || 'admin@adminpro.cn',
  avatar: authStore.user?.avatar || '',
})

const pwdFormRef = ref<FormInst | null>(null)
const pwdForm = reactive({
  oldPassword: '',
  newPassword: '',
  confirmPassword: '',
})

const pwdRules: FormRules = {
  oldPassword: { required: true, message: '请输入当前密码', trigger: 'blur' },
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 8, message: '新密码至少 8 位字符', trigger: 'blur' },
  ],
  confirmPassword: [
    { required: true, message: '请再次输入新密码', trigger: 'blur' },
    {
      validator: (_rule, val) => val === pwdForm.newPassword,
      message: '两次输入的新密码不一致',
      trigger: 'blur',
    },
  ],
}

const pwdStrength = computed(() => {
  const pwd = pwdForm.newPassword
  if (!pwd) return { score: 0, label: '未输入', color: 'bg-border', textClass: 'text-fg-muted' }
  let score = 0
  if (pwd.length >= 8) score += 1
  if (/[A-Z]/.test(pwd) && /[a-z]/.test(pwd)) score += 1
  if (/\d/.test(pwd)) score += 1
  if (/[^A-Za-z0-9]/.test(pwd)) score += 1
  if (score <= 1) return { score: 1, label: '弱', color: 'bg-rose-500', textClass: 'text-rose-500' }
  if (score <= 3) return { score: 3, label: '中', color: 'bg-amber-500', textClass: 'text-amber-500' }
  return { score: 4, label: '强', color: 'bg-emerald-500', textClass: 'text-emerald-600 dark:text-emerald-400' }
})

const loginLogs = ref<
  Array<{ id: string; time: string; ip: string; location: string; browser: string; status: string }>
>([])

onMounted(async () => {
  const res = await http.get<{ records?: Array<{ id: string; time: string; ip: string; location: string; browser: string; status: string }> } | Array<{ id: string; time: string; ip: string; location: string; browser: string; status: string }>>('/api/auth/login-logs', {
    params: { current: 1, size: 20 },
  })
  loginLogs.value = Array.isArray(res) ? res : (res.records || [])
})

async function handleAvatarChange(val: string | string[] | null) {
  const url = typeof val === 'string' ? val : ''
  profileForm.avatar = url
  await http.put('/api/auth/profile', { avatar: url })
  authStore.updateUserProfile({ avatar: url })
}

async function handleSaveProfile() {
  savingProfile.value = true
  try {
    await http.put('/api/auth/profile', {
      name: profileForm.name,
      phone: profileForm.phone,
      email: profileForm.email,
    })
    authStore.updateUserProfile({
      name: profileForm.name,
      phone: profileForm.phone,
      email: profileForm.email,
    })
    discrete.message.success('基础资料已更新')
  } finally {
    savingProfile.value = false
  }
}

async function handleChangePassword() {
  await pwdFormRef.value?.validate()
  savingPwd.value = true
  try {
    await http.put('/api/auth/password', {
      oldPassword: pwdForm.oldPassword,
      newPassword: pwdForm.newPassword,
    })
    discrete.message.success('密码修改成功，请重新登录')
    await authStore.logout()
    await router.push('/login')
  } finally {
    savingPwd.value = false
  }
}
</script>

<template>
  <PageContainer>
    <div class="grid grid-cols-1 lg:grid-cols-12 gap-4 items-stretch flex-1">
      <!-- 左侧 4 列个人名片卡 -->
      <div class="lg:col-span-4 rounded-xl border border-border bg-surface p-6 space-y-6">
        <div class="flex flex-col items-center text-center">
          <ProUpload
            :value="profileForm.avatar"
            mode="avatar"
            @update:value="handleAvatarChange"
          />
          <div class="mt-4 flex items-center gap-2">
            <h2 class="text-lg font-bold text-fg">{{ authStore.user?.name || '陈明远' }}</h2>
            <span class="rounded-full bg-primary-soft px-2.5 py-0.5 text-xs font-medium text-primary">
              {{ authStore.user?.roleNames[0] || '超级管理员' }}
            </span>
          </div>
          <div class="mt-1.5 inline-flex items-center gap-1 text-xs text-fg-muted">
            <AppIcon name="Network" :size="14" />
            <span>{{ authStore.user?.deptName || '中心医院总部' }}</span>
          </div>
        </div>

        <div class="border-t border-divider pt-5 space-y-3 text-xs">
          <div class="flex items-center justify-between">
            <span class="inline-flex items-center gap-2 text-fg-muted">
              <AppIcon name="User" :size="14" />
              登录账号
            </span>
            <span class="font-mono font-medium text-fg">{{ authStore.user?.username || 'admin' }}</span>
          </div>
          <div class="flex items-center justify-between">
            <span class="inline-flex items-center gap-2 text-fg-muted">
              <AppIcon name="Smartphone" :size="14" />
              手机号码
            </span>
            <span class="tabular-nums text-fg">{{ authStore.user?.phone || '138****8001' }}</span>
          </div>
          <div class="flex items-center justify-between">
            <span class="inline-flex items-center gap-2 text-fg-muted">
              <AppIcon name="Mail" :size="14" />
              电子邮箱
            </span>
            <span class="text-fg">{{ authStore.user?.email || 'admin@adminpro.cn' }}</span>
          </div>
          <div class="flex items-center justify-between">
            <span class="inline-flex items-center gap-2 text-fg-muted">
              <AppIcon name="Clock" :size="14" />
              上次登录
            </span>
            <span class="tabular-nums text-fg">{{ authStore.user?.lastLoginAt || '2026-12-13 15:20' }}</span>
          </div>
        </div>

        <div class="border-t border-divider pt-4 space-y-2.5">
          <div class="text-xs font-medium text-fg-muted">拥有角色</div>
          <div class="flex flex-wrap gap-2">
            <span
              v-for="role in authStore.user?.roleNames || ['超级管理员']"
              :key="role"
              class="rounded-full border border-border bg-surface-subtle px-3 py-1 text-xs text-fg"
            >
              {{ role }}
            </span>
          </div>
        </div>

        <NButton block @click="router.push('/message')">
          查看我的未读消息 ({{ notificationStore.unreadCount }}) →
        </NButton>
      </div>

      <!-- 右侧 8 列 Tabs 配置区 -->
      <div class="lg:col-span-8 rounded-xl border border-border bg-surface p-6">
        <NTabs v-model:value="activeTab" type="line">
          <NTabPane name="basic" tab="基础资料">
            <NForm :model="profileForm" class="mt-4 max-w-md">
              <NFormItem label="用户姓名">
                <NInput v-model:value="profileForm.name" />
              </NFormItem>
              <NFormItem label="手机号码">
                <NInput v-model:value="profileForm.phone" />
              </NFormItem>
              <NFormItem label="电子邮箱">
                <NInput v-model:value="profileForm.email" />
              </NFormItem>
              <div class="pt-2">
                <NButton type="primary" :loading="savingProfile" @click="handleSaveProfile">
                  保存资料
                </NButton>
              </div>
            </NForm>
          </NTabPane>

          <NTabPane name="security" tab="安全设置">
            <div class="mt-4 space-y-6">
              <div>
                <h3 class="text-sm font-semibold text-fg">修改登录密码</h3>
                <p class="mt-0.5 text-xs text-fg-muted">
                  修改成功后将自动清除当前登录状态并跳转重新登录
                </p>

                <NForm
                  ref="pwdFormRef"
                  :model="pwdForm"
                  :rules="pwdRules"
                  class="mt-4 max-w-md"
                >
                  <NFormItem label="当前密码" path="oldPassword">
                    <NInput
                      v-model:value="pwdForm.oldPassword"
                      type="password"
                      show-password-on="click"
                      placeholder="请输入当前密码"
                    />
                  </NFormItem>
                  <NFormItem label="新密码" path="newPassword">
                    <div class="w-full space-y-2">
                      <NInput
                        v-model:value="pwdForm.newPassword"
                        type="password"
                        show-password-on="click"
                        placeholder="请输入 8-20 位新密码"
                      />
                      <!-- 实时密码强度条 -->
                      <div class="grid grid-cols-4 gap-1.5">
                        <div
                          v-for="idx in 4"
                          :key="idx"
                          class="h-1.5 rounded-full transition-colors"
                          :class="idx <= pwdStrength.score ? pwdStrength.color : 'bg-surface-subtle border border-border'"
                        />
                      </div>
                      <div class="text-xs" :class="pwdStrength.textClass">
                        密码强度：{{ pwdStrength.label }}
                        <span class="ml-3 text-fg-muted">✓ 8-20位字符 · 包含大小写字母与数字</span>
                      </div>
                    </div>
                  </NFormItem>
                  <NFormItem label="确认新密码" path="confirmPassword">
                    <NInput
                      v-model:value="pwdForm.confirmPassword"
                      type="password"
                      show-password-on="click"
                      placeholder="请再次输入新密码"
                    />
                  </NFormItem>
                  <div class="flex items-center gap-2 pt-1">
                    <NButton type="primary" :loading="savingPwd" @click="handleChangePassword">
                      保存新密码
                    </NButton>
                    <NButton
                      @click="
                        pwdForm.oldPassword = '';
                        pwdForm.newPassword = '';
                        pwdForm.confirmPassword = '';
                      "
                    >
                      重置
                    </NButton>
                  </div>
                </NForm>
              </div>

              <div class="border-t border-divider pt-5 space-y-3">
                <h3 class="text-sm font-semibold text-fg">账号安全绑定</h3>
                <div class="flex items-center justify-between text-xs">
                  <div class="flex items-center gap-3">
                    <AppIcon name="Smartphone" :size="15" class="text-fg-muted" />
                    <span class="text-fg-muted">绑定手机</span>
                    <span class="tabular-nums text-fg">已绑定：{{ profileForm.phone }}</span>
                  </div>
                  <button
                    type="button"
                    class="text-primary hover:underline"
                    @click="activeTab = 'basic'"
                  >
                    更换
                  </button>
                </div>
                <div class="flex items-center justify-between text-xs">
                  <div class="flex items-center gap-3">
                    <AppIcon name="Mail" :size="15" class="text-fg-muted" />
                    <span class="text-fg-muted">绑定邮箱</span>
                    <span class="text-fg">已绑定：{{ profileForm.email }}</span>
                  </div>
                  <button
                    type="button"
                    class="text-primary hover:underline"
                    @click="activeTab = 'basic'"
                  >
                    更换
                  </button>
                </div>
              </div>
            </div>
          </NTabPane>

          <NTabPane name="logs" tab="登录日志">
            <div class="mt-4 overflow-x-auto">
              <table class="w-full text-left text-xs">
                <thead class="border-b border-divider bg-surface-subtle text-fg-muted">
                  <tr>
                    <th class="px-3 py-2.5 font-medium">登录时间</th>
                    <th class="px-3 py-2.5 font-medium">IP 地址</th>
                    <th class="px-3 py-2.5 font-medium">地点</th>
                    <th class="px-3 py-2.5 font-medium">设备环境</th>
                    <th class="px-3 py-2.5 font-medium">结果</th>
                  </tr>
                </thead>
                <tbody class="divide-y divide-divider">
                  <tr v-for="log in loginLogs" :key="log.id" class="hover:bg-hover">
                    <td class="px-3 py-3 tabular-nums">{{ log.time }}</td>
                    <td class="px-3 py-3 font-mono">{{ log.ip }}</td>
                    <td class="px-3 py-3 text-fg-muted">{{ log.location }}</td>
                    <td class="px-3 py-3 text-fg-muted">{{ log.browser }}</td>
                    <td class="px-3 py-3">
                      <span class="inline-flex items-center gap-1 rounded-full bg-emerald-500/10 px-2 py-0.5 text-emerald-600 dark:text-emerald-400">
                        <span class="h-1.5 w-1.5 rounded-full bg-emerald-500" />
                        {{ log.status }}
                      </span>
                    </td>
                  </tr>
                </tbody>
              </table>
            </div>
          </NTabPane>
        </NTabs>
      </div>
    </div>
  </PageContainer>
</template>
