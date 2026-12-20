package com.easydata.vo;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 提数申请工单视图对象（列表与详情复用）
 *
 * @author wzq
 * @date 2026-12-20
 */
public class DataRequestVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String requestNo;
    private String title;
    private Long applicantId;
    private String applicantName;
    private Long deptId;
    private String deptName;
    private Long definitionId;
    private String definitionName;
    private Long versionId;
    private String purposeType;
    private Long datasourceId;
    private String datasourceName;
    private LocalDate dateStart;
    private LocalDate dateEnd;
    private String objectDesc;
    private String fieldDesc;
    private String sensitiveLevel;
    private String exportFormat;
    private LocalDate expectDate;
    private String extraFormJson;
    private String status;
    private Long instanceId;
    private String currentNodeId;
    private String currentNodeName;
    private Integer roundNo;
    private LocalDateTime submitTime;
    private LocalDateTime archivedAt;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;

    /** 附件列表（详情返回） */
    private List<AttachItem> attachments;

    /** 导出交付文件列表（详情返回，PENDING_REVIEW 对申请人隐藏下载能力） */
    private List<ExportFileItem> exportFiles;

    /** 完整审批时间线（详情返回） */
    private WfTimelineVO timeline;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getRequestNo() {
        return requestNo;
    }

    public void setRequestNo(String requestNo) {
        this.requestNo = requestNo;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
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

    public Long getDefinitionId() {
        return definitionId;
    }

    public void setDefinitionId(Long definitionId) {
        this.definitionId = definitionId;
    }

    public String getDefinitionName() {
        return definitionName;
    }

    public void setDefinitionName(String definitionName) {
        this.definitionName = definitionName;
    }

    public Long getVersionId() {
        return versionId;
    }

    public void setVersionId(Long versionId) {
        this.versionId = versionId;
    }

    public String getPurposeType() {
        return purposeType;
    }

    public void setPurposeType(String purposeType) {
        this.purposeType = purposeType;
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

    public LocalDate getDateStart() {
        return dateStart;
    }

    public void setDateStart(LocalDate dateStart) {
        this.dateStart = dateStart;
    }

    public LocalDate getDateEnd() {
        return dateEnd;
    }

    public void setDateEnd(LocalDate dateEnd) {
        this.dateEnd = dateEnd;
    }

    public String getObjectDesc() {
        return objectDesc;
    }

    public void setObjectDesc(String objectDesc) {
        this.objectDesc = objectDesc;
    }

    public String getFieldDesc() {
        return fieldDesc;
    }

    public void setFieldDesc(String fieldDesc) {
        this.fieldDesc = fieldDesc;
    }

    public String getSensitiveLevel() {
        return sensitiveLevel;
    }

    public void setSensitiveLevel(String sensitiveLevel) {
        this.sensitiveLevel = sensitiveLevel;
    }

    public String getExportFormat() {
        return exportFormat;
    }

    public void setExportFormat(String exportFormat) {
        this.exportFormat = exportFormat;
    }

    public LocalDate getExpectDate() {
        return expectDate;
    }

    public void setExpectDate(LocalDate expectDate) {
        this.expectDate = expectDate;
    }

    public String getExtraFormJson() {
        return extraFormJson;
    }

    public void setExtraFormJson(String extraFormJson) {
        this.extraFormJson = extraFormJson;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Long getInstanceId() {
        return instanceId;
    }

    public void setInstanceId(Long instanceId) {
        this.instanceId = instanceId;
    }

    public String getCurrentNodeId() {
        return currentNodeId;
    }

    public void setCurrentNodeId(String currentNodeId) {
        this.currentNodeId = currentNodeId;
    }

    public String getCurrentNodeName() {
        return currentNodeName;
    }

    public void setCurrentNodeName(String currentNodeName) {
        this.currentNodeName = currentNodeName;
    }

    public Integer getRoundNo() {
        return roundNo;
    }

    public void setRoundNo(Integer roundNo) {
        this.roundNo = roundNo;
    }

    public LocalDateTime getSubmitTime() {
        return submitTime;
    }

    public void setSubmitTime(LocalDateTime submitTime) {
        this.submitTime = submitTime;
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

    public LocalDateTime getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(LocalDateTime updateTime) {
        this.updateTime = updateTime;
    }

    public List<AttachItem> getAttachments() {
        return attachments;
    }

    public void setAttachments(List<AttachItem> attachments) {
        this.attachments = attachments;
    }

    public List<ExportFileItem> getExportFiles() {
        return exportFiles;
    }

    public void setExportFiles(List<ExportFileItem> exportFiles) {
        this.exportFiles = exportFiles;
    }

    public WfTimelineVO getTimeline() {
        return timeline;
    }

    public void setTimeline(WfTimelineVO timeline) {
        this.timeline = timeline;
    }

    public static class AttachItem implements Serializable {

        private static final long serialVersionUID = 1L;

        private Long id;
        private String fileName;
        private Long fileSize;
        private String mimeType;
        private String downloadUrl;
        private LocalDateTime createTime;

        public Long getId() {
            return id;
        }

        public void setId(Long id) {
            this.id = id;
        }

        public String getFileName() {
            return fileName;
        }

        public void setFileName(String fileName) {
            this.fileName = fileName;
        }

        public Long getFileSize() {
            return fileSize;
        }

        public void setFileSize(Long fileSize) {
            this.fileSize = fileSize;
        }

        public String getMimeType() {
            return mimeType;
        }

        public void setMimeType(String mimeType) {
            this.mimeType = mimeType;
        }

        public String getDownloadUrl() {
            return downloadUrl;
        }

        public void setDownloadUrl(String downloadUrl) {
            this.downloadUrl = downloadUrl;
        }

        public LocalDateTime getCreateTime() {
            return createTime;
        }

        public void setCreateTime(LocalDateTime createTime) {
            this.createTime = createTime;
        }
    }

    public static class ExportFileItem implements Serializable {

        private static final long serialVersionUID = 1L;

        private Long exportRecordId;
        private String nodeId;
        private String fileFormat;
        private Long fileSize;
        private Integer finalRowCount;
        private String releaseStatus;
        private boolean downloadable;
        private String downloadUrl;
        private LocalDateTime expireTime;
        private Integer downloadCount;
        private Integer maxDownloads;
        private LocalDateTime createTime;

        public Long getExportRecordId() {
            return exportRecordId;
        }

        public void setExportRecordId(Long exportRecordId) {
            this.exportRecordId = exportRecordId;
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

        public Long getFileSize() {
            return fileSize;
        }

        public void setFileSize(Long fileSize) {
            this.fileSize = fileSize;
        }

        public Integer getFinalRowCount() {
            return finalRowCount;
        }

        public void setFinalRowCount(Integer finalRowCount) {
            this.finalRowCount = finalRowCount;
        }

        public String getReleaseStatus() {
            return releaseStatus;
        }

        public void setReleaseStatus(String releaseStatus) {
            this.releaseStatus = releaseStatus;
        }

        public boolean isDownloadable() {
            return downloadable;
        }

        public void setDownloadable(boolean downloadable) {
            this.downloadable = downloadable;
        }

        public String getDownloadUrl() {
            return downloadUrl;
        }

        public void setDownloadUrl(String downloadUrl) {
            this.downloadUrl = downloadUrl;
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

        public LocalDateTime getCreateTime() {
            return createTime;
        }

        public void setCreateTime(LocalDateTime createTime) {
            this.createTime = createTime;
        }
    }
}
