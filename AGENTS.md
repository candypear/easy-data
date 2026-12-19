# AGENTS.md

> 本文件仅提供项目地图与标准工作流，具体开发规范与需求请按地图指引查阅对应文档。

## 🗺️ 项目地图 (Project Map)

* `todo.md`：项目任务清单、当前进度与验收标准（核心入口，严格遵守 `WIP = 1`）。
* `docs/`：全栈通用规范目录（按需读取）：
  * `docs/prd.md`：产品需求文档（Easy Data 数据中心平台业务闭环、功能模块与分期规划）。
  * `docs/技术栈.md`：全栈技术栈、无冲突依赖版本矩阵与 `backend/pom.xml` 基准模板。
  * `docs/数据库表结构.md`：平台主库 MySQL 8 全量 33 张表结构与可执行 DDL。
  * `docs/api接口.md`：全栈 RESTful API 接口契约（对齐现有前端 `src/api/` 与 `src/core/`）。
  * `docs/workflow-engine.md`：自研轻量节点树审批流引擎设计规范（JSON 模型、表结构、流转算法与设计器方案）。
  * `docs/sql-workbench.md`：SQL 工作台、自定义 JDBC 隔离加载与 InterSystems Caché 2016.2 适配规范。
  * `docs/data-pipeline.md`：二次加工 Pipeline、嵌入式 DuckDB 引擎、敏感探测豁免与导出归档规范。
  * `docs/AGENTS.MD规范.md`：`AGENTS.md` 编写规范。
  * `docs/todo规范.md`：任务管理规范（`WIP = 1`、五要素与状态流转）。
  * `docs/git开发规范.md`：分支管理、Commit 提交格式与合并规范。
* `backend/`：后端源代码目录（待开发）。
  * `backend/docs/`：后端分层与协议规范（`entity-spec.md`、`mapper-spec.md`、`mybatis-plus_mapper-xml-spec.md`、`service-spec.md`、`controller-spec.md`、`result-spec.md`）。
* `frontend/`：前端管理后台目录（Easy Data，基于 AdminPro 模板）。
  * `frontend/AGENTS.md`：前端目录地图与工作流入口。
  * `frontend/docs/FRONTEND_SPEC.md`：前端工程规范、架构修改红线、组件复用约束与自检要求。
  * `frontend/docs/ARCHITECTURE.md`：前端系统架构与核心引擎蓝图。
  * `frontend/docs/UI_DESIGN_SYSTEM.md`：前端视觉 Design Token 与交互约束。
  * `frontend/docs/ai/CORE_API.md`：前端核心组件与 API 速查表。
  * `frontend/docs/ai/RECIPES.md`：新增业务模块与全栈联调标准作业剧本。

## 🔄 标准工作流 (Workflow)

每次执行开发任务时，必须严格按以下顺序操作：

1. **读取进度**
   * 先读取根目录下的 `todo.md`，确认当前项目进度及本次需要处理的唯一任务。
2. **开始开发**
   * 根据任务所属端查阅「项目地图」中对应的文档，完成代码编写与验证。
3. **勾选任务**
   * 确认任务达成 `todo.md` 中的验收条件后，勾选该任务并更新其完成状态。
4. **提交 Git**
   * 严格遵循 `docs/git开发规范.md`（在对应开发分支上按 Conventional Commits 格式提交，禁止直推受保护分支），将本次任务的代码改动与更新后的 `todo.md` 一并提交至 Git 仓库。
