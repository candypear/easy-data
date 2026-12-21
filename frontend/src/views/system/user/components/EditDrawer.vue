<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { NForm, NFormItem, NInput, NRadio, NRadioGroup, NSelect, NTreeSelect, type FormInst, type FormRules } from 'naive-ui'
import { deptApi } from '@/api/dept'
import { roleApi } from '@/api/role'
import { userApi } from '@/api/user'
import { discrete } from '@/core/theme/discrete'
import { FormDrawer } from '@/core/components'
import { ProUpload } from '@/core/extensions/upload'
import type { DeptItem } from '@/views/system/dept/types'
import type { UserForm, UserItem } from '../types'

const props = defineProps<{
  show: boolean
  record: UserItem | null
}>()

const emit = defineEmits<{
  (e: 'update:show', val: boolean): void
  (e: 'saved'): void
}>()

const formRef = ref<FormInst | null>(null)
const submitting = ref(false)
const depts = ref<DeptItem[]>([])
const roleOptions = ref<Array<{ label: string; value: string }>>([])

const form = reactive<UserForm>({
  username: '',
  name: '',
  phone: '',
  email: '',
  avatar: '',
  deptId: null,
  roleIds: [],
  status: 1,
  remark: '',
})

const isEdit = computed(() => Boolean(props.record?.id))

const rules: FormRules = {
  username: { required: true, message: '请输入登录账号', trigger: 'blur' },
  name: { required: true, message: '请输入用户姓名', trigger: 'blur' },
  phone: [
    { required: true, message: '请输入手机号码', trigger: 'blur' },
    { pattern: /^1\d{10}$/, message: '请输入 11 位有效手机号', trigger: 'blur' },
  ],
  deptId: {
    required: true,
    trigger: ['change', 'blur'],
    validator: (_rule, value) =>
      value !== null && value !== undefined && String(value).trim() !== ''
        ? true
        : new Error('请选择所属科室'),
  },
}

interface DeptTreeOption {
  label: string
  key: string
  children?: DeptTreeOption[]
}

const deptTreeOptions = computed<DeptTreeOption[]>(() => {
  const map = new Map<string, DeptTreeOption & { children: DeptTreeOption[] }>()
  const roots: Array<DeptTreeOption & { children: DeptTreeOption[] }> = []
  for (const d of depts.value) {
    map.set(d.id, { label: d.name, key: d.id, children: [] })
  }
  for (const d of depts.value) {
    const node = map.get(d.id)
    if (!node) continue
    if (d.parentId && map.has(d.parentId)) {
      map.get(d.parentId)!.children.push(node)
    } else {
      roots.push(node)
    }
  }
  const clean = (nodes: Array<DeptTreeOption & { children: DeptTreeOption[] }>): DeptTreeOption[] =>
    nodes.map((n) => ({
      label: n.label,
      key: n.key,
      children: n.children.length
        ? clean(n.children as Array<DeptTreeOption & { children: DeptTreeOption[] }>)
        : undefined,
    }))
  return clean(roots)
})

async function loadOptions() {
  const [deptList, roleRes] = await Promise.all([deptApi.listAll(), roleApi.list()])
  depts.value = deptList.map((d) => ({
    ...d,
    id: String(d.id),
    parentId: d.parentId == null ? null : String(d.parentId),
  }))
  roleOptions.value = roleRes.records.map((r) => ({ label: r.name, value: String(r.id) }))
}

onMounted(() => {
  void loadOptions()
})

watch(
  () => props.show,
  (val) => {
    if (!val) return
    void loadOptions()
    if (props.record) {
      Object.assign(form, {
        id: props.record.id,
        username: props.record.username,
        name: props.record.name,
        phone: props.record.phone,
        email: props.record.email,
        avatar: props.record.avatar,
        deptId: props.record.deptId == null ? null : String(props.record.deptId),
        roleIds: (props.record.roleIds || []).map((id) => String(id)),
        status: props.record.status,
        remark: props.record.remark || '',
      })
    } else {
      Object.assign(form, {
        id: undefined,
        username: '',
        name: '',
        phone: '',
        email: '',
        avatar: '',
        deptId: null,
        roleIds: [],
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
      await userApi.update(props.record.id, { ...form })
      discrete.message.success('用户信息更新成功')
    } else {
      await userApi.create({ ...form })
      discrete.message.success('新增用户成功')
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
    :title="isEdit ? '编辑用户' : '新增用户'"
    :width="640"
    :loading="submitting"
    @update:show="(val) => emit('update:show', val)"
    @submit="handleSubmit"
    @close="formRef?.restoreValidation()"
  >
    <NForm ref="formRef" :model="form" :rules="rules" label-placement="top">
      <div class="mb-4 flex items-center gap-5">
        <ProUpload v-model:value="form.avatar" mode="avatar" />
        <div class="text-xs text-fg-muted space-y-1">
          <div class="font-medium text-fg">用户头像</div>
          <div>支持 PNG/JPG，建议 1:1 比例，不超过 5MB</div>
        </div>
      </div>

      <div class="grid grid-cols-1 sm:grid-cols-2 gap-x-4">
        <NFormItem label="登录账号" path="username">
          <NInput v-model:value="form.username" :disabled="isEdit" placeholder="请输入英文账号" />
        </NFormItem>
        <NFormItem label="用户姓名" path="name">
          <NInput v-model:value="form.name" placeholder="请输入真实姓名" />
        </NFormItem>
        <NFormItem label="手机号码" path="phone">
          <NInput v-model:value="form.phone" placeholder="请输入 11 位手机号" />
        </NFormItem>
        <NFormItem label="电子邮箱" path="email">
          <NInput v-model:value="form.email" placeholder="请输入电子邮箱" />
        </NFormItem>
        <NFormItem label="所属科室" path="deptId">
          <NTreeSelect
            v-model:value="form.deptId"
            :options="deptTreeOptions"
            placeholder="请选择所属科室"
            default-expand-all
          />
        </NFormItem>
        <NFormItem label="分配角色" path="roleIds">
          <NSelect
            v-model:value="form.roleIds"
            :options="roleOptions"
            multiple
            placeholder="请选择角色"
          />
        </NFormItem>
      </div>

      <NFormItem label="账号状态" path="status">
        <NRadioGroup v-model:value="form.status">
          <NRadio :value="1">正常</NRadio>
          <NRadio :value="0">停用</NRadio>
        </NRadioGroup>
      </NFormItem>

      <NFormItem label="备注说明" path="remark">
        <NInput v-model:value="form.remark" type="textarea" :rows="3" placeholder="可选备注信息" />
      </NFormItem>
    </NForm>
  </FormDrawer>
</template>
