package com.easydata.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;

/**
 * SQL 执行与只读拦截审计日志实体
 *
 * @author wzq
 * @date 2026-12-20
 */
@TableName("sql_exec_log")
public class SqlExecLog extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 前端生成的唯一查询ID（用于 cancel） */
    @TableField("query_id")
    private String queryId;

    /** 执行人ID */
    @TableField("user_id")
    private Long userId;

    /** 模式：EXPLORE/TASK_PREVIEW/TASK_EXPORT */
    @TableField("exec_mode")
    private String execMode;

    /** 关联工单ID（自由探查为空） */
    @TableField("request_id")
    private Long requestId;

    /** 关联 EXPORT 任务ID */
    @TableField("task_id")
    private Long taskId;

    /** 数据源ID */
    @TableField("datasource_id")
    private Long datasourceId;

    /** 原始 SQL 正文 */
    @TableField("sql_text")
    private String sqlText;

    /** 状态：SUCCESS/FAILED/BLOCKED/CANCELED/TIMEOUT */
    @TableField("status")
    private String status;

    /** 返回/处理行数 */
    @TableField("row_count")
    private Integer rowCount;

    /** 耗时(毫秒) */
    @TableField("duration_ms")
    private Long durationMs;

    /** 报错或拦截原因 */
    @TableField("error_msg")
    private String errorMsg;

    /** 客户端IP */
    @TableField("client_ip")
    private String clientIp;

    public String getQueryId() {
        return queryId;
    }

    public void setQueryId(String queryId) {
        this.queryId = queryId;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getExecMode() {
        return execMode;
    }

    public void setExecMode(String execMode) {
        this.execMode = execMode;
    }

    public Long getRequestId() {
        return requestId;
    }

    public void setRequestId(Long requestId) {
        this.requestId = requestId;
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

    public String getSqlText() {
        return sqlText;
    }

    public void setSqlText(String sqlText) {
        this.sqlText = sqlText;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Integer getRowCount() {
        return rowCount;
    }

    public void setRowCount(Integer rowCount) {
        this.rowCount = rowCount;
    }

    public Long getDurationMs() {
        return durationMs;
    }

    public void setDurationMs(Long durationMs) {
        this.durationMs = durationMs;
    }

    public String getErrorMsg() {
        return errorMsg;
    }

    public void setErrorMsg(String errorMsg) {
        this.errorMsg = errorMsg;
    }

    public String getClientIp() {
        return clientIp;
    }

    public void setClientIp(String clientIp) {
        this.clientIp = clientIp;
    }

    @Override
    public String toString() {
        return "SqlExecLog{" +
                "id=" + getId() +
                ", queryId='" + queryId + '\'' +
                ", userId=" + userId +
                ", execMode='" + execMode + '\'' +
                ", datasourceId=" + datasourceId +
                ", status='" + status + '\'' +
                ", rowCount=" + rowCount +
                ", durationMs=" + durationMs +
                ", createTime=" + getCreateTime() +
                ", updateTime=" + getUpdateTime() +
                '}';
    }
}
