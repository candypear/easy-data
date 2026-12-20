package com.easydata.workflow;

import com.easydata.vo.WfValidateResultVO;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 发布前静态合法性校验器单测
 *
 * @author wzq
 * @date 2026-12-20
 */
class WorkflowValidatorTest {

    private final WorkflowValidator validator = new WorkflowValidator();

    private WfValidateResultVO check(String json) {
        return validator.validate(WorkflowTreeUtils.parse(json, WorkflowFixtures.MAPPER));
    }

    private boolean hasError(WfValidateResultVO vo, String keyword) {
        return vo.getErrors().stream().anyMatch(e -> e.getMessage().contains(keyword));
    }

    @Test
    void fullFixtureFlowShouldBeValid() {
        WfValidateResultVO vo = validator.validate(WorkflowFixtures.fullFlow());
        assertTrue(vo.isValid(), () -> "unexpected errors: " + vo.getErrors().stream().map(WfValidateResultVO.ValidationError::getMessage).toList());
    }

    @Test
    void flowWithoutExportNodeShouldBeValid() {
        WfValidateResultVO vo = check("""
                {"nodeId":"s","nodeType":"START","nodeName":"发起人","config":{},
                 "childNode":{"nodeId":"a1","nodeType":"APPROVER","nodeName":"审批","config":{"assigneeType":"USERS","userIds":[2]},"childNode":null}}
                """);
        assertTrue(vo.isValid());
    }

    @Test
    void shouldRejectNonStartRootAndDuplicateNodeIds() {
        WfValidateResultVO vo = check("""
                {"nodeId":"x","nodeType":"APPROVER","nodeName":"审批","config":{"assigneeType":"USERS","userIds":[2]},
                 "childNode":{"nodeId":"x","nodeType":"APPROVER","nodeName":"审批2","config":{"assigneeType":"USERS","userIds":[2]},"childNode":null}}
                """);
        assertFalse(vo.isValid());
        assertTrue(hasError(vo, "START"));
        assertTrue(hasError(vo, "重复"));
    }

    @Test
    void shouldRejectIncompleteApproverAndExportConfigs() {
        WfValidateResultVO vo = check("""
                {"nodeId":"s","nodeType":"START","nodeName":"发起人","config":{},
                 "childNode":{"nodeId":"a1","nodeType":"APPROVER","nodeName":"角色审批","config":{"assigneeType":"ROLE","roleIds":[]},
                  "childNode":{"nodeId":"a2","nodeType":"APPROVER","nodeName":"自选审批","config":{"assigneeType":"INITIATOR_SELECT","candidateScope":{"scopeType":"ROLE","roleIds":[]}},
                   "childNode":{"nodeId":"a3","nodeType":"APPROVER","nodeName":"兜底审批","config":{"assigneeType":"USERS","userIds":[1],"emptyPolicy":"TRANSFER_ADMIN"},
                    "childNode":{"nodeId":"e1","nodeType":"EXPORT","nodeName":"认领池导出","config":{"dispatchMode":"CLAIM_POOL","roleIds":[]},
                     "childNode":{"nodeId":"e2","nodeType":"EXPORT","nodeName":"指定导出","config":{"dispatchMode":"ASSIGNED","userIds":[]},"childNode":null}}}}}}
                """);
        assertFalse(vo.isValid());
        assertTrue(hasError(vo, "审批角色"));
        assertTrue(hasError(vo, "roleIds 不能为空"));
        assertTrue(hasError(vo, "fallbackUserIds"));
        assertTrue(hasError(vo, "认领池模式"));
        assertTrue(hasError(vo, "指定执行人模式"));
    }

    @Test
    void shouldValidateRouteStructure() {
        // 仅 1 条分支
        WfValidateResultVO one = check("""
                {"nodeId":"s","nodeType":"START","nodeName":"发起人","config":{},
                 "childNode":{"nodeId":"r","nodeType":"ROUTE","nodeName":"路由",
                  "conditionNodes":[{"nodeId":"c1","nodeType":"CONDITION","nodeName":"默认","isDefault":true,"config":{},"childNode":null}],
                  "childNode":null}}
                """);
        assertTrue(hasError(one, "至少需要包含 2 条"));

        // 默认分支不在末尾 / 非默认分支缺规则
        WfValidateResultVO bad = check("""
                {"nodeId":"s","nodeType":"START","nodeName":"发起人","config":{},
                 "childNode":{"nodeId":"r","nodeType":"ROUTE","nodeName":"路由",
                  "conditionNodes":[
                    {"nodeId":"c1","nodeType":"CONDITION","nodeName":"默认","isDefault":true,"config":{},"childNode":null},
                    {"nodeId":"c2","nodeType":"CONDITION","nodeName":"空规则","priority":2,"isDefault":false,"config":{"logic":"AND","rules":[]},"childNode":null}],
                  "childNode":null}}
                """);
        assertTrue(hasError(bad, "末尾"));
        assertTrue(hasError(bad, "至少需要配置 1 条条件规则"));

        // 不支持的操作符
        WfValidateResultVO op = check("""
                {"nodeId":"s","nodeType":"START","nodeName":"发起人","config":{},
                 "childNode":{"nodeId":"r","nodeType":"ROUTE","nodeName":"路由",
                  "conditionNodes":[
                    {"nodeId":"c1","nodeType":"CONDITION","nodeName":"表达式","priority":1,"isDefault":false,
                     "config":{"logic":"AND","rules":[{"field":"a","op":"SPEL","value":"1"}]},"childNode":null},
                    {"nodeId":"c2","nodeType":"CONDITION","nodeName":"默认","isDefault":true,"config":{},"childNode":null}],
                  "childNode":null}}
                """);
        assertTrue(hasError(op, "不支持的操作符"));
    }
}
