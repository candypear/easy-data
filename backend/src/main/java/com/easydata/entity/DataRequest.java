package com.easydata.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 数据查询申请工单实体
 *
 * @author wzq
 * @date 2026-12-20
 */
@TableName("data_request")
public class DataRequest extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 申请编号，如 DR202612200001 */
    @TableField("request_no")
    private String requestNo;

    /** 工单标题 */
    @TableField("title")
    private String title;

    /** 申请人ID */
    @TableField("applicant_id")
    private Long applicantId;

    /** 申请科室ID */
    @TableField("dept_id")
    private Long deptId;

    /** 发起人所选审批流定义ID */
    @TableField("definition_id")
    private Long definitionId;

    /** 提交时锁定流程版本ID */
    @TableField("version_id")
    private Long versionId;

    /** 用途分类（关联字典） */
    @TableField("purpose_type")
    private String purposeType;

    /** 目标数据源ID（允许暂不指定） */
    @TableField("datasource_id")
    private Long datasourceId;

    /** 数据开始日期 */
    @TableField("date_start")
    private LocalDate dateStart;

    /** 数据结束日期 */
    @TableField("date_end")
    private LocalDate dateEnd;

    /** 涉及数据对象说明 */
    @TableField("object_desc")
    private String objectDesc;

    /** 需求字段与口径说明 */
    @TableField("field_desc")
    private String fieldDesc;

    /** 敏感级别：PLAIN/MASKED/NONE */
    @TableField("sensitive_level")
    private String sensitiveLevel;

    /** 期望导出格式：XLSX/CSV */
    @TableField("export_format")
    private String exportFormat;

    /** 期望交付时间 */
    @TableField("expect_date")
    private LocalDate expectDate;

    /** 动态扩展表单字段值JSON */
    @TableField("extra_form_json")
    private String extraFormJson;

    /** 状态 */
    @TableField("status")
    private String status;

    /** 归档时间 */
    @TableField("archived_at")
    private LocalDateTime archivedAt;

    /** 提交时间 */
    @TableField("submit_time")
    private LocalDateTime submitTime;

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

    public Long getDeptId() {
        return deptId;
    }

    public void setDeptId(Long deptId) {
        this.deptId = deptId;
    }

    public Long getDefinitionId() {
        return definitionId;
    }

    public void setDefinitionId(Long definitionId) {
        this.definitionId = definitionId;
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

    public LocalDateTime getArchivedAt() {
        return archivedAt;
    }

    public void setArchivedAt(LocalDateTime archivedAt) {
        this.archivedAt = archivedAt;
    }

    public LocalDateTime getSubmitTime() {
        return submitTime;
    }

    public void setSubmitTime(LocalDateTime submitTime) {
        this.submitTime = submitTime;
    }

    @Override
    public String toString() {
        return "DataRequest{" +
                "id=" + getId() +
                ", requestNo='" + requestNo + '\'' +
                ", title='" + title + '\'' +
                ", applicantId=" + applicantId +
                ", definitionId=" + definitionId +
                ", status='" + status + '\'' +
                '}';
    }
}
