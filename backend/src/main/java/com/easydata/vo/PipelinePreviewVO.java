package com.easydata.vo;

import com.easydata.pipeline.ColumnSchema;

import java.io.Serializable;
import java.util.List;
import java.util.Map;

/**
 * 二次加工 Pipeline 在线预览响应视图
 *
 * @author wzq
 * @date 2026-12-20
 */
public class PipelinePreviewVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private List<ColumnSchema> columns;
    private List<Map<String, Object>> rows;
    private Integer rawRowCount;
    private Integer finalRowCount;
    private Boolean truncated;
    private List<StepError> errors;
    private List<String> orderWarnings;
    private List<SensitiveWarningVO> sensitiveWarnings;
    private Boolean exemptRequired;
    private Long durationMs;

    public List<ColumnSchema> getColumns() {
        return columns;
    }

    public void setColumns(List<ColumnSchema> columns) {
        this.columns = columns;
    }

    public List<Map<String, Object>> getRows() {
        return rows;
    }

    public void setRows(List<Map<String, Object>> rows) {
        this.rows = rows;
    }

    public Integer getRawRowCount() {
        return rawRowCount;
    }

    public void setRawRowCount(Integer rawRowCount) {
        this.rawRowCount = rawRowCount;
    }

    public Integer getFinalRowCount() {
        return finalRowCount;
    }

    public void setFinalRowCount(Integer finalRowCount) {
        this.finalRowCount = finalRowCount;
    }

    public Boolean getTruncated() {
        return truncated;
    }

    public void setTruncated(Boolean truncated) {
        this.truncated = truncated;
    }

    public List<StepError> getErrors() {
        return errors;
    }

    public void setErrors(List<StepError> errors) {
        this.errors = errors;
    }

    public List<String> getOrderWarnings() {
        return orderWarnings;
    }

    public void setOrderWarnings(List<String> orderWarnings) {
        this.orderWarnings = orderWarnings;
    }

    public List<SensitiveWarningVO> getSensitiveWarnings() {
        return sensitiveWarnings;
    }

    public void setSensitiveWarnings(List<SensitiveWarningVO> sensitiveWarnings) {
        this.sensitiveWarnings = sensitiveWarnings;
    }

    public Boolean getExemptRequired() {
        return exemptRequired;
    }

    public void setExemptRequired(Boolean exemptRequired) {
        this.exemptRequired = exemptRequired;
    }

    public Long getDurationMs() {
        return durationMs;
    }

    public void setDurationMs(Long durationMs) {
        this.durationMs = durationMs;
    }

    public static class StepError implements Serializable {

        private static final long serialVersionUID = 1L;

        private String stepId;
        private String stepType;
        private String message;

        public StepError() {
        }

        public StepError(String stepId, String stepType, String message) {
            this.stepId = stepId;
            this.stepType = stepType;
            this.message = message;
        }

        public String getStepId() {
            return stepId;
        }

        public void setStepId(String stepId) {
            this.stepId = stepId;
        }

        public String getStepType() {
            return stepType;
        }

        public void setStepType(String stepType) {
            this.stepType = stepType;
        }

        public String getMessage() {
            return message;
        }

        public void setMessage(String message) {
            this.message = message;
        }
    }
}
