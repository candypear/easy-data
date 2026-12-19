# AGENTS.md

> 本文件仅提供前端目录（`frontend/`）地图与标准工作流，具体开发规范与需求请按地图指引查阅对应文档。

## 🗺️ 项目地图 (Project Map)

* `../todo.md`：全栈任务清单、当前进度与验收标准（核心入口，严格遵守 `WIP = 1`）。
* `../docs/git开发规范.md`：Git 分支管理、Conventional Commits 提交与协作流程规范。
* `docs/`：前端详细规范目录（按需读取）：
  * `docs/FRONTEND_SPEC.md`：前端工程规范、架构修改红线、组件复用映射与自检要求。
  * `docs/ARCHITECTURE.md`：系统架构、目录隔离与核心引擎设计蓝图。
  * `docs/UI_DESIGN_SYSTEM.md`：视觉 Design Token、交互约束与 17 大视图基线索引。
  * `docs/ai/CORE_API.md`：核心组件、RESTful 请求与扩展能力速查表。
  * `docs/ai/RECIPES.md`：新增业务模块、项目初始化与全栈联调标准作业剧本。
* `src/`：前端核心源代码目录（`src/core/` 为受保护基座，业务开发集中在 `src/config/`、`src/api/`、`src/views/`、`src/locales/`、`src/mock/`）。

## 🔄 标准工作流 (Workflow)

每次执行前端开发任务时，必须严格按以下顺序操作：

1. **读取进度**
   * 先读取根目录下的 `../todo.md`，确认当前项目进度及本次需要处理的唯一任务。
2. **开始开发**
   * 根据任务需要，查阅「项目地图」中对应的文档，完成代码编写与验证（修改后执行 `pnpm typecheck` 与 `pnpm lint`）。
3. **勾选任务**
   * 确认任务达成 `../todo.md` 中的验收条件后，勾选该任务并更新其完成状态。
4. **提交 Git**
   * 遵循 `../docs/git开发规范.md`（在对应开发分支上按 Conventional Commits 格式提交，禁止直推受保护分支），将本次任务的代码改动与更新后的 `../todo.md` 一并提交至 Git 仓库。
