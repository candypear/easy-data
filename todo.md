# 项目待办清单 (TODO)

> **规则提示**：严格执行 **WIP = 1**，同一时间仅允许 1 个任务处于「进行中」。任务格式与状态流转遵循 `docs/todo规范.md`。

## 🚀 进行中 (In Progress) [WIP: 1]

（暂无进行中任务，请从下方「待办」领取 1 项开始）

---

## 📋 待办 (To Do)

- [ ] **实现归档查询中心与安全审计接口**
  - **完成人**：@wzq
  - **完成时间**：2027-01-18
  - **验收条件**：完成 `/api/archives`（列表含 SQL 关键词检索、详情、前 100 行预览、敏感明文审计查看、受控有效期/次数下载与 `data_download_log`、手动归档）、过期物理文件定时清理任务（保留 SQL 与脱敏快照）及 `/api/audit-logs` 全维度查询导出接口。

- [ ] **完成前端新业务页面与 CodeMirror 6 集成**
  - **完成人**：@wzq
  - **完成时间**：2027-01-25
  - **验收条件**：按锁文件精确版本安装 CodeMirror 6 与 `sql-formatter`（独立懒加载 chunk，不污染 `chunk-md-editor`）；开发提数申请、审批待办、钉钉 1:1 四步流程设计器、数据源与 JDBC 驱动管理、SQL 工作台（`★ 常用/最近/搜索` 懒加载树 + 保护 `->` 格式化）、二次加工 Pipeline（7 大算子 + 敏感警告豁免弹窗，无加工模板）、归档查询中心、审计日志与工作台看板；全部页面通过 `pnpm typecheck`、`pnpm lint`、`pnpm build` 且闭环联调通过。

---

## ✅ 已完成 (Done)

- [x] **实现嵌入式 DuckDB 二次加工与导出**
  - **完成人**：@wzq
  - **完成时间**：2026-12-20
  - **验收条件**：按 `docs/data-pipeline.md` 接入 `duckdb_jdbc:2.0.1.0` 单任务隔离临时库（内存上限 + Spill 溢出 + `finally` 强制清理 + 并发信号量限流）；实现 7 大 P0 算子（`FILTER`/`DEDUP`/`GROUP_AGG`/`SORT`/`MASK`〔含加盐 HMAC 后处理〕/`SELECT_REORDER`/`RENAME`）、预览与全量同源编译、敏感列血缘探测与豁免留痕、`SXSSFWorkbook` 流式 `.xlsx`（长编号强制文本）与 UTF-8 BOM `.csv`（防公式注入）导出，同步产出前 100 行快照与 SHA-256。

- [x] **实现提数工单与导出任务池接口**
  - **完成人**：@wzq
  - **完成时间**：2026-12-20
  - **验收条件**：完成 `/api/data-requests`（草稿/提交/修改/重提/撤回/催办/复制/删除与 5 档数据权限隔离）及 `/api/export-tasks`（列表/认领/释放/转派/完成/退回）；验证发起人仅可见有权限的流程卡片、提交时强校验 `INITIATOR_SELECT` 候选范围，导出后接安全复核时文件保持 `PENDING_REVIEW` 不可被申请人提前下载。

- [x] **开发自研节点树审批流引擎后端**
  - **完成人**：@wzq
  - **完成时间**：2026-12-20
  - **验收条件**：按 `docs/workflow-engine.md` 实现流程定义 4 步草稿保存、静态合法性校验、不可变版本快照发布、发起人自选 `preview-nodes`（显式传 `definitionId`，无自动匹配）、`findNextNode` 推进、会签/或签/依次、转交/撤回/驳回、**退回任意历史已通过节点**（`round_no + 1`、`REPLAY_PATH`/`RETURN_TO_CURRENT`）以及自由编排 `EXPORT` 节点（含 `ON_NODE_COMPLETE`/`ON_FLOW_END` 与乐观锁抢占认领）；通过核心流转单测。

- [x] **实现 SQL 只读安全网关与工作台接口**
  - **完成人**：@wzq
  - **完成时间**：2026-12-20
  - **验收条件**：完成词法去注释、禁多语句、Caché 2016.2 `->` 与 `%ID` 可逆占位预处理、`JSqlParser 5.4` AST 单条 `SELECT/WITH` 白名单（默认 Fail-Closed）、危险函数黑名单、`setMaxRows(1000)`、超时 watchdog 取消及独立写 `sql_exec_log`；完成 `/api/sql-workbench/execute|cancel|history|drafts|lock-for-pipeline`，确认 `EXPLORE` 模式禁止触发导出锁定。

- [x] **实现分层懒加载元数据同步与检索**
  - **完成人**：@wzq
  - **完成时间**：2026-12-20
  - **验收条件**：落地 `MetadataFetcher` SPI（含 Caché 2016.2 `%Dictionary.*` 注释回退）、`LAZY_INDEX`/`ON_DEMAND`/`FULL` 三档同步模式及 `/metadata/schemas|tables|columns|pins|sync` 接口；大库场景下首屏仅拉常用/最近表，远程搜表返回 Top 50，展开单表才懒抓列并回填 `ds_column_meta` 缓存。

- [x] **实现自定义 JDBC 驱动与数据源管理**
  - **完成人**：@wzq
  - **完成时间**：2026-12-20
  - **验收条件**：完成 `/api/jdbc-drivers`（JAR 上传校验、SHA-256 指纹、隔离 `URLClassLoader` + `DriverShim`）与 `/api/datasources`（AES-256-GCM 密码加密且永不回显、连接测试、保守 `HikariDataSource` 池、授权配置）；成功上传并连通至少 MySQL/PG 与 **InterSystems Caché 2016.2 (`cache-2016.2.3.903.10.20040`)**，且 `connectionTestQuery = SELECT 1` 正常。

- [x] **完成 RBAC 与组织字典消息管理接口**
  - **完成人**：@wzq
  - **完成时间**：2026-12-20
  - **验收条件**：完成 `/api/users`、`/api/roles`（含 5 档 `data_scope` 与自定义科室）、`/api/depts`、`/api/menus`、`/api/dicts`（含 Caffeine 缓存刷新）、`/api/messages`（含 `/mine` 与已读操作）及通用受控文件上传/鉴权下载 `/api/files`；前端关闭对应 `mockModules` 完成真实接口联调。

- [x] **实现 JWT 双 Token 认证与会话吊销**
  - **完成人**：@wzq
  - **完成时间**：2026-12-20
  - **验收条件**：完成 `/api/auth/login|refresh|logout|profile|menus|password|login-logs`，基于 `sys_user_token`（SHA-256 存哈希）+ `sys_user.token_version` + Caffeine 实现刷新轮换与改密/禁用/强退即时失效；Security Filter 层未登录/越权均返回 HTTP `200` + `Result` JSON；单测覆盖过期刷新与吊销拦截。

- [x] **导入 MySQL 主库 DDL 与种子数据**
  - **完成人**：@wzq
  - **完成时间**：2026-12-20
  - **验收条件**：将 `docs/数据库表结构.md` 的 33 张表 DDL 与初始化种子数据（根科室、内置角色、超管账号、菜单权限树、内置字典）落盘为可执行 SQL 脚本；在 MySQL 8 本地实例完整执行零报错，验证字符集 `utf8mb4` 与全部索引就绪。

- [x] **初始化后端工程与基础协议骨架**
  - **完成人**：@wzq
  - **完成时间**：2026-12-20
  - **验收条件**：按 `docs/技术栈.md` 创建 `backend/pom.xml`（Spring Boot `3.5.16` + Java 21 + MyBatis-Plus `3.5.19` + `mybatis-plus-jsqlparser:3.5.19`，无 Lombok、无 Redis）；落地 `BaseEntity`、`Result`、`ResultCode`、`BusinessException`、`GlobalExceptionHandler`、`X-Trace-Id` 响应头过滤器与 MyBatis-Plus 分页/乐观锁/自动填充配置；`mvn dependency:tree` 无版本冲突且 `mvn compile` 通过。

- [x] **完成需求与核心引擎规范及高保真原型**
  - **完成人**：@wzq
  - **完成时间**：2026-12-20
  - **验收条件**：产出 `docs/prd.md`、`docs/workflow-engine.md`、`docs/sql-workbench.md`、`docs/data-pipeline.md`、`docs/技术栈.md`、`docs/数据库表结构.md`（33 张表 DDL）、`docs/api接口.md`（RESTful）；完成 SQL 工作台、二次加工 Pipeline 与钉钉 1:1 审批流 4 步交互原型并同步全部评审决策。

- [x] **统一并修复全栈规范文档冲突与悬空引用**
  - **完成人**：@wzq
  - **完成时间**：2026-12-19
  - **验收条件**：修复 `docs/`、`backend/docs/`、`frontend/AGENTS.md` 与 `frontend/docs/` 间的体例冲突、`Trace ID` 传递约定（响应头 `X-Trace-Id`，保持 `Result` 三字段）、HTTP 200 边界、非 CRUD 单复数例外、XML 模板 `deleted = 0` 与悬空路径；根目录按规范重建 `AGENTS.md` 与 `todo.md`。

- [x] **初始化 Easy Data 全栈工作区与前端模板**
  - **完成人**：@wzq
  - **完成时间**：2026-12-19
  - **验收条件**：基于 `D:\AI\admin-template` 按模式 A 初始化 `frontend/`（保留全部示例模块、i18n、多标签与 Mock），更新站点名称为 `Easy Data`、主题色保持 `blue`、代理指向 `http://localhost:8080`；依赖安装与 `pnpm typecheck`、`pnpm lint`、`pnpm build` 全部通过并完成 Git 初始化提交。
