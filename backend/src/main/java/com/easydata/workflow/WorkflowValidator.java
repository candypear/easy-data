package com.easydata.workflow;

import com.easydata.vo.WfValidateResultVO;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 流程发布前静态合法性校验器（严格对齐 docs/workflow-engine.md 第 5 节 5 条规则）
 *
 * @author wzq
 * @date 2026-12-20
 */
@Component
public class WorkflowValidator {

    private static final Set<String> VALID_ASSIGNEE_TYPES = Set.of(
            "USERS", "ROLE", "DEPT", "DEPT_LEADER", "DIRECT_LEADER", "DATASOURCE_OWNER", "INITIATOR_SELECT"
    );

    private static final Set<String> VALID_MULTI_MODES = Set.of("OR", "AND", "SEQ");
    private static final Set<String> VALID_EMPTY_POLICIES = Set.of("AUTO_PASS", "TRANSFER_ADMIN", "BLOCK");
    private static final Set<String> VALID_DISPATCH_MODES = Set.of(
            "CLAIM_POOL", "ASSIGNED", "DATASOURCE_OWNER", "INITIATOR_SELECT"
    );
    private static final Set<String> VALID_RELEASE_TIMINGS = Set.of("ON_NODE_COMPLETE", "ON_FLOW_END");
    private static final Set<String> VALID_CANDIDATE_SCOPES = Set.of("ALL", "ROLE", "DEPT", "USERS");

    /**
     * 校验整棵流程节点树；不再强制末尾必须有 EXPORT 节点（允许 0、1 或多个 EXPORT 节点自由编排）
     */
    public WfValidateResultVO validate(FlowNode root) {
        List<WfValidateResultVO.ValidationError> errors = new ArrayList<>();
        if (root == null) {
            errors.add(new WfValidateResultVO.ValidationError("root", "流程节点树不能为空"));
            return WfValidateResultVO.of(errors);
        }
        if (!FlowNode.TYPE_START.equalsIgnoreCase(root.getNodeType())) {
            errors.add(new WfValidateResultVO.ValidationError(root.getNodeId(), "根节点必须为 START（发起人）节点"));
        }

        Set<String> seenIds = new HashSet<>();
        validateNodeRecursive(root, true, seenIds, errors);

        return WfValidateResultVO.of(errors);
    }

    private void validateNodeRecursive(FlowNode node, boolean isRoot, Set<String> seenIds,
                                       List<WfValidateResultVO.ValidationError> errors) {
        if (node == null) {
            return;
        }
        String nodeId = node.getNodeId();
        if (!StringUtils.hasText(nodeId)) {
            errors.add(new WfValidateResultVO.ValidationError("", "存在缺少 nodeId 的节点"));
        } else if (!seenIds.add(nodeId)) {
            errors.add(new WfValidateResultVO.ValidationError(nodeId, "存在重复的 nodeId：" + nodeId));
        }

        String nodeType = node.getNodeType() == null ? "" : node.getNodeType().trim().toUpperCase();
        switch (nodeType) {
            case FlowNode.TYPE_START -> {
                if (!isRoot) {
                    errors.add(new WfValidateResultVO.ValidationError(nodeId, "START 节点只能作为流程根节点"));
                }
            }
            case FlowNode.TYPE_APPROVER -> validateApprover(node, errors);
            case FlowNode.TYPE_EXPORT -> validateExport(node, errors);
            case FlowNode.TYPE_CC -> validateCc(node, errors);
            case FlowNode.TYPE_ROUTE -> validateRoute(node, seenIds, errors);
            case FlowNode.TYPE_CONDITION -> errors.add(
                    new WfValidateResultVO.ValidationError(nodeId, "CONDITION 节点仅允许位于 ROUTE.conditionNodes 下"));
            default -> errors.add(
                    new WfValidateResultVO.ValidationError(nodeId, "不支持的节点类型：" + node.getNodeType()));
        }

        if (node.getChildNode() != null) {
            validateNodeRecursive(node.getChildNode(), false, seenIds, errors);
        }
    }

    private void validateApprover(FlowNode node, List<WfValidateResultVO.ValidationError> errors) {
        String nodeId = node.getNodeId();
        String name = StringUtils.hasText(node.getNodeName()) ? node.getNodeName() : nodeId;
        String assigneeType = node.configString("assigneeType", "").toUpperCase();
        if (!VALID_ASSIGNEE_TYPES.contains(assigneeType)) {
            errors.add(new WfValidateResultVO.ValidationError(nodeId, "审批节点【" + name + "】缺少有效的审批人类型"));
            return;
        }

        switch (assigneeType) {
            case "USERS" -> {
                if (node.configLongList("userIds").isEmpty()) {
                    errors.add(new WfValidateResultVO.ValidationError(nodeId, "审批节点【" + name + "】未配置指定审批成员"));
                }
            }
            case "ROLE" -> {
                if (node.configLongList("roleIds").isEmpty()) {
                    errors.add(new WfValidateResultVO.ValidationError(nodeId, "审批节点【" + name + "】未配置审批角色"));
                }
            }
            case "DEPT" -> {
                if (node.configLongList("deptIds").isEmpty()) {
                    errors.add(new WfValidateResultVO.ValidationError(nodeId, "审批节点【" + name + "】未配置审批科室"));
                }
            }
            case "INITIATOR_SELECT" -> validateCandidateScope(nodeId, "审批节点【" + name + "】",
                    node.configMap("candidateScope"), errors);
            default -> {
                // DEPT_LEADER / DIRECT_LEADER / DATASOURCE_OWNER 动态解析
            }
        }

        String multiMode = node.configString("multiMode", "OR").toUpperCase();
        if (!VALID_MULTI_MODES.contains(multiMode)) {
            errors.add(new WfValidateResultVO.ValidationError(nodeId, "审批节点【" + name + "】多人审批方式无效：" + multiMode));
        }

        String emptyPolicy = node.configString("emptyPolicy", "BLOCK").toUpperCase();
        if (!VALID_EMPTY_POLICIES.contains(emptyPolicy)) {
            errors.add(new WfValidateResultVO.ValidationError(nodeId, "审批节点【" + name + "】空审批人兜底策略无效：" + emptyPolicy));
        } else if ("TRANSFER_ADMIN".equals(emptyPolicy) && node.configLongList("fallbackUserIds").isEmpty()) {
            errors.add(new WfValidateResultVO.ValidationError(nodeId, "审批节点【" + name + "】开启转交兜底时必须配置 fallbackUserIds"));
        }
    }

    private void validateExport(FlowNode node, List<WfValidateResultVO.ValidationError> errors) {
        String nodeId = node.getNodeId();
        String name = StringUtils.hasText(node.getNodeName()) ? node.getNodeName() : nodeId;
        String dispatchMode = node.configString("dispatchMode", "").toUpperCase();
        if (!VALID_DISPATCH_MODES.contains(dispatchMode)) {
            errors.add(new WfValidateResultVO.ValidationError(nodeId, "导出节点【" + name + "】缺少有效的派单方式"));
            return;
        }
        switch (dispatchMode) {
            case "CLAIM_POOL" -> {
                if (node.configLongList("roleIds").isEmpty()) {
                    errors.add(new WfValidateResultVO.ValidationError(nodeId, "导出节点【" + name + "】认领池模式必须配置候选角色 roleIds"));
                }
            }
            case "ASSIGNED" -> {
                if (node.configLongList("userIds").isEmpty()) {
                    errors.add(new WfValidateResultVO.ValidationError(nodeId, "导出节点【" + name + "】指定执行人模式必须配置 userIds"));
                }
            }
            case "INITIATOR_SELECT" -> validateCandidateScope(nodeId, "导出节点【" + name + "】",
                    node.configMap("candidateScope"), errors);
            default -> {
                // DATASOURCE_OWNER 动态解析
            }
        }

        String releaseTiming = node.configString("releaseTiming", "ON_NODE_COMPLETE").toUpperCase();
        if (!VALID_RELEASE_TIMINGS.contains(releaseTiming)) {
            errors.add(new WfValidateResultVO.ValidationError(nodeId, "导出节点【" + name + "】开放下载时机配置无效：" + releaseTiming));
        }

        String emptyPolicy = node.configString("emptyPolicy", "TRANSFER_ADMIN").toUpperCase();
        if ("TRANSFER_ADMIN".equals(emptyPolicy) && !"CLAIM_POOL".equals(dispatchMode)
                && node.configLongList("fallbackUserIds").isEmpty()) {
            errors.add(new WfValidateResultVO.ValidationError(nodeId, "导出节点【" + name + "】开启转交兜底时必须配置 fallbackUserIds"));
        }
    }

    private void validateCc(FlowNode node, List<WfValidateResultVO.ValidationError> errors) {
        String nodeId = node.getNodeId();
        String name = StringUtils.hasText(node.getNodeName()) ? node.getNodeName() : nodeId;
        String ccType = node.configString("ccType", "USERS").toUpperCase();
        switch (ccType) {
            case "USERS" -> {
                if (node.configLongList("userIds").isEmpty()) {
                    errors.add(new WfValidateResultVO.ValidationError(nodeId, "抄送节点【" + name + "】未配置抄送人员"));
                }
            }
            case "ROLE" -> {
                if (node.configLongList("roleIds").isEmpty()) {
                    errors.add(new WfValidateResultVO.ValidationError(nodeId, "抄送节点【" + name + "】未配置抄送角色"));
                }
            }
            case "DEPT" -> {
                if (node.configLongList("deptIds").isEmpty()) {
                    errors.add(new WfValidateResultVO.ValidationError(nodeId, "抄送节点【" + name + "】未配置抄送科室"));
                }
            }
            case "STARTER", "DEPT_LEADER" -> {
                // 动态解析
            }
            default -> errors.add(new WfValidateResultVO.ValidationError(nodeId, "抄送节点【" + name + "】抄送类型无效：" + ccType));
        }
    }

    @SuppressWarnings("unchecked")
    private void validateRoute(FlowNode route, Set<String> seenIds, List<WfValidateResultVO.ValidationError> errors) {
        String routeId = route.getNodeId();
        List<FlowNode> branches = route.getConditionNodes();
        if (branches == null || branches.size() < 2) {
            errors.add(new WfValidateResultVO.ValidationError(routeId, "条件路由节点至少需要包含 2 条条件分支"));
            return;
        }
        int defaultCount = 0;
        int defaultIndex = -1;
        for (int i = 0; i < branches.size(); i++) {
            FlowNode branch = branches.get(i);
            String branchId = branch.getNodeId();
            if (!StringUtils.hasText(branchId)) {
                errors.add(new WfValidateResultVO.ValidationError(routeId, "条件分支缺少 nodeId"));
            } else if (!seenIds.add(branchId)) {
                errors.add(new WfValidateResultVO.ValidationError(branchId, "存在重复的条件分支 nodeId：" + branchId));
            }
            if (!FlowNode.TYPE_CONDITION.equalsIgnoreCase(branch.getNodeType())) {
                errors.add(new WfValidateResultVO.ValidationError(branchId, "ROUTE 的子节点必须为 CONDITION 类型"));
            }
            boolean isDef = Boolean.TRUE.equals(branch.getIsDefault());
            if (isDef) {
                defaultCount++;
                defaultIndex = i;
            } else {
                // 非默认分支必须至少有 1 条完整规则
                Object rawRules = branch.safeConfig().get("rules");
                if (!(rawRules instanceof List<?> rules) || rules.isEmpty()) {
                    errors.add(new WfValidateResultVO.ValidationError(branchId,
                            "非默认条件分支【" + branch.getNodeName() + "】至少需要配置 1 条条件规则"));
                } else {
                    for (Object rObj : rules) {
                        if (!(rObj instanceof Map<?, ?> rMap)) {
                            errors.add(new WfValidateResultVO.ValidationError(branchId, "条件规则格式错误"));
                            continue;
                        }
                        Map<String, Object> rule = (Map<String, Object>) rMap;
                        String field = rule.get("field") == null ? "" : String.valueOf(rule.get("field")).trim();
                        String op = rule.get("op") == null ? "" : String.valueOf(rule.get("op")).trim().toUpperCase();
                        if (!StringUtils.hasText(field)) {
                            errors.add(new WfValidateResultVO.ValidationError(branchId,
                                    "条件分支【" + branch.getNodeName() + "】存在未选择字段的规则"));
                        }
                        if (!ConditionRuleEvaluator.SUPPORTED_OPS.contains(op)) {
                            errors.add(new WfValidateResultVO.ValidationError(branchId,
                                    "条件分支【" + branch.getNodeName() + "】包含不支持的操作符：" + op));
                        }
                        if (!"IS_EMPTY".equals(op) && !"NOT_EMPTY".equals(op)
                                && (rule.get("value") == null || String.valueOf(rule.get("value")).isBlank())) {
                            errors.add(new WfValidateResultVO.ValidationError(branchId,
                                    "条件分支【" + branch.getNodeName() + "】规则缺少比较值"));
                        }
                    }
                }
            }
            if (branch.getChildNode() != null) {
                validateNodeRecursive(branch.getChildNode(), false, seenIds, errors);
            }
        }
        if (defaultCount != 1) {
            errors.add(new WfValidateResultVO.ValidationError(routeId, "条件路由必须有且仅有 1 条默认兜底分支（isDefault = true）"));
        } else if (defaultIndex != branches.size() - 1) {
            errors.add(new WfValidateResultVO.ValidationError(routeId, "默认兜底分支必须位于条件分支列表末尾"));
        }
    }

    private void validateCandidateScope(String nodeId, String label, Map<String, Object> scope,
                                        List<WfValidateResultVO.ValidationError> errors) {
        if (scope == null || scope.isEmpty()) {
            errors.add(new WfValidateResultVO.ValidationError(nodeId, label + "发起人自选模式缺少 candidateScope 配置"));
            return;
        }
        String scopeType = scope.get("scopeType") == null ? "" : String.valueOf(scope.get("scopeType")).trim().toUpperCase();
        if (!VALID_CANDIDATE_SCOPES.contains(scopeType)) {
            errors.add(new WfValidateResultVO.ValidationError(nodeId, label + "候选人范围类型无效：" + scopeType));
            return;
        }
        switch (scopeType) {
            case "ROLE" -> {
                if (FlowNode.extractLongList(scope.get("roleIds")).isEmpty()) {
                    errors.add(new WfValidateResultVO.ValidationError(nodeId, label + "按角色限定候选人时 roleIds 不能为空"));
                }
            }
            case "DEPT" -> {
                if (FlowNode.extractLongList(scope.get("deptIds")).isEmpty()) {
                    errors.add(new WfValidateResultVO.ValidationError(nodeId, label + "按科室限定候选人时 deptIds 不能为空"));
                }
            }
            case "USERS" -> {
                if (FlowNode.extractLongList(scope.get("userIds")).isEmpty()) {
                    errors.add(new WfValidateResultVO.ValidationError(nodeId, label + "按固定名单限定候选人时 userIds 不能为空"));
                }
            }
            default -> {
                // ALL 无需额外集合
            }
        }
    }
}
