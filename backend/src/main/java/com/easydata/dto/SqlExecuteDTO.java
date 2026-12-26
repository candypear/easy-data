package com.easydata.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.io.Serializable;

/**
 * SQL 工作台只读预览执行入参
 *
 * @author wzq
 * @date 2026-12-20
 */
public class SqlExecuteDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 前端生成的唯一查询ID（用于主动取消） */
    private String queryId;

    /** 数据源ID */
    @NotNull(message = "请选择目标数据源")
    private Long datasourceId;

    /** 待执行的 SQL 语句 */
    @NotBlank(message = "SQL 语句不能为空")
    private String sqlText;

    /** 执行模式：EXPLORE-自由探查 TASK_PREVIEW-关联工单预览 */
    @JsonAlias("mode")
    private String execMode = "EXPLORE";

    /** 关联 EXPORT 任务ID（仅 TASK_PREVIEW 时传入） */
    private Long taskId;

    /** 单次预览行数上限（可选，不超过系统与数据源配置上限 1000） */
    private Integer maxRows;

    public String getQueryId() {
        return queryId;
    }

    public void setQueryId(String queryId) {
        this.queryId = queryId;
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

    public String getExecMode() {
        return execMode;
    }

    public void setExecMode(String execMode) {
        this.execMode = execMode;
    }

    public Long getTaskId() {
        return taskId;
    }

    public void setTaskId(Long taskId) {
        this.taskId = taskId;
    }

    public Integer getMaxRows() {
        return maxRows;
    }

    public void setMaxRows(Integer maxRows) {
        this.maxRows = maxRows;
    }
}
