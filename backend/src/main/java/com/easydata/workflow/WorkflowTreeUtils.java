package com.easydata.workflow;

import com.easydata.exception.BusinessException;
import com.easydata.common.ResultCode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 递归节点树确定性寻址与路径演算工具（无内存递归状态依赖）
 *
 * @author wzq
 * @date 2026-12-20
 */
public final class WorkflowTreeUtils {

    private WorkflowTreeUtils() {
    }

    public static FlowNode parse(String flowJson, ObjectMapper objectMapper) {
        if (flowJson == null || flowJson.isBlank()) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "流程节点树 JSON 不能为空");
        }
        try {
            return objectMapper.readValue(flowJson, FlowNode.class);
        } catch (Exception e) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "流程节点树 JSON 格式无效：" + e.getMessage());
        }
    }

    public static FlowNode findNodeById(FlowNode root, String nodeId) {
        if (root == null || nodeId == null) {
            return null;
        }
        if (nodeId.equals(root.getNodeId())) {
            return root;
        }
        if (root.getConditionNodes() != null) {
            for (FlowNode branch : root.getConditionNodes()) {
                FlowNode found = findNodeById(branch, nodeId);
                if (found != null) {
                    return found;
                }
            }
        }
        return findNodeById(root.getChildNode(), nodeId);
    }

    public static Map<String, FlowNode> buildParentMap(FlowNode root) {
        Map<String, FlowNode> parentMap = new LinkedHashMap<>();
        populateParentMap(root, null, parentMap, new HashSet<>());
        return parentMap;
    }

    private static void populateParentMap(FlowNode node, FlowNode parent,
                                          Map<String, FlowNode> parentMap, Set<String> visited) {
        if (node == null || node.getNodeId() == null) {
            return;
        }
        if (!visited.add(node.getNodeId())) {
            return;
        }
        if (parent != null) {
            parentMap.put(node.getNodeId(), parent);
        }
        if (node.getConditionNodes() != null) {
            for (FlowNode branch : node.getConditionNodes()) {
                populateParentMap(branch, node, parentMap, visited);
            }
        }
        if (node.getChildNode() != null) {
            populateParentMap(node.getChildNode(), node, parentMap, visited);
        }
    }

    /**
     * 确定性寻址下一个非 ROUTE 节点（APPROVER / CC / EXPORT），若到达流程终点返回 null
     */
    public static FlowNode findNextNode(FlowNode root, String currentNodeId, Map<String, Object> formValues) {
        if (root == null) {
            return null;
        }
        Map<String, FlowNode> parentMap = buildParentMap(root);
        FlowNode current = findNodeById(root, currentNodeId);
        if (current == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "流程树中不存在节点：" + currentNodeId);
        }

        FlowNode candidate;
        if (FlowNode.TYPE_ROUTE.equalsIgnoreCase(current.getNodeType())) {
            candidate = current;
        } else if (current.getChildNode() != null) {
            candidate = current.getChildNode();
        } else {
            candidate = climbToNextAfterEnclosingRoute(current, parentMap);
        }

        return resolveThroughRoutes(candidate, parentMap, formValues);
    }

    /**
     * 完整模拟当前表单快照在流程树上命中的有序具体节点列表（含 START、APPROVER、CC、EXPORT）
     */
    public static List<FlowNode> simulatePath(FlowNode root, Map<String, Object> formValues) {
        List<FlowNode> path = new ArrayList<>();
        if (root == null) {
            return path;
        }
        Set<String> seen = new HashSet<>();
        FlowNode curr = root;
        while (curr != null) {
            if (!seen.add(curr.getNodeId())) {
                throw new BusinessException(ResultCode.BUSINESS_ERROR, "流程树存在环形引用，节点：" + curr.getNodeId());
            }
            path.add(curr);
            curr = findNextNode(root, curr.getNodeId(), formValues);
        }
        return path;
    }

    private static FlowNode resolveThroughRoutes(FlowNode candidate,
                                                 Map<String, FlowNode> parentMap,
                                                 Map<String, Object> formValues) {
        FlowNode curr = candidate;
        Set<String> visitedRoutes = new HashSet<>();
        while (curr != null && FlowNode.TYPE_ROUTE.equalsIgnoreCase(curr.getNodeType())) {
            if (!visitedRoutes.add(curr.getNodeId())) {
                throw new BusinessException(ResultCode.BUSINESS_ERROR, "检测到流程树环形条件路由：" + curr.getNodeId());
            }
            FlowNode matchedBranch = matchConditionBranch(curr, formValues);
            if (matchedBranch != null && matchedBranch.getChildNode() != null) {
                curr = matchedBranch.getChildNode();
            } else if (curr.getChildNode() != null) {
                curr = curr.getChildNode();
            } else {
                curr = climbToNextAfterEnclosingRoute(curr, parentMap);
            }
        }
        return curr;
    }

    private static FlowNode climbToNextAfterEnclosingRoute(FlowNode startNode, Map<String, FlowNode> parentMap) {
        FlowNode prev = startNode;
        FlowNode parent = parentMap.get(startNode.getNodeId());
        while (parent != null) {
            if (FlowNode.TYPE_ROUTE.equalsIgnoreCase(parent.getNodeType())
                    && FlowNode.TYPE_CONDITION.equalsIgnoreCase(prev.getNodeType())) {
                if (parent.getChildNode() != null) {
                    return parent.getChildNode();
                }
            }
            prev = parent;
            parent = parentMap.get(parent.getNodeId());
        }
        return null;
    }

    /**
     * 按 priority 升序遍历条件分支，默认分支（isDefault = true）固定兜底
     */
    public static FlowNode matchConditionBranch(FlowNode routeNode, Map<String, Object> formValues) {
        List<FlowNode> branches = routeNode.getConditionNodes();
        if (branches == null || branches.isEmpty()) {
            return null;
        }
        List<FlowNode> ordered = new ArrayList<>(branches);
        ordered.sort(Comparator
                .comparing((FlowNode n) -> Boolean.TRUE.equals(n.getIsDefault()) ? 1 : 0)
                .thenComparingInt(n -> n.getPriority() != null ? n.getPriority() : Integer.MAX_VALUE));

        FlowNode defaultBranch = null;
        for (FlowNode branch : ordered) {
            if (Boolean.TRUE.equals(branch.getIsDefault())) {
                defaultBranch = branch;
                continue;
            }
            if (ConditionRuleEvaluator.evaluate(branch.safeConfig(), formValues)) {
                return branch;
            }
        }
        return defaultBranch;
    }

    /**
     * 新建流程定义时的默认初始草稿节点树 JSON（START -> 默认审批人）
     */
    public static String defaultFlowJson() {
        return """
                {
                  "nodeId": "start_1",
                  "nodeType": "START",
                  "nodeName": "发起人",
                  "config": {
                    "scopeType": "ALL",
                    "scopeIds": [],
                    "fieldPermissions": {}
                  },
                  "childNode": null
                }
                """;
    }
}
