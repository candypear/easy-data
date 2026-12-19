# Vibe Coding 标准作业剧本（Playbooks / Recipes）

> 以后基于本模板开发新业务或初始化新项目时，直接让 AI 按对应剧本逐步执行，可确保风格零跑偏、步骤零遗漏。

---

## 剧本 1：`new-crud-module` — 新增一个标准 CRUD 业务模块

**触发示例**：“按 `new-crud-module` 剧本新增一个【订单管理】模块，包含订单号、客户、金额、订单状态、下单时间、导出与详情抽屉。”

### 标准 6 步清单
1. **先读样板**：读取 `src/views/system/user/` 与 `docs/ai/CORE_API.md`，对齐文件结构与代码风格。
2. **定义类型与 RESTful API**：
   - 创建 `src/views/<module>/types.ts`（实体 `Item` 含主键 `id` 与 `createTime`、查询 `Query` 含 `current`/`size`、表单 `Form`）；
   - 创建 `src/api/<module>.ts`，使用 `createCrudApi<Item, Query, Form>('/api/<resource>')`（路径不带 `/v1`）。
3. **补齐 Mock（若 `app.config.ts` 开启 Mock）**：
   - 创建 `src/mock/<module>.ts` 并注册到 Mock 入口，提供分页查询、增删改查、详情、导出/导入演示数据；
   - 若涉及新枚举状态，同步在字典 Mock 中补充字典类型与字典项。
4. **编写页面与组件**：
   - `src/views/<module>/columns.ts`：定义 `ProTable` 列（状态列用 `<DictTag />`，金额/日期加 `tabular-nums`，操作列最多平铺 2～3 个动作其余入 `更多 ▾`，单条常规删除用 `NPopconfirm`，批量/高危用 `dialog.warning`）；
   - `src/views/<module>/index.vue`：使用 `PageContainer` + `ProTable`（方案 A 一体单白卡，左上角 `+ 新增`，按需开启 `enableExport` / `enableImport`）；
   - `src/views/<module>/components/EditDrawer.vue`（>6 字段）或 `EditModal.vue`（≤6 字段），以及可选 `DetailDrawer.vue`。
5. **注册国际化、路由与权限码**：
   - 在 `src/locales/zh-CN/` 与 `src/locales/en-US/` 补充菜单标题与字段词条；
   - 在路由/菜单配置中挂入新菜单（**一/二/三级均必须配备 `lucide-vue-next` 图标**）与标准按钮权限码（`<mod>:<res>:list|add|edit|delete|import|export`）；
   - 如有高频操作，按需在 **`src/config/commands.ts`** 中调用 `registerCommand()` 注册 `Ctrl+K` 快捷命令（严禁直接修改 `src/core/search/`）。
6. **执行验证**：
   - 运行 `pnpm typecheck` 与 `pnpm lint`，确保零类型错误、零硬编码色值。

---

## 剧本 2：`init-new-project` — 克隆模板初始化新项目

**触发示例**：“按 `init-new-project` 剧本把模板初始化为【XX 仓储管理系统】，主色调换翡翠绿，关闭国际化，保留多标签，清掉文章演示与大屏演示。”

### 标准 5 步清单
1. **改项目元信息**：更新 `package.json`（`name`）、`index.html`（标题与 Favicon）及 `src/config/app.config.ts`（站点名称、Logo、版权文字）。
2. **配功能开关**：按需调整 `src/config/app.config.ts`：
   - `enableTabs`（多标签开关）
   - `enableI18n`（国际化开关）
   - `enableMock`（全局 Mock 总开关）与 `mockModules`（模块级 Mock 开关映射 `Record<string, boolean>`，当 `enableMock: true` 时可按模块逐个关闭以支持渐进联调）
   - `enableGlobalDataSearch`（`Ctrl+K` L3 业务数据检索开关）
   - `showSettingsDrawer`（顶栏设置抽屉入口开关）
   - `authMode`（`'frontend' | 'backend'`）
3. **换默认视觉主题**：更新 `src/config/theme.config.ts`（品牌主色、默认外观模式、默认导航布局、Tab 风格、过渡动效——也可在页面设置抽屉里调好后点「复制配置」直接粘贴）。
4. **裁剪不需要的示例与扩展**：
   - 删除不需要的演示视图目录（如 `src/views/content/`、`src/views/screen/`）及对应路由/Mock；
   - 若整套项目完全不需要某重型扩展（如不需要富文本或架构画布），移除对应 `src/core/extensions/<ext>/` 及 `package.json` 依赖以进一步瘦身。
5. **收口验证**：执行 `pnpm typecheck` 与 `pnpm build` 确认干净通过。

---

## 剧本 3：`connect-backend` — 对接真实 RESTful 后端

**触发示例**：“按 `connect-backend` 剧本对接我的后端 `http://192.168.1.50:8080`，响应格式是 `{ status, result, msg }`，刷新接口是 `/api/auth/token/refresh`。”

### 标准 4 步清单
1. **配置环境与代理**：更新 `.env.development` / `.env.production` 中的 `VITE_API_BASE_URL` 与 `vite.config.ts` 的 `server.proxy`；在 `src/config/app.config.ts` 中将 `enableMock` 设为 `false`（若渐进联调则保持 `enableMock: true` 并在 `mockModules` 中逐模块关闭）。
2. **对齐响应结构与双 Token 刷新路径**：在 **`src/config/api.config.ts`** 中确认响应解包字段映射（默认 `{ code, data, message }`、`successCode: 200`）与登录/刷新/登出 Endpoint（`/api/auth/...`）及 Token 字段名（自动注入 `@/core/http` 与 `@/core/auth`，无需修改受保护的 `src/core/`）。
3. **配置上传适配器**：在 **`src/config/api.config.ts`** 的 `uploadAdapter` 中切换为真实表单直传接口或预签名 URL（OSS/MinIO/S3）直传逻辑（自动注入 `ProUpload`）。
4. **验证联调闭环**：验证登录 → `accessToken` 过期并发业务 `code === 401`（HTTP `200`，兼容 HTTP `401`）自动无感刷新 → 字典加载 → 导出流式下载 → 异步导入任务轮询。

---

## 剧本 4：`integrate-fullstack-workspace` — 集成到全栈 Vibe Coding 仓库（模式 A）

**适用场景**：新业务系统同时包含你的后端工程（`backend/`）、根目录纯索引 `AGENTS.md`、根目录 `todo.md`（严格 `WIP = 1`）与本前端模板（`frontend/`）。

### 推荐目录结构
```text
my-business-system/
├── AGENTS.md               # 根目录纯索引（Project Map + 4 步 Workflow，不放具体规范）
├── todo.md                 # 全局任务进度清单（严格 WIP = 1，含 5 要素格式）
├── docs/
│   ├── git开发规范.md      # Git 分支、Conventional Commits 与协作规范
│   └── ...                 # 后端 spec、prd.md、api.md 等按需拆分文档
├── backend/                # 后端项目
└── frontend/               # 克隆本 admin-template 放入此处（含 frontend/docs/FRONTEND_SPEC.md）
```

### 根目录 `AGENTS.md` 纯索引模板（遵守纯导航原则）

```markdown
# AGENTS.md

> 本文件仅提供项目地图与标准工作流，具体开发规范与需求请按地图指引查阅对应文档。

## 🗺️ 项目地图 (Project Map)

* `todo.md`：项目任务清单、当前进度与验收标准（核心入口，严格 `WIP = 1`）。
* `docs/`：项目详细规范目录（按需读取）：
  * `docs/api.md`：前后端接口契约。
  * `docs/git开发规范.md`：Git 分支与提交规范。
  * `frontend/docs/FRONTEND_SPEC.md`：前端工程规范与组件复用约束。
  * `frontend/docs/ai/CORE_API.md`：前端核心组件与 API 速查表。
* `backend/`：后端源代码目录。
* `frontend/`：前端管理后台目录（基于 AdminPro 模板）。

## 🔄 标准工作流 (Workflow)

每次执行开发任务时，必须严格按以下顺序操作：

1. **读取进度**：先读取根目录 `todo.md`，确认唯一进行中（或待领取）任务（`WIP = 1`）。
2. **开始开发**：按任务所属端查阅 `docs/` 或 `frontend/docs/FRONTEND_SPEC.md` 完成开发与自检（前端需通过 `pnpm typecheck` 与 `pnpm lint`）。
3. **勾选任务**：确认满足 `todo.md` 验收条件后，勾选 `- [x]`、更新完成时间并移入已完成区。
4. **提交 Git**：严格按 `docs/git开发规范.md`（feature 分支 + Conventional Commits）将代码改动与 `todo.md` 一并提交。
```

### 集成后 3 步快速启动
1. 将本模板复制为 `my-business-system/frontend/`，并在全栈根目录按上方纯索引模板创建 `AGENTS.md` 与 `todo.md`；
2. 按剧本 2（`init-new-project`）修改 `frontend/src/config/app.config.ts` 与 `theme.config.ts`（站点名、品牌色、`enableMock` / `mockModules` 开关）；
3. 让 AI 对照后端接口契约（默认已对齐 `Result` 固定三字段 `{ code, message, data }` 且 `code=200`、`Trace ID` 走响应头 `X-Trace-Id`、HTTP 200 + `code=401` 刷新、`/api/...` 与 `current/size/records/total` 分页）配置 `frontend/src/config/api.config.ts` 与 `frontend/vite.config.ts` 代理，即可进入全栈业务开发。

