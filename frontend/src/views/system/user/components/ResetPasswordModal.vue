<script setup lang="ts">
import { reactive, ref, watch } from 'vue'
import {
  NAlert,
  NButton,
  NForm,
  NFormItem,
  NInput,
  NModal,
  NRadio,
  NRadioGroup,
  type FormInst,
  type FormRules,
} from 'naive-ui'
import { userApi } from '@/api/user'
import { discrete } from '@/core/theme/discrete'
import type { UserItem } from '../types'

const props = defineProps<{
  show: boolean
  user: UserItem | null
}>()

const emit = defineEmits<{
  (e: 'update:show', val: boolean): void
  (e: 'done'): void
}>()

const formRef = ref<FormInst | null>(null)
const submitting = ref(false)

const form = reactive({
  mode: 'default' as 'default' | 'custom',
  password: '',
  confirmPassword: '',
})

watch(
  () => props.show,
  (visible) => {
    if (visible) {
      form.mode = 'default'
      form.password = ''
      form.confirmPassword = ''
    }
  },
)

const rules: FormRules = {
  password: {
    validator: (_rule, value: string) => {
      if (form.mode !== 'custom') return true
      const v = value?.trim() ?? ''
      if (v.length < 8 || v.length > 64) {
        return new Error('密码长度需在 8 到 64 个字符之间')
      }
      return true
    },
    trigger: ['input', 'blur'],
  },
  confirmPassword: {
    validator: (_rule, value: string) => {
      if (form.mode !== 'custom') return true
      if ((value?.trim() ?? '') !== (form.password?.trim() ?? '')) {
        return new Error('两次输入的密码不一致')
      }
      return true
    },
    trigger: ['input', 'blur'],
  },
}

async function handleSubmit() {
  if (!props.user) return
  if (form.mode === 'custom') {
    await formRef.value?.validate()
  }
  submitting.value = true
  try {
    const customPwd = form.mode === 'custom' ? form.password.trim() : undefined
    await userApi.resetPassword(props.user.id, customPwd)
    discrete.message.success(
      customPwd
        ? `已重置用户「${props.user.name}」的密码`
        : `已将用户「${props.user.name}」密码重置为默认密码 EasyData@2026`,
    )
    emit('update:show', false)
    emit('done')
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <NModal
    :show="show"
    preset="card"
    title="重置用户密码"
    class="w-[460px] max-w-[92vw]"
    :mask-closable="false"
    @update:show="(val) => emit('update:show', val)"
  >
    <div v-if="user" class="space-y-4">
      <div class="rounded-lg border border-border bg-surface-subtle px-3.5 py-2.5 text-sm">
        <span class="text-fg-muted">目标账号：</span>
        <span class="font-medium text-fg">{{ user.name }}</span>
        <span class="ml-1.5 font-mono text-xs text-fg-muted">({{ user.username }})</span>
      </div>

      <NAlert type="warning" :show-icon="true">
        重置密码后，该用户所有已登录会话将被强制下线，需使用新密码重新登录。
      </NAlert>

      <NForm ref="formRef" :model="form" :rules="rules" label-placement="top">
        <NFormItem label="重置方式" path="mode">
          <NRadioGroup v-model:value="form.mode">
            <NRadio value="default">恢复默认初始密码（EasyData@2026）</NRadio>
            <NRadio value="custom">自定义新密码</NRadio>
          </NRadioGroup>
        </NFormItem>

        <template v-if="form.mode === 'custom'">
          <NFormItem label="新密码" path="password">
            <NInput
              v-model:value="form.password"
              type="password"
              show-password-on="click"
              maxlength="64"
              placeholder="请输入 8~64 位新密码"
            />
          </NFormItem>
          <NFormItem label="确认新密码" path="confirmPassword">
            <NInput
              v-model:value="form.confirmPassword"
              type="password"
              show-password-on="click"
              maxlength="64"
              placeholder="请再次输入新密码"
            />
          </NFormItem>
        </template>
      </NForm>
    </div>

    <template #footer>
      <div class="flex items-center justify-end gap-2">
        <NButton @click="emit('update:show', false)">取消</NButton>
        <NButton type="primary" :loading="submitting" @click="handleSubmit">
          确认重置
        </NButton>
      </div>
    </template>
  </NModal>
</template>
