package com.easydata.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;

/**
 * 导出交付与归档记录实体
 *
 * @author wzq
 * @date 2026-12-20
 */
@TableName("data_export_record")
public class DataExportRecord extends BaseEntity {

    private static final long serialVersionUID = 1L;

    @TableField("request_id")
    private Long requestId;

    @TableField("task_id")
    private Long taskId;

    @TableField("node_id")
    private String nodeId;

    @TableField("datasource_id")
    private Long datasourceId;

    @TableField("operator_id")
    private Long operatorId;

    @TableField("sql_text")
    private String sqlText;

    @TableField("exec_log_id")
    private Long execLogId;

    @TableField("pipeline_steps_json")
    private String pipelineStepsJson;

    @TableField("raw_row_count")
    private Integer rawRowCount;

    @TableField("final_row_count")
    private Integer finalRowCount;

    @TableField("file_format")
    private String fileFormat;

    @TableField("file_path")
    private String filePath;

    @TableField("file_size")
    private Long fileSize;

    @TableField("file_sha256")
    private String fileSha256;

    @TableField("release_status")
    private String releaseStatus;

    @TableField("expire_time")
    private LocalDateTime expireTime;

    @TableField("download_count")
    private Integer downloadCount;

    @TableField("max_downloads")
    private Integer maxDownloads;

    @TableField("sensitive_warnings_json")
    private String sensitiveWarningsJson;

    @TableField("exempt_reason")
    private String exemptReason;

    @TableField("exempt_operator_id")
    private Long exemptOperatorId;

    @TableField("exempt_time")
    private LocalDateTime exemptTime;

    @TableField("job_status")
    private String jobStatus;

    @TableField("progress_pct")
    private Integer progressPct;

    @TableField("stage_msg")
    private String stageMsg;

    @TableField("error_msg")
    private String errorMsg;

    @TableField("duration_ms")
    private Long durationMs;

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

    public String getNodeId() {
        return nodeId;
    }

    public void setNodeId(String nodeId) {
        this.nodeId = nodeId;
    }

    public Long getDatasourceId() {
        return datasourceId;
    }

    public void setDatasourceId(Long datasourceId) {
        this.datasourceId = datasourceId;
    }

    public Long getOperatorId() {
        return operatorId;
    }

    public void setOperatorId(Long operatorId) {
        this.operatorId = operatorId;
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

    public String getPipelineStepsJson() {
        return pipelineStepsJson;
    }

    public void setPipelineStepsJson(String pipelineStepsJson) {
        this.pipelineStepsJson = pipelineStepsJson;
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

    public String getFileFormat() {
        return fileFormat;
    }

    public void setFileFormat(String fileFormat) {
        this.fileFormat = fileFormat;
    }

    public String getFilePath() {
        return filePath;
    }

    public void setFilePath(String filePath) {
        this.filePath = filePath;
    }

    public Long getFileSize() {
        return fileSize;
    }

    public void setFileSize(Long fileSize) {
        this.fileSize = fileSize;
    }

    public String getFileSha256() {
        return fileSha256;
    }

    public void setFileSha256(String fileSha256) {
        this.fileSha256 = fileSha256;
    }

    public String getReleaseStatus() {
        return releaseStatus;
    }

    public void setReleaseStatus(String releaseStatus) {
        this.releaseStatus = releaseStatus;
    }

    public LocalDateTime getExpireTime() {
        return expireTime;
    }

    public void setExpireTime(LocalDateTime expireTime) {
        this.expireTime = expireTime;
    }

    public Integer getDownloadCount() {
        return downloadCount;
    }

    public void setDownloadCount(Integer downloadCount) {
        this.downloadCount = downloadCount;
    }

    public Integer getMaxDownloads() {
        return maxDownloads;
    }

    public void setMaxDownloads(Integer maxDownloads) {
        this.maxDownloads = maxDownloads;
    }

    public String getSensitiveWarningsJson() {
        return sensitiveWarningsJson;
    }

    public void setSensitiveWarningsJson(String sensitiveWarningsJson) {
        this.sensitiveWarningsJson = sensitiveWarningsJson;
    }

    public String getExemptReason() {
        return exemptReason;
    }

    public void setExemptReason(String exemptReason) {
        this.exemptReason = exemptReason;
    }

    public Long getExemptOperatorId() {
        return exemptOperatorId;
    }

    public void setExemptOperatorId(Long exemptOperatorId) {
        this.exemptOperatorId = exemptOperatorId;
    }

    public LocalDateTime getExemptTime() {
        return exemptTime;
    }

    public void setExemptTime(LocalDateTime exemptTime) {
        this.exemptTime = exemptTime;
    }

    public String getJobStatus() {
        return jobStatus;
    }

    public void setJobStatus(String jobStatus) {
        this.jobStatus = jobStatus;
    }

    public Integer getProgressPct() {
        return progressPct;
    }

    public void setProgressPct(Integer progressPct) {
        this.progressPct = progressPct;
    }

    public String getStageMsg() {
        return stageMsg;
    }

    public void setStageMsg(String stageMsg) {
        this.stageMsg = stageMsg;
    }

    public String getErrorMsg() {
        return errorMsg;
    }

    public void setErrorMsg(String errorMsg) {
        this.errorMsg = errorMsg;
    }

    public Long getDurationMs() {
        return durationMs;
    }

    public void setDurationMs(Long durationMs) {
        this.durationMs = durationMs;
    }

    @Override
    public String toString() {
        return "DataExportRecord{" +
                "id=" + getId() +
                ", requestId=" + requestId +
                ", taskId=" + taskId +
                ", nodeId='" + nodeId + '\'' +
                ", releaseStatus='" + releaseStatus + '\'' +
                ", jobStatus='" + jobStatus + '\'' +
                '}';
    }
}
