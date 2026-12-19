# Easy Data 二次加工 Pipeline 与导出引擎 · 设计规范

| 项目 | 内容 |
| :--- | :--- |
| **文档定位** | 二次加工流水线（前后端）、嵌入式 DuckDB 执行引擎、敏感探测豁免与导出归档产物的唯一依据 |
| **文档版本** | v1.0 |
| **编写日期** | 2026-12-19 |
| **关联文档** | `docs/prd.md`、`docs/sql-workbench.md`、`docs/workflow-engine.md`、`backend/docs/*.md` |

---

## 1. 已确认的核心决策

1. **全量执行引擎**：采用 **嵌入式 DuckDB 引擎**（`org.duckdb:duckdb_jdbc`），每个导出/加工任务使用独立临时库文件并开启内存上限与磁盘溢出（Spill），兼顾 50 万行级全局排序/去重/聚合性能与防 JVM OOM。
2. **敏感列漏脱敏策略**：当工单勾选“脱敏后交付”但系统探测到疑似敏感列（如姓名、身份证、手机号、住院号等）未配置 `MASK` 规则时，采用 **弹窗警告 + 强制填写豁免理由（≥ 10 字）后放行并写入审计记录**。
3. **P0 算子范围（7 大核心算子）**：
   - `FILTER`（行条件过滤）
   - `DEDUP`（去重复）
   - `GROUP_AGG`（分组与聚合：求和/计数/去重计数/均值/最大/最小）
   - `SORT`（多字段排序）
   - `MASK`（数据脱敏：医院 PII 预设 + 自定义掩码/正则/加盐哈希/置空）
   - `SELECT_REORDER`（列裁剪 / 调整列顺序）
   - `RENAME`（改列名，支持一键按元数据中文注释填充）

---

## 2. 核心设计原则

1. **原始 SQL 不可变，规则 JSON 可回放**：Pipeline 仅以有序 `steps[]` JSON 描述加工转换，交付与归档时同时保存 `原始 SQL + steps[] + 统计摘要 + 前 100 行脱敏快照 + 导出文件`。
2. **预览与全量同引擎**：在线步骤预览（≤ 1,000 行）与全量导出（≤ 500,000 行）**统一由后端 DuckDB 引擎执行**（严禁前端 JS 模拟预览、后端 Java 另一套实现，杜绝小数精度、空值排序、日期格式偏差）。
3. **逐步 Schema 推导与引用校验**：前端与后端编译期按 `steps[]` 逐级推导输出列集合与类型（含**原始来源列血缘 `originColumn`**）；若上游删除/重命名列导致下游步骤引用失效，立即标红并阻断生成文件；若 `MASK` 后跟 `DEDUP` / `GROUP_AGG`，弹出合并误伤风险提示（建议顺序：`过滤 → 去重/分组聚合 → 排序 → 脱敏 → 列裁剪排序 → 改列名`）。
4. **改名不绕过敏感探测**：敏感列血缘追踪保留原始字段名 `originColumn`，即便先 `RENAME` 把 `sfzh` 改成 `字段A`，敏感探测器仍会告警。

---

## 3. `steps[]` 统一 JSON 协议与 7 大 P0 算子

```json
[
  {
    "stepId": "s1",
    "type": "FILTER",
    "enabled": true,
    "config": {
      "logic": "AND",
      "rules": [
        { "column": "BILL_Total", "op": "GT", "value": 0 }
      ]
    }
  },
  {
    "stepId": "s2",
    "type": "DEDUP",
    "enabled": true,
    "config": {
      "mode": "COLUMNS",
      "columns": ["ADM_RowID"],
      "keep": "FIRST"
    }
  },
  {
    "stepId": "s3",
    "type": "GROUP_AGG",
    "enabled": true,
    "config": {
      "groupBy": ["DEPT_Name", "PAT_Name", "PAT_IDCard"],
      "metrics": [
        { "column": "ADM_RowID", "agg": "COUNT_DISTINCT", "alias": "admit_cnt" },
        { "column": "BILL_Total", "agg": "SUM", "alias": "total_amt", "scale": 2 }
      ]
    }
  },
  {
    "stepId": "s4",
    "type": "SORT",
    "enabled": true,
    "config": {
      "orders": [{ "column": "total_amt", "dir": "DESC", "nulls": "LAST" }]
    }
  },
  {
    "stepId": "s5",
    "type": "MASK",
    "enabled": true,
    "config": {
      "rules": [
        { "column": "PAT_Name", "preset": "PATIENT_NAME" },
        { "column": "PAT_IDCard", "preset": "HASH_SHA256", "saltScope": "REQUEST" }
      ]
    }
  },
  {
    "stepId": "s6",
    "type": "SELECT_REORDER",
    "enabled": true,
    "config": {
      "columns": ["DEPT_Name", "PAT_Name", "PAT_IDCard", "admit_cnt", "total_amt"]
    }
  },
  {
    "stepId": "s7",
    "type": "RENAME",
    "enabled": true,
    "config": {
      "mappings": [
        { "from": "DEPT_Name", "to": "科室名称" },
        { "from": "PAT_Name", "to": "患者姓名" },
        { "from": "PAT_IDCard", "to": "身份证哈希" },
        { "from": "admit_cnt", "to": "住院人次" },
        { "from": "total_amt", "to": "总费用(元)" }
      ]
    }
  }
]
```

### 7 大算子 DuckDB 编译映射

| 算子 `type` | 关键配置 | DuckDB SQL 编译方式与安全要点 |
| :--- | :--- | :--- |
| **`FILTER`** | `logic: AND/OR` + `rules[{ column, op, value }]`（`EQ`/`NEQ`/`GT`/`GTE`/`LT`/`LTE`/`IN`/`CONTAINS`/`IS_NULL`/`NOT_NULL`/`BETWEEN`） | 编译为 `WHERE` 子句；值一律走 `?` 预编译绑定参数或严格类型校验字面量，列名经白名单校验并用双引号转义 `""`，**禁止拼接裸 SQL** |
| **`DEDUP`** | `mode: ALL / COLUMNS`、`columns`、`keep: FIRST / LAST` | 导入时附加自增序号列 `__ed_rn`；编译为 `SELECT ... QUALIFY ROW_NUMBER() OVER (PARTITION BY ... ORDER BY __ed_rn ASC/DESC) = 1`（DuckDB 原生视 `NULL == NULL` 为重复） |
| **`GROUP_AGG`** | `groupBy[]` + `metrics[{ column, agg, alias, scale }]`（`SUM`/`COUNT`/`COUNT_DISTINCT`/`AVG`/`MAX`/`MIN`） | `SELECT ... GROUP BY ...`；数值汇总与均值使用 `DECIMAL` 精确计算并按 `ROUND(..., scale)` 输出，避免浮点精度误差；输出全新列集合 |
| **`SORT`** | `orders[{ column, dir, nulls }]` | `ORDER BY "col" ASC/DESC NULLS FIRST/LAST`；原生按真实数据类型排序（避免 `"10" < "2"`） |
| **`MASK`** | 预设（`PATIENT_NAME`/`ID_CARD`/`PHONE`/`INPATIENT_NO`/`MEDICAL_RECORD_NO`/`CARD_NO`/`ADDRESS`/`BANK_CARD`/`EMAIL`）、自定义起止掩码、正则替换、固定值/置空、`HASH_SHA256`（加盐） | 常规掩码/正则/置空直接编译为 DuckDB 字符串表达式；**`HASH_SHA256` 加盐哈希严禁把平台密钥写入 DuckDB SQL 或日志**——统一由 Java 在流式写出导出文件与预览快照前做 HMAC-SHA256 / 加盐摘要后处理（若后续有 `SORT`/`DEDUP`/`GROUP_AGG` 需基于哈希值，使用临时任务级 HMAC 结果写入 DuckDB，密钥永不落盘归档） |
| **`SELECT_REORDER`** | `columns[]`（有序保留列清单） | 显式 `SELECT "col1", "col2", ...` |
| **`RENAME`** | `mappings[{ from, to }]`（禁止空名/重名） | `SELECT "from" AS "to", ...`（保留内部字段血缘）；前端提供「按元数据注释一键填中文」 |

---

## 4. 嵌入式 DuckDB 执行引擎架构

### 4.1 生命周期与防 OOM 配置
1. **单任务隔离临时库**：
   - 每个异步导出任务创建独立临时文件：`${app.pipeline.tmp-dir}/job_{exportId}.duckdb`（**严禁**多任务共享同一个 DuckDB 文件）；
   - 初始化会话强制设置资源边界（支持 `application.yml` 覆盖）：
     ```sql
     SET memory_limit = '512MB';
     SET threads = 2;
     SET temp_directory = '${app.pipeline.tmp-dir}/spill_{exportId}';
     ```
   - 当排序/去重/分组聚合数据量超过内存上限时，DuckDB 自动溢出到临时磁盘目录，杜绝 JVM OOM。
2. **高速写入与类型保真**：
   - 从目标源数据库流式读取 `ResultSet`（按方言合理配置 `fetchSize`），通过 DuckDB `Appender` 批量导入暂存表 `__ed_stage_0`，同时写入连续行号 `__ed_rn BIGINT`（供 `DEDUP` 精确判定首末条）；
   - **类型映射安全策略**：长编号/身份证/住院号/病历号/电话等非纯算术数值列保持 `VARCHAR`；金额与小数映射为 `DECIMAL(38, 10)`（或按源元数据精度适配）防精度丢失；Caché `%Date`/`%Time`/`%TimeStamp` 转为标准日期/时间类型或 ISO `VARCHAR`；`CLOB`/流字段按需保留并在预览快照中截断。
3. **分步物化 / CTE 链**：
   - 将启用中的 `steps[]` 依次编译为 CTE 或临时视图（`__ed_step_1`, `__ed_step_2`, ...）；同时可在关键阻塞算子（`FILTER`/`DEDUP`/`GROUP_AGG`）前后记录行数统计。
4. **并发限流与强制清理**：
   - 后端通过全局 `Semaphore` 限制同时运行的大型 DuckDB 导出任务数（默认 `maxConcurrentExports = 3`，排队任务展示队列状态）；
   - `finally` 块强制关闭连接并删除 `job_{exportId}.duckdb`、`*.wal` 与 `spill_{exportId}/`；
   - 服务启动时扫描清理上次异常崩溃遗留的过期临时目录。
5. **部署兼容性提示**：
   - `duckdb_jdbc` 内嵌原生 C++ 库（JAR 体积约 50–80MB）；后端工程打包与部署前需确认目标服务器系统架构（`linux-amd64` / `linux-arm64` / `windows-amd64`），并验证医院离线内网环境正常加载临时目录（若 `/tmp` 挂载了 `noexec`，需将 `duckdb` native 提取目录指向可执行的受控目录）。

---

## 5. 敏感字段自动探测与豁免审计机制

1. **探测触发时机**：步骤预览时即时提示风险标签；点击「确认生成导出文件」时由后端做**最终权威探测**。
2. **双维度探测规则**（可在字典/配置中持续扩充）：
   - **字段名/血缘匹配**（不区分大小写，同时检查当前名与 `originColumn`）：`name`/`xm`/`pat_name`（姓名）、`id_card`/`sfzh`/`cert_no`（身份证）、`phone`/`mobile`/`tel`/`lxdh`（手机号）、`zyh`/`inpatient_no`/`adm_no`（住院号）、`blh`/`mrn`（病历号）、`jzk`/`card_no`（就诊卡）、`addr`/`address`（住址）等；
   - **采样内容正则匹配**（扫前 100 行非空值，命中率 ≥ 30% 告警）：18 位身份证号正则、11 位手机号正则等。
3. **处置流程（已确认：警告 + 豁免理由 + 审计）**：
   - 仅当工单 `sensitiveLevel` 为 `MASKED`（脱敏后交付）且存在**未覆盖 `MASK` 规则**的命中列时触发；
   - 弹窗列出每列命中原因与样本命中率，导出人二选一：
     - **返回补充脱敏规则**（一键快捷添加对应预设 `MASK`）；
     - **确认豁免并继续导出**：必须勾选风险确认框并填写**豁免理由（≥ 10 字，如“字段实为科室内部编码而非患者手机号”）**。
   - 后端将 `sensitive_warnings_json`、`exempt_reason`、`exempt_operator_id`、`exempt_time` 持久化至 `data_export_record` 并写入审计日志，归档详情页高亮展示「存在敏感豁免记录」。

---

## 6. 导出产物与安全细节

一次全量导出任务成功后，原子性产出并记录以下内容（绑定至 `data_export_record`）：
1. **完整加工后导出文件**：
   - **`.xlsx`**：使用 POI `SXSSFWorkbook` 流式写出（默认窗口 100 行）；所有 `VARCHAR` 列（尤其身份证号、住院号、病历号、就诊卡号、手机号、长编号）**强制写入为文本单元格**，杜绝 Excel 科学计数法与前导零丢失；
   - **`.csv`**：写入 **UTF-8 BOM** 防 Excel 中文乱码；对以 `=`、`+`、`-`、`@` 开头的文本单元格执行公式注入转义防护。
2. **前 100 行脱敏预览快照**（`archive_preview_snapshot`）：JSON 格式独立存储，物理文件过期清理后仍可在归档查询中心秒开预览。
3. **文件指纹与元数据**：`file_size`、`file_sha256`、`raw_row_count`、`final_row_count`、`duration_ms`、`release_status`（受对应 `EXPORT` 节点的 `releaseTiming` 控制：`ON_NODE_COMPLETE` 或 `ON_FLOW_END`）。

---

## 7. 核心表设计（全部继承 `BaseEntity`）

| 表名 | 职责 | 关键业务字段 |
| :--- | :--- | :--- |
| `data_export_record` | 导出交付与归档记录 | `request_id`、`task_id`、`node_id`、`datasource_id`、`sql_text`、`exec_log_id`、`pipeline_steps_json`、`raw_row_count`、`final_row_count`、`file_format`、`file_path`、`file_size`、`file_sha256`、`release_status`（`PENDING_REVIEW`/`RELEASED`/`EXPIRED`）、`expire_time`、`download_count`、`max_downloads`、`sensitive_warnings_json`、`exempt_reason`、`exempt_operator_id`、`exempt_time`、`job_status`（`QUEUED`/`RUNNING`/`SUCCESS`/`FAILED`）、`progress_pct`、`stage_msg`、`error_msg`、`duration_ms` |
| `archive_preview_snapshot` | 前 100 行预览快照 | `export_record_id`（唯一）、`columns_json`、`rows_json`、`row_count`、`is_sensitive_plain` |
| `data_download_log` | 文件下载审计日志 | `export_record_id`、`downloader_id`、`download_time`、`client_ip`、`file_sha256`、`result`（`SUCCESS`/`DENIED`）、`deny_reason` |

---

## 8. 核心 RESTful 接口规划（前缀 `/api/pipelines`、`/api/archives`）

- `POST /api/pipelines/preview`：携带 `taskId`（后端直接读取 `wf_task.locked_ds_id` / `locked_sql_text` / `locked_exec_log_id`）与 `steps[]` 运行后端 DuckDB 预览（≤ 1,000 行），返回列 Schema（含 `originColumn`）、行数据、各步引用校验错误、顺序风险提示与敏感探测告警。
- `POST /api/pipelines/export-jobs`：提交全量异步导出任务（含 `fileFormat`、`steps[]`、`confirmExempt`、`exemptReason`），返回 `{ exportRecordId }`。
- `GET /api/pipelines/export-jobs/{exportRecordId}`：轮询任务进度与阶段（`QUEUED` / `INGESTING` / `PROCESSING` / `WRITING` / `SUCCESS` / `FAILED`），或按需走 `SseEmitter` 推送。
- `GET /api/archives`：归档查询中心分页列表（支持按 SQL 关键词/表名、科室、数据源、敏感豁免标记筛选）。
- `GET /api/archives/{id}`：归档详情（含审批轨迹、原始 SQL、加工 Pipeline 快照、敏感豁免记录、前 100 行预览快照）。
- `GET /api/archives/{id}/download`：鉴权流式下载完整文件（校验权限、开放状态 `RELEASED`、有效期、下载次数并写入 `data_download_log`）。
