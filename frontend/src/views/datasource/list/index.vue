<script setup lang="ts">
import { h, onMounted, ref } from 'vue'
import {
  NButton,
  NCheckbox,
  NForm,
  NFormItem,
  NInput,
  NInputNumber,
  NPopconfirm,
  NSelect,
  NSpace,
  NSwitch,
  NTag,
} from 'naive-ui'
import type { DataTableColumns } from 'naive-ui'
import { FormDrawer, PageContainer, ProTable, type SearchSchema } from '@/core/components'
import { DictSelect, DictTag } from '@/core/dict'
import { hasPermission } from '@/core/auth'
import { discrete } from '@/core/theme/discrete'
import { datasourceApi, type DatasourceGrantItem, type DatasourceItem } from '@/api/datasource'
import { jdbcDriverApi, type JdbcDriverItem } from '@/api/jdbc-driver'
import { userApi } from '@/api/user'
import { roleApi } from '@/api/role'
import { deptApi } from '@/api/dept'

defineOptions({ name: 'DatasourceList' })

const tableRef = ref<InstanceType<typeof ProTable> | null>(null)
const drivers = ref<JdbcDriverItem[]>([])
const userOptions = ref<Array<{ label: string; value: number }>>([])
const roleOptions = ref<Array<{ label: string; value: number }>>([])
const deptOptions = ref<Array<{ label: string; value: number }>>([])

const editShow = ref(false)
const submitting = ref(false)
const testing = ref(false)
const editingId = ref<number | null>(null)

const form = ref({
  name: '',
  code: '',
  envTag: 'PROD_REPLICA',
  driverId: null as number | null,
  host: '127.0.0.1',
  port: 3306,
  databaseOrNs: '',
  jdbcUrl: '',
  username: '',
  password: '',
  maxPoolSize: 5,
  queryTimeoutSec: 60,
  maxPreviewRows: 1000,
  maxExportRows: 500000,
  metaSyncMode: 'LAZY_INDEX',
  ownerUserId: null as number | null,
  remark: '',
})

const grantShow = ref(false)
const grantDsId = ref<number | null>(null)
const grantDsName = ref('')
const grants = ref<DatasourceGrantItem[]>([])
const savingGrants = ref(false)

const searchSchemas: SearchSchema[] = [
  { key: 'keyword', label: '关键词', type: 'input', placeholder: '数据源名称/编码/主机' },
  { key: 'envTag', label: '环境标签', type: 'dict', dictCode: 'ds_env_tag' },
]

onMounted(async () => {
  try {
    const [drvPage, users, roles, depts] = await Promise.all([
      jdbcDriverApi.list({ current: 1, size: 100 }),
      userApi.options({}),
      roleApi.listAll(),
      deptApi.listAll(),
    ])
    drivers.value = drvPage.records || []
    userOptions.value = (users || []).map((u) => ({ label: `${u.name || u.username} (${u.username})`, value: Number(u.id) }))
    roleOptions.value = (roles || []).map((r) => ({ label: r.name, value: Number(r.id) }))
    deptOptions.value = (depts || []).map((d) => ({ label: d.name, value: Number(d.id) }))
  } catch {
    // ignore
  }
})

function buildJdbcUrlFromDriver() {
  const drv = drivers.value.find((d) => d.id === form.value.driverId)
  if (!drv) return
  if (drv.defaultPort && !editingId.value) form.value.port = drv.defaultPort
  if (drv.jdbcUrlTemplate) {
    form.value.jdbcUrl = drv.jdbcUrlTemplate
      .replace('{host}', form.value.host || '127.0.0.1')
      .replace('{port}', String(form.value.port || drv.defaultPort || 3306))
      .replace('{database}', form.value.databaseOrNs || '')
      .replace('{namespace}', form.value.databaseOrNs || '')
  }
}

function openCreate() {
  editingId.value = null
  form.value = {
    name: '',
    code: '',
    envTag: 'PROD_REPLICA',
    driverId: drivers.value[0]?.id || null,
    host: '127.0.0.1',
    port: drivers.value[0]?.defaultPort || 3306,
    databaseOrNs: '',
    jdbcUrl: '',
    username: '',
    password: '',
    maxPoolSize: 5,
    queryTimeoutSec: 60,
    maxPreviewRows: 1000,
    maxExportRows: 500000,
    metaSyncMode: 'LAZY_INDEX',
    ownerUserId: null,
    remark: '',
  }
  buildJdbcUrlFromDriver()
  editShow.value = true
}

function openEdit(row: DatasourceItem) {
  editingId.value = row.id
  form.value = {
    name: row.name,
    code: row.code,
    envTag: row.envTag,
    driverId: row.driverId,
    host: row.host,
    port: row.port,
    databaseOrNs: row.databaseOrNs,
    jdbcUrl: row.jdbcUrl,
    username: row.username,
    password: '',
    maxPoolSize: row.maxPoolSize || 5,
    queryTimeoutSec: row.queryTimeoutSec || 60,
    maxPreviewRows: row.maxPreviewRows || 1000,
    maxExportRows: row.maxExportRows || 500000,
    metaSyncMode: row.metaSyncMode || 'LAZY_INDEX',
    ownerUserId: row.ownerUserId || null,
    remark: row.remark || '',
  }
  editShow.value = true
}

async function handleTestDraft() {
  if (!form.value.driverId || !form.value.jdbcUrl) {
    discrete.message.warning('请先选择驱动并填写 JDBC URL')
    return
  }
  testing.value = true
  try {
    const res = editingId.value && !form.value.password
      ? await datasourceApi.test(editingId.value)
      : await datasourceApi.testDraft({ ...form.value })
    if (res.ok) {
      discrete.message.success(`连接成功（${res.latencyMs}ms · ${res.dbVersion || 'OK'}）`)
    } else {
      discrete.message.error(`连接失败：${res.message}`)
    }
  } finally {
    testing.value = false
  }
}

async function handleSubmit() {
  submitting.value = true
  try {
    const payload: Record<string, unknown> = { ...form.value }
    if (editingId.value && !form.value.password) {
      delete payload.password
    }
    if (editingId.value) {
      await datasourceApi.update(editingId.value, payload)
      discrete.message.success('数据源更新成功（密码已加密）')
    } else {
      await datasourceApi.create(payload)
      discrete.message.success('数据源创建成功')
    }
    editShow.value = false
    tableRef.value?.resetAndReload()
  } finally {
    submitting.value = false
  }
}

async function handleTestRow(row: DatasourceItem) {
  const res = await datasourceApi.test(row.id)
  if (res.ok) {
    discrete.message.success(`${row.name} 连通正常（${res.latencyMs}ms · ${res.dbVersion || ''}）`)
  } else {
    discrete.message.error(`连通失败：${res.message}`)
  }
}

async function handleSyncMeta(row: DatasourceItem) {
  const res = await datasourceApi.syncMetadata(row.id)
  discrete.message.success(`元数据同步完成（模式 ${res.mode}：${res.tableCount} 张表，${res.columnCount} 列，耗时 ${res.durationMs}ms）`)
  tableRef.value?.reload()
}

async function openGrants(row: DatasourceItem) {
  grantDsId.value = row.id
  grantDsName.value = row.name
  grants.value = await datasourceApi.getGrants(row.id)
  grantShow.value = true
}

function addGrantRow() {
  grants.value.push({ targetType: 'ROLE', targetId: roleOptions.value[0]?.value || 1, allowRequest: 1, allowWorkbench: 0 })
}

async function handleSaveGrants() {
  if (!grantDsId.value) return
  savingGrants.value = true
  try {
    await datasourceApi.saveGrants(grantDsId.value, grants.value)
    discrete.message.success('数据源授权已保存')
    grantShow.value = false
  } finally {
    savingGrants.value = false
  }
}

async function handleToggleStatus(row: DatasourceItem) {
  const next = row.status === 1 ? 0 : 1
  await datasourceApi.update(row.id, { status: next })
  discrete.message.success(next === 1 ? '已启用数据源' : '已停用数据源')
  tableRef.value?.reload()
}

async function handleDelete(row: DatasourceItem) {
  await datasourceApi.remove(row.id)
  discrete.message.success('已删除数据源')
  tableRef.value?.reload()
}

const columns: DataTableColumns<DatasourceItem> = [
  { title: '数据源名称', key: 'name', minWidth: 160 },
  {
    title: '编码',
    key: 'code',
    width: 130,
    render: (row) => h('span', { class: 'font-mono text-xs text-fg-muted' }, row.code),
  },
  {
    title: '环境',
    key: 'envTag',
    width: 120,
    render: (row) => h(DictTag, { code: 'ds_env_tag', value: row.envTag }),
  },
  {
    title: '方言',
    key: 'dbType',
    width: 120,
    render: (row) => h(DictTag, { code: 'ds_db_type', value: row.dbType || 'MYSQL' }),
  },
  {
    title: '同步模式',
    key: 'metaSyncMode',
    width: 130,
    render: (row) => h(NTag, { size: 'small', bordered: false, type: 'info' }, () => row.metaSyncMode),
  },
  { title: '负责人', key: 'ownerUserName', width: 100 },
  {
    title: '状态',
    key: 'status',
    width: 80,
    render: (row) =>
      h(NSwitch, {
        value: row.status === 1,
        disabled: !hasPermission('datasource:source:edit'),
        onUpdateValue: () => handleToggleStatus(row),
      }),
  },
  {
    title: '操作',
    key: 'actions',
    width: 300,
    fixed: 'right',
    render: (row) =>
      h(NSpace, { size: 4 }, () => [
        hasPermission('datasource:source:test')
          ? h(NButton, { size: 'tiny', type: 'success', quaternary: true, onClick: () => handleTestRow(row) }, () => '测连')
          : null,
        hasPermission('datasource:source:sync')
          ? h(NButton, { size: 'tiny', type: 'info', quaternary: true, onClick: () => handleSyncMeta(row) }, () => '同步元数据')
          : null,
        hasPermission('datasource:source:grant')
          ? h(NButton, { size: 'tiny', quaternary: true, onClick: () => openGrants(row) }, () => '授权')
          : null,
        hasPermission('datasource:source:edit')
          ? h(NButton, { size: 'tiny', type: 'primary', quaternary: true, onClick: () => openEdit(row) }, () => '编辑')
          : null,
        hasPermission('datasource:source:delete')
          ? h(
              NPopconfirm,
              { onPositiveClick: () => handleDelete(row) },
              {
                trigger: () => h(NButton, { size: 'tiny', type: 'error', quaternary: true }, () => '删除'),
                default: () => `确认删除数据源「${row.name}」吗？`,
              },
            )
          : null,
      ]),
  },
]
</script>

<template>
  <PageContainer title="业务数据源管理">
    <ProTable
      ref="tableRef"
      row-key="id"
      :columns="columns"
      :search-schemas="searchSchemas"
      :request="datasourceApi.list"
    >
      <template #toolbar-left>
        <NButton v-permission="['datasource:source:add']" type="primary" @click="openCreate">
          + 新增数据源
        </NButton>
      </template>
    </ProTable>

    <!-- 新增/编辑数据源抽屉 -->
    <FormDrawer
      v-model:show="editShow"
      :title="editingId ? '编辑业务数据源' : '新增业务数据源'"
      :width="640"
      :loading="submitting"
      @submit="handleSubmit"
    >
      <NForm label-placement="left" :label-width="110">
        <NFormItem label="数据源名称" required>
          <NInput v-model:value="form.name" placeholder="如：HIS 只读备库（Caché 2016.2）" />
        </NFormItem>
        <NFormItem label="唯一编码" required>
          <NInput v-model:value="form.code" :disabled="Boolean(editingId)" placeholder="his_cache_readonly" class="font-mono" />
        </NFormItem>
        <NFormItem label="环境标签" required>
          <DictSelect v-model:value="form.envTag" code="ds_env_tag" />
        </NFormItem>
        <NFormItem label="JDBC 驱动" required>
          <NSelect
            v-model:value="form.driverId"
            :options="drivers.map((d) => ({ label: `${d.name} (${d.driverVersion})`, value: d.id }))"
            @update:value="buildJdbcUrlFromDriver"
          />
        </NFormItem>
        <div class="grid grid-cols-3 gap-2">
          <NFormItem label="主机" label-placement="top" required>
            <NInput v-model:value="form.host" @blur="buildJdbcUrlFromDriver" />
          </NFormItem>
          <NFormItem label="端口" label-placement="top" required>
            <NInputNumber v-model:value="form.port" :min="1" :max="65535" class="w-full" @blur="buildJdbcUrlFromDriver" />
          </NFormItem>
          <NFormItem label="库名/命名空间" label-placement="top" required>
            <NInput v-model:value="form.databaseOrNs" placeholder="SAMPLES / easy_data" @blur="buildJdbcUrlFromDriver" />
          </NFormItem>
        </div>
        <NFormItem label="JDBC URL" required>
          <NInput v-model:value="form.jdbcUrl" class="font-mono text-xs" />
        </NFormItem>
        <div class="grid grid-cols-2 gap-3">
          <NFormItem label="只读账号" label-placement="top" required>
            <NInput v-model:value="form.username" />
          </NFormItem>
          <NFormItem :label="editingId ? '密码（留空不改）' : '密码（AES-GCM加密）'" label-placement="top" :required="!editingId">
            <NInput v-model:value="form.password" type="password" show-password-on="click" placeholder="永不回显明文" />
          </NFormItem>
        </div>
        <div class="grid grid-cols-2 gap-3">
          <NFormItem label="元数据同步模式" label-placement="top">
            <DictSelect v-model:value="form.metaSyncMode" code="ds_meta_sync_mode" />
          </NFormItem>
          <NFormItem label="数据源负责人" label-placement="top">
            <NSelect v-model:value="form.ownerUserId" :options="userOptions" clearable filterable />
          </NFormItem>
        </div>
        <div class="grid grid-cols-3 gap-3">
          <NFormItem label="连接池上限" label-placement="top">
            <NInputNumber v-model:value="form.maxPoolSize" :min="1" :max="10" class="w-full" />
          </NFormItem>
          <NFormItem label="超时(秒)" label-placement="top">
            <NInputNumber v-model:value="form.queryTimeoutSec" :min="5" :max="600" class="w-full" />
          </NFormItem>
          <NFormItem label="预览上限(行)" label-placement="top">
            <NInputNumber v-model:value="form.maxPreviewRows" :min="100" :max="5000" class="w-full" />
          </NFormItem>
        </div>
        <div class="pt-1">
          <NButton type="success" secondary size="small" :loading="testing" @click="handleTestDraft">
            测试实时连通（SELECT 1）
          </NButton>
        </div>
      </NForm>
    </FormDrawer>

    <!-- 数据源授权抽屉 -->
    <FormDrawer
      v-model:show="grantShow"
      :title="`访问授权配置 · ${grantDsName}`"
      :width="640"
      :loading="savingGrants"
      @submit="handleSaveGrants"
    >
      <div class="space-y-3">
        <div class="flex items-center justify-between text-xs text-fg-muted">
          <span>区分「允许提单选择」与「允许工作台直连查询」双维度授权</span>
          <NButton size="small" type="primary" secondary @click="addGrantRow">+ 新增授权行</NButton>
        </div>
        <div
          v-for="(g, idx) in grants"
          :key="idx"
          class="grid grid-cols-12 items-center gap-2 rounded-lg border border-border bg-surface-subtle/50 p-2.5 text-xs"
        >
          <NSelect
            v-model:value="g.targetType"
            size="small"
            class="col-span-3"
            :options="[
              { label: '角色', value: 'ROLE' },
              { label: '科室', value: 'DEPT' },
              { label: '用户', value: 'USER' },
            ]"
          />
          <NSelect
            v-model:value="g.targetId"
            size="small"
            filterable
            class="col-span-4"
            :options="g.targetType === 'ROLE' ? roleOptions : g.targetType === 'DEPT' ? deptOptions : userOptions"
          />
          <div class="col-span-2">
            <NCheckbox :checked="g.allowRequest === 1" @update:checked="(v) => (g.allowRequest = v ? 1 : 0)">提单</NCheckbox>
          </div>
          <div class="col-span-2">
            <NCheckbox :checked="g.allowWorkbench === 1" @update:checked="(v) => (g.allowWorkbench = v ? 1 : 0)">工作台</NCheckbox>
          </div>
          <div class="col-span-1 text-right">
            <NButton size="tiny" type="error" quaternary @click="grants.splice(idx, 1)">删</NButton>
          </div>
        </div>
      </div>
    </FormDrawer>
  </PageContainer>
</template>
