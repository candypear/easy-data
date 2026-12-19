<script setup lang="ts">
import { onMounted, ref, watch } from 'vue'
import { NForm, NFormItem, NRadio, NRadioGroup, NSelect } from 'naive-ui'
import { roleApi } from '@/api/role'
import { userApi } from '@/api/user'
import { discrete } from '@/core/theme/discrete'
import { FormModal } from '@/core/components'

const props = defineProps<{
  show: boolean
  userIds: string[]
  initialRoleIds?: string[]
}>()

const emit = defineEmits<{
  (e: 'update:show', val: boolean): void
  (e: 'saved'): void
}>()

const roleIds = ref<string[]>([])
const mode = ref<'replace' | 'append'>('replace')
const submitting = ref(false)
const roleOptions = ref<Array<{ label: string; value: string }>>([])

onMounted(async () => {
  const res = await roleApi.list()
  roleOptions.value = res.records.map((r) => ({ label: r.name, value: r.id }))
})

watch(
  () => props.show,
  (val) => {
    if (val) {
      roleIds.value = props.initialRoleIds ? [...props.initialRoleIds] : []
      mode.value = 'replace'
    }
  },
)

async function handleSubmit() {
  if (roleIds.value.length === 0) {
    discrete.message.warning('请至少选择一个角色')
    return
  }
  submitting.value = true
  try {
    await userApi.batchAssignRoles({
      userIds: props.userIds,
      roleIds: roleIds.value,
      mode: mode.value,
    })
    discrete.message.success(`已为 ${props.userIds.length} 名用户分配角色`)
    emit('update:show', false)
    emit('saved')
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <FormModal
    :show="show"
    :title="`批量分配角色 (${userIds.length} 人)`"
    :width="520"
    :loading="submitting"
    @update:show="(val) => emit('update:show', val)"
    @submit="handleSubmit"
  >
    <NForm label-placement="top">
      <NFormItem label="分配方式">
        <NRadioGroup v-model:value="mode">
          <NRadio value="replace">覆盖原有角色</NRadio>
          <NRadio value="append">在原有角色基础上追加</NRadio>
        </NRadioGroup>
      </NFormItem>
      <NFormItem label="目标角色" required>
        <NSelect
          v-model:value="roleIds"
          :options="roleOptions"
          multiple
          placeholder="请选择需要分配的角色"
        />
      </NFormItem>
    </NForm>
  </FormModal>
</template>
