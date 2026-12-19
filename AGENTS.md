# AGENTS.md

> 本文件仅提供项目地图与标准工作流，具体开发规范与需求请按地图指引查阅对应文档。

## 🗺️ 项目地图 (Project Map)

* `todo.md`：项目任务清单、当前进度与验收标准（核心入口，严格 `WIP = 1`）。
* `docs/`：项目详细规范目录（按需读取）：
  * `docs/git开发规范.md`：Git 分支与提交规范。
  * `frontend/docs/FRONTEND_SPEC.md`：前端工程规范与组件复用约束。
  * `frontend/docs/ARCHITECTURE.md`：前端系统架构与目录隔离说明。
  * `frontend/docs/UI_DESIGN_SYSTEM.md`：前端视觉 Design Token 与交互约束。
  * `frontend/docs/ai/CORE_API.md`：前端核心组件与 API 速查表。
  * `frontend/docs/ai/RECIPES.md`：新增业务模块与全栈联调标准作业剧本。
* `backend/`：后端源代码目录（待开发）。
* `frontend/`：前端管理后台目录（Easy Data，基于 AdminPro 模板）。

## 🔄 标准工作流 (Workflow)

每次执行开发任务时，必须严格按以下顺序操作：

1. **读取进度**：先读取根目录 `todo.md`，确认唯一进行中（或待领取）任务（`WIP = 1`）。
2. **开始开发**：按任务所属端查阅 `docs/` 或 `frontend/docs/FRONTEND_SPEC.md` 完成开发与自检（前端需通过 `pnpm typecheck` 与 `pnpm lint`）。
3. **勾选任务**：确认满足 `todo.md` 验收条件后，勾选 `- [x]`、更新完成时间并移入已完成区。
4. **提交 Git**：严格按 `docs/git开发规范.md`（feature 分支 + Conventional Commits）将代码改动与 `todo.md` 一并提交。
