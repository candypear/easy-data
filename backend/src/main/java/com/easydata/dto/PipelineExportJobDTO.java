package com.easydata.dto;

import com.easydata.pipeline.PipelineStep;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.io.Serializable;
import java.util.List;

/**
 * 提交全量异步 DuckDB 二次加工与导出任务入参
 *
 * @author wzq
 * @date 2026-12-20
 */
public class PipelineExportJobDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotNull(message = "导出任务ID不能为空")
    private Long taskId;

    /** 导出格式：XLSX / CSV（默认取工单期望格式或 XLSX） */
    private String fileFormat;

    private List<PipelineStep> steps;

    /** 是否已确认豁免敏感漏脱敏警告 */
    private Boolean confirmExempt;

    /** 敏感漏脱敏豁免理由（触发告警且选择豁免时必填，且 >= 10 字） */
    @Size(max = 1000, message = "豁免理由长度不能超过1000字符")
    private String exemptReason;

    public Long getTaskId() {
        return taskId;
    }

    public void setTaskId(Long taskId) {
        this.taskId = taskId;
    }

    public String getFileFormat() {
        return fileFormat;
    }

    public void setFileFormat(String fileFormat) {
        this.fileFormat = fileFormat;
    }

    public List<PipelineStep> getSteps() {
        return steps;
    }

    public void setSteps(List<PipelineStep> steps) {
        this.steps = steps;
    }

    public Boolean getConfirmExempt() {
        return confirmExempt;
    }

    public void setConfirmExempt(Boolean confirmExempt) {
        this.confirmExempt = confirmExempt;
    }

    public String getExemptReason() {
        return exemptReason;
    }

    public void setExemptReason(String exemptReason) {
        this.exemptReason = exemptReason;
    }
}
