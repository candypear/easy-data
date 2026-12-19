# AdminPro 前端工程规范（Frontend Spec）

> 本文件承载 **Vue 3 + TypeScript + Vite + Naive UI + Tailwind CSS v4** 企业级中后台前端模板的强制开发规范。具体架构、UI 标尺、组件 API 与标准作业剧本请结合 `docs/` 同目录文档查阅。

---

## 1. 全栈工作区协作兼容声明（模式 A：`backend/` + `frontend/` 并排）

当本模板作为 `frontend/` 子目录集成进全栈业务仓库时，按以下职责边界协作、互不冲突：
- **任务管理与研发流程**：统一遵循根目录 `AGENTS.md`、`todo.md`（严格 `WIP = 1` 与 5 要素格式）及 `docs/git开发规范.md`。
- **前后端接口契约（严格对齐后端规范）**：
  - **统一响应体**：`{ code, message, data }`（三字段固定，禁止增删字段；`Trace ID` 若需展示/复制统一通过 HTTP 响应头 `X-Trace-Id` 传递），`code === 200` 为成功；HTTP 状态码统一为 `200`，鉴权过期（`code === 401`）由前端响应拦截器触发并发刷新队列（同时兼容 HTTP `401`）。
  - **分页约定**：入参 `current`、`size`；出参 `IPage` 核心字段 `{ records, total, current, size }`（忽略后端 MyBatis-Plus 额外序列化元数据字段如 `pages`、`orders`）。
  - **RESTful 路由与动作**：标准 CRUD 前缀 `/api/<资源名>`（小写英文复数名词，无 `/v1`），标准动作使用 `GET / POST / PUT / DELETE`；认证及非 CRUD 功能端点（如 `/api/auth`、`/api/dashboard/stats`、`/api/screen/monitor`）不强制使用复数形式。
  - **公共字段**：主键 `id`（数据库自增 `Long`，前端类型 `EntityId = string | number`），时间字段 `createTime`、`updateTime`。
- **前端工程边界**：修改范围仅限 `frontend/` 内部，禁止越界改动 `../backend/`（除非明确执行全栈任务且同时遵守后端规范）。

---

## 2. 架构修改红线（模式 3：核心与业务严格隔离）

- **受保护基座（业务开发禁止随意改动）**：`src/core/` 与 `src/core/extensions/`
  - 仅在明确升级模板框架能力时才允许修改（项目初始化按需整目录裁剪未使用的 `src/core/extensions/<ext>/` 除外）；日常业务需求、后端协议适配与快捷命令注册一律通过 `src/config/` 注入或 Props、Slots 扩展，**禁止直接改动 `src/core/` 内部文件**。
- **业务开发主目录**：
  - 项目配置与适配器注入：`src/config/app.config.ts`、`src/config/theme.config.ts`、`src/config/api.config.ts`（响应解包、Auth 路径、上传适配器）、`src/config/commands.ts`（`Ctrl+K` 业务快捷命令/L3 检索源注册）
  - 接口与类型：`src/api/<module>.ts`
  - 本地 Mock：`src/mock/<module>.ts`
  - 国际化：`src/locales/zh-CN/`、`src/locales/en-US/`
  - 业务页面：`src/views/<module>/`

---

## 3. 必须优先复用的组件与能力映射（禁止重复造轮子）

在动手写代码前，先查阅 `docs/ai/CORE_API.md`，严禁绕开封装手写裸组件：

| 业务需求 | 必须使用的模板能力 | 禁止行为 |
| :--- | :--- | :--- |
| 标准 CRUD 列表页 | `PageContainer` + `ProTable`（方案 A 一体单白卡） | ❌ 禁止手写顶部搜索表单 + `NDataTable` + 分页 |
| 简单表单（≤6 字段） | `FormModal`（宽 `520px`） | ❌ 禁止手写零散 `NModal` 按钮栏 |
| 复杂表单（>6 字段/分组/上传） | `FormDrawer`（悬浮覆盖，宽 `600~760px`） | ❌ 禁止抽屉挤压底层页面宽度 |
| 只读详情查看 | `DetailDrawer`（`NDescriptions` + 可选 Tabs，宽 `640~760px`） | ❌ 禁止在编辑表单里强行 `disabled` 充当详情 |
| 超长内容页（富文本/MD） | 独立子路由页（8:4 左右分栏 + 吸底保存栏） | ❌ 禁止把 Tiptap 塞进窄弹窗 |
| 表格导入 / 导出 | `ProTable` 内置 `enableExport` / `enableImport`（自动接 `ProExportModal` / `ProImportModal`） | ❌ 禁止各页面各写一套上传/导出弹窗 |
| 状态胶囊 / 枚举下拉 | `<DictTag />` / `<DictSelect />` + `useDict()` | ❌ 禁止在页面里硬编码 `if (status === 1)` 映射 |
| 富文本 / Markdown | `RichEditor`（Tiptap v3）/ `MarkdownEditor`（`md-editor-v3`）异步导入 | ❌ 禁止首屏静态引入或换用已停更编辑器 |
| 文件 / 头像上传 | `ProUpload`（对接 `UploadAdapter`） | ❌ 禁止手写裸 `NUpload` 与写死上传头 |
| 图表 / 数据大屏 | `ProChart`（ECharts 5）/ `ScreenLayout` + `ScaleScreen` | ❌ 禁止手写 `echarts.init` 忽略 `ResizeObserver` |
| 组织架构画布 | `OrgChartCanvas`（`@xyflow/vue` + `dagre` 异步导入） | ❌ 禁止引入未维护的树图库 |
| 后端 RESTful API | `createCrudApi()` + `downloadFile()` | ❌ 禁止直接 `import axios from 'axios'` |
| 按钮权限控制 | `v-permission="['mod:res:act']"` 或 `hasPermission()` | ❌ 禁止在业务里手写角色名 `if (role === 'admin')` |

---

## 4. UI 与交互硬约束（完整规范见 `docs/UI_DESIGN_SYSTEM.md`）

1. **色彩语义化**：严禁硬编码 `#xxxxxx`、`bg-white`、`bg-gray-100`、`text-gray-600`。必须使用语义 Tailwind 类：`bg-canvas`、`bg-surface`、`bg-surface-subtle`、`hover:bg-hover`、`border-border`、`border-divider`、`text-fg`、`text-fg-muted`、`bg-primary`、`text-primary`、`bg-primary-soft`，确保浅色/暗黑/7 款品牌换肤零偏差（显式例外：钉钉 OA 风格审批流设计器节点头功能色与条件绿字见 `docs/prd.md` 第 3.2 节）。
2. **数字与代码排版**：KPI、金额、人数、日期时间、页码必须加 `tabular-nums`；权限码、编码、Trace ID、路由路径必须用 `font-mono`。
3. **CRUD 统一布局（方案 A）与主按钮焦点**：一体单白卡（筛选区与工具栏以 `1px` `border-divider` 分隔）；主按钮 `+ 新增` 放**表格工具栏左上角**（勾选行自动切批量操作条），同一视觉区仅保留唯一实心 `type="primary"`（筛选区 `查询` 用 `type="primary" secondary`）；操作列最多平铺 2～3 项，超出自动收进 `更多 ▾`；删除采用**混合确认**（单条常规用 `NPopconfirm` 气泡，批量/高危用 `dialog.warning` 居中弹窗）。
4. **导航图标全覆盖**：所有一级、二级、三级菜单项均须指定 `lucide-vue-next` 线性图标名。
5. **抽屉与异常页**：抽屉一律悬浮覆盖（Overlay）；已登录 `403/404` 异常页白卡须铺满整个 content 区域（统一 `16px` 留白），`500` 与未登录异常走全屏 `BlankLayout`。

---

## 5. 标准业务模块文件结构（约定大于配置）

新增任意 CRUD 业务模块时，严格按以下扁平结构组织：

```text
src/views/<module>/
├── index.vue              # 列表主入口（PageContainer + ProTable）
├── types.ts               # 模块实体、查询参数与表单 TypeScript 类型
├── columns.ts             # ProTable 列定义（同时供导入导出字段复用）
└── components/
    ├── EditDrawer.vue     # 新增/编辑抽屉（或简单表单用 EditModal.vue）
    └── DetailDrawer.vue   # 只读详情抽屉（按需）
```

---

## 6. 黄金参考模块（Few-Shot 优先抄写对象）

新建同类页面前，**先读取对应黄金样板，严格保持同等代码结构与视觉质感**：
- **标准 CRUD 列表 + 导入导出 + 批量操作**：`src/views/system/user/`
- **树形 CRUD + 双视图画布切换**：`src/views/system/dept/`
- **左树/左列表 + 右明细配置工作台**：`src/views/system/menu/`、`src/views/system/dict/`
- **复杂 8:4 分栏表单 + Tiptap/Markdown + 上传 + 吸底保存**：`src/views/content/article/`
- **综合工作台 Dashboard**：`src/views/dashboard/`
- **独立全屏数据大屏**：`src/views/screen/monitor/`

---

## 7. 作业剧本与提交前自检

- 高频任务（新增 CRUD 模块 / 新项目初始化 / 对接真实后端）按 `docs/ai/RECIPES.md` 逐步执行，不可遗漏国际化、路由权限码与 Mock。
- 视觉参考基线图存档于 `docs/design-mockups/`（共 19 张，对应 17 大核心视图）；**当设计稿局部细节与文字规范冲突时，一律以文字规范为最高真理**（详见 `docs/UI_DESIGN_SYSTEM.md` 第 5 节裁决说明）。
- **每次修改代码后必须执行并通过**：
  1. `pnpm typecheck`（TypeScript 严格类型零报错）
  2. `pnpm lint`（代码规范零报错）
  3. 涉及依赖或构建配置调整时额外执行 `pnpm build` 确认分包与产物正常。
