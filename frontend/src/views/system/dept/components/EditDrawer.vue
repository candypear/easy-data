<script setup lang="ts">
import { computed, reactive, ref, watch } from 'vue'
import { NForm, NFormItem, NInput, NInputNumber, NRadio, NRadioGroup, NTreeSelect, type FormInst, type FormRules } from 'naive-ui'
import { deptApi } from '@/api/dept'
import { DictSelect } from '@/core/dict'
import { discrete } from '@/core/theme/discrete'
import { FormDrawer } from '@/core/components'
import type { DeptForm, DeptItem } from '../types'

const props = defineProps<{
  show: boolean
  record: DeptItem | null
  parentId?: string | null
  allDepts: DeptItem[]
}>()

const emit = defineEmits<{
  (e: 'update:show', val: boolean): void
  (e: 'saved'): void
}>()

const formRef = ref<FormInst | null>(null)
const submitting = ref(false)

const form = reactive<DeptForm>({
  parentId: 'd-root',
  name: '',
  code: '',
  leaderName: '',
  phone: '',
  sort: 1,
  status: 1,
  deptType: 'medical',
  remark: '',
})

const isEdit = computed(() => Boolean(props.record?.id))

const rules: FormRules = {
  name: { required: true, message: '请输入科室名称', trigger: 'blur' },
  code: { required: true, message: '请输入科室编码', trigger: 'blur' },
  leaderName: { required: true, message: '请输入负责人', trigger: 'blur' },
}

interface DeptSelectOption {
  label: string
  key: string
  children?: DeptSelectOption[]
}

const parentTreeOptions = computed<DeptSelectOption[]>(() => {
  const map = new Map<string, DeptSelectOption & { children: DeptSelectOption[] }>()
  const roots: Array<DeptSelectOption & { children: DeptSelectOption[] }> = []
  for (const d of props.allDepts) {
    if (props.record && d.id === props.record.id) continue
    map.set(d.id, { label: d.name, key: d.id, children: [] })
  }
  for (const d of props.allDepts) {
    if (props.record && d.id === props.record.id) continue
    const node = map.get(d.id)
    if (!node) continue
    if (d.parentId && map.has(d.parentId)) map.get(d.parentId)!.children.push(node)
    else roots.push(node)
  }
  const clean = (nodes: Array<DeptSelectOption & { children: DeptSelectOption[] }>): DeptSelectOption[] =>
    nodes.map((n) => ({
      label: n.label,
      key: n.key,
      children: n.children.length
        ? clean(n.children as Array<DeptSelectOption & { children: DeptSelectOption[] }>)
        : undefined,
    }))
  return clean(roots)
})

watch(
  () => props.show,
  (val) => {
    if (!val) return
    if (props.record) {
      Object.assign(form, {
        id: props.record.id,
        parentId: props.record.parentId,
        name: props.record.name,
        code: props.record.code,
        leaderName: props.record.leaderName,
        phone: props.record.phone,
        sort: props.record.sort,
        status: props.record.status,
        deptType: props.record.deptType,
        remark: props.record.remark || '',
      })
    } else {
      Object.assign(form, {
        id: undefined,
        parentId: props.parentId || 'd-root',
        name: '',
        code: '',
        leaderName: '',
        phone: '',
        sort: 1,
        status: 1,
        deptType: 'medical',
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
      await deptApi.update(props.record.id, { ...form })
      discrete.message.success('科室信息已更新')
    } else {
      await deptApi.create({ ...form })
      discrete.message.success('新增科室成功')
    }
    emit('update:show', false)
    emit('saved')
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <FormDrawer
    :show="show"
    :title="isEdit ? '编辑科室' : '新增科室'"
    :width="620"
    :loading="submitting"
    @update:show="(val) => emit('update:show', val)"
    @submit="handleSubmit"
    @close="formRef?.restoreValidation()"
  >
    <NForm ref="formRef" :model="form" :rules="rules" label-placement="top">
      <NFormItem v-if="form.parentId !== null" label="上级科室">
        <NTreeSelect v-model:value="form.parentId" :options="parentTreeOptions" default-expand-all />
      </NFormItem>

      <div class="grid grid-cols-1 sm:grid-cols-2 gap-x-4">
        <NFormItem label="科室名称" path="name">
          <NInput v-model:value="form.name" placeholder="例如：心血管内科" />
        </NFormItem>
        <NFormItem label="科室编码" path="code">
          <NInput v-model:value="form.code" class="font-mono" placeholder="例如：CARDIO_01" />
        </NFormItem>
        <NFormItem label="负责人" path="leaderName">
          <NInput v-model:value="form.leaderName" placeholder="请输入科室负责人姓名" />
        </NFormItem>
        <NFormItem label="联系电话" path="phone">
          <NInput v-model:value="form.phone" placeholder="例如：021-88001011" />
        </NFormItem>
        <NFormItem label="科室类型">
          <DictSelect v-model:value="form.deptType" code="dept_type" />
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

      <NFormItem label="科室职能说明">
        <NInput v-model:value="form.remark" type="textarea" :rows="3" />
      </NFormItem>
    </NForm>
  </FormDrawer>
</template>
