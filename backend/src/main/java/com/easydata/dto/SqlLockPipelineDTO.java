package com.easydata.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.io.Serializable;

/**
 * 锁定 SQL 进入二次加工 Pipeline 入参（仅限关联已认领 EXPORT 任务）
 *
 * @author wzq
 * @date 2026-12-20
 */
public class SqlLockPipelineDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 关联 EXPORT 任务ID（必填，自由探查禁调） */
    @NotNull(message = "必须关联已认领的导出任务，自由探查模式禁止触发导出")
    private Long taskId;

    /** 目标数据源ID */
    @NotNull(message = "数据源不能为空")
    private Long datasourceId;

    /** 验证通过的 SQL 语句 */
    @NotBlank(message = "SQL 语句不能为空")
    private String sqlText;

    /** 关联的最近一次成功预览日志ID */
    private Long execLogId;

    /** 显式传入当前模式用于后端复核（严禁 EXPLORE） */
    @JsonAlias("mode")
    private String execMode;

    public Long getTaskId() {
        return taskId;
    }

    public void setTaskId(Long taskId) {
        this.taskId = taskId;
    }

    public Long getDatasourceId() {
        return datasourceId;
    }

    public void setDatasourceId(Long datasourceId) {
        this.datasourceId = datasourceId;
    }

    public String getSqlText() {
        return sqlText;
    }

    public void setSqlText(String sqlText) {
        this.sqlText = sqlText;
    }

    public Long getExecLogId() {
        return execLogId;
    }

    public void setExecLogId(Long execLogId) {
        this.execLogId = execLogId;
    }

    public String getExecMode() {
        return execMode;
    }

    public void setExecMode(String execMode) {
        this.execMode = execMode;
    }
}
