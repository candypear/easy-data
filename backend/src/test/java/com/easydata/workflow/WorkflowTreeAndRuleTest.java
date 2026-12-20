package com.easydata.workflow;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 白名单条件求值器与节点树确定性寻址单测
 *
 * @author wzq
 * @date 2026-12-20
 */
class WorkflowTreeAndRuleTest {

    private static Map<String, Object> rule(String field, String op, Object value) {
        Map<String, Object> m = new HashMap<>();
        m.put("field", field);
        m.put("op", op);
        m.put("value", value);
        return m;
    }

    @Test
    void shouldEvaluateAllWhitelistedOperatorsAndLogic() {
        Map<String, Object> form = Map.of("level", "PLAIN", "amount", 3, "tags", List.of("a", "b"), "note", "");

        assertTrue(ConditionRuleEvaluator.evaluate(
                Map.of("logic", "AND", "rules", List.of(rule("level", "EQ", "plain"), rule("amount", "EQ", 3))), form));
        assertTrue(ConditionRuleEvaluator.evaluate(
                Map.of("logic", "AND", "rules", List.of(rule("level", "NEQ", "NONE"))), form));
        assertTrue(ConditionRuleEvaluator.evaluate(
                Map.of("logic", "AND", "rules", List.of(rule("level", "IN", List.of("PLAIN", "MASKED")))), form));
        assertTrue(ConditionRuleEvaluator.evaluate(
                Map.of("logic", "AND", "rules", List.of(rule("level", "NOT_IN", List.of("NONE")))), form));
        assertTrue(ConditionRuleEvaluator.evaluate(
                Map.of("logic", "AND", "rules", List.of(rule("tags", "CONTAINS", "b"))), form));
        assertTrue(ConditionRuleEvaluator.evaluate(
                Map.of("logic", "AND", "rules", List.of(rule("note", "IS_EMPTY", null), rule("level", "NOT_EMPTY", null))), form));

        // AND 短路失败、OR 命中其一
        assertFalse(ConditionRuleEvaluator.evaluate(
                Map.of("logic", "AND", "rules", List.of(rule("level", "EQ", "PLAIN"), rule("amount", "EQ", 99))), form));
        assertTrue(ConditionRuleEvaluator.evaluate(
                Map.of("logic", "OR", "rules", List.of(rule("level", "EQ", "NONE"), rule("amount", "EQ", 3))), form));
    }

    @Test
    void shouldRejectUnknownOperatorsAndNeverExecuteScripts() {
        Map<String, Object> form = Map.of("level", "PLAIN");
        // 未知操作符一律视为不命中（Fail-Closed），不得有任何表达式执行
        assertFalse(ConditionRuleEvaluator.evaluate(
                Map.of("logic", "AND", "rules", List.of(rule("level", "T(java.lang.Runtime).getRuntime()", "x"))), form));
        assertFalse(ConditionRuleEvaluator.evaluate(Map.of("logic", "AND", "rules", List.of()), form));
        assertFalse(ConditionRuleEvaluator.evaluate(Map.of(), form));
    }

    @Test
    void shouldRouteByPriorityAndFallBackToDefaultBranchThenMergeToRouteChild() {
        FlowNode root = WorkflowFixtures.fullFlow();

        List<FlowNode> plainPath = WorkflowTreeUtils.simulatePath(root, Map.of("sensitiveLevel", "PLAIN"));
        assertEquals(List.of("start_1", "appr_pi", "export_plain", "appr_review", "cc_archive"),
                WorkflowFixtures.pathIds(plainPath));

        List<FlowNode> researchPath = WorkflowTreeUtils.simulatePath(root, Map.of("purposeType", "RESEARCH"));
        assertEquals("export_plain", researchPath.get(2).getNodeId());

        List<FlowNode> defaultPath = WorkflowTreeUtils.simulatePath(root, Map.of("sensitiveLevel", "MASKED"));
        assertEquals(List.of("start_1", "appr_pi", "export_normal", "cc_archive"),
                WorkflowFixtures.pathIds(defaultPath));
    }

    @Test
    void findNextNodeShouldReturnNullAtFlowEndAndClimbOutOfBranches() {
        FlowNode root = WorkflowFixtures.fullFlow();
        Map<String, Object> form = Map.of("sensitiveLevel", "NONE");

        // 默认分支内最后一个节点完成后，应回到 ROUTE.childNode（抄送）
        FlowNode afterExport = WorkflowTreeUtils.findNextNode(root, "export_normal", form);
        assertEquals("cc_archive", afterExport.getNodeId());
        // 主干末尾 -> 流程终点
        assertNull(WorkflowTreeUtils.findNextNode(root, "cc_archive", form));
    }

    @Test
    void shouldSupportFlowWithZeroExportNodes() {
        String pureApproval = """
                {"nodeId":"s","nodeType":"START","nodeName":"发起人","config":{},
                 "childNode":{"nodeId":"a1","nodeType":"APPROVER","nodeName":"科主任","config":{"assigneeType":"DEPT_LEADER"},"childNode":null}}
                """;
        FlowNode root = WorkflowTreeUtils.parse(pureApproval, WorkflowFixtures.MAPPER);
        List<FlowNode> path = WorkflowTreeUtils.simulatePath(root, Map.of());
        assertEquals(List.of("s", "a1"), WorkflowFixtures.pathIds(path));
        assertTrue(path.stream().noneMatch(n -> FlowNode.TYPE_EXPORT.equals(n.getNodeType())));
    }

    @Test
    void shouldSupportMultipleSequentialExportNodes() {
        String multi = """
                {"nodeId":"s","nodeType":"START","nodeName":"发起人","config":{},
                 "childNode":{"nodeId":"e1","nodeType":"EXPORT","nodeName":"库A导出","config":{"dispatchMode":"CLAIM_POOL","roleIds":[1]},
                  "childNode":{"nodeId":"a1","nodeType":"APPROVER","nodeName":"复核","config":{"assigneeType":"USERS","userIds":[1]},
                   "childNode":{"nodeId":"e2","nodeType":"EXPORT","nodeName":"库B导出","config":{"dispatchMode":"CLAIM_POOL","roleIds":[1]},"childNode":null}}}}
                """;
        FlowNode root = WorkflowTreeUtils.parse(multi, WorkflowFixtures.MAPPER);
        assertEquals(List.of("s", "e1", "a1", "e2"),
                WorkflowFixtures.pathIds(WorkflowTreeUtils.simulatePath(root, Map.of())));
    }
}
