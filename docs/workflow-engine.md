# Easy Data 自研轻量节点树审批流引擎 · 设计规范

| 项目 | 内容 |
| :--- | :--- |
| **文档定位** | 审批流引擎（前后端）唯一架构与实现依据 |
| **文档版本** | v1.0 |
| **编写日期** | 2026-12-19 |
| **关联文档** | `docs/prd.md`、`backend/docs/*.md`、`frontend/docs/FRONTEND_SPEC.md` |

---

## 1. 选型结论与核心设计原则

采用**自研轻量节点树状态机引擎**（不引入 Flowable / Camunda），核心原因：
1. 与钉钉 OA 风格纵向节点树设计器 **100% 同构**，前后端共用同一份递归 JSON 模型，零 BPMN XML 转换损耗；
2. 仅需 **6 张核心表**（全部继承 `BaseEntity`），与医院提数工单、数据权限、`@Version` 乐观锁及审计留痕天然融为一体；
3. 支持后续平滑扩展（如按需追加 `PARALLEL` 并行分支节点）。

### 已确认的三项核心业务规则
1. **支持退回任意历史已通过节点**：既支持退回发起人（修改重提），也支持退回至当前有效审批链路上的任意已通过节点（并完整保留各轮次审计记录）。
2. **支持设计期配置的「发起人自选审批人」**：流程管理员可在设计器中将任意审批节点（或导出节点）设为 `INITIATOR_SELECT`，并限定候选人范围、单选/多选与是否必填；提单页根据发起人**所选流程**及当前表单值动态计算命中路径并渲染指定节点选人框。
3. **`EXPORT` 导出执行节点位置不固定**：完全由流程设计器自由编排，允许 **0 个、1 个或多个**，可放在主干或任意条件分支的任意位置（如：审批完即导出、导出后再经信息科复核审批、多库分阶段串联导出、无导出纯审批流程）。

---

## 2. 递归 JSON 树结构（Single Source of Truth）

整条流程为一棵**单主干 + 条件路由嵌套**的树：每个节点通过 `childNode` 串联下一个节点；`ROUTE` 节点挂载 `conditionNodes[]`，任一分支走完（`childNode == null`）后自动回到所属 `ROUTE.childNode` 汇聚继续推进，直到根主干 `childNode == null` 流程结束。

### 2.1 节点类型枚举

| `nodeType` | 名称 | 说明 | 是否生成待办任务 |
| :--- | :--- | :--- | :---: |
| `START` | 发起人 | 固定根节点，配置可发起范围与字段权限 | 否 |
| `APPROVER` | 审批人 | 支持会签/或签/依次、驳回/退回/转交/加签、发起人自选等 | 是（`wf_task`） |
| `CC` | 抄送人 | 触发站内消息通知并写抄送表，自动跳过不阻塞推进 | 否（`wf_cc_record`） |
| `ROUTE` | 条件路由 | 容器节点，包含 ≥2 条有序 `CONDITION` 子分支（最后 1 条固定默认兜底） | 否 |
| `CONDITION` | 条件分支 | 仅位于 `ROUTE.conditionNodes[]` 下，携带结构化条件规则 JSON | 否 |
| `EXPORT` | 数据导出执行 | 一等公民节点，可在任意位置放置 0~N 个；对接 SQL 工作台与交付文件 | 是（`wf_task`） |

### 2.2 标准 JSON 示例（覆盖自选审批 + 条件分支 + 导出后复核）

```json
{
  "nodeId": "start_1",
  "nodeType": "START",
  "nodeName": "发起人",
  "config": {
    "scopeType": "ALL",
    "scopeIds": [],
    "fieldPermissions": { "attachment": "EDIT" }
  },
  "childNode": {
    "nodeId": "appr_pi",
    "nodeType": "APPROVER",
    "nodeName": "课题负责人审批",
    "config": {
      "assigneeType": "INITIATOR_SELECT",
      "selectMode": "SINGLE",
      "selectRequired": true,
      "candidateScope": {
        "scopeType": "ROLE",
        "roleIds": [20]
      },
      "multiMode": "OR",
      "emptyPolicy": "BLOCK",
      "allowOps": ["APPROVE", "REJECT", "RETURN", "TRANSFER"],
      "returnMode": "REPLAY_PATH",
      "timeoutHours": 24
    },
    "childNode": {
      "nodeId": "route_sens",
      "nodeType": "ROUTE",
      "nodeName": "敏感级别分流",
      "conditionNodes": [
        {
          "nodeId": "cond_plain",
          "nodeType": "CONDITION",
          "nodeName": "含明文敏感信息",
          "priority": 1,
          "isDefault": false,
          "config": {
            "logic": "OR",
            "rules": [
              { "field": "sensitiveLevel", "op": "EQ", "value": "PLAIN" },
              { "field": "purposeType", "op": "EQ", "value": "RESEARCH" }
            ]
          },
          "childNode": {
            "nodeId": "export_plain",
            "nodeType": "EXPORT",
            "nodeName": "信息科取数导出",
            "config": {
              "dispatchMode": "CLAIM_POOL",
              "roleIds": [13],
              "releaseTiming": "ON_FLOW_END",
              "allowReturn": true,
              "emptyPolicy": "TRANSFER_ADMIN",
              "fallbackUserIds": [1]
            },
            "childNode": {
              "nodeId": "appr_review",
              "nodeType": "APPROVER",
              "nodeName": "数据安全复核",
              "config": {
                "assigneeType": "ROLE",
                "roleIds": [11],
                "multiMode": "AND",
                "emptyPolicy": "BLOCK",
                "allowOps": ["APPROVE", "REJECT", "RETURN"],
                "returnMode": "REPLAY_PATH"
              },
              "childNode": null
            }
          }
        },
        {
          "nodeId": "cond_default",
          "nodeType": "CONDITION",
          "nodeName": "默认分支（脱敏/非敏感）",
          "priority": 2,
          "isDefault": true,
          "config": {},
          "childNode": {
            "nodeId": "export_normal",
            "nodeType": "EXPORT",
            "nodeName": "数据导出执行",
            "config": {
              "dispatchMode": "DATASOURCE_OWNER",
              "releaseTiming": "ON_NODE_COMPLETE",
              "allowReturn": true,
              "emptyPolicy": "TRANSFER_ADMIN",
              "fallbackUserIds": [1]
            },
            "childNode": null
          }
        }
      ],
      "childNode": {
        "nodeId": "cc_archive",
        "nodeType": "CC",
        "nodeName": "抄送归档管理员",
        "config": {
          "ccType": "ROLE",
          "roleIds": [12]
        },
        "childNode": null
      }
    }
  }
}
```

### 2.3 条件规则安全约定
条件表达式一律采用**结构化规则 JSON**（`logic: "AND" | "OR"` + `rules[{ field, op, value }]`），支持操作符：`EQ`、`NEQ`、`IN`、`NOT_IN`、`CONTAINS`、`IS_EMPTY`、`NOT_EMPTY`。后端通过白名单枚举求值器执行，**严禁**使用 SpEL / Groovy / JavaScript 等脚本引擎，杜绝表达式注入漏洞。

---

## 3. 核心表设计（6 张表，全部继承 `BaseEntity`）

所有表默认继承 `id`（`IdType.AUTO`）、`create_time`、`update_time`、`deleted`、`version`（`@Version` 乐观锁），禁用 Lombok。

| 表名 | 职责 | 关键业务字段 |
| :--- | :--- | :--- |
| `wf_definition` | 流程定义主表 | `code`（唯一）、`name`、`group_name`（所在分组）、`icon`、`description`、`starter_scope_json`（谁可发起）、`admin_user_ids`（流程管理员）、`published_version_id`、`status`（0-停用 1-启用） |
| `wf_version` | 不可变流程版本快照 | `definition_id`、`version_no`（从 1 递增）、`base_config_json`、`form_json`、`flow_json`、`advanced_config_json`、`status`（0-草稿 1-已发布 2-历史版本）、`publish_time`、`publisher_id` |
| `wf_instance` | 流程实例 | `request_id`（唯一关联工单）、`definition_id`、`version_id`、`current_node_id`、`round_no`（从 1 递增，退回/重提递增）、`status`（`RUNNING`/`RETURNED`/`REJECTED`/`WITHDRAWN`/`COMPLETED`）、`starter_id`、`starter_dept_id`、`selected_assignees_json`、`return_resume_node_id`、`form_snapshot_json`、`finish_time` |
| `wf_task` | 审批与导出任务 | `instance_id`、`round_no`、`node_id`、`node_name`、`node_type`（`APPROVER`/`EXPORT`）、`assignee_id`（认领池未认领前为 `NULL`）、`candidate_role_ids`、`multi_mode`（`OR`/`AND`/`SEQ`）、`seq_no`、`parent_task_id`（加签用）、`from_user_id`（转交来源）、`status`（`WAITING`/`PENDING`/`APPROVED`/`REJECTED`/`RETURNED`/`TRANSFERRED`/`CANCELED`/`DONE`/`SKIPPED`）、`comment`、`handle_time`、`due_time` |
| `wf_cc_record` | 抄送记录 | `instance_id`、`round_no`、`node_id`、`node_name`、`user_id`、`is_read`、`read_time` |
| `wf_action_log` | 不可篡改审计轨迹 | `instance_id`、`round_no`、`task_id`、`node_id`、`target_node_id`、`operator_id`、`action`（`SUBMIT`/`RESUBMIT`/`APPROVE`/`REJECT`/`RETURN`/`TRANSFER`/`ADD_SIGN`/`CLAIM`/`RELEASE`/`COMPLETE_EXPORT`/`WITHDRAW`/`SKIP`/`AUTO_PASS`/`FINISH`）、`from_status`、`to_status`、`comment` |

> 与导出记录衔接：`data_export_record` 表需记录 `task_id`、`node_id` 以及 `release_status`（`PENDING_REVIEW`-待复核暂不可下载 / `RELEASED`-已开放下载 / `EXPIRED`-已过期清理）。

---

## 4. 核心算法与边界处理

### 4.1 下一节点寻址算法（`findNextNode`）
不依赖内存递归调用栈，每次推进均从 `wf_version.flow_json` 确定性求值：
1. 若当前节点为 `ROUTE`：按 `priority` 升序遍历 `conditionNodes[]`，用当前表单快照求值规则，命中第一条满足条件（或 `isDefault === true`）的分支；若该分支 `childNode != null`，返回该 `childNode`，否则直接取 `route.childNode` 继续向后寻址。
2. 若当前节点为普通节点且 `childNode != null`：返回 `childNode`。
3. 若当前节点 `childNode == null`：向上回溯查找包含它的最近外层 `ROUTE` 节点，若存在则从 `route.childNode` 继续向后；若已达根节点仍为 `null`，表示流程到达终点 `END`。
4. 若遇到 `CC` 节点：循环写入 `wf_cc_record`、发站内通知并写 `SKIP/CC` 日志，继续调用 `findNextNode` 直到停在 `APPROVER`、`EXPORT` 或 `END`。

### 4.2 发起人自选审批人（`INITIATOR_SELECT`）完整闭环
- **设计期配置**（可配在任意 `APPROVER` 或 `EXPORT` 节点）：
  - `assigneeType = "INITIATOR_SELECT"`（导出节点对应 `dispatchMode = "INITIATOR_SELECT"`）
  - `selectMode`：`SINGLE`（单选） / `MULTIPLE`（多选，需配合 `multiMode`：`OR`/`AND`/`SEQ`）
  - `selectRequired`：`true`（必填） / `false`（非必填，留空时走 `emptyPolicy`）
  - `candidateScope`：`ALL`（全院启用用户）/ `ROLE`（指定角色集合）/ `DEPT`（指定科室及可选下级）/ `USERS`（固定白名单用户），防止提单人随意指定无资质人员。
- **提单预览接口**：`POST /api/workflows/preview-nodes`
  - 入参：发起人所选流程 `definitionId` + 当前申请表单字段草稿（用途分类、数据源、敏感级别、申请科室等）。
  - 后端读取该流程当前已发布 `wf_version`（**不做跨流程自动匹配**），模拟走一遍主路径，返回命中路径节点预览数组，并标记所有 `INITIATOR_SELECT` 节点及其候选人约束/候选用户列表。
  - 前端在表单页实时动态渲染「指定审批人」区域，表单关键字段变化导致当前流程内命中的条件分支变更时自动重新拉取并提示补选。
- **提交强校验与快照**：
  - 提交时传递 `definitionId` 与 `selectedAssignees: Record<string, Long[]>`；
  - 后端校验发起人在该流程 `starter_scope_json` 可发起范围内，并重新按所选流程当前已发布版本与最终表单计算路径，严格校验：所有命中路径上必填的 `INITIATOR_SELECT` 节点均已填写、人数符合 `SINGLE`/`MULTIPLE`、所有 `userId` 为启用状态且严格落在对应 `candidateScope` 内；
  - 将校验通过的映射持久化至 `wf_instance.selected_assignees_json`（退回至中间审批节点重走时沿用该快照，退回至 `START` 发起人修改重提时允许重新预览与调整）。

### 4.3 退回任意历史已通过节点（`RETURN`）完整算法
1. **可退回目标列表接口**：`GET /api/workflows/tasks/{taskId}/return-targets`
   - 固定包含 `START`（退回发起人）；
   - 从 `wf_action_log` / `wf_task` 提取当前流程实例中**当前有效路径上已完成（`APPROVED` / `DONE`）的节点**（按最近一次通过时间排序去重，排除已被跳过的支路节点与当前节点本身）。
   - 支持针对 `EXPORT` 节点：当 `allowReturn = true` 且未最终交付归档时，导出人也可退回至发起人或上游审批节点。
2. **退回执行事务（`@Transactional(rollbackFor = Exception.class)`）**：
   - 乐观锁更新当前任务为 `RETURNED`（校验 `status = 'PENDING'` 且 `version` 匹配），取消当前节点其余 `PENDING`/`WAITING` 任务为 `CANCELED`；
   - 若正在退回的是 `EXPORT` 节点，释放已认领锁定并撤销未发布导出任务草稿状态；
   - `wf_instance.round_no = round_no + 1`；保留历史所有轮次 `wf_task`（**严禁物理删除**）；
   - 写 `wf_action_log`（`action = 'RETURN'`, `node_id = 当前`, `target_node_id = 目标`）；
   - **目标为 `START`**：实例置 `RETURNED`、工单置 `已退回`（区分于 `已驳回`），清除 `return_resume_node_id`；申请人修改表单重新提交时，`round_no + 1`，按原绑定流程版本重新计算条件分支并验证 `selectedAssignees`。
   - **目标为历史 `APPROVER`/`EXPORT` 节点**：实例置 `RUNNING`、`current_node_id = targetNodeId`，重新为目标节点创建 `round_no` 新任务（若目标是 `INITIATOR_SELECT`，直接取 `selected_assignees_json`）：
     - **`REPLAY_PATH`（默认，合规优先）**：目标节点通过后，按流程树顺序重新流转后续节点；
     - **`RETURN_TO_CURRENT`（节点可选开关）**：记录 `return_resume_node_id = currentNodeId`，目标节点通过后直接跳回 `return_resume_node_id` 并清空该字段。

### 4.4 `EXPORT` 节点自由编排与工单状态联动

| 运行时事件 | 工单状态（`data_request.status`） | 导出文件可见性（`release_status`） |
| :--- | :--- | :--- |
| 进入 `APPROVER` 节点 | `审批中` | 尚未交付的文件维持原状态 |
| 进入 `EXPORT` 节点（未认领） | `待导出` | — |
| 导出人认领 `EXPORT` 任务 | `导出处理中` | — |
| 导出节点完成（`releaseTiming = ON_NODE_COMPLETE`） | 若后续无节点 → `待下载`；若后续还有 `APPROVER` → `审批中` | 立即置 `RELEASED`（申请人可下载） |
| 导出节点完成（`releaseTiming = ON_FLOW_END`） | 若后续还有 `APPROVER`（如安全复核）→ `审批中` | 置 `PENDING_REVIEW`（申请人**暂不可下载**，复核人可预览核验） |
| 流程到达终点 `END` | 若存在导出文件 → `待下载`（或按策略自动归档）；若全流程 0 个 `EXPORT` 节点 → `已完成` | 将所有 `PENDING_REVIEW` 文件统一置 `RELEASED` 并通知申请人 |

### 4.5 会签/或签/依次、转交、撤回、空兜底与并发锁
- **或签（`OR`）**：1 人同意即取消同节点其余 `PENDING` 并推进；1 人驳回即短路驳回。
- **会签（`AND`）**：全员同意才推进；任 1 人驳回即短路驳回。
- **依次审批（`SEQ`）**：按 `seq_no` 依次激活（当前仅 1 条 `PENDING`，其余 `WAITING`）。
- **审批人为空兜底（`emptyPolicy`）**：`AUTO_PASS`（跳过并写日志）/ `TRANSFER_ADMIN`（转 `fallbackUserIds`）/ `BLOCK`（阻断提交或报错）。
- **转交（`TRANSFER`）**：原任务置 `TRANSFERRED`，同级新建 `PENDING` 任务并记录 `from_user_id`。
- **撤回（`WITHDRAW`）**：默认仅首个节点无人作出处理前允许申请人直接撤回。
- **并发防重**：审批、认领、退回、转交一律走 `WHERE id = ? AND status = 'PENDING' AND version = ?` 条件更新，影响行数 `!= 1` 即抛 `BusinessException`。
- **P1 预留加签（`ADD_SIGN`）**：通过 `wf_task.parent_task_id` 与 `seq_no` 支持前加签/后加签，无需改表结构。

---

## 5. 发布前静态合法性校验（前后端双重执行）

草稿允许暂不完整，但**点击「发布」时必须全部通过**：
1. 根节点必须为 `START`，且全树 `nodeId` 全局唯一；
2. 每个 `APPROVER` 节点规则合法：若 `ROLE`/`USERS`/`DEPT` 类型则对应集合非空；若 `INITIATOR_SELECT` 且 `candidateScope != ALL` 则候选范围集合非空；若 `emptyPolicy == TRANSFER_ADMIN` 则 `fallbackUserIds` 非空；
3. 每个 `EXPORT` 节点规则合法：若 `CLAIM_POOL` 则 `roleIds` 非空；若 `ASSIGNED` 则 `userIds` 非空；若 `INITIATOR_SELECT` 则候选范围合法；
4. 每个 `ROUTE` 节点至少包含 2 条 `CONDITION` 分支，有且仅有 1 条 `isDefault = true` 且位于末尾；所有非默认分支至少有 1 条完整规则；
5. 不再强制末尾必须有 `EXPORT` 节点（允许 0、1 或多个 `EXPORT` 节点分布在任意位置）。

---

## 6. 前端设计器实现方案（严格 1:1 对齐钉钉 OA 审批后台）

- **不使用 `@xyflow/vue`**：纵向审批树采用**纯 Vue 递归组件 + Flexbox + `1px` CSS 连接线与实心下箭头 `▾`**实现（外层分支线采用首尾列 `left/right: 50%` 截断方案，零额外重型依赖、自动居中对称、增删节点即时重排）。
- **视觉与交互硬约束**：
  - **顶栏**：`< 返回` + 应用图标与流程名 + 居中 4 步页签（`1 基础设置 / 2 表单设计 / 3 流程设计 / 4 高级设置`）+ 右侧 `预览路径`、`JSON`、`保 存`、`发 布`；
  - **画布**：纯净平坦背景（**无点阵网格**），右上角浮层缩放胶囊 `− 100% +`（50%～150%），无底部图例条，终点为灰点 + `流程结束`；
  - **卡片（`220px` 宽，无英文枚举标签，右侧 `>`、悬停 `×`）**：发起人 `#576A95`、审批人 `#FF943E`、抄送人 `#3296FA`、数据导出 `#10B981`（画布/卡片表面/边框/抽屉使用 Semantic Token 适配浅/暗黑模式，仅节点头色条与条件绿字 `#15BC83` 保留钉钉功能色）；
  - **条件分支**：白底卡片配绿色 `条件N` + 右上 `优先级N` + **左右边缘悬停 `‹` / `›` 调序**，顶部轨道居中白底胶囊 `添加条件`；删除至少于 2 条条件时自动收拢路由；
  - **添加节点弹窗**：点击蓝色圆形 **`+`** **横向弹出 4 个圆形图标按钮**（`审批人` / `抄送人` / `条件分支` / `数据导出`）；
  - **右侧配置抽屉（`520px` 宽，Overlay 悬浮覆盖）**：顶部可编辑节点名；审批人采用经典 3 列单选网格（`指定成员 / 发起人自选 / 主管 / 角色 / 科室负责人 / 数据源负责人`）+ 纵向 `依次审批 / 会签 / 或签` + `审批人为空时` + `退回设置`；导出节点采用派单方式网格 + 开放下载时机 + 允许退回。
- **模块拆分**（遵守 `frontend/docs/FRONTEND_SPEC.md`）：
  - `src/views/workflow/definitions/index.vue`：流程定义列表（`PageContainer` + `ProTable`，含新增/编辑/复制/发布/停用/版本历史/删除）
  - `src/views/workflow/definitions/designer.vue`：独立全宽设计器页（钉钉 4 步顶栏 + 右上角缩放浮层 + 纯净居中画布）
  - `components/NodeWrap.vue`：递归树渲染核心（含 `1px` 连接线、实心下箭头 `▾`、`220px` 钉钉色条卡片与条件分支边缘调序）
  - `components/AddNodePopover.vue`：横向 4 圆形图标弹窗（`审批人 / 抄送人 / 条件分支 / 数据导出`）
  - `components/NodeConfigDrawer.vue`：`520px` 右侧 Overlay 悬浮配置抽屉（钉钉 3 列单选网格 + 纵向审批方式 + `INITIATOR_SELECT` 范围 + 退回模式 + `releaseTiming`）
  - `components/ConditionBuilder.vue`：结构化条件规则编辑器
  - `components/FlowTimeline.vue`：供申请详情、审批抽屉、归档记录复用的纵向审批轨迹与提单路径模拟预览组件
