package com.easydata.vo;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 归档查询记录视图对象（主键为 data_export_record.id）
 *
 * @author wzq
 * @date 2026-12-20
 */
public class ArchiveRecordVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private Long requestId;
    private String requestNo;
    private String requestTitle;
    private String requestStatus;
    private String purposeType;
    private String sensitiveLevel;
    private Long applicantId;
    private String applicantName;
    private Long deptId;
    private String deptName;
    private Long taskId;
    private String nodeId;
    private Long datasourceId;
    private String datasourceName;
    private Long operatorId;
    private String operatorName;
    private String sqlText;
    private String pipelineStepsJson;
    private Integer rawRowCount;
    private Integer finalRowCount;
    private String fileFormat;
    private Long fileSize;
    private String fileSha256;
    private String releaseStatus;
    private boolean fileExpired;
    private boolean downloadable;
    private LocalDateTime expireTime;
    private Integer downloadCount;
    private Integer maxDownloads;
    private boolean hasExempt;
    private List<SensitiveWarningVO> sensitiveWarnings;
    private String exemptReason;
    private Long exemptOperatorId;
    private String exemptOperatorName;
    private LocalDateTime exemptTime;
    private Long durationMs;
    private LocalDateTime archivedAt;
    private LocalDateTime createTime;
    private WfTimelineVO timeline;
    private List<DataDownloadLogVO> downloadLogs;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getRequestId() {
        return requestId;
    }

    public void setRequestId(Long requestId) {
        this.requestId = requestId;
    }

    public String getRequestNo() {
        return requestNo;
    }

    public void setRequestNo(String requestNo) {
        this.requestNo = requestNo;
    }

    public String getRequestTitle() {
        return requestTitle;
    }

    public void setRequestTitle(String requestTitle) {
        this.requestTitle = requestTitle;
    }

    public String getRequestStatus() {
        return requestStatus;
    }

    public void setRequestStatus(String requestStatus) {
        this.requestStatus = requestStatus;
    }

    public String getPurposeType() {
        return purposeType;
    }

    public void setPurposeType(String purposeType) {
        this.purposeType = purposeType;
    }

    public String getSensitiveLevel() {
        return sensitiveLevel;
    }

    public void setSensitiveLevel(String sensitiveLevel) {
        this.sensitiveLevel = sensitiveLevel;
    }

    public Long getApplicantId() {
        return applicantId;
    }

    public void setApplicantId(Long applicantId) {
        this.applicantId = applicantId;
    }

    public String getApplicantName() {
        return applicantName;
    }

    public void setApplicantName(String applicantName) {
        this.applicantName = applicantName;
    }

    public Long getDeptId() {
        return deptId;
    }

    public void setDeptId(Long deptId) {
        this.deptId = deptId;
    }

    public String getDeptName() {
        return deptName;
    }

    public void setDeptName(String deptName) {
        this.deptName = deptName;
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

    public String getDatasourceName() {
        return datasourceName;
    }

    public void setDatasourceName(String datasourceName) {
        this.datasourceName = datasourceName;
    }

    public Long getOperatorId() {
        return operatorId;
    }

    public void setOperatorId(Long operatorId) {
        this.operatorId = operatorId;
    }

    public String getOperatorName() {
        return operatorName;
    }

    public void setOperatorName(String operatorName) {
        this.operatorName = operatorName;
    }

    public String getSqlText() {
        return sqlText;
    }

    public void setSqlText(String sqlText) {
        this.sqlText = sqlText;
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

    public boolean isFileExpired() {
        return fileExpired;
    }

    public void setFileExpired(boolean fileExpired) {
        this.fileExpired = fileExpired;
    }

    public boolean isDownloadable() {
        return downloadable;
    }

    public void setDownloadable(boolean downloadable) {
        this.downloadable = downloadable;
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

    public boolean isHasExempt() {
        return hasExempt;
    }

    public void setHasExempt(boolean hasExempt) {
        this.hasExempt = hasExempt;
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

    public Long getExemptOperatorId() {
        return exemptOperatorId;
    }

    public void setExemptOperatorId(Long exemptOperatorId) {
        this.exemptOperatorId = exemptOperatorId;
    }

    public String getExemptOperatorName() {
        return exemptOperatorName;
    }

    public void setExemptOperatorName(String exemptOperatorName) {
        this.exemptOperatorName = exemptOperatorName;
    }

    public LocalDateTime getExemptTime() {
        return exemptTime;
    }

    public void setExemptTime(LocalDateTime exemptTime) {
        this.exemptTime = exemptTime;
    }

    public Long getDurationMs() {
        return durationMs;
    }

    public void setDurationMs(Long durationMs) {
        this.durationMs = durationMs;
    }

    public LocalDateTime getArchivedAt() {
        return archivedAt;
    }

    public void setArchivedAt(LocalDateTime archivedAt) {
        this.archivedAt = archivedAt;
    }

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }

    public WfTimelineVO getTimeline() {
        return timeline;
    }

    public void setTimeline(WfTimelineVO timeline) {
        this.timeline = timeline;
    }

    public List<DataDownloadLogVO> getDownloadLogs() {
        return downloadLogs;
    }

    public void setDownloadLogs(List<DataDownloadLogVO> downloadLogs) {
        this.downloadLogs = downloadLogs;
    }
}
