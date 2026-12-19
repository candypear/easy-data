# AdminPro 企业级后台管理系统模板 · 架构设计蓝图

> **文档定位**：本文件为 `admin-template`（AdminPro）的正式架构设计基准，沉淀技术选型、目录隔离原则、核心引擎设计、高阶业务模块规范、按需扩展机制及分阶段实施路线图。

---

## 1. 建设目标与设计原则

1. **视觉与交互高度统一**：以统一 Design Token 同时驱动 **Naive UI `themeOverrides`、Tailwind CSS v4 语义变量与 ECharts 主题**，确保由本模板孵化的所有后台系统保持一致的现代清爽企业风。
2. **基座与业务严格隔离（模式 3）**：采用物理目录隔离，将可复用的框架基座收敛至 `src/core/`，将按需重型能力收敛至 `src/core/extensions/`；业务开发集中在 `src/config/`、`src/api/`、`src/views/`、`src/locales/`，前期轻量复用、中后期可平滑抽离为独立 npm 包或同步升级 `core/`。
3. **重型能力全部可配置、按需懒加载**：多标签页、国际化、Mock 模式、权限模式、L3 业务全局搜索、设置抽屉均通过 `src/config/app.config.ts` 统一开关控制；重型依赖（Tiptap、`md-editor-v3`、`exceljs`、ECharts、`@xyflow/vue`）均走动态导入与 Vite 独立分包，零首屏负担。
4. **AI / Vibe Coding 一等公民设计**：全栈根目录 `AGENTS.md`（及 `frontend/AGENTS.md`）作为纯索引（Project Map + 4 步 Workflow），配合根目录 `todo.md`（`WIP = 1`）、根目录 `docs/git开发规范.md` 以及 `frontend/docs/` 下的 `FRONTEND_SPEC.md`、`ai/CORE_API.md`、`ai/RECIPES.md` 与黄金样板模块，使 AI 在新项目中几秒读懂架构、零偏差复用组件。

---

## 2. 技术栈与活跃开源选型

所有依赖均遵循 **MIT / 宽松商用协议 + 当前持续活跃维护 + Vue 3 / TypeScript 原生友好** 原则：

| 类别 | 选型 | 选型理由与关键说明 |
| :--- | :--- | :--- |
| **核心框架** | Vue 3 + TypeScript + Vite | 现代中后台主流方案，完整 Composition API 与强类型推导 |
| **包管理器** | pnpm | 安装快、磁盘占用低、天然适配未来向 Monorepo 演进 |
| **UI 组件库** | Naive UI | 默认颜值现代、`NConfigProvider` + `themeOverrides` 极适合统一换肤、TypeScript 友好 |
| **原子化样式** | Tailwind CSS v4 | 通过 `@theme` 映射语义 CSS 变量，自动兼容浅色/暗黑/换肤；配合 `<meta name="naive-ui-style" />` 避免 Preflight 冲突 |
| **路由与状态** | Vue Router 4 + Pinia (+持久化) | 支持静态/后端动态 RBAC 路由双模式、`<KeepAlive>` 标签页缓存 |
| **图标体系** | `lucide-vue-next` | 统一精致线性风格，覆盖全站一/二/三级菜单、顶栏工具及可视化 `IconPicker` |
| **通用工具** | `@vueuse/core` | 驱动浏览器原生 `useFullscreen()`、暗黑系统偏好监听、防抖/尺寸监听等 |
| **国际化** | `vue-i18n` | 与 Naive UI `zhCN`/`enUS` 及日期语言包同步切换 |
| **网络请求** | Axios | 封装 RESTful 工厂、JWT 双 Token 并发刷新锁、Blob 流式下载与响应适配器 |
| **全局搜索拼音** | `pinyin-pro` | 轻量 MIT 拼音/首字母匹配（如 `yhgl` 匹配“用户管理”） |
| **富文本编辑器** | **Tiptap (v3.x)** (`@tiptap/vue-3`) | ProseMirror 底座、MIT 协议、活跃维护、Headless 无头设计可 100% 融入 Naive UI 样式 |
| **Markdown 编辑器** | **`md-editor-v3` (v7.x)** | Vue 3 + TS 原生、MIT 协议、活跃维护、原生支持暗黑模式/大纲/代码高亮/Mermaid |
| **数据可视化** | ECharts 5 | 封装 `<ProChart />`（`ResizeObserver` 自适应 + 主题联动）与独立 `<ScaleScreen />` 大屏 |
| **组织架构画布** | `@xyflow/vue` + `@dagrejs/dagre` | xyflow 官方生态、MIT 协议、Vue 组件化节点（原生继承明暗模式与 Token）、自动树排布 |
| **Excel 导入导出** | `exceljs` | 按需动态加载，支持 `.xlsx` 解析/生成及带 `UTF-8 BOM` 的 `.csv` 防乱码导出 |

---

## 3. 目录架构规范（模式 3：物理隔离）

```text
easy-data/
├── AGENTS.md                        # 【全栈根目录纯索引】Project Map + 4 步 Workflow
├── todo.md                          # 【全局任务进度清单】严格 WIP = 1 与 5 要素格式
├── docs/
│   ├── AGENTS.MD规范.md             # AGENTS.md 编写规范
│   ├── todo规范.md                  # todo.md 任务管理规范
│   └── git开发规范.md               # Git 分支管理、Conventional Commits 与协作流程
├── backend/                         # 【后端工程目录】（规范见 backend/docs/）
└── frontend/                        # 【前端工程目录】（本模板所在位置，模式 3 物理隔离）
    ├── AGENTS.md                    # 前端目录纯索引（引用根目录 ../todo.md 与 ../docs/git开发规范.md）
    ├── docs/
    │   ├── FRONTEND_SPEC.md         # 前端工程规范（架构红线、组件复用映射、UI 硬约束、自检命令）
    │   ├── ARCHITECTURE.md          # 本文档：完整架构与实施蓝图
    │   ├── UI_DESIGN_SYSTEM.md      # 视觉 Token、交互约定与全 17 视图规范
    │   ├── design-mockups/          # 19 张定稿高保真设计基线图（仓库自包含）
    │   └── ai/
    │       ├── CORE_API.md          # 核心组件/Hooks 极简 API 速查表（供 AI 低成本检索）
    │       └── RECIPES.md           # 高频 Vibe Coding 标准作业剧本（新增 CRUD/初始化/接后端）
    └── src/
│   ├── config/                      # 【项目配置与适配器注入层】新项目换肤、改名、开关功能与对接后端只需改此处
│   │   ├── app.config.ts            # 应用名称、Logo、功能开关（多标签/i18n/全局及模块级Mock/权限模式/L3搜索/设置抽屉）
│   │   ├── theme.config.ts          # 默认外观模式、7 款预设主题色、4 种布局、Tab 风格、过渡动效
│   │   ├── api.config.ts            # 后端协议适配注入（响应解包字段映射、Auth 双Token接口路径、Upload 上传适配器）
│   │   └── commands.ts              # 业务层 Ctrl+K L2 快捷命令与 L3 异步检索源注册入口
│   │
│   ├── core/                        # 【受保护框架基座】开发业务禁止修改；模板升级时整体同步（仅初始化可整目录裁剪 extensions）
│   │   ├── theme/                   # Design Token 引擎（CSS Variables + Naive UI + ECharts 联动）
│   │   ├── layouts/                 # AdminLayout(4种导航布局) + ScreenLayout(大屏) + BlankLayout(登录/500)
│   │   │   └── components/          # Header(刷新/全屏/搜索/铃铛/设置)、TabsBar(含方式A内容全屏)、SettingsDrawer
│   │   ├── router/                  # 路由守卫、静/动态路由加载器、KeepAlive 缓存与软刷新控制器
│   │   ├── auth/                    # 双 Token 存储、刷新锁、RBAC 校验、v-permission 指令
│   │   ├── http/                    # Axios 实例、401 并发队列、响应适配器、createCrudApi、downloadFile
│   │   ├── dict/                    # useDict（内存缓存+并发去重）、DictTag、DictSelect
│   │   ├── i18n/                    # vue-i18n + Naive UI 语言包联动
│   │   ├── search/                  # Ctrl+K 命令面板引擎（L1菜单拼音 / L2系统命令 / L3异步Provider）
│   │   ├── notification/            # 顶栏小铃铛状态、轻量轮询（切页暂停）、WebSocket/SSE 适配器接口
│   │   ├── components/              # 核心轻封装组件：PageContainer、ProTable、FormModal、FormDrawer、
│   │   │                            # DetailDrawer、IconPicker、StatCard、ExceptionPage、ProExportModal、ProImportModal
│   │   └── extensions/              # 【重型按需懒加载扩展】独立分包，小项目可按目录整体裁剪
│   │       ├── excel/               # exceljs 动态封装（前端导出/CSV BOM/Excel 本地解析校验）
│   │       ├── upload/              # ProUpload（4模式）+ UploadAdapter（表单直传/预签名OSS直传）
│   │       ├── editor/              # RichEditor（Tiptap v3）+ MarkdownEditor（md-editor-v3）
│   │       ├── charts/              # ProChart（ECharts 5）+ ScaleScreen（1920x1080 等比大屏容器）
│   │       └── org-chart/           # OrgChartCanvas（@xyflow/vue + dagre 组织架构画布）
│   │
│   ├── api/                         # 【业务接口层】基于 createCrudApi 的各业务 RESTful API
│   ├── mock/                        # 【本地 Mock 层】无后端完整演示鉴权、双Token刷新、CRUD、导入进度等
│   ├── locales/                     # 【业务语言包】zh-CN / en-US
│   ├── stores/                      # 【业务状态层】具体业务 Pinia Store
│   └── views/                       # 【业务页面层】标准黄金样板模块 + 未来项目业务页
│       ├── login/                   # 左右分栏品牌登录页
│       ├── dashboard/               # 综合工作台 Dashboard
│       ├── profile/                 # 个人中心（4:8 分栏 + 安全改密强度条 + 登录日志）
│       ├── message/                 # 消息中心（双 Tab：全部消息管理 + 我的消息）
│       ├── system/                  # 系统管理样板：user / dept / role / menu / dict
│       ├── content/                 # 复杂内容表单样板（8:4 分栏 + Tiptap/MD + ProUpload + 吸底栏）
│       ├── screen/                  # 独立数据大屏样板（现代深色商务分析风）
│       └── error/                   # 403 / 404 / 500 路由入口
```

---

## 4. 核心引擎详细设计

### 4.1 RESTful 协议约定与 JWT 双 Token 无感刷新
- **统一响应结构适配器**：`src/core/http/adapter.ts` 提供标准解包引擎，默认对齐后端 `Result<T>` 规范（固定三字段 `{ code, message, data }`、成功码 `200`、HTTP 状态码统一 `200`；`Trace ID` 统一通过响应头 `X-Trace-Id` 传递），业务差异字段映射统一在 **`src/config/api.config.ts`** 配置注入，避免修改受保护基座 `src/core/`。
- **RESTful 快捷工厂**：`createCrudApi<T, Query, Form>(baseUrl)` 对齐 `/api/<资源名>`（标准 CRUD 为小写英文复数名词、无 `/v1`；认证及非 CRUD 端点如 `/api/auth`、`/api/dashboard/stats`、`/api/screen/monitor` 不强制复数）及 `GET/POST/PUT/DELETE` 动作，分页入参使用 `current`/`size`、出参使用 MyBatis-Plus `IPage` 核心字段 `{ records, total, current, size }`（忽略 `pages`、`orders` 等额外元数据字段；各业务模块可在 `src/api/<module>.ts` 中按需扩展专项接口）：
  - `list(params)` → `GET {baseUrl}`
  - `detail(id)` → `GET {baseUrl}/{id}`
  - `create(data)` → `POST {baseUrl}`
  - `update(id, data)` → `PUT {baseUrl}/{id}`
  - `remove(id)` → `DELETE {baseUrl}/{id}`
  - `batchRemove(ids)` → `DELETE {baseUrl}/batch`
  - `exportFile(payload)` → `POST {baseUrl}/export`（`responseType: 'blob'`）
- **JWT 双 Token 并发刷新锁机制**：
  1. 本地安全管理 `accessToken` 与 `refreshToken`，请求拦截器自动注入 `Authorization: Bearer <accessToken>`；
  2. 当响应返回 **HTTP `200` + 业务码 `code === 401`**（同时兼容 HTTP `401`）时进入并发锁流程：
     - 若 `isRefreshing === false`：置锁，发起 `POST /api/auth/refresh` 换取新双 Token；
     - 并发到达的其他 `401` 请求推入 `pendingQueue` 挂起等待；
     - 刷新成功后更新本地 Token，统一替换请求头并重放 `pendingQueue` 中的全部请求（包括 `downloadFile` 二进制下载请求）；
     - 若刷新失败（`refreshToken` 过期/无效）：清空队列与登录态，防抖弹出单次提示，携带 `redirect` 跳转 `/login`。
- **离散 UI 提示**：通过 Naive UI `createDiscreteApi(['message', 'dialog', 'notification', 'loadingBar'])` 挂载全局反馈，拦截器与路由守卫可直接调用且自动跟随当前明暗/品牌主题。

### 4.2 App Shell：4 种布局、悬浮设置抽屉、软刷新与方式 A 双全屏
- **4 种导航布局（可视化缩略图实时切换）**：
  1. `side`（左右布局，默认）：左侧完整多级菜单（一/二/三级均带线性图标）+ 右侧顶栏与内容区；
  2. `top`（上下布局）：顶栏一级横向菜单（子级下拉）+ 下方全宽内容区；
  3. `mixed`（混合顶侧）：顶栏一级模块导航 + 左侧当前模块二/三级子菜单；
  4. `double-side`（双栏侧边）：最左窄一级图标栏 + 紧邻二/三级子菜单栏 + 主内容区。
- **系统偏好设置抽屉（`SettingsDrawer`）**：
  - 严格采用 **浮层悬浮覆盖（Overlay + 遮罩 + 左侧投影）**，不挤压底层页面宽度；
  - 支持外观模式（浅/深/跟随系统）、7 款预设主题色、2×2 布局缩略图、3 种多标签页风格（卡片 / 灵动下划线 / 圆角胶囊）、面包屑及图标开关、多标签栏及图标开关、页面过渡动画开关与 4 种特效预设（`fade` / `fade-slide` / `fade-bottom` / `fade-scale`）；
  - 底部固定栏提供 **`重置默认`** 与 **`复制配置`**（一键生成可直接粘贴回 `src/config/theme.config.ts` 的配置代码）。
- **顶栏固定工具排布**：`[搜索 Ctrl+K]` → `↻ 刷新当前页` → `⛶ 浏览器全屏` → `◐ 明暗` → `中/En` → `🔔 消息(未读角标)` → `⚙️ 设置` → `👤 头像下拉`。
- **无闪软刷新（`refreshCurrentPage`）**：临时移出当前路由 `<KeepAlive>` 缓存 → 重新挂载 `<RouterView>` + `NLoadingBar` 进度条，不刷新整站与登录态。
- **双全屏（方式 A）**：
  - **浏览器全屏**：顶栏右上角按钮，基于 `@vueuse/core` `useFullscreen()`，自动同步 `ESC`/`F11`；
  - **当前页面全屏（内容区最大化）**：固定在**多标签栏最右侧**（挨着标签操作下拉）；隐藏侧边栏/顶栏/标签栏使内容区 100% 铺满视口，右上角悬浮退出按钮并支持 `ESC`；当设置中关闭「显示多标签栏」时自动回退合并至顶栏全屏图标下拉菜单。
  - *(为避免“三全屏”功能重叠与图标撞车，标准 `ProTable` 工具栏右侧不再重复放置“区域全屏”按钮；特殊可视化画布如 `OrgChartCanvas` 可按需保留画布内聚焦/全屏。)*

### 4.3 `Ctrl+K` 全局命令搜索面板（L1 + L2 + L3）
- 快捷键 `Ctrl+K` / `⌘+K` 或点击顶栏搜索触发，支持纯键盘 `↑/↓/Enter/Tab/ESC`；空态自动展示最近访问的 5 个页面（`localStorage` 持久化）。
- **L1 页面菜单**：基于当前用户 RBAC 授权菜单扁平化索引，集成 `pinyin-pro` 支持中文、全拼、拼音首字母（如 `yhgl`）匹配与关键词高亮。
- **L2 系统快捷命令**：内置刷新当前页、切换双全屏、切换暗黑、切换布局、打开设置、刷新字典缓存等指令，并暴露 `registerCommand()` 供业务按权限扩展。
- **L3 业务数据检索**：通过 `registerSearchProvider()` 接入异步 RESTful 查询（`300ms` 防抖 + `AbortController` 取消过期请求防竞态），`app.config.ts` 可一键开关，模板内置用户/科室/消息 Mock 演示。

### 4.4 字典中心（`src/core/dict/`）
- `useDict(...codes)`：全局内存缓存 + 并发请求合并去重（同页多处引用同一字典仅发 1 次请求），提供 `clearDictCache()` 配合字典管理页「刷新缓存」即时生效。
- `<DictTag code="..." :value="..." />`：统一按字典项主题色（`success`/`warning`/`error`/`info`/`default`）渲染带圆点胶囊。
- `<DictSelect code="..." v-model:value="..." />`：自动绑定字典下拉选项，无缝用于筛选栏和表单。

---

## 5. 核心业务模块规范摘要

| 模块 | 展示模式与核心交互 |
| :--- | :--- |
| **标准 CRUD（黄金样板：用户管理）** | 方案 A **一体单白卡**（筛选区 + `1px` 细线 + 工具栏 + 表格 + 分页）；筛选区 `查询` 用 `secondary` 次主按钮，左上角唯一实心主按钮 `+ 新增`（勾选行平滑切为批量操作条含「批量分配角色」）；右上角 `导入`/`导出`/`刷新`/`密度`/`列设置`（全屏统一走多标签栏方式 A）；操作列最多平铺 2~3 项其余收进 `更多 ▾`；删除确认采用**混合模式**（单条原地 `NPopconfirm` 气泡，批量/高危用居中 `NDialog`）；支持顶部状态 Tabs、迷你 KPI、左树右表 `aside` 插槽。 |
| **角色管理（RBAC 核心）** | **双向用户-角色关联**：用户侧抽屉/批量分配 + 角色侧悬浮 `RoleMembersDrawer`（按科室树批量拉人与移出）。**权限配置悬浮抽屉（`RolePermissionDrawer`）** 双 Tab：Tab 1 **矩阵权限树**（左菜单树含半选态 + 右每行前置三态「`全选 \|`」复选框 + 横向按钮复选框，回显基于叶子权限反推防半选 Bug）；Tab 2 **数据权限**（5 档科室范围 + 自定义科室树）。超管角色/账号锁定保护。 |
| **菜单管理（双视图切换）** | 一体白卡右上角 **`[ 配置工作台 \| 树形表格 ]`** 一键切换：视图 A「左树右配工作台」（所见即所得树 + 路由表单 + 本页按钮权限表，零弹窗）；视图 B「清爽树形表格」（仅列目录与页面，按钮权限胶囊聚合）。共用拖拽调序/调层级与可视化 **`IconPicker`**。 |
| **科室管理（双视图切换）** | 一体白卡右上角 **`[ 表格视图 \| 架构画布 ]`** 一键切换：表格模式支持树形展开与防误删保护；画布模式基于 `@xyflow/vue` + `dagre`（按需懒加载），支持垂直/水平树切换、节点折叠（堆叠投影 + `+N`）、悬浮快捷操作（调整上级在编辑抽屉安全选择）、搜索高亮居中聚焦、点击人数徽标联动跳转用户列表筛选、一键导出高清 PNG、右下角 MiniMap。 |
| **字典管理（左右分栏）** | 一体白卡左右分栏：左侧字典类型（内置编码锁定保护），右侧字典项明细（实时 `<DictTag />` 胶囊预览、拖拽排序、状态开关、`刷新缓存`、底部一键复制 `<DictTag />` 代码示例）。 |
| **消息中心 + 顶栏小铃铛** | 顶栏小铃铛浮层（未读角标、分类 Tabs + 仅未读、全部已读、清空已读、查看全部；默认轻量轮询切页暂停 + 预留 WebSocket/SSE 适配器与新消息轻提醒）。侧边栏「消息中心」单页双 Tab（`全部消息管理 · 管理员可见` + `我的消息`），支持按全员/科室/角色/个人定向发送、阅读进度条与未读名单、撤回（支持重新发布）与强制删除。 |
| **通用高级导出（`ProExportModal`）** | `ProTable` 工具栏 `enableExport` 触发：自定义文件名、`.xlsx`/`.csv`（UTF-8 BOM）、导出范围（当前页/已勾选/全部筛选走服务端流式）、勾选导出字段 + 拖拽列排序。 |
| **通用三步导入（`ProImportModal`）** | `ProTable` 工具栏 `enableImport` 触发，强约束标准模板表头：Step 1 下载模板 & 上传解析 → Step 2 数据预览 + 异常单元格标红悬停提示 + 重复数据策略 → Step 3 异步任务轮询实时进度条 + 成功/失败统计 + 下载失败明细 Excel。 |
| **复杂内容表单（黄金样板：发布文章）** | 8:4 主副分栏双白卡 + 底部吸底操作栏（自动保存状态 + 预览/存草稿/发布）；左侧集成 `[富文本 Tiptap \| Markdown]` 切换与统一图片上传适配器；右侧集成 `ProUpload` 封面卡片与元数据配置。 |
| **工作台 Dashboard** | 顶部极简欢迎与时间范围联动 → 4 列 `<StatCard />` KPI 行 → 8:4 趋势折线图与占比环图（`<ProChart />`）→ 7:5 待处理任务表与 6 宫格快捷入口。 |
| **独立数据大屏** | 独立 `ScreenLayout`（内部锁定暗黑语义 Token 作用域，无需硬编码色值）+ 1920×1080 `<ScaleScreen />` 自适应缩放容器；现代深色商务分析风（复用暗黑 `--app-canvas` 深石板灰），含顶部监控栏、4 KPI 折线卡、多序列趋势图、占比环图、区域排行、节点仪表盘与实时动态流，支持全屏与一键返回后台。 |
| **个人中心 & 异常页 & 登录页** | 个人中心：4:8 分栏（左侧名片 + `ProUpload` 换头像 + 右侧基础资料/安全改密含实时强度条与强退重登/登录日志）。异常页：`<ExceptionPage :status="403\|404\|500" />`，已登录 `403/404` 铺满 `AdminLayout` content 区白卡（统一 `16px` 留白），未登录或 `500` 走全屏 `BlankLayout`。登录页：`BlankLayout` 左右分栏品牌型 + 演示角色快捷填入。 |

---

## 6. 性能与按需分包策略（Vite `manualChunks`）

为保证首屏体积轻盈与未来按项目裁剪零负担：
- **核心首屏包**：`vue` / `vue-router` / `pinia` / `naive-ui` / `lucide-vue-next` / `axios` / `vue-i18n`；
- **独立懒加载分包**（路由级或异步组件级动态 `import()`）：
  - `chunk-tiptap`：Tiptap 富文本内核与扩展
  - `chunk-md-editor`：`md-editor-v3`
  - `chunk-echarts`：ECharts 5（按需注册图表组件）
  - `chunk-org-chart`：`@xyflow/vue` + `@dagrejs/dagre`
  - `chunk-excel`：`exceljs`（仅点击前端导出/导入解析时触发加载）

---

## 7. 四阶段实施路线图与验收标准

### 阶段 1：工程底座 & App Shell & 视觉引擎
- **交付**：Vite + Vue 3 + TS + pnpm + Naive UI + Tailwind v4（含样式层防冲突配置）、`app.config.ts` / `theme.config.ts` / `api.config.ts` / `commands.ts`、Design Token 引擎（明暗切换 + 7 款主题色）、4 种导航布局切换、悬浮 `SettingsDrawer`（含复制配置）、顶栏刷新/双全屏（方式 A）/多标签页（3 风格 + KeepAlive）/国际化、`Ctrl+K` 命令面板（L1+L2）、403/404/500 异常页与左右分栏登录页。
- **验收**：本地启动无报错，切换 4 种布局、7 款品牌色、明暗模式、双全屏、软刷新与中英文均丝滑无闪烁；`pnpm typecheck` 零报错。

### 阶段 2：鉴权引擎、RESTful 网络层、字典与消息中心
- **交付**：Axios 拦截器 + **JWT 双 Token 并发锁队列** + `createCrudApi` + `downloadFile` + 本地 Mock 引擎、RBAC 动/静态路由守卫与 `v-permission`、字典中心（`useDict`/`DictTag`/`DictSelect`）、消息通知中心（顶栏小铃铛浮层 + 轮询/WS 适配器 + 双 Tab 消息管理页）、`Ctrl+K` L3 异步业务搜索 Mock 演示、个人中心（基础资料/安全改密强度条/登录日志）。
- **验收**：模拟并发 401 时仅触发 1 次刷新且业务请求无感重放；不同演示角色登录菜单与按钮权限精准隔离；消息发布/已读进度/撤回与字典刷新缓存闭环生效。

### 阶段 3：核心业务组件 & 系统管理全套黄金样板
- **交付**：`PageContainer`、`ProTable`（一体单白卡、折叠搜索、批量态、密度/列设置、URL 同步）、`FormModal`/`FormDrawer`/`DetailDrawer`、`IconPicker`、`StatCard`、`ProExportModal`、`ProImportModal`（含 3 步预览校验与异步轮询实时进度）；落地全套黄金样板页：**综合工作台 Dashboard**、**用户管理**、**角色管理（双向成员关联 + 矩阵权限树含行级全选 + 数据权限 Tab）**、**菜单管理（配置工作台 ↔ 树形表格双视图 + 拖拽调序）**、**字典管理（左右分栏）**。
- **验收**：用户/角色/菜单/字典四模块数据联动跑通；导入预览错误标红与实时进度条、自定义导出字段拖拽排序均可完整实操演示。

### 阶段 4：四大重型按需扩展 & 生产构建收口
- **交付**：`src/core/extensions/` 全套落地——**科室管理（树形表格 ↔ `@xyflow/vue` 架构画布双视图 + 纵横切换/折叠/搜索聚焦/人数跳转/PNG 导出/MiniMap）**、**复杂内容表单页（8:4 分栏 + Tiptap 富文本 / `md-editor-v3` Markdown 切换 + `ProUpload` 封面上传 + 吸底保存栏）**、**独立数据大屏（`ScreenLayout` + `ScaleScreen` + 现代深色商务分析多图表）**；核验 `app.config.ts` 各功能开关与 Vite `manualChunks` 生产构建分包体积。
- **验收**：`pnpm typecheck` & `pnpm build` 零报错，所有重型扩展均独立分包且主屏首次加载不拉取重型 chunk，17 大核心视图与视觉基线 100% 对齐。
