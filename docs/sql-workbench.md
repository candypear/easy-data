# Easy Data SQL 工作台与多源 JDBC 适配 · 设计规范

| 项目 | 内容 |
| :--- | :--- |
| **文档定位** | SQL 工作台（前后端）、自定义 JDBC JAR 隔离加载、只读安全网关及 InterSystems Caché 2016.2 适配的唯一依据 |
| **文档版本** | v1.0 |
| **编写日期** | 2026-12-19 |
| **关联文档** | `docs/prd.md`、`docs/workflow-engine.md`、`backend/docs/*.md`、`frontend/docs/FRONTEND_SPEC.md` |

---

## 1. 已确认的核心决策

1. **前端编辑器选型**：采用 **CodeMirror 6**（`@codemirror/view`、`@codemirror/state`、`@codemirror/lang-sql`、`@codemirror/autocomplete` + `sql-formatter`），走动态导入懒加载独立分包，零首屏负担，且与仓库既有 `md-editor-v3` 同属 `@codemirror` 生态。
2. **允许无工单自由探查**：具备 `workbench:sql:access` 权限的导出人可在**不绑定工单**的情况下进入 SQL 工作台执行只读探查查询；但为保证医院数据合规闭环，**自由探查模式严格仅限在线预览（≤ 1,000 行）并写全量审计日志，不允许绕过审批直接全量导出文件**（全量导出必须关联已认领的 `EXPORT` 任务）。
3. **InterSystems Caché 现场版本与语法**：目标现场为 **`cache-2016.2.3.903.10.20040`（Caché 2016.2）**，院内 SQL 广泛使用**隐式外键箭头语法（`->`）**（如 `ADM_PAPMI_DR->PAPMI_No`）以及 `%ID` / `SQLUser.` 等 Caché 特征语法。

---

## 2. 总体架构与数据链路

```text
浏览器（CodeMirror 6 + 元数据树 + 多 Tab 草稿 + 结果预览）
   │  queryId / datasourceId / sql / execMode (EXPLORE | TASK_PREVIEW) / taskId?
   ▼
鉴权与数据源授权校验（校验用户对 datasourceId 的访问权限；若 TASK_PREVIEW 校验 taskId 归属）
   ▼
SQL 只读安全网关（去注释 → 禁多语句 → Caché 特征可逆占位 → JSqlParser AST 白名单 → 危险函数拦截）
   │  注册活跃 Statement 到 ConcurrentHashMap<queryId, Statement>
   ▼
隔离驱动与连接池层（HikariDataSource × datasourceId + 独立 URLClassLoader + DriverShim）
   │  setMaxRows(1000) + setQueryTimeout(60s) + 异步超时 watchdog 兜底
   ▼
目标业务库（InterSystems Caché 2016.2 / MySQL / PostgreSQL / Oracle / SQL Server）
   │  数据类型安全转换（流字段截断 / Caché 日期格式化）
   ▼
返回在线预览 JSON + 写入 sql_exec_log（成功/失败/拦截/取消全量留痕）
```

---

## 3. 前端工作台设计（CodeMirror 6）

### 3.1 布局与按需分包
- 全宽三栏 IDE 布局（严格遵循 `UI_DESIGN_SYSTEM.md` Semantic Token 与暗黑/浅色/7 款品牌色自动联动）：
  - **顶部工具栏**：执行模式标签（`自由探查` / `关联工单：DR...`，点击可打开需求抽屉）、数据源下拉（仅显示已授权启用源）、`运行 (Ctrl+Enter)` / `运行选中` / `停止` / `格式化 (Ctrl+Shift+F)` / `保存草稿 (Ctrl+S)` / `下一步：二次加工`（仅关联 `EXPORT` 任务时可点击）。
  - **左侧元数据浏览器**（可折叠/调宽，**严禁首屏全量拉取表+字段**）：
    - 顶部 3 个轻量视图 Tab：**`★ 常用`**（默认激活，展示个人星标收藏表 + 管理员推荐高频表，约 10～30 张）、**`最近`**（自动提取最近使用的 20 张表）、**`搜索`**（默认不拉全量，输入 ≥ 2 字符防抖 `300ms` 调后端远程搜表名/注释，返回 Top 50）；
    - Schema / 命名空间切换 + 星标收藏按钮（一键加入/移出个人常用表）；
    - **字段按需懒加载**：展开某张表时才单表拉取字段列表并标记缓存状态（`PK`、Caché `->` 引用、`comment`）；
    - 右键/悬停快捷动作：插入表名、插入 `SELECT` 全列、查看字段详情、快速采样 50 行预览（仍走只读限制与审计）。
  - **中部多 Tab 编辑器**：CodeMirror 6 动态懒加载组件，支持草稿自动防抖保存、选中文本局部执行、行号/括号匹配/语法高亮。
  - **底部结果与日志区**（可拖拽调高）：`查询结果`（虚拟滚动/分页，显示总耗时、行数、字段类型、一键复制单元格）、`执行日志/拦截原因`、`执行历史`。
- **Vite 分包注意事项**：将 SQL 编辑器独立封入 `src/core/extensions/sql-editor/`（异步壳组件 `defineAsyncComponent` 懒加载），并在 `frontend/vite.config.ts` 中调整 `manualChunks`，避免 `@codemirror` 逻辑误打进 `chunk-md-editor` 造成打开 SQL 工作台却拉取完整 Markdown 编辑器的冗余体积。

### 3.2 四层智能代码提示（Autocomplete · 分层懒加载零噪音）
进工作台**绝不提前下载全库表字段**，改用分层索引 + 内存 LRU 缓存（配合 `AbortController` 取消过期请求）：
1. **`FROM / JOIN` 后**：优先提示 **`★ 常用表 + 最近使用表`**（避免上万张无关表淹没视口）；输入 ≥ 2 个字符时再异步调用后端搜表接口补齐匹配表 **Top 30**（支持英文名、中文注释与 `pinyin-pro` 首字母匹配）。
2. **`SELECT / WHERE / ON / GROUP BY / ORDER BY`**：轻量解析当前 SQL 中的 `FROM [Schema.]Table [AS] alias` 与 `JOIN ... alias`，仅对这几张**实际被引用的表**静默批量懒加载字段并写入内存缓存；输入 `alias.` 时**精准弹出该表字段列表**（含类型、主键标记、中文注释）。
3. **Schema 前缀补全**：输入 `SQLUser.`、`dbo.` 等时触发常用表 + 远程搜表补齐。
4. **方言关键词与函数**：按数据源方言动态注入提示词——如 Caché 额外补充 `TOP`、`%ID`、`%EXACT`、`%SQLUPPER`、`%EXTERNAL`、`%INTERNAL`、`%STARTSWITH`、`DATEDIFF`、`DATEADD`、`LIST`、`NVL` 等。
   - *(P1 增强)* 基于 Caché `%Dictionary.CompiledProperty` 解析外键引用类，支持输入 `ADM_PAPMI_DR->` 时自动提示关联表字段。

### 3.3 `sql-formatter` 格式化防坑（关键）
通用 SQL 格式化器（如 `sql-formatter`）默认会把 Caché 箭头语法 `->` 拆成 `- >`，直接导致 SQL 执行报错！
- **前端格式化前必须做保护**：格式化前用占位符替换字符串字面量与合法 `->`（及必要时的 `%ID`），调用 `sql-formatter` 完成后再还原为 `->`。

---

## 4. 自定义 JDBC JAR 隔离加载与连接池治理

### 4.1 驱动隔离加载（禁止污染共享 ClassPath）
上传的自定义驱动 JAR（如 `cache-jdbc-2016.2.3.903.10.20040.jar` / `CacheDB.jar`、`mysql-connector-j.jar` 等）**严禁**放入应用全局 ClassPath，也**严禁**直接依赖 `DriverManager.registerDriver(...)`（`DriverManager` 会拒绝跨 ClassLoader 加载的驱动）。

标准实现机制：
1. **上传校验**：仅管理员可上传；校验 `.jar` 后缀、大小上限（默认 ≤ 50MB）、ZIP 魔数、记录文件 SHA-256 指纹与上传人；支持驱动组上传多个伴生依赖 JAR。
2. **隔离类加载器**：按 `(driverId, driverVersion)` 缓存独立的子优先 `URLClassLoader`；通过反射加载 `driverClassName` 并校验其实现 `java.sql.Driver`；
3. **`DriverShim` / 直连工厂**：使用自定义 `DataSource` 包装直接调用 `driver.connect(url, properties)`，完全绕开 `DriverManager` 类加载检查，支持同 JVM 并存多个驱动版本；
4. **生命周期回收**：编辑驱动、切换数据源绑定驱动、修改密码或停用数据源时，优雅调用旧 `HikariDataSource.close()`，清理旧 `URLClassLoader` 引用以防 Metaspace 泄漏。

### 4.2 连接池保护医院核心库
- 按 `datasourceId` 独立维护 `HikariDataSource`；
- 面向院内生产备库/HIS 库的默认保守参数：`maximumPoolSize = 3~5`、`minimumIdle = 1`、`connectionTimeout = 10s`、`idleTimeout = 180s`、`maxLifetime = 1800s`（避免长期空占 Caché / Oracle 许可连接数）；
- 数据源密码使用 **AES-256-GCM** 加密存储（密钥由环境变量注入），编辑接口不回显密码，留空表示不修改。

### 4.3 `MetadataFetcher` SPI 元数据同步与懒加载策略
针对医院 HIS / Caché 库动辄数千至上万张表的场景，避免全量扫列拖垮业务库，提供 **3 档同步模式（`meta_sync_mode`）+ Schema/表前缀过滤（`meta_filter_json`）**：
- **`LAZY_INDEX`（默认推荐，尤适 Caché 2016.2 大库）**：同步仅抓取过滤范围内的 **表名 + 表注释索引**（不扫全量列，耗时秒级）；当某张表首次被展开或在 SQL 中被引用时，后端实时单表抓取其列信息并回填 `ds_column_meta`（置 `cols_synced = 1`），后续全员命中缓存。
- **`ON_DEMAND`（零全扫纯实时）**：无需提前同步；搜索框输入关键词时直查源库系统表返回 **Top 50** 匹配表，选中/展开后再单表抓列并落入缓存。
- **`FULL`（全量同步表 + 列）**：仅建议用于表数量 < 300 张的小型库或数仓。
- **策略实现**：通用兜底 JDBC `DatabaseMetaData`；MySQL / PostgreSQL / Oracle / SQL Server 优先查系统表（`INFORMATION_SCHEMA` / `pg_catalog` / `ALL_TAB_COLUMNS` + `ALL_COL_COMMENTS` / `sys.columns` + `sys.extended_properties`）；Caché 2016.2 走专属回退（见第 5 节）。

---

## 5. InterSystems Caché 2016.2（`cache-2016.2.3.903.10.20040`）专项适配

| 适配点 | 现场常见问题 | 平台解决方案 |
| :--- | :--- | :--- |
| **JDBC URL 与命名空间** | 必须带 Namespace（如 `DHC-APP`、`USER`），无独立 database 概念 | URL 模板：`jdbc:Cache://{host}:{port}/{namespace}`（默认端口 `1972`）；表单单独提供「命名空间」输入框 |
| **连接活性检测** | 2016.2 年代 JDBC 驱动调用 `Connection.isValid()` 可能报错或性能异常 | HikariCP 针对 `CACHE` 方言强制配置 `connectionTestQuery = "SELECT 1"` |
| **元数据与注释抓取** | `DatabaseMetaData` 慢且经常缺失类/属性中文注释 | 专属适配器：先查 `INFORMATION_SCHEMA.TABLES` / `INFORMATION_SCHEMA.COLUMNS`，再按需联查 `%Dictionary.ClassDefinition` 与 `%Dictionary.PropertyDefinition` 补充 `Description`；兼容多 Schema（如 `SQLUser`、`DHC_PA` 等） |
| **预览行数截断** | 不支持 `LIMIT`；强行正则插 `TOP N` 易破坏 `DISTINCT`、`UNION`、子查询与箭头语法 | 统一使用 JDBC **`Statement.setMaxRows(maxPreviewRows)`**（零 SQL 改写风险）；不强行改写用户 SQL |
| **箭头语法（`->`）** | 院内高频出现 `ADM_PAPMI_DR->PAPMI_No` 及多级链式 `a->b->c`，标准 `JSqlParser` 直接解析失败 | 见第 6.2 节「Caché 语法可逆占位预处理」 |
| **超时取消兜底** | 旧版驱动 `Statement.setQueryTimeout()` 在部分场景不及时生效 | 除设置 `setQueryTimeout` 外，配合后端超时 watchdog 线程在超阈值后主动调用 `statement.cancel()` |
| **特殊数据类型** | `%Date` / `%Time` / `%TimeStamp`、`%GlobalCharacterStream` / `CLOB`（大段病历文本） | 统一序列化为 ISO 日期时间字符串；长文本/CLOB 在线预览自动截断（如前 2,000 字符并标示“已截断”），导出文件按实际需求完整输出或提示 |
| **字符集** | 部分老库默认编码导致中文乱码 | 连接附加参数支持透传驱动属性（如字符集/超时参数），并在「连接测试」阶段校验样本中文读写 |

---

## 6. 严格只读安全网关（纵深 4 道防线）

### 6.1 校验流程
1. **词法清洗与禁多语句**：
   - 使用状态机（非粗暴正则）剥离 `--` 单行注释、`/* */` 多行注释，跳过单引号字符串字面量（正确处理 `''` 转义）与双引号标识符；
   - 拦截 MySQL 可执行条件注释 `/*!...*/`；
   - 允许 SQL 末尾单个可选分号 `;`，若语句中间出现 `;`（多语句）直接拒绝。
2. **Caché 2016.2 方言可逆占位预处理（仅当数据源方言为 `CACHE` 时启用）**：
   - 仅对**清洗后非字符串区域**中严格匹配合法标识符结构的片段进行可逆占位并存入映射表：
     - 链式箭头引用：`[A-Za-z_][A-Za-z0-9_]*(\.[A-Za-z_][A-Za-z0-9_]*)*(\s*->\s*[A-Za-z_][A-Za-z0-9_]*)+` → `__ed_arrow_N__`
     - Caché 系统列/函数百分号前缀：`%(ID|EXACT|SQLUPPER|INTERNAL|EXTERNAL|STARTSWITH|ALPHAUP|STRING)\b`（或受控 `%[A-Za-z][A-Za-z0-9_]*` 标识符）→ `__ed_pct_N__`
   - 严禁替换括号、引号、分号、运算符或其他 SQL 关键字；
   - **安全语义**：AST 解析使用占位后的 SQL，校验通过后**实际下发给 Caché 数据库执行的是原始已清洗 SQL**。
   - **默认失败关闭（Fail-Closed）**：若预处理后 `JSqlParser` 仍无法解析（如未知私有语法），默认拒绝执行并返回明确报错原因（提示用户简化写法或由管理员排查）；严禁静默绕过校验。
3. **AST 白名单与高危拦截（`JSqlParser`）**：
   - 必须且仅含 **1 条语句**；
   - 顶层仅允许 `Select`（含 `PlainSelect`、`SetOperationList` 如 `UNION`、`WithItem` CTE）；
   - 拒绝 `INSERT`、`UPDATE`、`DELETE`、`DROP`、`ALTER`、`TRUNCATE`、`CREATE`、`GRANT`、`REVOKE`、`MERGE`、`CALL`/`EXEC`；
   - 拒绝 `SELECT ... INTO`（防建表/写文件）、`FOR UPDATE` 锁表提示；
   - 拒绝高危函数黑名单：`SLEEP`、`PG_SLEEP`、`BENCHMARK`、`LOAD_FILE`、`XP_CMDSHELL`、`OPENROWSET`、`UTL_FILE` 等（不区分大小写）。
   - *(P1 增强)* 基于 AST 提取显式表名执行数据源表级黑/白名单校验；**安全提示**：Caché 箭头语法（`->`）可隐式访问关联类字段，必须配合数据库只读账号提供最后防线，在安全提示文档中明确告知管理员。
4. **资源上限、主动取消与全量留痕**：
   - 前端每次执行生成唯一 `queryId`，后端注册 `ConcurrentHashMap<String, Statement>`；
   - 「停止查询」调 `POST /api/sql-workbench/cancel` 触发 `statement.cancel()` 并释放连接；
   - 预览硬上限 `1,000` 行 + 默认超时 `60s`（数据源可配）；
   - **无论成功、失败、被拦截还是被取消，一律写入 `sql_exec_log`**（不因异常回滚而丢失审计记录，需使用独立日志写入/非业务回滚事务）。

---

## 7. 核心表设计（全部继承 `BaseEntity`）

| 表名 | 职责 | 关键字段说明 |
| :--- | :--- | :--- |
| `ds_jdbc_driver` | 自定义 JDBC 驱动仓库 | `name`、`db_type`（`CACHE`/`MYSQL`/`POSTGRESQL`/`ORACLE`/`SQLSERVER`）、`driver_version`（避免与 `BaseEntity.version` 撞名）、`driver_class`、`url_template`、`default_port`、`jar_paths_json`、`sha256`、`status`、`remark` |
| `ds_datasource` | 数据源连接配置 | `name`、`code`（唯一）、`env_tag`（生产备库/报表库/测试库/数仓）、`driver_id`、`host`、`port`、`database_or_ns`、`jdbc_url`、`username`、`password_cipher`（AES-256-GCM）、`ext_params_json`、`max_pool_size`、`query_timeout_sec`、`max_preview_rows`、`max_export_rows`、`meta_sync_mode`（`LAZY_INDEX`/`ON_DEMAND`/`FULL`）、`meta_filter_json`（Schema 白名单/表前缀过滤）、`owner_user_id`（对接审批流数据源负责人）、`last_sync_time`、`status` |
| `ds_datasource_grant` | 数据源授权关系 | `datasource_id`、`target_type`（`ROLE`/`DEPT`/`USER`）、`target_id`、`allow_request`（可提单选择）、`allow_workbench`（可工作台连接） |
| `ds_table_meta` | 元数据表缓存 | `datasource_id`、`schema_name`、`table_name`、`table_type`（`TABLE`/`VIEW`）、`table_comment`、`cols_synced`（0-未拉列 1-已缓存列）、`cols_sync_time`、`sync_batch_id` |
| `ds_table_pin` | 常用 / 星标表 | `datasource_id`、`schema_name`、`table_name`、`scope`（`GLOBAL`-管理员推荐 / `PERSONAL`-个人收藏）、`user_id`（`GLOBAL` 固定为 `0`，确保 MySQL 唯一索引生效）、`sort_no` |
| `ds_column_meta` | 元数据字段缓存 | `table_meta_id`、`datasource_id`、`column_name`、`data_type`、`column_size`、`nullable`、`is_primary_key`、`ordinal_position`、`column_comment` |
| `sql_draft` | 工作台多 Tab 草稿 | `user_id`、`task_id`（可空）、`title`、`datasource_id`、`sql_text`、`sort_no` |
| `sql_exec_log` | SQL 执行与拦截审计日志 | `query_id`、`user_id`、`exec_mode`（`EXPLORE`/`TASK_PREVIEW`/`TASK_EXPORT`）、`request_id`（可空）、`task_id`（可空）、`datasource_id`、`sql_text`、`status`（`SUCCESS`/`FAILED`/`BLOCKED`/`CANCELED`/`TIMEOUT`）、`row_count`、`duration_ms`、`error_msg`、`client_ip` |

---

## 8. 工作台与「二次加工 / 导出」衔接契约

1. **自由探查模式（`execMode = EXPLORE`）**：`taskId` 为空，仅允许在线预览（≤ 1,000 行）与保存草稿，**前端隐藏且后端禁止触发全量导出文件生成**。
2. **工单任务模式（`execMode = TASK_PREVIEW`）**：
   - 从「导出任务池」认领后跳转 `/export/workbench?taskId=xxx`；
   - 自动带入工单标题、申请科室、需求口径、数据时间范围、是否含敏感信息与证明附件；
   - 导出人验证 SQL 运行成功后点击「**下一步：二次加工 / 导出**」，后端将当前 `datasourceId + sqlText + execLogId` 固化为该 `EXPORT` 任务的待加工快照再进入 Pipeline 配置页，**保证预览数据、加工规则、归档 SQL 与最终交付文件严格同源一致**。
3. **关键 RESTful 接口规划（前缀 `/api/sql-workbench`、`/api/datasources`、`/api/jdbc-drivers`）**：
   - `GET /api/datasources/{id}/metadata/schemas`：获取当前数据源授权可见的 Schema / 命名空间列表
   - `GET /api/datasources/{id}/metadata/tables`：分层拉取表清单（参数 `mode=pinned|recent|search`、`schema`、`keyword`、`limit=50`；`search` 模式下 `ON_DEMAND` 直查源库，其余查索引缓存）
   - `GET /api/datasources/{id}/metadata/columns`：按单个或批量表名（`tables=Schema.T1,Schema.T2`）懒加载字段列表；若未缓存（`cols_synced = 0`）则实时单表抓取并回填 `ds_column_meta`
   - `POST /api/datasources/{id}/metadata/pins` / `DELETE /api/datasources/{id}/metadata/pins/{pinId}`：维护常用/星标表（个人收藏或管理员推荐）
   - `POST /api/datasources/{id}/metadata/sync`：按数据源 `meta_sync_mode` 执行同步（默认 `LAZY_INDEX` 仅同步表名索引，不扫全量列）
   - `POST /api/sql-workbench/execute`：提交只读预览查询（返回列定义、数据行、是否截断、耗时、`execLogId`）
   - `POST /api/sql-workbench/cancel`：按 `queryId` 主动中止执行中的 SQL
   - `GET /api/sql-workbench/history`：查询执行历史（按当前工单 / 我的全部）
   - `POST /api/sql-workbench/drafts` / `GET /api/sql-workbench/drafts`：多 Tab 草稿保存与恢复
   - `POST /api/sql-workbench/lock-for-pipeline`：将验证成功的 SQL 锁定为 `EXPORT` 任务的待加工快照
