package com.easydata.workflow;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 自研审批流递归节点树模型（前后端 100% 同构）
 *
 * @author wzq
 * @date 2026-12-20
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class FlowNode implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final String TYPE_START = "START";
    public static final String TYPE_APPROVER = "APPROVER";
    public static final String TYPE_CC = "CC";
    public static final String TYPE_ROUTE = "ROUTE";
    public static final String TYPE_CONDITION = "CONDITION";
    public static final String TYPE_EXPORT = "EXPORT";

    private String nodeId;
    private String nodeType;
    private String nodeName;
    private Integer priority;
    private Boolean isDefault;
    private Map<String, Object> config;
    private List<FlowNode> conditionNodes;
    private FlowNode childNode;

    public String getNodeId() {
        return nodeId;
    }

    public void setNodeId(String nodeId) {
        this.nodeId = nodeId;
    }

    public String getNodeType() {
        return nodeType;
    }

    public void setNodeType(String nodeType) {
        this.nodeType = nodeType;
    }

    public String getNodeName() {
        return nodeName;
    }

    public void setNodeName(String nodeName) {
        this.nodeName = nodeName;
    }

    public Integer getPriority() {
        return priority;
    }

    public void setPriority(Integer priority) {
        this.priority = priority;
    }

    public Boolean getIsDefault() {
        return isDefault;
    }

    public void setIsDefault(Boolean isDefault) {
        this.isDefault = isDefault;
    }

    public Map<String, Object> getConfig() {
        return config;
    }

    public void setConfig(Map<String, Object> config) {
        this.config = config;
    }

    public List<FlowNode> getConditionNodes() {
        return conditionNodes;
    }

    public void setConditionNodes(List<FlowNode> conditionNodes) {
        this.conditionNodes = conditionNodes;
    }

    public FlowNode getChildNode() {
        return childNode;
    }

    public void setChildNode(FlowNode childNode) {
        this.childNode = childNode;
    }

    public Map<String, Object> safeConfig() {
        return config != null ? config : Collections.emptyMap();
    }

    public String configString(String key, String defaultVal) {
        Object v = safeConfig().get(key);
        if (v == null) {
            return defaultVal;
        }
        String s = String.valueOf(v).trim();
        return s.isEmpty() ? defaultVal : s;
    }

    public boolean configBoolean(String key, boolean defaultVal) {
        Object v = safeConfig().get(key);
        if (v == null) {
            return defaultVal;
        }
        if (v instanceof Boolean b) {
            return b;
        }
        return Boolean.parseBoolean(String.valueOf(v));
    }

    public Integer configInt(String key, Integer defaultVal) {
        Object v = safeConfig().get(key);
        if (v == null) {
            return defaultVal;
        }
        if (v instanceof Number n) {
            return n.intValue();
        }
        try {
            return Integer.parseInt(String.valueOf(v).trim());
        } catch (NumberFormatException e) {
            return defaultVal;
        }
    }

    public List<Long> configLongList(String key) {
        return extractLongList(safeConfig().get(key));
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> configMap(String key) {
        Object v = safeConfig().get(key);
        if (v instanceof Map<?, ?> map) {
            Map<String, Object> out = new LinkedHashMap<>();
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                if (entry.getKey() != null) {
                    out.put(String.valueOf(entry.getKey()), entry.getValue());
                }
            }
            return out;
        }
        return Collections.emptyMap();
    }

    public static List<Long> extractLongList(Object raw) {
        if (!(raw instanceof List<?> list) || list.isEmpty()) {
            return Collections.emptyList();
        }
        List<Long> out = new ArrayList<>();
        for (Object item : list) {
            if (item == null) {
                continue;
            }
            if (item instanceof Number n) {
                out.add(n.longValue());
            } else {
                try {
                    out.add(Long.parseLong(String.valueOf(item).trim()));
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return out;
    }
}
