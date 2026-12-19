<script setup lang="ts">
import { ref } from 'vue'
import { NButton } from 'naive-ui'
import { roleApi } from '@/api/role'
import { discrete } from '@/core/theme/discrete'
import { PageContainer, ProTable, type SearchSchema } from '@/core/components'
import { createRoleColumns } from './columns'
import EditModal from './components/EditModal.vue'
import RolePermissionDrawer from './components/RolePermissionDrawer.vue'
import RoleMembersDrawer from './components/RoleMembersDrawer.vue'
import type { RoleItem } from './types'

defineOptions({ name: 'SystemRole' })

const tableRef = ref<InstanceType<typeof ProTable> | null>(null)
const editVisible = ref(false)
const permVisible = ref(false)
const membersVisible = ref(false)
const currentRole = ref<RoleItem | null>(null)

const searchSchemas: SearchSchema[] = [
  { key: 'keyword', label: '角色名称/编码', type: 'input', placeholder: '请输入角色名称或编码' },
  {
    key: 'status',
    label: '状态',
    type: 'select',
    options: [
      { label: '启用', value: 1 },
      { label: '停用', value: 0 },
    ],
  },
]

function openCreate() {
  currentRole.value = null
  editVisible.value = true
}

function openEdit(row: RoleItem) {
  currentRole.value = row
  editVisible.value = true
}

function openPermission(row: RoleItem) {
  currentRole.value = row
  permVisible.value = true
}

function openMembers(row: RoleItem) {
  currentRole.value = row
  membersVisible.value = true
}

async function handleDelete(row: RoleItem) {
  await roleApi.remove(row.id)
  discrete.message.success('角色删除成功')
  tableRef.value?.reload()
}

const columns = createRoleColumns({
  onPermission: openPermission,
  onMembers: openMembers,
  onEdit: openEdit,
  onDelete: handleDelete,
})
</script>

<template>
  <PageContainer>
    <ProTable
      ref="tableRef"
      row-key="id"
      :columns="columns"
      :search-schemas="searchSchemas"
      :request="roleApi.list"
    >
      <template #toolbar-left>
        <NButton v-permission="['system:role:add']" type="primary" @click="openCreate">
          + 新增角色
        </NButton>
      </template>
    </ProTable>

    <EditModal
      v-model:show="editVisible"
      :record="currentRole"
      @saved="tableRef?.resetAndReload()"
    />

    <RolePermissionDrawer
      v-model:show="permVisible"
      :role="currentRole"
      @saved="tableRef?.reload()"
    />

    <RoleMembersDrawer
      v-model:show="membersVisible"
      :role="currentRole"
      @saved="tableRef?.reload()"
    />
  </PageContainer>
</template>
