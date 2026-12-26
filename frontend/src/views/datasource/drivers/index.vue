<script setup lang="ts">
import { h, onMounted, ref } from 'vue'
import { NButton, NForm, NFormItem, NInput, NInputNumber, NPopconfirm, NSelect, NSpace, NTag } from 'naive-ui'
import type { DataTableColumns } from 'naive-ui'
import { FormModal, PageContainer, ProTable, type SearchSchema } from '@/core/components'
import { DictTag } from '@/core/dict'
import { hasPermission } from '@/core/auth'
import { discrete } from '@/core/theme/discrete'
import { jdbcDriverApi, type JdbcDriverItem, type JdbcDriverTemplate } from '@/api/jdbc-driver'

defineOptions({ name: 'JdbcDrivers' })

const tableRef = ref<InstanceType<typeof ProTable> | null>(null)
const templates = ref<JdbcDriverTemplate[]>([])
const modalShow = ref(false)
const submitting = ref(false)
const editingId = ref<number | null>(null)
const selectedFiles = ref<File[]>([])

const form = ref({
  name: '',
  dbType: 'CACHE',
  driverVersion: '',
  driverClass: '',
  urlTemplate: '',
  defaultPort: 1972,
  remark: '',
})

const searchSchemas: SearchSchema[] = [
  { key: 'keyword', label: '关键词', type: 'input', placeholder: '驱动名称/版本/类名' },
  { key: 'dbType', label: '数据库类型', type: 'dict', dictCode: 'ds_db_type' },
]

onMounted(async () => {
  try {
    templates.value = await jdbcDriverApi.templates()
  } catch {
    templates.value = []
  }
})

function applyTemplate(dbType: string) {
  form.value.dbType = dbType
  const tpl = templates.value.find((t) => t.dbType === dbType)
  if (tpl && !editingId.value) {
    form.value.driverClass = tpl.driverClass
    form.value.urlTemplate = tpl.urlTemplate
    form.value.defaultPort = tpl.defaultPort
  }
}

function openCreate() {
  editingId.value = null
  selectedFiles.value = []
  form.value = { name: '', dbType: 'CACHE', driverVersion: '', driverClass: '', urlTemplate: '', defaultPort: 1972, remark: '' }
  applyTemplate('CACHE')
  modalShow.value = true
}

function openEdit(row: JdbcDriverItem) {
  editingId.value = row.id
  selectedFiles.value = []
  form.value = {
    name: row.name,
    dbType: row.dbType,
    driverVersion: row.driverVersion,
    driverClass: row.driverClass,
    urlTemplate: row.urlTemplate || '',
    defaultPort: row.defaultPort || 3306,
    remark: row.remark || '',
  }
  modalShow.value = true
}

function onFileChange(e: Event) {
  const input = e.target as HTMLInputElement
  selectedFiles.value = Array.from(input.files || [])
}

async function handleSubmit() {
  if (!form.value.name.trim() || !form.value.driverClass.trim()) {
    discrete.message.warning('请填写驱动名称和驱动类名')
    return
  }
  if (!editingId.value && !selectedFiles.value.length) {
    discrete.message.warning('请上传 JDBC 驱动 .jar 文件')
    return
  }
  submitting.value = true
  try {
    const fd = new FormData()
    fd.append('name', form.value.name.trim())
    fd.append('dbType', form.value.dbType)
    fd.append('driverVersion', form.value.driverVersion.trim() || '1.0.0')
    fd.append('driverClass', form.value.driverClass.trim())
    fd.append('urlTemplate', form.value.urlTemplate.trim())
    fd.append('defaultPort', String(form.value.defaultPort || 0))
    fd.append('remark', form.value.remark || '')
    for (const file of selectedFiles.value) {
      fd.append('files', file)
    }
    if (editingId.value) {
      await jdbcDriverApi.update(editingId.value, fd)
      discrete.message.success('驱动更新成功')
    } else {
      await jdbcDriverApi.upload(fd)
      discrete.message.success('驱动上传并注册成功')
    }
    modalShow.value = false
    tableRef.value?.resetAndReload()
  } finally {
    submitting.value = false
  }
}

async function handleDelete(row: JdbcDriverItem) {
  await jdbcDriverApi.remove(row.id)
  discrete.message.success('已删除驱动')
  tableRef.value?.reload()
}

const columns: DataTableColumns<JdbcDriverItem> = [
  { title: '驱动名称', key: 'name', minWidth: 180 },
  {
    title: '方言类型',
    key: 'dbType',
    width: 190,
    render: (row) => h(DictTag, { code: 'ds_db_type', value: row.dbType }),
  },
  {
    title: '驱动版本',
    key: 'driverVersion',
    width: 160,
    render: (row) => h('span', { class: 'font-mono text-xs' }, row.driverVersion),
  },
  {
    title: 'Driver Class',
    key: 'driverClass',
    minWidth: 220,
    render: (row) => h('span', { class: 'font-mono text-xs text-fg-muted' }, row.driverClass),
  },
  {
    title: 'JAR SHA-256',
    key: 'sha256',
    width: 140,
    render: (row) =>
      h('span', { class: 'font-mono text-xs text-fg-muted', title: row.sha256 }, row.sha256 ? `${row.sha256.slice(0, 12)}...` : '-'),
  },
  {
    title: '引用数',
    key: 'referencedDatasourceCount',
    width: 80,
    render: (row) => h(NTag, { size: 'small', bordered: false, class: 'tabular-nums' }, () => `${row.referencedDatasourceCount ?? 0}`),
  },
  {
    title: '操作',
    key: 'actions',
    width: 150,
    fixed: 'right',
    render: (row) =>
      h(NSpace, { size: 4 }, () => [
        hasPermission('datasource:driver:edit')
          ? h(NButton, { size: 'tiny', type: 'primary', quaternary: true, onClick: () => openEdit(row) }, () => '编辑')
          : null,
        hasPermission('datasource:driver:delete')
          ? h(
              NPopconfirm,
              { onPositiveClick: () => handleDelete(row) },
              {
                trigger: () => h(NButton, { size: 'tiny', type: 'error', quaternary: true }, () => '删除'),
                default: () => `确认删除驱动「${row.name}」吗？`,
              },
            )
          : null,
      ]),
  },
]
</script>

<template>
  <PageContainer title="自定义 JDBC 驱动仓库（隔离类加载）">
    <ProTable
      ref="tableRef"
      row-key="id"
      :columns="columns"
      :search-schemas="searchSchemas"
      :request="jdbcDriverApi.list"
    >
      <template #toolbar-left>
        <NButton v-permission="['datasource:driver:upload']" type="primary" @click="openCreate">
          + 上传驱动 JAR
        </NButton>
      </template>
    </ProTable>

    <FormModal
      v-model:show="modalShow"
      :title="editingId ? '更新 JDBC 驱动' : '上传自定义 JDBC 驱动'"
      :width="560"
      :loading="submitting"
      @submit="handleSubmit"
    >
      <NForm label-placement="left" :label-width="110">
        <NFormItem label="数据库方言" required>
          <NSelect
            :value="form.dbType"
            :options="templates.map((t) => ({ label: t.label, value: t.dbType }))"
            @update:value="applyTemplate"
          />
        </NFormItem>
        <NFormItem label="驱动名称" required>
          <NInput v-model:value="form.name" placeholder="如：InterSystems Caché 2016.2" />
        </NFormItem>
        <NFormItem label="版本号" required>
          <NInput v-model:value="form.driverVersion" placeholder="如：cache-2016.2.3.903.10.20040" class="font-mono" />
        </NFormItem>
        <NFormItem label="Driver 类名" required>
          <NInput v-model:value="form.driverClass" placeholder="com.intersys.jdbc.CacheDriver" class="font-mono" />
        </NFormItem>
        <NFormItem label="URL 模板">
          <NInput v-model:value="form.urlTemplate" placeholder="jdbc:Cache://{host}:{port}/{database}" class="font-mono" />
        </NFormItem>
        <NFormItem label="默认端口">
          <NInputNumber v-model:value="form.defaultPort" :min="1" :max="65535" class="w-full" />
        </NFormItem>
        <NFormItem :label="editingId ? '替换 JAR（可选）' : '上传 JAR 文件'" :required="!editingId">
          <div class="w-full space-y-1">
            <input type="file" accept=".jar" multiple class="text-xs text-fg" @change="onFileChange" />
            <div class="text-xs text-fg-muted">可多选主驱动 JAR 与伴生依赖 JAR，首个文件作为主驱动</div>
            <div v-for="file in selectedFiles" :key="file.name" class="font-mono text-xs text-primary">
              已选：{{ file.name }} ({{ (file.size / 1024).toFixed(1) }} KB)
            </div>
          </div>
        </NFormItem>
        <NFormItem label="备注">
          <NInput v-model:value="form.remark" type="textarea" :rows="2" />
        </NFormItem>
      </NForm>
    </FormModal>
  </PageContainer>
</template>
