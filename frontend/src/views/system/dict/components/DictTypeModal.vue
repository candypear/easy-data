<script setup lang="ts">
import { computed, reactive, ref, watch } from 'vue'
import { NForm, NFormItem, NInput, NRadio, NRadioGroup, type FormInst, type FormRules } from 'naive-ui'
import { dictApi } from '@/api/dict'
import { discrete } from '@/core/theme/discrete'
import { FormModal } from '@/core/components'
import type { DictTypeForm, DictTypeItem } from '../types'

const props = defineProps<{
  show: boolean
  record: DictTypeItem | null
}>()

const emit = defineEmits<{
  (e: 'update:show', val: boolean): void
  (e: 'saved'): void
}>()

const formRef = ref<FormInst | null>(null)
const submitting = ref(false)

const form = reactive<DictTypeForm>({
  name: '',
  code: '',
  status: 1,
  remark: '',
})

const isEdit = computed(() => Boolean(props.record?.id))

const rules: FormRules = {
  name: { required: true, message: '请输入字典名称', trigger: 'blur' },
  code: { required: true, message: '请输入字典编码', trigger: 'blur' },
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
        status: props.record.status,
        remark: props.record.remark || '',
      })
    } else {
      Object.assign(form, { id: undefined, name: '', code: '', status: 1, remark: '' })
    }
  },
)

async function handleSubmit() {
  await formRef.value?.validate()
  submitting.value = true
  try {
    if (isEdit.value && props.record) {
      await dictApi.updateType(props.record.id, { ...form })
      discrete.message.success('字典类型已更新')
    } else {
      await dictApi.createType({ ...form })
      discrete.message.success('新增字典类型成功')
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
    :title="isEdit ? '编辑字典类型' : '新增字典类型'"
    :width="520"
    :loading="submitting"
    @update:show="(val) => emit('update:show', val)"
    @submit="handleSubmit"
    @close="formRef?.restoreValidation()"
  >
    <NForm ref="formRef" :model="form" :rules="rules" label-placement="top">
      <NFormItem label="字典名称" path="name">
        <NInput v-model:value="form.name" placeholder="例如：订单状态" />
      </NFormItem>
      <NFormItem label="字典编码" path="code">
        <NInput
          v-model:value="form.code"
          :disabled="Boolean(record?.isBuiltIn)"
          class="font-mono"
          placeholder="例如：biz_order_status"
        />
      </NFormItem>
      <NFormItem label="状态">
        <NRadioGroup v-model:value="form.status">
          <NRadio :value="1">启用</NRadio>
          <NRadio :value="0">停用</NRadio>
        </NRadioGroup>
      </NFormItem>
      <NFormItem label="备注说明">
        <NInput v-model:value="form.remark" type="textarea" :rows="2" />
      </NFormItem>
    </NForm>
  </FormModal>
</template>
