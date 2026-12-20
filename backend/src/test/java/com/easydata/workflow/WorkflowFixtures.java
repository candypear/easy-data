package com.easydata.workflow;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Map;

/**
 * 工作流单测公用的节点树 JSON 夹具（START → 自选审批 → 条件路由[明文敏感→导出(流程末放行)→安全复核 | 默认→导出(节点完成即放行)] → 抄送）
 *
 * @author wzq
 * @date 2026-12-20
 */
final class WorkflowFixtures {

    static final ObjectMapper MAPPER = new ObjectMapper();

    private WorkflowFixtures() {
    }

    static final String FULL_FLOW = """
            {
              "nodeId": "start_1", "nodeType": "START", "nodeName": "发起人",
              "config": {"scopeType": "ALL"},
              "childNode": {
                "nodeId": "appr_pi", "nodeType": "APPROVER", "nodeName": "课题负责人审批",
                "config": {
                  "assigneeType": "INITIATOR_SELECT", "selectMode": "SINGLE", "selectRequired": true,
                  "candidateScope": {"scopeType": "ROLE", "roleIds": [20]},
                  "multiMode": "OR", "emptyPolicy": "BLOCK", "returnMode": "REPLAY_PATH"
                },
                "childNode": {
                  "nodeId": "route_sens", "nodeType": "ROUTE", "nodeName": "敏感级别分流",
                  "conditionNodes": [
                    {
                      "nodeId": "cond_plain", "nodeType": "CONDITION", "nodeName": "含明文敏感信息",
                      "priority": 1, "isDefault": false,
                      "config": {"logic": "OR", "rules": [
                        {"field": "sensitiveLevel", "op": "EQ", "value": "PLAIN"},
                        {"field": "purposeType", "op": "EQ", "value": "RESEARCH"}
                      ]},
                      "childNode": {
                        "nodeId": "export_plain", "nodeType": "EXPORT", "nodeName": "信息科取数导出",
                        "config": {"dispatchMode": "CLAIM_POOL", "roleIds": [13],
                                   "releaseTiming": "ON_FLOW_END", "allowReturn": true,
                                   "emptyPolicy": "TRANSFER_ADMIN", "fallbackUserIds": [1]},
                        "childNode": {
                          "nodeId": "appr_review", "nodeType": "APPROVER", "nodeName": "数据安全复核",
                          "config": {"assigneeType": "ROLE", "roleIds": [11], "multiMode": "AND",
                                     "emptyPolicy": "BLOCK", "returnMode": "REPLAY_PATH"},
                          "childNode": null
                        }
                      }
                    },
                    {
                      "nodeId": "cond_default", "nodeType": "CONDITION", "nodeName": "默认分支",
                      "priority": 2, "isDefault": true, "config": {},
                      "childNode": {
                        "nodeId": "export_normal", "nodeType": "EXPORT", "nodeName": "数据导出执行",
                        "config": {"dispatchMode": "DATASOURCE_OWNER", "releaseTiming": "ON_NODE_COMPLETE",
                                   "allowReturn": true, "emptyPolicy": "TRANSFER_ADMIN", "fallbackUserIds": [1]},
                        "childNode": null
                      }
                    }
                  ],
                  "childNode": {
                    "nodeId": "cc_archive", "nodeType": "CC", "nodeName": "抄送归档管理员",
                    "config": {"ccType": "ROLE", "roleIds": [12]},
                    "childNode": null
                  }
                }
              }
            }
            """;

    static FlowNode fullFlow() {
        return WorkflowTreeUtils.parse(FULL_FLOW, MAPPER);
    }

    static List<String> pathIds(List<FlowNode> path) {
        return path.stream().map(FlowNode::getNodeId).toList();
    }

    static Map<String, Object> form(String key, Object value) {
        return Map.of(key, value);
    }
}
