# Git 团队协作与提交规范

本文档定义了团队在日常开发中的 Git 使用标准，旨在规范分支管理、统一提交信息格式、保持提交历史清晰，并提升代码审查（Code Review）与版本发布的效率。

## 1. 分支管理规范

### 1.1 常驻分支（受保护，禁止直接 Push）

| 分支名称 | 说明 | 来源 | 合并目标 |
| :--- | :--- | :--- | :--- |
| `main` (或 `master`) | **生产分支**，始终保持与线上生产环境一致，随时可发布。 | - | - |
| `develop` (或 `dev`) | **开发主分支**，包含最新已完成开发并准备进入下一版本测试的功能。 | `main` | `main`（通过 `release`） |

### 1.2 临时分支（合并后及时删除）

统一采用 `<类型>/<简短描述或需求号>` 的小写中划线（kebab-case）命名方式：

* **`feature/*`**：新功能开发分支。
  * 从 `develop` 切出，开发完成后提 PR/MR 合并回 `develop`。
  * 示例：`feature/user-login`、`feature/JIRA-1024-order-export`
* **`fix/*` (或 `bugfix/*`)**：测试环境或日常 Bug 修复分支。
  * 从 `develop` 切出，修复后合并回 `develop`。
  * 示例：`fix/order-price-calc`
* **`hotfix/*`**：生产环境紧急修复分支。
  * 从 `main` 切出，修复验证后**同时合并回 `main` 和 `develop`**，并在 `main` 上打新 Tag。
  * 示例：`hotfix/pay-callback-timeout`
* **`release/*`**：预发布分支（可选，适合有固定发版周期的团队）。
  * 从 `develop` 切出，仅做发布前的 Bug 修复与版本号调整，测试通过后合并至 `main` 和 `develop`。
  * 示例：`release/v1.2.0`

---

## 2. Commit 提交规范

统一遵循 **Conventional Commits（约定式提交）** 规范，便于自动生成 Changelog 和快速追溯历史。

### 2.1 提交格式

```text
<type>(<scope>): <subject>

[可选 body：详细说明本次修改的动机与内容]

[可选 footer：关联 Issue 或 Breaking Changes 说明]
```

### 2.2 常用 `<type>` 类型

| Type | 说明 |
| :--- | :--- |
| `feat` | 新增功能（feature） |
| `fix` | 修复 Bug |
| `docs` | 仅修改文档（如 README、规范文档） |
| `style` | 不影响代码逻辑的格式调整（空格、缩进、分号等） |
| `refactor` | 代码重构（既不新增功能，也不修复 Bug） |
| `perf` | 性能优化 |
| `test` | 新增或修改测试用例 |
| `build` | 构建系统或外部依赖变更（如 Maven、npm、Vite 配置） |
| `ci` | CI/CD 配置文件或脚本修改（如 GitHub Actions、GitLab CI） |
| `chore` | 其他不修改源码或测试文件的杂项变更 |
| `revert` | 回滚之前的某次提交 |

### 2.3 编写要求与示例

* **`<scope>`（可选）**：说明影响范围，如模块名、组件名或文件名（如 `order`、`auth`、`mapper`）。
* **`<subject>`（必填）**：简明扼要描述变更内容，不超过 50 个字符，结尾**不加句号**。
* **原子化提交**：每次 Commit 只做一件独立的事情，避免将多个不相关的改动打包在一次提交中。

**正例：**
```text
feat(order): 新增订单批量导出 Excel 功能
fix(auth): 修复 Token 过期后未正确跳转登录页的问题
refactor(user): 抽取用户权限校验逻辑为公共方法
docs: 补充 MyBatis-Plus Mapper XML 开发规范
```

**反例：**
```text
update
修复bug
修改了一些代码
```

---

## 3. 协作与合并流程

1. **开发前同步**：切出新分支前，务必先拉取目标分支最新代码（`git pull --rebase`）。
2. **通过 PR / MR 合并**：严禁直接向 `main`、`develop` 推送代码，所有代码合并必须通过 Pull Request / Merge Request，并至少经过 **1 名团队成员 Code Review** 且通过 CI 检查后方可合入。
3. **保持提交历史整洁**：
   * 个人开发分支合入前，若存在大量零碎的调试提交（如 `wip`、`fix typo`），建议使用 `git rebase -i` 或在 PR 合并时选择 **Squash and Merge** 压缩为一条清晰的提交。
   * 严禁在公共分支（`main`、`develop`）上执行 `git push --force`。
4. **冲突解决**：合并出现冲突时，由 PR 提交者在本地拉取目标分支最新代码解决冲突，经本地自测通过后再重新推送。

---

## 4. 版本标签（Tag）规范

每次生产环境发布后，必须在 `main` 分支对应提交上打 Tag，遵循 **语义化版本（SemVer）** 规范：`v<主版本号>.<次版本号>.<修订号>`。

* **主版本号（MAJOR）**：不兼容的 API 或架构变更（如 `v2.0.0`）。
* **次版本号（MINOR）**：向下兼容的新功能新增（如 `v1.2.0`）。
* **修订号（PATCH）**：向下兼容的问题修复（如 `v1.2.1`）。

```bash
# 创建附注标签并推送到远程
git tag -a v1.2.0 -m "Release v1.2.0: 新增订单导出功能"
git push origin v1.2.0
```

---

## 5. 安全与 `.gitignore` 约定

* **严禁提交敏感信息**：绝对禁止将数据库密码、API Key、私钥、`.env.local` 等敏感配置文件提交到 Git 仓库。
* **禁止提交无关文件**：编译产物（`dist/`、`target/`、`node_modules/`）、日志文件（`*.log`）以及个人 IDE 配置（`.idea/`、`.vscode/` 非共享配置）必须加入 `.gitignore`。
