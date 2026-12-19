<script setup lang="ts">
import { computed, reactive, ref, watch } from 'vue'
import { NForm, NFormItem, NInput, NInputNumber, NRadio, NRadioGroup, NSelect, type FormInst, type FormRules } from 'naive-ui'
import { dictApi } from '@/api/dict'
import type { DictItemOption, DictTone } from '@/core/dict'
import { discrete } from '@/core/theme/discrete'
import { FormModal } from '@/core/components'
import type { DictItemForm } from '../types'

const props = defineProps<{
  show: boolean
  dictCode: string
  record: DictItemOption | null
}>()

const emit = defineEmits<{
  (e: 'update:show', val: boolean): void
  (e: 'saved'): void
}>()

const formRef = ref<FormInst | null>(null)
const submitting = ref(false)

const form = reactive<DictItemForm>({
  dictCode: '',
  label: '',
  value: '',
  tone: 'success',
  sort: 1,
  status: 1,
  remark: '',
})

const isEdit = computed(() => Boolean(props.record?.id))

const rules: FormRules = {
  label: { required: true, message: '请输入标签文本', trigger: 'blur' },
  value: { required: true, message: '请输入字典键值', trigger: 'blur' },
}

const toneOptions: Array<{ label: string; value: DictTone }> = [
  { label: 'success (绿色成功)', value: 'success' },
  { label: 'info (蓝色信息)', value: 'info' },
  { label: 'warning (琥珀警告)', value: 'warning' },
  { label: 'error (红色危险)', value: 'error' },
  { label: 'default (中性灰)', value: 'default' },
]

watch(
  () => props.show,
  (val) => {
    if (!val) return
    if (props.record) {
      Object.assign(form, {
        id: props.record.id,
        dictCode: props.record.dictCode,
        label: props.record.label,
        value: String(props.record.value),
        tone: props.record.tone,
        sort: props.record.sort,
        status: props.record.status,
        remark: props.record.remark || '',
      })
    } else {
      Object.assign(form, {
        id: undefined,
        dictCode: props.dictCode,
        label: '',
        value: '',
        tone: 'success',
        sort: 1,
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
    const rawVal = String(form.value).trim()
    const parsedVal = /^\d+$/.test(rawVal) ? Number(rawVal) : rawVal
    const payload = { ...form, dictCode: props.dictCode, value: parsedVal }

    if (isEdit.value && props.record) {
      await dictApi.updateItem(props.record.id, payload)
      discrete.message.success('字典项已更新')
    } else {
      await dictApi.createItem(payload)
      discrete.message.success('新增字典项成功')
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
    :title="isEdit ? '编辑字典项' : '新增字典项'"
    :width="520"
    :loading="submitting"
    @update:show="(val) => emit('update:show', val)"
    @submit="handleSubmit"
    @close="formRef?.restoreValidation()"
  >
    <NForm ref="formRef" :model="form" :rules="rules" label-placement="top">
      <div class="grid grid-cols-2 gap-x-4">
        <NFormItem label="标签文本 (Label)" path="label">
          <NInput v-model:value="form.label" placeholder="例如：正常" />
        </NFormItem>
        <NFormItem label="字典键值 (Value)" path="value">
          <NInput v-model:value="form.value as string" placeholder="例如：1" />
        </NFormItem>
        <NFormItem label="主题样式">
          <NSelect v-model:value="form.tone" :options="toneOptions" />
        </NFormItem>
        <NFormItem label="显示排序">
          <NInputNumber v-model:value="form.sort" :min="1" class="w-full" />
        </NFormItem>
      </div>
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
