package com.easydata.vo;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 异步导出任务状态与产物视图对象
 *
 * @author wzq
 * @date 2026-12-20
 */
public class ExportJobVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long exportRecordId;
    private Long requestId;
    private Long taskId;
    private String nodeId;
    private String fileFormat;
    private String jobStatus;
    private Integer progressPct;
    private String stageMsg;
    private String errorMsg;
    private Integer rawRowCount;
    private Integer finalRowCount;
    private Long fileSize;
    private String fileSha256;
    private String releaseStatus;
    private List<SensitiveWarningVO> sensitiveWarnings;
    private String exemptReason;
    private Long durationMs;
    private LocalDateTime createTime;

    public Long getExportRecordId() {
        return exportRecordId;
    }

    public void setExportRecordId(Long exportRecordId) {
        this.exportRecordId = exportRecordId;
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

    public String getNodeId() {
        return nodeId;
    }

    public void setNodeId(String nodeId) {
        this.nodeId = nodeId;
    }

    public String getFileFormat() {
        return fileFormat;
    }

    public void setFileFormat(String fileFormat) {
        this.fileFormat = fileFormat;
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

    public List<SensitiveWarningVO> getSensitiveWarnings() {
        return sensitiveWarnings;
    }

    public void setSensitiveWarnings(List<SensitiveWarningVO> sensitiveWarnings) {
        this.sensitiveWarnings = sensitiveWarnings;
    }

    public String getExemptReason() {
        return exemptReason;
    }

    public void setExemptReason(String exemptReason) {
        this.exemptReason = exemptReason;
    }

    public Long getDurationMs() {
        return durationMs;
    }

    public void setDurationMs(Long durationMs) {
        this.durationMs = durationMs;
    }

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }
}
