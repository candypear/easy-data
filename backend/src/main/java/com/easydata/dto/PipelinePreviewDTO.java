package com.easydata.dto;

import com.easydata.pipeline.PipelineStep;
import jakarta.validation.constraints.NotNull;

import java.io.Serializable;
import java.util.List;

/**
 * 二次加工 Pipeline 在线 DuckDB 预览入参（<= 1,000 行）
 *
 * @author wzq
 * @date 2026-12-20
 */
public class PipelinePreviewDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotNull(message = "必须关联已锁定 SQL 的导出任务ID")
    private Long taskId;

    private List<PipelineStep> steps;

    private Integer maxRows;

    public Long getTaskId() {
        return taskId;
    }

    public void setTaskId(Long taskId) {
        this.taskId = taskId;
    }

    public List<PipelineStep> getSteps() {
        return steps;
    }

    public void setSteps(List<PipelineStep> steps) {
        this.steps = steps;
    }

    public Integer getMaxRows() {
        return maxRows;
    }

    public void setMaxRows(Integer maxRows) {
        this.maxRows = maxRows;
    }
}
