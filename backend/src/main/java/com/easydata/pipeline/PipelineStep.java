package com.easydata.pipeline;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.io.Serializable;
import java.util.Collections;
import java.util.Map;

/**
 * 二次加工流水线步骤定义（对应 steps[] 元素，支持 7 大 P0 算子）
 *
 * @author wzq
 * @date 2026-12-20
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class PipelineStep implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final String TYPE_FILTER = "FILTER";
    public static final String TYPE_DEDUP = "DEDUP";
    public static final String TYPE_GROUP_AGG = "GROUP_AGG";
    public static final String TYPE_SORT = "SORT";
    public static final String TYPE_MASK = "MASK";
    public static final String TYPE_SELECT_REORDER = "SELECT_REORDER";
    public static final String TYPE_RENAME = "RENAME";

    private String stepId;
    private String type;
    private Boolean enabled = Boolean.TRUE;
    private Map<String, Object> config;

    public String getStepId() {
        return stepId;
    }

    public void setStepId(String stepId) {
        this.stepId = stepId;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public Boolean getEnabled() {
        return enabled;
    }

    public void setEnabled(Boolean enabled) {
        this.enabled = enabled;
    }

    public boolean isEffectivelyEnabled() {
        return !Boolean.FALSE.equals(enabled);
    }

    public Map<String, Object> getConfig() {
        return config;
    }

    public void setConfig(Map<String, Object> config) {
        this.config = config;
    }

    public Map<String, Object> safeConfig() {
        return config != null ? config : Collections.emptyMap();
    }
}
