<script setup lang="ts">
import { computed, reactive, ref, watch } from 'vue'
import { NForm, NFormItem, NInput, NInputNumber, NSelect, NSwitch, NTreeSelect, type FormInst, type FormRules } from 'naive-ui'
import { menuApi } from '@/api/menu'
import type { MenuNode } from '@/core/auth'
import { discrete } from '@/core/theme/discrete'
import { FormModal, IconPicker } from '@/core/components'
import type { MenuFormPayload } from '../types'

const props = defineProps<{
  show: boolean
  record: MenuNode | null
  parentId?: string | null
  menuTree: MenuNode[]
}>()

const emit = defineEmits<{
  (e: 'update:show', val: boolean): void
  (e: 'saved'): void
}>()

const formRef = ref<FormInst | null>(null)
const submitting = ref(false)

const form = reactive<MenuFormPayload>({
  parentId: null,
  type: 'menu',
  title: '',
  icon: 'Circle',
  path: '',
  component: '',
  sort: 1,
  visible: true,
  keepAlive: true,
  status: 1,
})

const isEdit = computed(() => Boolean(props.record?.id))

const rules: FormRules = {
  title: { required: true, message: '请输入菜单名称', trigger: 'blur' },
  path: { required: true, message: '请输入路由路径', trigger: 'blur' },
}

interface MenuTreeOption {
  label: string
  key: string
  children?: MenuTreeOption[]
}

const parentTreeOptions = computed<MenuTreeOption[]>(() => {
  const build = (nodes: MenuNode[]): MenuTreeOption[] =>
    nodes
      .filter((n) => n.type === 'catalog')
      .map((n) => ({
        label: n.title,
        key: n.id,
        children: n.children?.length ? build(n.children) : undefined,
      }))
  return [{ label: '顶级目录 (根)', key: '__root__' }, ...build(props.menuTree)]
})

watch(
  () => props.show,
  (val) => {
    if (!val) return
    if (props.record) {
      Object.assign(form, {
        id: props.record.id,
        parentId: props.record.parentId || '__root__',
        type: props.record.type,
        title: props.record.title,
        icon: props.record.icon,
        path: props.record.path,
        component: props.record.component || '',
        sort: props.record.sort,
        visible: props.record.visible,
        keepAlive: props.record.keepAlive,
        status: props.record.status,
      })
    } else {
      Object.assign(form, {
        id: undefined,
        parentId: props.parentId || '__root__',
        type: props.parentId ? 'menu' : 'catalog',
        title: '',
        icon: 'LayoutGrid',
        path: '',
        component: '',
        sort: 1,
        visible: true,
        keepAlive: true,
        status: 1,
      })
    }
  },
)

async function handleSubmit() {
  await formRef.value?.validate()
  submitting.value = true
  try {
    const payload: MenuFormPayload = {
      ...form,
      parentId: form.parentId === '__root__' ? null : form.parentId,
    }
    if (isEdit.value && props.record) {
      await menuApi.update(props.record.id, payload)
      discrete.message.success('菜单更新成功')
    } else {
      await menuApi.create(payload)
      discrete.message.success('新增菜单成功')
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
    :title="isEdit ? '编辑菜单' : '新增菜单'"
    :width="560"
    :loading="submitting"
    @update:show="(val) => emit('update:show', val)"
    @submit="handleSubmit"
    @close="formRef?.restoreValidation()"
  >
    <NForm ref="formRef" :model="form" :rules="rules" label-placement="top">
      <div class="grid grid-cols-2 gap-x-4">
        <NFormItem label="上级菜单">
          <NTreeSelect v-model:value="form.parentId" :options="parentTreeOptions" default-expand-all />
        </NFormItem>
        <NFormItem label="菜单类型">
          <NSelect
            v-model:value="form.type"
            :options="[
              { label: '目录', value: 'catalog' },
              { label: '菜单', value: 'menu' },
              { label: '外链', value: 'link' },
            ]"
          />
        </NFormItem>
        <NFormItem label="菜单名称" path="title">
          <NInput v-model:value="form.title" placeholder="例如：用户管理" />
        </NFormItem>
        <NFormItem label="菜单图标">
          <IconPicker v-model:value="form.icon" />
        </NFormItem>
        <NFormItem label="路由路径" path="path">
          <NInput v-model:value="form.path" class="font-mono" placeholder="/system/user" />
        </NFormItem>
        <NFormItem label="显示排序">
          <NInputNumber v-model:value="form.sort" :min="1" class="w-full" />
        </NFormItem>
      </div>
      <NFormItem label="组件路径">
        <NInput v-model:value="form.component" class="font-mono" placeholder="views/system/user/index.vue" />
      </NFormItem>
      <div class="flex items-center gap-6 pt-1 text-xs">
        <label class="inline-flex items-center gap-2">
          <span>显示在菜单</span>
          <NSwitch v-model:value="form.visible" size="small" />
        </label>
        <label class="inline-flex items-center gap-2">
          <span>KeepAlive 缓存</span>
          <NSwitch v-model:value="form.keepAlive" size="small" />
        </label>
        <label class="inline-flex items-center gap-2">
          <span>启用状态</span>
          <NSwitch :value="form.status === 1" size="small" @update:value="(v) => (form.status = v ? 1 : 0)" />
        </label>
      </div>
    </NForm>
  </FormModal>
</template>
