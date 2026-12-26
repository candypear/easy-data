# Easy Data 全栈 RESTful API 接口契约

| 项目 | 内容 |
| :--- | :--- |
| **文档定位** | 前后端唯一接口协议契约（严格对齐现有 `frontend/src/api/`、`frontend/src/core/` 与 `backend/docs/controller-spec.md`、`result-spec.md`） |
| **文档版本** | v1.0 |
| **编写日期** | 2026-12-20 |
| **风格约束** | RESTful、小写英文复数名词、前缀 `/api/<资源名>`（无 `/v1`）；非 CRUD 端点允许单数 |

---

## 一、全局协议约定

### 1.1 统一响应体与 HTTP 状态码
- 除 **二进制流下载/导出** 与 **SSE 推送** 外，所有接口 HTTP 状态码统一返回 **`200`**，响应体固定三字段：
  ```json
  {
    "code": 200,
    "message": "操作成功",
    "data": {}
  }
  ```
- **禁止**在 `Result` JSON 中增加第 4 个字段；请求追踪 ID 统一通过 HTTP 响应头 **`X-Trace-Id`** 返回。
- 业务状态码枚举（`ResultCode`）：`200` 成功、`400` 参数校验失败、`401` 未登录或登录过期、`403` 无权限、`404` 资源不存在、`500` 业务失败或系统异常。
- **鉴权头**：`Authorization: Bearer <accessToken>`；当返回 HTTP `200` + 业务 `code === 401` 时，前端自动并发锁调用 `POST /api/auth/refresh` 刷新双 Token 并无感重放（Security Filter 层 `AuthenticationEntryPoint` / `AccessDeniedHandler` 亦须显式返回 HTTP `200` + `Result` JSON）。

### 1.2 分页约定
- **入参**（Query）：`current`（默认 `1`）、`size`（默认 `10`）。
- **出参**（`data`）：MyBatis-Plus `IPage<VO>`，核心字段 `{ records, total, current, size }`（前端忽略 `pages`、`orders` 等额外元数据字段）。

### 1.3 流式 / 上传例外
- 文件上传接口使用 `multipart/form-data`；
- 二进制文件流下载/导出接口成功时直接返回对应 MIME 流与 `Content-Disposition: attachment; filename*=UTF-8''...`（失败/越权/流建立前校验失败仍返回 HTTP `200` + `Result` JSON）；
- `SseEmitter` 进度推送（可选替代轮询）成功时返回 `text/event-stream`。

---

## 二、认证与个人会话（`/api/auth`）

| 方法 | 路径 | 说明 | 权限 / 备注 |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/auth/login` | 账号密码登录，签发 `accessToken` + `refreshToken`（记录 `sys_user_token` 与 `sys_login_log`） | 公开 |
| `POST` | `/api/auth/refresh` | 使用 `refreshToken` 轮换刷新双 Token（旧 Token 置 `revoked = 1`） | 公开 |
| `POST` | `/api/auth/logout` | 退出当前会话（吊销当前 `refreshToken` + 驱逐 Caffeine 缓存） | 已登录 |
| `GET` | `/api/auth/profile` | 获取当前登录用户信息、科室、角色、权限码列表 | 已登录 |
| `GET` | `/api/auth/menus` | 获取当前用户动态菜单树 | 已登录 |
| `PUT` | `/api/auth/password` | 自助修改密码（成功后 `token_version + 1` 强制重登） | 已登录 |
| `GET` | `/api/auth/login-logs` | 分页查看本人登录日志 | 已登录 |

---

## 三、系统管理与 RBAC（严格对齐现有前端 `src/api/` 与 `src/core/`）

### 3.1 用户管理（`/api/users`）

| 方法 | 路径 | 说明 | 权限码 |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/users` | 分页查询用户列表（支持 `deptId`、`keyword`、`status`；VO/DTO 姓名字段为 `name`，映射列 `real_name`） | `system:user:list` |
| `GET` | `/api/users/{id}` | 查询用户详情 | `system:user:list` |
| `POST` | `/api/users` | 新增用户 | `system:user:add` |
| `PUT` | `/api/users/{id}` | 编辑用户（停用时自动 `token_version + 1`） | `system:user:edit` |
| `PUT` | `/api/users/{id}/reset-password` | 管理员重置用户密码（同时 `token_version + 1`） | `system:user:edit` |
| `DELETE` | `/api/users/{id}` | 逻辑删除用户（禁止删除内置超管） | `system:user:delete` |
| `DELETE` | `/api/users/batch` | 批量逻辑删除用户（Body: `{ ids }`） | `system:user:delete` |
| `PUT` | `/api/users/{id}/roles` | 分配单个用户角色（Body: `{ roleIds }`） | `system:user:edit` |
| `POST` | `/api/users/batch-roles` | 批量分配角色（Body: `{ userIds, roleIds, mode: 'append'\|'replace' }`） | `system:user:edit` |
| `POST` | `/api/users/export` | 导出用户 Excel 二进制流 | `system:user:export` |
| `POST` | `/api/users/import` | 提交用户批量导入任务，返回 `{ taskId }` | `system:user:import` |
| `GET` | `/api/users/import/{taskId}` | 轮询导入任务进度 | `system:user:import` |
| `GET` | `/api/users/quick-search` | `Ctrl+K` 快捷检索用户（Query: `keyword`） | 已登录 |

### 3.2 角色与数据权限（`/api/roles`）

| 方法 | 路径 | 说明 | 权限码 |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/roles` | 分页查询角色 | `system:role:list` |
| `GET` | `/api/roles/{id}` | 查询角色详情 | `system:role:list` |
| `POST` | `/api/roles` | 新增角色 | `system:role:add` |
| `PUT` | `/api/roles/{id}` | 修改角色 | `system:role:edit` |
| `DELETE` | `/api/roles/{id}` | 删除角色（内置角色禁删） | `system:role:delete` |
| `DELETE` | `/api/roles/batch` | 批量删除角色 | `system:role:delete` |
| `PUT` | `/api/roles/{id}/permissions` | 保存菜单按钮权限 + 5 档数据范围 + 自定义科室（Body：`{ menuIds, permissionCodes, dataScope: 'all'\|'dept_and_sub'\|'dept'\|'self'\|'custom', customDeptIds }`） | `system:role:edit` |
| `GET` | `/api/roles/{id}/members` | 获取角色成员列表 | `system:role:list` |
| `POST` | `/api/roles/{id}/members` | 批量添加角色成员（Body: `{ userIds }`） | `system:role:edit` |
| `DELETE` | `/api/roles/{id}/members/{userId}` | 移出单个成员 | `system:role:edit` |

### 3.3 科室管理（`/api/depts`）

| 方法 | 路径 | 说明 | 权限码 |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/depts` | 获取全量科室树列表（供表格/画布/下拉；`parentId: null ↔ 0`、`sort ↔ sort_no`、VO 同时返回 `leaderId` + `leaderName`） | `system:dept:list` |
| `GET` | `/api/depts/quick-search` | `Ctrl+K` 快捷检索科室 | 已登录 |
| `POST` | `/api/depts` | 新增科室（联调阶段前端负责人输入升级为用户下拉传 `leaderId`） | `system:dept:add` |
| `PUT` | `/api/depts/{id}` | 编辑科室 / 调整上级与负责人 | `system:dept:edit` |
| `DELETE` | `/api/depts/{id}` | 删除科室（含子科室或用户时阻断） | `system:dept:delete` |

### 3.4 菜单与权限（`/api/menus`）

| 方法 | 路径 | 说明 | 权限码 |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/menus` | 获取完整菜单与按钮权限树（`type: 'catalog'\|'menu'\|'link'` ↔ `DIR/MENU/LINK`、`visible`/`keepAlive` `boolean ↔ 0/1`、`sort ↔ sort_no`，按钮以嵌套 `permissions[]` 传递） | `system:menu:list` |
| `POST` | `/api/menus` | 新增目录/菜单/按钮 | `system:menu:add` |
| `PUT` | `/api/menus/{id}` | 修改菜单/拖拽调序 | `system:menu:edit` |
| `DELETE` | `/api/menus/{id}` | 删除菜单（含子节点时阻断） | `system:menu:delete` |

### 3.5 数据字典（`/api/dicts`）

| 方法 | 路径 | 说明 | 权限码 |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/dicts/types` | 查询字典类型列表（Query: `keyword`；VO 字段 `isBuiltIn ↔ is_builtin`、`sort ↔ sort_no`） | `system:dict:list` |
| `POST` | `/api/dicts/types` | 新增字典类型 | `system:dict:add` |
| `PUT` | `/api/dicts/types/{id}` | 编辑字典类型（内置编码锁定） | `system:dict:edit` |
| `DELETE` | `/api/dicts/types/{id}` | 删除字典类型 | `system:dict:delete` |
| `GET` | `/api/dicts/items` | 查询某字典项明细（Query: `dictCode`, `keyword`, `status`） | `system:dict:list` |
| `GET` | `/api/dicts/items/by-code/{code}` | 按编码读取启用字典项（带 Caffeine 缓存，供 `<DictTag/>` / `<DictSelect/>`） | 已登录 |
| `POST` | `/api/dicts/items` | 新增字典项 | `system:dict:add` |
| `PUT` | `/api/dicts/items/{id}` | 编辑字典项 | `system:dict:edit` |
| `PUT` | `/api/dicts/items/reorder` | 拖拽排序字典项（Body: `{ ids }`） | `system:dict:edit` |
| `DELETE` | `/api/dicts/items/{id}` | 删除字典项 | `system:dict:delete` |
| `POST` | `/api/dicts/cache/refresh` | 刷新字典 Caffeine 缓存 | `system:dict:edit` |

### 3.6 消息通知中心（`/api/messages`）

| 方法 | 路径 | 说明 | 权限码 |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/messages` | 管理端分页查询全部消息（含已读进度/未读名单） | `system:message:list` |
| `POST` | `/api/messages` | 定向发布消息（全员/科室/角色/个人） | `system:message:add` |
| `POST` | `/api/messages/{id}/withdraw` | 撤回消息 | `system:message:edit` |
| `POST` | `/api/messages/{id}/republish` | 重新发布消息 | `system:message:edit` |
| `DELETE` | `/api/messages/{id}` | 删除消息 | `system:message:delete` |
| `GET` | `/api/messages/mine` | 顶栏小铃铛/我的消息列表（返回 `{ records }`） | 已登录 |
| `POST` | `/api/messages/{id}/read` | 标记单条已读 | 已登录 |
| `POST` | `/api/messages/read-all` | 全部标为已读 | 已登录 |
| `DELETE` | `/api/messages/clear-read` | 清空个人已读消息 | 已登录 |
| `GET` | `/api/messages/quick-search` | `Ctrl+K` 快捷检索消息 | 已登录 |

### 3.7 文件上传、工作台看板与审计日志

| 方法 | 路径 | 说明 | 权限码 |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/files/upload` | 通用表单上传（头像/证明附件，受控目录存储，禁静态直链访问；返回 `{ id, url, name, size }` 兼容 `api.config.ts`） | 已登录 |
| `GET` | `/api/files/{id}/download` | 鉴权下载附件（校验归属工单/审批人/导出人/管理员权限） | 已登录 |
| `GET` | `/api/dashboard/stats` | 工作台统计看板（Query: `range=today\|7d\|30d`） | 已登录 |
| `GET` | `/api/audit-logs` | 分页查询全局操作审计日志（支持 `module`/`action`/`operatorId`/`traceId`/时间区间） | `audit:log:list` |
| `GET` | `/api/audit-logs/logins` | 分页查询全站登录日志 | `audit:log:list` |
| `GET` | `/api/audit-logs/sql` | 分页查询 SQL 执行与只读拦截日志（含 `EXPLORE`/`TASK_PREVIEW`/`TASK_EXPORT`） | `audit:log:list` |
| `GET` | `/api/audit-logs/downloads` | 分页查询导出文件下载审计日志 | `audit:log:list` |
| `POST` | `/api/audit-logs/export` | 导出审计日志 Excel 流 | `audit:log:export` |

---

## 四、数据源与自定义 JDBC 驱动（`/api/jdbc-drivers`、`/api/datasources`）

### 4.1 自定义 JDBC 驱动管理（`/api/jdbc-drivers`）

| 方法 | 路径 | 说明 | 权限码 |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/jdbc-drivers` | 分页查询驱动仓库（支持 `dbType`/`keyword`/`status`） | `datasource:driver:list` |
| `GET` | `/api/jdbc-drivers/{id}` | 查询驱动详情（含 SHA-256 指纹与被引用数据源数） | `datasource:driver:list` |
| `POST` | `/api/jdbc-drivers` | 上传驱动 JAR 并注册（`multipart/form-data`，支持多伴生 JAR） | `datasource:driver:upload` |
| `PUT` | `/api/jdbc-drivers/{id}` | 更新驱动信息或上传新版本 JAR（触发引用池优雅重建） | `datasource:driver:edit` |
| `DELETE` | `/api/jdbc-drivers/{id}` | 删除驱动（若仍有数据源引用则阻断） | `datasource:driver:delete` |
| `GET` | `/api/jdbc-drivers/templates` | 获取 5 类数据库方言默认类名/URL 模板/端口（`CACHE`/`MYSQL`/`POSTGRESQL`/`ORACLE`/`SQLSERVER`） | `datasource:driver:list` |

### 4.2 数据源配置、授权与懒加载元数据（`/api/datasources`）

| 方法 | 路径 | 说明 | 权限码 |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/datasources` | 分页查询数据源列表（**密码字段永不返回**） | `datasource:source:list` |
| `GET` | `/api/datasources/available` | 获取当前用户可用的启用数据源下拉（Query: `scene=request\|workbench`） | 已登录 |
| `GET` | `/api/datasources/{id}` | 查询数据源详情（**密码字段永不回显**） | `datasource:source:list` |
| `POST` | `/api/datasources` | 新增数据源（密码 AES-256-GCM 加密落库） | `datasource:source:add` |
| `PUT` | `/api/datasources/{id}` | 编辑数据源（密码留空表示不修改；修改后优雅重建连接池） | `datasource:source:edit` |
| `DELETE` | `/api/datasources/{id}` | 删除数据源（关闭连接池） | `datasource:source:delete` |
| `POST` | `/api/datasources/{id}/test` | 实时测试连接（返回 `{ ok, latencyMs, dbVersion, message }`） | `datasource:source:test` |
| `POST` | `/api/datasources/test-draft` | 保存前用表单参数测试连接 | `datasource:source:test` |
| `GET` | `/api/datasources/{id}/grants` | 查询数据源授权配置（角色/科室/用户） | `datasource:source:grant` |
| `PUT` | `/api/datasources/{id}/grants` | 覆盖保存数据源授权（区分 `allowRequest` / `allowWorkbench`） | `datasource:source:grant` |
| `POST` | `/api/datasources/{id}/metadata/sync` | 按 `metaSyncMode`（`LAZY_INDEX`/`ON_DEMAND`/`FULL`）触发同步 | `datasource:source:sync` |
| `GET` | `/api/datasources/{id}/metadata/schemas` | 获取授权 Schema / 命名空间列表 | `workbench:sql:access` |
| `GET` | `/api/datasources/{id}/metadata/tables` | 分层拉取表清单（Query: `mode=pinned\|recent\|search`, `schema`, `keyword`, `limit=50`） | `workbench:sql:access` |
| `GET` | `/api/datasources/{id}/metadata/columns` | 单表或批量懒加载字段（Query: `tables=Schema.T1,Schema.T2`；未缓存时即时单表抓列回填 `ds_column_meta`） | `workbench:sql:access` |
| `POST` | `/api/datasources/{id}/metadata/pins` | 新增常用/星标表（Body: `{ schemaName, tableName, scope: 'PERSONAL'\|'GLOBAL' }`；`GLOBAL` 需管理员权限） | `workbench:sql:access` |
| `DELETE` | `/api/datasources/{id}/metadata/pins/{pinId}` | 取消常用/星标表 | `workbench:sql:access` |

---

## 五、SQL 工作台（`/api/sql-workbench`，无 SQL 收藏）

| 方法 | 路径 | 说明 | 权限码 |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/sql-workbench/execute` | 提交只读查询预览（Body: `{ queryId, datasourceId, sqlText, execMode: 'EXPLORE'\|'TASK_PREVIEW', taskId? }`；含 Caché 2016.2 `->` 可逆占位 + AST 白名单 + `setMaxRows(1000)` + 独立写 `sql_exec_log`） | `workbench:sql:execute` |
| `POST` | `/api/sql-workbench/execute-async` | 提交后台异步只读查询（入参同 `execute`，立即返回 `{ queryId, status: 'QUEUED', ... }`，JDBC 在独立后台线程池执行，不占用前台 HTTP 线程） | `workbench:sql:execute` |
| `GET` | `/api/sql-workbench/execute-async/{queryId}` | 轮询后台异步查询状态与结果（`QUEUED`/`RUNNING` 返回进度与已耗时，终态返回 `SUCCESS`/`FAILED`/`CANCELED`/`TIMEOUT` 完整 `SqlExecuteResultVO`；结果保留 15 分钟） | `workbench:sql:execute` |
| `POST` | `/api/sql-workbench/cancel` | 按 `queryId` 主动中止执行中 SQL（`Statement.cancel()`） | `workbench:sql:cancel` |
| `GET` | `/api/sql-workbench/history` | 查询我的/当前工单 SQL 执行历史（Query: `taskId?`, `datasourceId?`, `current`, `size`） | `workbench:sql:access` |
| `GET` | `/api/sql-workbench/drafts` | 获取工作台多 Tab 草稿（Query: `taskId?`） | `workbench:sql:access` |
| `POST` | `/api/sql-workbench/drafts` | 新增或更新 Tab 草稿 | `workbench:sql:access` |
| `DELETE` | `/api/sql-workbench/drafts/{id}` | 关闭/删除 Tab 草稿 | `workbench:sql:access` |
| `POST` | `/api/sql-workbench/lock-for-pipeline` | 将验证成功的 SQL 锁定为某 `EXPORT` 任务的待加工快照（`EXPLORE` 模式禁止调用） | `export:task:execute` |

---

## 六、自研节点树审批流引擎（`/api/workflows`）

> 严格遵循：不做跨流程自动匹配，由发起人在有权限的已发布流程中自行选择；支持 `INITIATOR_SELECT`、退回任意已通过节点、自由编排 `EXPORT` 节点。

### 6.1 流程定义与 4 步设计器

| 方法 | 路径 | 说明 | 权限码 |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/workflows/definitions` | 管理端分页查询流程定义列表 | `workflow:def:list` |
| `GET` | `/api/workflows/definitions/available` | **发起端**：获取当前用户有权限发起的已发布流程分组卡片列表 | 已登录 |
| `GET` | `/api/workflows/definitions/{id}` | 获取流程定义详情及最新草稿/发布版本 4 步 JSON | `workflow:def:list` |
| `POST` | `/api/workflows/definitions` | 新建流程定义（同时初始化 `v1` 草稿） | `workflow:def:add` |
| `PUT` | `/api/workflows/definitions/{id}/draft` | 保存 4 步草稿（`baseConfig` / `formJson` / `flowJson` / `advancedConfig`，允许草稿暂不完整） | `workflow:def:edit` |
| `POST` | `/api/workflows/definitions/{id}/validate` | 执行发布前静态合法性校验（返回 `{ valid, errors: [{ nodeId, message }] }`） | `workflow:def:edit` |
| `POST` | `/api/workflows/definitions/{id}/publish` | 校验通过后发布新版本快照（不改变在途工单版本） | `workflow:def:publish` |
| `POST` | `/api/workflows/definitions/{id}/copy` | 复制流程快速创建新定义 | `workflow:def:add` |
| `PUT` | `/api/workflows/definitions/{id}/status` | 启用 / 停用流程 | `workflow:def:edit` |
| `DELETE` | `/api/workflows/definitions/{id}` | 逻辑删除流程定义 | `workflow:def:delete` |
| `GET` | `/api/workflows/definitions/{id}/versions` | 查看历史发布版本列表 | `workflow:def:list` |

### 6.2 提单预览与运行时审批操作

| 方法 | 路径 | 说明 | 权限码 |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/workflows/preview-nodes` | 传入 `definitionId` + 当前表单草稿，演算命中路径并标记 `INITIATOR_SELECT` 节点及候选人列表 | 已登录 |
| `GET` | `/api/workflows/tasks/todo` | 「待我审批」分页列表 | `workflow:task:approve` |
| `GET` | `/api/workflows/tasks/done` | 「我已审批」分页列表 | `workflow:task:approve` |
| `GET` | `/api/workflows/tasks/cc` | 「抄送我的」分页列表 | 已登录 |
| `POST` | `/api/workflows/tasks/cc/{ccId}/read` | 标记抄送已读 | 已登录 |
| `POST` | `/api/workflows/tasks/{taskId}/approve` | 同意审批（并发乐观锁校验） | `workflow:task:approve` |
| `POST` | `/api/workflows/tasks/{taskId}/reject` | 驳回（意见必填，工单置 `REJECTED`） | `workflow:task:approve` |
| `GET` | `/api/workflows/tasks/{taskId}/return-targets` | 查询可退回目标列表（固定含 `START` + 当前有效路径已通过历史节点） | `workflow:task:return` |
| `POST` | `/api/workflows/tasks/{taskId}/return` | 退回至 `START` 或指定历史已通过节点（Body: `{ targetNodeId, comment }`；保留原轮次日志，`round_no + 1`） | `workflow:task:return` |
| `POST` | `/api/workflows/tasks/{taskId}/transfer` | 转交当前审批任务（Body: `{ targetUserId, comment }`） | `workflow:task:transfer` |
| `POST` | `/api/workflows/tasks/{taskId}/add-sign` | 加签（P1 预留，支持前/后加签） | `workflow:task:addsign` |
| `GET` | `/api/workflows/instances/{instanceId}/timeline` | 查询实例完整审批/导出轮次时间线（供申请详情、审批抽屉、归档记录复用） | 已登录（含数据权限校验） |

---

## 七、数据查询申请工单（`/api/data-requests`）

| 方法 | 路径 | 说明 | 权限码 |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/data-requests` | 分页查询工单列表（受 5 档行级数据权限隔离；Query 支持 `statusTab`、`keyword`、`deptId`、`purposeType`） | `request:apply:list` |
| `GET` | `/api/data-requests/{id}` | 查询工单详情（含附件、流程进度、已释放导出文件列表） | `request:apply:view` |
| `POST` | `/api/data-requests` | 创建草稿或直接提交（Body 含 `definitionId`、`selectedAssignees`、`submit: true\|false`） | `request:apply:add` |
| `PUT` | `/api/data-requests/{id}` | 修改草稿 / 被退回 / 被驳回工单 | `request:apply:edit` |
| `POST` | `/api/data-requests/{id}/submit` | 提交草稿或重提已退回/驳回工单（校验发起范围与 `INITIATOR_SELECT` 候选范围） | `request:apply:submit` |
| `POST` | `/api/data-requests/{id}/withdraw` | 撤回申请（默认首位审批人处理前允许） | `request:apply:withdraw` |
| `POST` | `/api/data-requests/{id}/urge` | 催办当前待办节点（受高级设置频率限制） | `request:apply:view` |
| `POST` | `/api/data-requests/{id}/copy` | 复制历史工单生成新草稿 | `request:apply:add` |
| `DELETE` | `/api/data-requests/{id}` | 删除草稿工单 | `request:apply:delete` |

---

## 八、导出任务池、二次加工 Pipeline 与归档中心

### 8.1 导出任务池（`/api/export-tasks`）

| 方法 | 路径 | 说明 | 权限码 |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/export-tasks` | 分页查询待认领/我处理中/已完成的 `EXPORT` 任务 | `export:task:list` |
| `POST` | `/api/export-tasks/{taskId}/claim` | 乐观锁抢占认领任务（`assignee_id = currentUser`） | `export:task:claim` |
| `POST` | `/api/export-tasks/{taskId}/release` | 释放已认领任务回任务池 | `export:task:release` |
| `POST` | `/api/export-tasks/{taskId}/transfer` | 转派导出任务给其他导出人 | `export:task:transfer` |
| `POST` | `/api/export-tasks/{taskId}/complete` | 完成交付并推进流程（根据 `releaseTiming` 决定释放下载或进入后续复核节点） | `export:task:deliver` |
| `POST` | `/api/export-tasks/{taskId}/return` | 导出人退回给发起人或上游审批节点（当 `allowReturn = true`） | `workflow:task:return` |

### 8.2 二次加工 Pipeline（`/api/pipelines`，无加工模板接口）

| 方法 | 路径 | 说明 | 权限码 |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/pipelines/preview` | 基于锁定 SQL 快照与 `steps[]`（7 大 P0 算子）跑后端 DuckDB 预览（≤ 1,000 行），返回列血缘 `originColumn`、行数据、失效列校验、顺序风险与敏感探测告警 | `export:task:execute` |
| `POST` | `/api/pipelines/export-jobs` | 提交全量异步导出任务（Body: `{ taskId, fileFormat, steps[], confirmExempt, exemptReason }`；若敏感探测命中未脱敏列且未填 ≥ 10 字豁免理由则拒绝并返回告警明细） | `export:task:deliver` |
| `GET` | `/api/pipelines/export-jobs/{exportRecordId}` | 轮询异步 DuckDB 导出进度（`QUEUED`/`RUNNING`/`SUCCESS`/`FAILED`、`progressPct`、`stageMsg`） | `export:task:list` |
| `GET` | `/api/pipelines/export-jobs/{exportRecordId}/stream` | 可选 `SseEmitter` 实时进度推送（替代轮询） | `export:task:list` |
| `GET` | `/api/pipelines/mask-presets` | 获取系统内置脱敏预设清单（姓名/身份证/手机号/住院号/病历号/就诊卡/地址/银行卡/邮箱/加盐哈希/置空） | `export:task:execute` |

### 8.3 归档查询记录（`/api/archives`）

> 路径参数 `{id}` 统一为 **`data_export_record.id`**（同一工单可含多个 `EXPORT` 节点，归档某条导出记录时联动检查同工单是否全部导出完成并更新 `data_request.status = 'ARCHIVED'`）。

| 方法 | 路径 | 说明 | 权限码 |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/archives` | 归档查询中心分页列表（受数据权限隔离；支持按 SQL 关键词/表名、科室、数据源、敏感豁免标记、文件状态筛选） | `archive:record:list` |
| `GET` | `/api/archives/{id}` | 归档详情（含审批轨迹、原始 SQL、Pipeline 步骤快照、敏感豁免审计记录、文件有效期/下载次数） | `archive:record:view` |
| `GET` | `/api/archives/{id}/preview` | 读取前 100 行脱敏快照（若为 `isSensitivePlain = 1` 且无 `archive:record:view_sensitive` 权限则默认二次遮蔽） | `archive:record:preview` |
| `POST` | `/api/archives/{id}/preview-sensitive` | 专项审计角色填写查看理由后临时查看明文快照（全量记审计日志） | `archive:record:view_sensitive` |
| `GET` | `/api/archives/{id}/download` | 鉴权流式下载导出文件（校验归属权限、`RELEASED` 状态、未过期、未超下载上限；写 `data_download_log`） | `archive:record:download` |
| `POST` | `/api/archives/{id}/archive` | 手动触发工单归档 | `export:task:archive` |
