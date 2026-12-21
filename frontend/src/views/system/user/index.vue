<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { NButton } from 'naive-ui'
import { userApi } from '@/api/user'
import { deptApi } from '@/api/dept'
import { hasPermission } from '@/core/auth'
import { discrete } from '@/core/theme/discrete'
import { PageContainer, ProTable, type ProImportConfig, type SearchSchema } from '@/core/components'
import type { DeptItem } from '@/views/system/dept/types'
import { createUserColumns } from './columns'
import EditDrawer from './components/EditDrawer.vue'
import DetailDrawer from './components/DetailDrawer.vue'
import BatchRoleModal from './components/BatchRoleModal.vue'
import ResetPasswordModal from './components/ResetPasswordModal.vue'
import type { UserItem } from './types'

defineOptions({ name: 'SystemUser' })

const route = useRoute()
const tableRef = ref<InstanceType<typeof ProTable> | null>(null)
const editVisible = ref(false)
const detailVisible = ref(false)
const batchRoleVisible = ref(false)
const resetPwdVisible = ref(false)
const resetPwdUser = ref<UserItem | null>(null)
const currentRecord = ref<UserItem | null>(null)
const batchUserIds = ref<string[]>([])
const batchInitialRoles = ref<string[]>([])
const depts = ref<DeptItem[]>([])

onMounted(async () => {
  depts.value = await deptApi.listAll()
  if (route.query.action === 'create' && hasPermission('system:user:add')) {
    openCreate()
  }
})

const initialParams = computed(() => {
  const params: Record<string, unknown> = {}
  if (route.query.deptId) params.deptId = String(route.query.deptId)
  if (route.query.keyword) params.keyword = String(route.query.keyword)
  return params
})

const searchSchemas = computed<SearchSchema[]>(() => [
  { key: 'keyword', label: '关键词', type: 'input', placeholder: '请输入姓名或手机号' },
  { key: 'status', label: '状态', type: 'dict', dictCode: 'sys_user_status', placeholder: '全部状态' },
  {
    key: 'deptId',
    label: '所属科室',
    type: 'select',
    placeholder: '全部科室',
    options: depts.value.map((d) => ({ label: d.name, value: d.id })),
  },
  { key: 'createdRange', label: '创建时间', type: 'daterange' },
])

const importConfig: ProImportConfig = {
  title: '批量导入用户',
  columns: [
    { key: 'username', title: '登录账号', width: 18 },
    { key: 'name', title: '用户姓名 *', width: 16 },
    { key: 'phone', title: '手机号 *', width: 18 },
    { key: 'deptName', title: '所属科室 *', width: 20 },
    { key: 'roleCode', title: '角色编码', width: 18 },
  ],
  sampleRow: {
    username: 'zhangming',
    name: '张明',
    phone: '13800138099',
    deptName: '心血管内科',
    roleCode: 'APPLICANT',
  },
  validateRow: (row) => {
    const errors: Record<string, string> = {}
    const username = row.username?.trim()
    if (username && !/^[a-zA-Z0-9._@-]{2,64}$/.test(username)) {
      errors.username = '登录账号需为 2~64 位字母、数字或 . _ - @'
    }
    if (!row.name?.trim()) errors.name = '用户姓名不能为空'
    if (!row.phone?.trim() || !/^1\d{10}$/.test(row.phone.trim())) {
      errors.phone = '手机号格式不正确，需为 11 位数字'
    }
    if (!row.deptName?.trim()) errors.deptName = '所属科室不能为空'
    return { valid: Object.keys(errors).length === 0, errors }
  },
  submitTask: userApi.importTask,
  pollTask: userApi.pollImportTask,
}

function openCreate() {
  currentRecord.value = null
  editVisible.value = true
}

function openEdit(row: UserItem) {
  currentRecord.value = row
  editVisible.value = true
}

function openDetail(row: UserItem) {
  currentRecord.value = row
  detailVisible.value = true
}

async function handleDelete(row: UserItem) {
  await userApi.remove(row.id)
  discrete.message.success('删除成功')
  tableRef.value?.reload()
}

async function handleToggleStatus(row: UserItem) {
  const nextStatus = row.status === 1 ? 0 : 1
  await userApi.update(row.id, { status: nextStatus } as never)
  discrete.message.success(nextStatus === 1 ? '已启用账号' : '已停用账号')
  tableRef.value?.reload()
}

function handleSingleRole(row: UserItem) {
  batchUserIds.value = [row.id]
  batchInitialRoles.value = [...row.roleIds]
  batchRoleVisible.value = true
}

function handleBatchRole(keys: Array<string | number>) {
  batchUserIds.value = keys.map(String)
  batchInitialRoles.value = []
  batchRoleVisible.value = true
}

function handleBatchDelete(keys: Array<string | number>, clearSelection: () => void) {
  discrete.dialog.warning({
    title: '批量删除确认',
    content: `确定要删除已选中的 ${keys.length} 名用户吗？超级管理员账号将被自动跳过保护。`,
    positiveText: '确认删除',
    negativeText: '取消',
    onPositiveClick: async () => {
      await userApi.batchRemove(keys)
      discrete.message.success('批量删除已完成')
      clearSelection()
      tableRef.value?.reload()
    },
  })
}

function handleResetPassword(row: UserItem) {
  resetPwdUser.value = row
  resetPwdVisible.value = true
}

const columns = createUserColumns({
  onDetail: openDetail,
  onEdit: openEdit,
  onDelete: handleDelete,
  onToggleStatus: handleToggleStatus,
  onAssignRole: handleSingleRole,
  onResetPassword: handleResetPassword,
})
</script>

<template>
  <PageContainer>
    <ProTable
      ref="tableRef"
      row-key="id"
      :columns="columns"
      :search-schemas="searchSchemas"
      :request="userApi.list"
      :initial-params="initialParams"
      :enable-export="
        hasPermission('system:user:export')
          ? { filename: '用户列表', moduleTitle: '用户管理', serverExport: userApi.exportFile }
          : false
      "
      :enable-import="hasPermission('system:user:import') ? importConfig : undefined"
      sync-url
    >
      <template #toolbar-left>
        <NButton v-permission="['system:user:add']" type="primary" @click="openCreate">
          + 新增用户
        </NButton>
      </template>

      <template #batch-actions="{ selectedRowKeys, clearSelection }">
        <NButton
          v-permission="['system:user:edit']"
          size="small"
          @click="handleBatchRole(selectedRowKeys)"
        >
          批量分配角色
        </NButton>
        <NButton
          v-permission="['system:user:delete']"
          size="small"
          type="error"
          secondary
          @click="handleBatchDelete(selectedRowKeys, clearSelection)"
        >
          批量删除
        </NButton>
      </template>
    </ProTable>

    <EditDrawer
      v-model:show="editVisible"
      :record="currentRecord"
      @saved="tableRef?.resetAndReload()"
    />

    <DetailDrawer
      v-model:show="detailVisible"
      :record="currentRecord"
      @edit="
        (rec) => {
          detailVisible = false
          openEdit(rec)
        }
      "
    />

    <BatchRoleModal
      v-model:show="batchRoleVisible"
      :user-ids="batchUserIds"
      :initial-role-ids="batchInitialRoles"
      @saved="
        () => {
          tableRef?.clearSelection()
          tableRef?.reload()
        }
      "
    />

    <ResetPasswordModal
      v-model:show="resetPwdVisible"
      :user="resetPwdUser"
    />
  </PageContainer>
</template>
