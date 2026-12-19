# AdminPro 核心能力 API 速查表（AI Quick Reference）

> 本文件专为快速检索设计。开发业务时直接参照以下导入路径与核心 Props，无需通读 `src/core/` 源码。

---

## 1. 页面容器与 CRUD 核心组件 (`@/core/components`)

### `PageContainer`
统一页面外边距（`16px`）、可选顶部标题区、可选状态快捷 Tabs、可选左侧树形面板（左树右表）。
```vue
<PageContainer :title="t('user.title')" :full-height="true">
  <template #tabs><!-- 可选：顶部状态快捷 Tabs --></template>
  <template #aside><!-- 可选：左侧树形面板（如科室/部门树、类目树） --></template>
  <!-- 主内容区（通常放 ProTable 或业务卡片） -->
</PageContainer>
```

### `ProTable`（方案 A：一体单白卡）
内置：可折叠筛选区（`查询` 按钮默认 `secondary`）+ `1px` 分割线 + 左上角唯一实心主操作/批量条 + 右上角工具集（导入/导出/刷新/密度/列显隐；页面全屏统一走多标签栏方式 A）+ `NDataTable` + 防空页分页 + URL 参数同步。
```vue
<ProTable
  ref="tableRef"
  row-key="id"
  :columns="columns"
  :search-schemas="searchSchemas"
  :request="userApi.list"
  :enable-export="{ filename: '用户列表', serverExport: userApi.exportFile }"
  :enable-import="{ title: '批量导入用户', templateUrl: '/api/users/import-template', validateRow, submitTask: userApi.importTask, pollTask: userApi.pollImportTask }"
  sync-url
>
  <template #toolbar-left>
    <NButton v-permission="['system:user:add']" type="primary" @click="openCreate">
      + 新增用户
    </NButton>
  </template>
  <template #batch-actions="{ selectedRowKeys, clearSelection }">
    <NButton @click="handleBatchRole(selectedRowKeys)">批量分配角色</NButton>
    <NButton type="error" secondary @click="handleBatchDelete(selectedRowKeys, clearSelection)">批量删除</NButton>
  </template>
</ProTable>
```
- `tableRef.value?.reload()`：刷新当前页（编辑后使用）
- `tableRef.value?.resetAndReload()`：回到第 1 页并刷新（新增后使用）

### `FormModal` / `FormDrawer` / `DetailDrawer`
均采用 **浮层覆盖（Overlay）**，内置提交 loading 锁、关闭自动清空校验、底部吸底按钮栏；`width` 统一支持 `number | string`（推荐传数字像素值）。
```vue
<!-- 简单表单（≤6 字段） -->
<FormModal v-model:show="visible" :title="isEdit ? '编辑角色' : '新增角色'" :width="520" :loading="submitting" @submit="handleSubmit">
  <NForm ref="formRef" :model="form" :rules="rules">...</NForm>
</FormModal>

<!-- 中大型表单（>6 字段 / 分组 / 上传） -->
<FormDrawer v-model:show="visible" title="编辑用户" :width="640" :loading="submitting" @submit="handleSubmit">
  <NForm ref="formRef" :model="form" :rules="rules">...</NForm>
</FormDrawer>

<!-- 只读详情 -->
<DetailDrawer v-model:show="detailVisible" title="用户详情" :width="680" @edit="handleGoEdit">
  <NDescriptions :column="2" label-placement="left" bordered>...</NDescriptions>
</DetailDrawer>
```

### `IconPicker` / `StatCard` / `ExceptionPage`
```vue
<IconPicker v-model:value="form.icon" placeholder="点击选择图标" />

<StatCard title="总用户数" :value="12840" trend="12.4%" trend-type="up" trend-label="较上周" icon="Users" tone="primary" />

<!-- traceId 推荐从 HTTP 响应头 X-Trace-Id 读取（保持后端 Result 仅三字段） -->
<ExceptionPage :status="403" :path="route.fullPath" :trace-id="traceId" />
```

---

## 2. 字典中心 (`@/core/dict`)

```ts
import { useDict, clearDictCache } from '@/core/dict'
import { DictTag, DictSelect } from '@/core/dict'

// 自动内存缓存 + 并发去重
const { dicts, loading, getLabel } = useDict('sys_user_status', 'dept_type')
```
```vue
<!-- 表格渲染柔和圆点胶囊 -->
<DictTag code="sys_user_status" :value="row.status" />

<!-- 筛选栏 / 表单绑定下拉选项 -->
<DictSelect code="sys_user_status" v-model:value="query.status" clearable />
```

---

## 3. RESTful 请求层与双 Token 鉴权 (`@/core/http` & `@/core/auth`)

```ts
import { createCrudApi, downloadFile, http } from '@/core/http'

// 一行生成标准 RESTful CRUD + 导出接口（自动带 JWT 与 401 并发锁无感刷新，兼容 HTTP 200 + code=401），按需补充专项接口
export const userApi = {
  ...createCrudApi<UserItem, UserQuery, UserForm>('/api/users'),
  assignRoles: (id: EntityId, roleIds: EntityId[]) => http.put(`/api/users/${id}/roles`, { roleIds }),
  batchAssignRoles: (payload: { userIds: EntityId[]; roleIds: EntityId[]; mode: 'append' | 'replace' }) =>
    http.post('/api/users/batch-roles', payload),
  importTask: (payload: ImportTaskPayload) => http.post<{ taskId: string }>('/api/users/import', payload),
  pollImportTask: (taskId: string) => http.get<ImportTaskProgress>(`/api/users/import/${taskId}`),
  quickSearch: (keyword: string, signal?: AbortSignal) =>
    http.get<SearchResultItem[]>('/api/users/quick-search', { params: { keyword }, signal }),
}

// 后端流式下载（自动处理 Content-Disposition 中文名、401 刷新重试与 Blob 报错解析）
await downloadFile('/api/users/export', { method: 'POST', data: exportPayload })
```

```ts
import { hasPermission } from '@/core/auth'
// 模板指令：v-permission="['system:user:add']"
// 逻辑判断：if (hasPermission('system:user:export')) { ... }
```

---

## 4. 全局命令面板与通知中心 (`@/core/search` & `@/core/notification`)

> 业务快捷命令与 L3 检索源统一在 **`src/config/commands.ts`** 中调用以下 API 注册，**禁止直接改动 `src/core/search/` 源码**。

```ts
import { registerCommand, registerSearchProvider } from '@/core/search'

// 注册 L2 快捷命令（自动出现在 Ctrl+K 面板）
registerCommand({
  id: 'user:create',
  title: '快速新增用户',
  keywords: ['xzyh', 'new user'],
  icon: 'UserPlus',
  permission: 'system:user:add',
  handler: () => router.push({ path: '/system/user', query: { action: 'create' } }),
})

// 注册 L3 业务数据异步检索源（自动防抖 300ms + AbortController）
registerSearchProvider({
  id: 'users',
  label: '用户',
  search: (keyword, signal) => userApi.quickSearch(keyword, signal),
})
```

---

## 5. 按需懒加载重型扩展 (`@/core/extensions/*`)

> 原则：严禁在 `src/main.ts` 或布局入口文件同步导入以下组件。各扩展目录入口（如 `@/core/extensions/editor`、`@/core/extensions/charts`、`@/core/extensions/org-chart`）均导出经 `defineAsyncComponent` 封装的异步壳组件（内部独立动态 `import()` 对应重型 chunk，且 `ScaleScreen` 不依赖 ECharts），业务页按需引入不会牵连加载同目录其他重型分包；全站表单/编辑器组件统一采用 Naive UI 风格的 `v-model:value`。

| 扩展 | 导入路径 | 最小用法 |
| :--- | :--- | :--- |
| **Tiptap 富文本** | `@/core/extensions/editor` | `<RichEditor v-model:value="form.content" :upload-image="uploadAdapter" />`（内部懒加载 `chunk-tiptap`） |
| **Markdown 编辑器** | `@/core/extensions/editor` | `<MarkdownEditor v-model:value="form.markdown" :upload-image="uploadAdapter" />`（内部懒加载 `chunk-md-editor`） |
| **多模式上传** | `@/core/extensions/upload` | `<ProUpload v-model:value="form.cover" mode="image-card" :max-size-mb="5" />`（支持 `avatar` / `image-card` / `file-list` / `dragger`） |
| **ECharts 图表** | `@/core/extensions/charts` | `<ProChart :option="chartOption" :loading="loading" height="320px" />`（内部懒加载 `chunk-echarts`，自动 `ResizeObserver` + 主题联动） |
| **大屏自适应容器** | `@/core/extensions/charts` | `<ScaleScreen :width="1920" :height="1080">...</ScaleScreen>`（纯轻量容器，不引入 ECharts） |
| **组织架构画布** | `@/core/extensions/org-chart` | `<OrgChartCanvas :tree-data="deptTree" direction="TB" @add-child="..." @edit="..." @member-click="..." />`（内部懒加载 `chunk-org-chart`） |
| **前端 Excel 导出** | `@/core/extensions/excel` | `await exportTableToFile({ filename, format: 'xlsx', columns, rows })`（内部动态 `import('exceljs')`） |
