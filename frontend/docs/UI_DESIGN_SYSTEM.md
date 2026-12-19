# AdminPro 视觉与交互设计规范（UI Design System）

> **目标**：为团队开发与 AI（Vibe Coding）提供唯一、明确的视觉与交互标尺。所有由本模板衍生的后台项目必须遵循本规范，以保证跨页面、跨明暗主题、跨项目的高度一致。

---

## 1. 视觉调性：现代清爽企业风

- **核心质感**：低饱和浅灰蓝画布 + 纯白（或深石板灰）内容卡片 + `1px` 克制细边框 + 极轻投影 + 宽裕呼吸感，参考 Naive UI / Linear / Arco Design 现代 SaaS 风格。
- **反模式禁止**：
  - ❌ 禁止大面积高饱和渐变色块做 KPI 卡片背景；
  - ❌ 禁止在暗黑模式中使用刺眼的纯黑 `#000000`；
  - ❌ 禁止在业务组件中硬编码十六进制颜色（如 `#333`、`#f5f5f5`、`bg-gray-100`），必须使用语义化 Token 类名。

---

## 2. Design Tokens 与语义化 Tailwind 映射

### 2.1 色彩层次 Token（浅色 / 暗黑双模自动切换）

| 语义用途 | CSS Variable | Tailwind 语义类 | 浅色模式默认值 | 暗黑模式默认值 |
| :--- | :--- | :--- | :--- | :--- |
| **画布底色** | `--app-canvas` | `bg-canvas` | `#F8FAFC` | `#0B0F19` |
| **卡片/侧边栏表面** | `--app-surface` | `bg-surface` | `#FFFFFF` | `#111827` |
| **悬浮/表头微抬升表面** | `--app-surface-subtle` | `bg-surface-subtle` | `#F8FAFC` | `#161F30` |
| **交互悬停底色** | `--app-hover` | `hover:bg-hover` | `#F1F5F9` | `#1E293B` |
| **常规边框** | `--app-border` | `border-border` | `#E2E8F0` | `#1F2937` |
| **卡片内部分割线** | `--app-divider` | `border-divider` | `#F1F5F9` | `#1F2937` |
| **主文字** | `--app-fg` | `text-fg` | `#0F172A` | `#F8FAFC` |
| **次要文字/副标题** | `--app-fg-muted` | `text-fg-muted` | `#64748B` | `#94A3B8` |
| **品牌主色** | `--app-primary` | `bg-primary` / `text-primary` | `#2563EB` | `#3B82F6` |
| **品牌主色浅底** | `--app-primary-soft` | `bg-primary-soft` | `rgba(37,99,235,0.08)` | `rgba(59,130,246,0.16)` |

### 2.2 7 款预设品牌主题色（设置抽屉内置）

| 名称 | 色值（浅色主色） | 适用气质 |
| :--- | :--- | :--- |
| **科技蓝（默认）** | `#2563EB` | 通用企业中后台 / 医疗 / SaaS |
| **靛蓝 Indigo** | `#4F46E5` | 现代研发 / 开发者平台 |
| **翡翠绿 Emerald** | `#10B981` | 环保 / 医疗健康 / 金融风控 |
| **青碧 Cyan** | `#0891B2` | 物联网 / 数据监控 / 政务云 |
| **琥珀橙 Amber** | `#D97706` | 电商运营 / 供应链 / 零售 |
| **玫瑰红 Rose** | `#E11D48` | 内容营销 / 品牌电商 |
| **紫罗兰 Violet** | `#7C3AED` | AI 工具 / 创意协作平台 |

### 2.3 排版、间距与圆角标尺
- **字体**：无衬线字体栈（`"PingFang SC", "HarmonyOS_Regular", "Helvetica Neue", "Microsoft YaHei", sans-serif`）；所有金额、KPI、统计数字、日期时间、页码 **强制添加 `tabular-nums`**（等宽数字防跳动）；权限码、字典编码、Trace ID（后端统一通过响应头 `X-Trace-Id` 返回，保持 `Result` 仅三字段）、路由路径使用等宽代码字体（`font-mono`）。
- **页面间距**：
  - 主内容画布四周外边距统一 **`16px`**（`p-4`）；
  - 多卡片网格间距统一 **`16px`**（`gap-4`）；
  - 卡片内边距统一 **`20px`**（`p-5`）。
- **圆角规范**：
  - 页面主卡片 / 独立卡片：**`12px`**（`rounded-xl`）；
  - 居中弹窗 / 命令面板：**`14px`**；
  - 输入框 / 按钮 / 下拉项 / 内部小框：**`8px`**（`rounded-lg`）；
  - 状态胶囊标签（`<DictTag />`）：**`9999px`** 或柔和 `6px` 浅底**带状态圆点**胶囊（默认开启 `dot`，与 `ARCHITECTURE.md` / `CORE_API.md` 统一）。

---

## 3. 全站铁律（必须严格遵守的硬约束）

1. **导航图标全覆盖**：侧边栏及多级菜单中，**一级、二级、三级菜单均必须配置 `lucide-vue-next` 线性图标**，不得留白。
2. **抽屉与弹窗一律浮层覆盖**：`SettingsDrawer`、`FormDrawer`、`DetailDrawer`、`RolePermissionDrawer`、`NotificationPopover` 等一律采用 **Overlay 悬浮覆盖 + 半透明遮罩 + 柔和投影**，**绝不挤压底层主内容区宽度**（防止底层表格和图表重排抖动）。
3. **单页唯一 Primary 视觉焦点**：除弹窗/抽屉底部确认按钮外，主画布中同一视觉区仅保留一个最醒目的实心 `type="primary"` 主按钮（如 CRUD 页工具栏左上角 `+ 新增`、独立表单页吸底主提交按钮）。
   - **次级按钮层级约束**：CRUD 筛选栏的 `查询` 按钮统一使用 `type="primary" secondary`（浅底主色），`重置` 使用默认 `default` 按钮；左右分栏工作台（如菜单管理、字典管理）仅在右侧核心主操作（`保存修改` / `+ 新增字典项`）使用实心 `type="primary"`，左侧辅助新增按钮统一降级为 `type="primary" secondary`。
4. **已登录异常页铺满 content 区**：已登录状态下 `403 / 404` 渲染在 `AdminLayout` 内容区内部，白色主卡片保持与其他页面一致的 `16px` 四周留白并**铺满整个 content 区域**（不做窄条居中盒）；未登录状态及 `500` 服务异常统一走全屏 `BlankLayout`。

---

## 4. 高频交互判定矩阵（杜绝随意发挥）

### 4.1 表单与详情容器选择规则

| 场景特征 | 必须使用的容器 | 推荐尺寸 |
| :--- | :--- | :--- |
| 字段 ≤ 6 个、结构简单（如角色新建、分类新建、字典项新建） | `FormModal`（居中弹窗） | 宽 `520px` |
| 字段 > 6 个、含分组/头像上传/子列表/复杂校验（如用户编辑、科室编辑、发布通知） | `FormDrawer`（右侧悬浮抽屉，底部吸底按钮） | 宽 `600px` ~ `760px` |
| 超长内容、含 Tiptap 富文本 / Markdown / 多属性配置（如文章发布、商品编辑） | 独立子路由页面（8:4 左右分栏 + 吸底保存栏） | 全宽内容区 |
| 只读查看记录详情（支持内置基础信息/关联记录/日志 Tabs） | `DetailDrawer`（右侧悬浮抽屉 + 顶部快捷编辑） | 宽 `640px` ~ `760px` |

### 4.2 CRUD 页面布局与交互铁律（方案 A：一体单白卡）
- **卡片形态**：搜索筛选区与表格主区合并在**同一张全宽白卡**内，中间以 `1px` 细分割线（`border-divider`）衔接。
- **筛选区**：桌面 4 列自适应栅格，默认最多展示 1 行（超出自动折叠并出现 `展开/收起`）；支持回车查询与一键重置；`查询` 按钮统一用 `type="primary" secondary`、`重置` 用 `default`（不与左上角 `+ 新增` 抢夺唯一实心主视觉）；所有输入自带 `clearable`。
- **工具栏**：
  - **左侧**：固定放置唯一实心主按钮 **`+ 新增`**（以及树形页的 `全部展开/收起`）；当用户勾选 ≥1 行数据时，平滑切换为高亮批量操作条（`已选 N 项 | 批量操作 | 取消选择`）。
  - **右侧**：按需展示 `导入`、`导出`、`刷新`、`密度切换`、`列显隐设置`（不重复放置与多标签栏 `⤢ 当前页面全屏` 重叠的“区域全屏”按钮；特殊可视化画布如 `OrgChartCanvas` 可按需保留画布内聚焦/全屏）。
- **操作列**：固定右侧，**最多平铺 2～3 个高频操作**（如 `详情`、`编辑`、`删除`），第 4 个及以上自动收入 **`更多 ▾`** 下拉；危险操作置末并标红；若全部操作均无权限则自动隐藏整列。
- **删除确认（混合模式）**：
  - 单条常规删除 → 原地气泡确认（`NPopconfirm`）；
  - 批量删除 / 停用核心数据 / 撤回全员公告 / 含关联风险的高危操作 → 居中二次确认弹窗（`dialog.warning`）。
- **防空页与单元格统一格式化**：删除当前页最后一条自动回退上一页；状态一律用 `<DictTag />`、数字金额用 `tabular-nums` 右对齐、长 ID 带一键复制、过长文本省略带 Tooltip。

### 4.3 顶栏与双全屏排布规范（方式 A）
- **顶栏（`56px`）右侧固定顺序**：`[搜索 Ctrl+K]` → `↻ 刷新当前页` → `⛶ 浏览器全屏` → `◐ 明暗` → `中/En` → `🔔 消息(未读数)` → `⚙️ 设置` → `👤 头像下拉（个人中心 / 修改密码 / 退出登录）`。
- **多标签栏（`40px`）最右侧**：`⤢ 当前页面全屏（内容区最大化）` + `▾ 标签更多操作`；当设置抽屉关闭多标签栏时，“当前页面全屏”自动回退并入顶栏全屏图标下拉选项中。

---

## 5. 全套 17 大核心视图视觉基线索引（共 19 张）

所有定稿高保真设计图均已归档在 `frontend/docs/design-mockups/` 目录中，开发与 AI 还原 UI 时可直接参照。

> [!IMPORTANT]
> **视觉基线冲突裁决说明（必读，防止看图写偏）**
> 1. **文字规范 > 设计稿**：由于设计稿历经多批次迭代，凡图片局部细节与本文档或 `frontend/docs/FRONTEND_SPEC.md` 文字规范存在差异时，**一律以文字规范为最高真理**，严禁照抄图片中的历史偏差。
> 2. **App Shell 壳层视觉标杆**：顶栏 8 项固定顺序（`搜索 Ctrl+K → ↻ → ⛶ → ◐ → 中/En → 🔔(未读数) → ⚙️ → 👤`）与多标签栏右侧 `⤢ 当前页面全屏 + ▾`（方式 A），统一以 **[09a-menu-workspace.jpg](./design-mockups/09a-menu-workspace.jpg)**、**[09b-menu-tree-table.jpg](./design-mockups/09b-menu-tree-table.jpg)**、**[13-command-palette-fullscreen.jpg](./design-mockups/13-command-palette-fullscreen.jpg)**、**[14-personal-center.jpg](./design-mockups/14-personal-center.jpg)** 与 **[15-exception-403.jpg](./design-mockups/15-exception-403.jpg)** 为标准（忽略其余早期批次设计稿 `01~08`、`10~12`、`16~17b` 中顶栏缺项、`⚙️/🔔` 顺序颠倒或缺失标签栏的历史偏差）。
> 3. **前景抽屉/弹窗专项基线**：`07`、`10`、`16`、`17a`、`17b` **仅用于参考前景抽屉或弹窗本体**，严格忽略其底层背景页（双白卡、按钮置右、残缺顶栏等均以方案 A 规范为准）。
> 4. **单图勘误提示**：
>    - `01`/`02`/`08`/`11`/`12`：筛选栏 `查询` 与双栏左侧新增按钮按规范使用 `secondary`，且筛选区与工具栏间保留 `1px` `border-divider` 分割线；
>    - `11`：`消息中心` 为一级菜单时面包屑应显示 `消息中心`（而非 `系统管理 / 消息中心`）；
>    - `12`：状态开关 `NSwitch` 默认跟随品牌主色（科技蓝 `#2563EB`），不硬编码绿色；
>    - `15`：底部预览条仅作演示说明，真实运行时 `500` 异常页走全屏 `BlankLayout`。

| # | 视图名称 | 关键规范摘要 | 视觉基线文件 | 参考边界提示 |
| :-: | :--- | :--- | :--- | :--- |
| 01 | CRUD 列表页（浅色） | 方案 A 一体单白卡 + 左上角 `+ 新增` + 带圆点胶囊状态 | [01-crud-light.jpg](./design-mockups/01-crud-light.jpg) | 壳层以 `14/15` 为准；补 `1px` 分割线与 `查询` 降级 `secondary` |
| 02 | CRUD 列表页（暗黑） | `#0B0F19` / `#111827` 深石板灰分层 + 半透明带圆点标签 | [02-crud-dark.jpg](./design-mockups/02-crud-dark.jpg) | 壳层以 `14/15` 为准；补 `1px` 分割线与 `查询` 降级 `secondary` |
| 03 | 综合工作台 Dashboard | 4 列 `<StatCard />` + 8:4 图表 + 7:5 待办/6宫格入口 | [03-dashboard-workbench.jpg](./design-mockups/03-dashboard-workbench.jpg) | 壳层以 `14/15` 为准；忽略生图局部错字 |
| 04 | 复杂表单 / 内容编辑页 | 8:4 分栏 + Tiptap/MD 切换 + `ProUpload` + 吸底保存栏 | [04-complex-form-editor.jpg](./design-mockups/04-complex-form-editor.jpg) | 壳层以 `14/15` 为准 |
| 05 | 登录页 | `BlankLayout` 左右分栏品牌型 + 演示角色快捷填入 | [05-login.jpg](./design-mockups/05-login.jpg) | 整体完全对齐规范 |
| 06 | 独立数据大屏 | `ScreenLayout` + `ScaleScreen` 现代深色商务分析风 | [06-big-screen.jpg](./design-mockups/06-big-screen.jpg) | 整体完全对齐规范（使用暗黑语义 Token 作用域） |
| 07 | 系统偏好设置抽屉 | 浮层覆盖 + 7 色块 + 4 种布局缩略图 + 动效 + 复制配置 | [07-settings-drawer.jpg](./design-mockups/07-settings-drawer.jpg) | **仅参考右侧抽屉本体**，忽略底层双白卡背景 |
| 08 | 科室管理 · 架构画布 | `[表格 \| 画布]` 切换 + 折叠 `+N` + 纵横切换 + PNG + MiniMap | [08-dept-org-canvas.jpg](./design-mockups/08-dept-org-canvas.jpg) | 壳层以 `14/15` 为准；`查询` 降级 `secondary` |
| 09a | 菜单管理 · 配置工作台 | 左拖拽菜单树 + 右路由表单(`IconPicker`) + 本页按钮权限 | [09a-menu-workspace.jpg](./design-mockups/09a-menu-workspace.jpg) | **App Shell 与双视图/主次按钮 100% 标准标杆** |
| 09b | 菜单管理 · 树形表格 | 全站路由与组件路径横向一览 + 行内按钮权限胶囊 | [09b-menu-tree-table.jpg](./design-mockups/09b-menu-tree-table.jpg) | **App Shell、方案 A 分割线与双视图 100% 标准标杆** |
| 10 | 角色权限配置抽屉 | 浮层覆盖 + 矩阵权限树(含每行三态`全选 \|`) + 数据权限 Tab | [10-role-permission-matrix.jpg](./design-mockups/10-role-permission-matrix.jpg) | **仅参考右侧抽屉本体**，忽略底层无顶栏背景 |
| 11 | 消息中心 + 小铃铛浮层 | 顶栏右上角浮层 + 侧边栏双 Tab(全部管理/我的消息) + 阅读进度 | [11-message-center-popover.jpg](./design-mockups/11-message-center-popover.jpg) | 壳层顺序以 `14/15` 为准；一级菜单面包屑不带 `系统管理/` |
| 12 | 字典管理 | 左字典类型(内置锁) + 右字典项实时 `<DictTag />` 预览 + 刷新缓存 | [12-dict-management.jpg](./design-mockups/12-dict-management.jpg) | 壳层以 `14/15` 为准；左侧新增用 `secondary`；开关随主题主色 |
| 13 | 全局搜索 `Ctrl+K` + 全屏 | L1 菜单拼音 + L2 快捷命令 + L3 业务数据 + 方式 A 双全屏 | [13-command-palette-fullscreen.jpg](./design-mockups/13-command-palette-fullscreen.jpg) | **App Shell 方式 A 双全屏与命令面板 100% 标准标杆** |
| 14 | 个人中心 | 左右 4:8 分栏 + `ProUpload` 头像 + 密码强度条 + 登录日志 | [14-personal-center.jpg](./design-mockups/14-personal-center.jpg) | **App Shell 壳层 100% 标准标杆** |
| 15 | 异常页（403/404/500） | 已登录铺满 content 区白卡 + 自适应 SVG + Trace ID 复制 | [15-exception-403.jpg](./design-mockups/15-exception-403.jpg) | **App Shell 壳层 100% 标准标杆**（真实 `500` 走 `BlankLayout`） |
| 16 | 高级导出配置弹窗 | 自定义文件名/格式/范围 + 勾选字段与拖拽列排序 | [16-export-modal.jpg](./design-mockups/16-export-modal.jpg) | **仅参考居中弹窗本体**，忽略底层双白卡与侧栏设置 |
| 17a | 批量导入 · Step 2 预览 | 3 步向导 + 异常单元格标红悬停提示 + 重复策略 | [17a-import-preview-modal.jpg](./design-mockups/17a-import-preview-modal.jpg) | **仅参考居中弹窗本体**，忽略底层双白卡与按钮置右 |
| 17b | 批量导入 · Step 3 进度 | 异步任务轮询实时进度条 + 成功/失败统计 + 下载失败明细 | [17b-import-progress-modal.jpg](./design-mockups/17b-import-progress-modal.jpg) | **仅参考居中弹窗本体**，忽略底层残缺布局 |
