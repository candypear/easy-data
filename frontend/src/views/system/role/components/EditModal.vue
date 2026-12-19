<script setup lang="ts">
import { computed, reactive, ref, watch } from 'vue'
import { NForm, NFormItem, NInput, NInputNumber, NRadio, NRadioGroup, type FormInst, type FormRules } from 'naive-ui'
import { roleApi } from '@/api/role'
import { discrete } from '@/core/theme/discrete'
import { FormModal } from '@/core/components'
import type { RoleForm, RoleItem } from '../types'

const props = defineProps<{
  show: boolean
  record: RoleItem | null
}>()

const emit = defineEmits<{
  (e: 'update:show', val: boolean): void
  (e: 'saved'): void
}>()

const formRef = ref<FormInst | null>(null)
const submitting = ref(false)

const form = reactive<RoleForm>({
  name: '',
  code: '',
  sort: 1,
  status: 1,
  remark: '',
})

const isEdit = computed(() => Boolean(props.record?.id))

const rules: FormRules = {
  name: { required: true, message: '请输入角色名称', trigger: 'blur' },
  code: { required: true, message: '请输入角色编码', trigger: 'blur' },
}

watch(
  () => props.show,
  (val) => {
    if (!val) return
    if (props.record) {
      Object.assign(form, {
        id: props.record.id,
        name: props.record.name,
        code: props.record.code,
        sort: props.record.sort,
        status: props.record.status,
        remark: props.record.remark || '',
      })
    } else {
      Object.assign(form, {
        id: undefined,
        name: '',
        code: '',
        sort: 10,
        status: 1,
        remark: '',
      })
    }
  },
)

async function handleSubmit() {
  await formRef.value?.validate()
  submitting.value = true
  try {
    if (isEdit.value && props.record) {
      await roleApi.update(props.record.id, { ...form })
      discrete.message.success('角色更新成功')
    } else {
      await roleApi.create({ ...form })
      discrete.message.success('新增角色成功')
    }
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
    :title="isEdit ? '编辑角色' : '新增角色'"
    :width="520"
    :loading="submitting"
    @update:show="(val) => emit('update:show', val)"
    @submit="handleSubmit"
    @close="formRef?.restoreValidation()"
  >
    <NForm ref="formRef" :model="form" :rules="rules" label-placement="top">
      <NFormItem label="角色名称" path="name">
        <NInput v-model:value="form.name" placeholder="例如：运营管理员" />
      </NFormItem>
      <NFormItem label="角色编码" path="code">
        <NInput
          v-model:value="form.code"
          :disabled="Boolean(record?.isSuper)"
          placeholder="例如：ROLE_OPERATOR"
        />
      </NFormItem>
      <div class="grid grid-cols-2 gap-4">
        <NFormItem label="排序" path="sort">
          <NInputNumber v-model:value="form.sort" :min="1" class="w-full" />
        </NFormItem>
        <NFormItem label="状态" path="status">
          <NRadioGroup v-model:value="form.status" :disabled="Boolean(record?.isSuper)">
            <NRadio :value="1">启用</NRadio>
            <NRadio :value="0">停用</NRadio>
          </NRadioGroup>
        </NFormItem>
      </div>
      <NFormItem label="角色描述" path="remark">
        <NInput v-model:value="form.remark" type="textarea" :rows="3" placeholder="可选备注描述" />
      </NFormItem>
    </NForm>
  </FormModal>
</template>
