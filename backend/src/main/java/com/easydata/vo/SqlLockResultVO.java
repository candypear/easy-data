package com.easydata.vo;

import java.io.Serializable;

/**
 * 锁定 SQL 进入二次加工 Pipeline 的返回视图
 *
 * @author wzq
 * @date 2026-12-20
 */
public class SqlLockResultVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long taskId;
    private Long datasourceId;
    private Long execLogId;
    private String sqlText;

    public SqlLockResultVO(Long taskId, Long datasourceId, Long execLogId, String sqlText) {
        this.taskId = taskId;
        this.datasourceId = datasourceId;
        this.execLogId = execLogId;
        this.sqlText = sqlText;
    }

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

    public Long getExecLogId() {
        return execLogId;
    }

    public void setExecLogId(Long execLogId) {
        this.execLogId = execLogId;
    }

    public String getSqlText() {
        return sqlText;
    }

    public void setSqlText(String sqlText) {
        this.sqlText = sqlText;
    }
}
