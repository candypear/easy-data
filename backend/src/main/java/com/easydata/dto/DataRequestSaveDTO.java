package com.easydata.dto;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * 提数工单新建 / 修改入参
 *
 * @author wzq
 * @date 2026-12-20
 */
public class DataRequestSaveDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotNull(message = "必须选择审批流程", groups = ValidationGroups.Create.class)
    private Long definitionId;

    @NotBlank(message = "工单标题不能为空", groups = ValidationGroups.Create.class)
    @Size(max = 200, message = "工单标题不能超过200字符")
    private String title;

    @NotBlank(message = "用途分类不能为空", groups = ValidationGroups.Create.class)
    @Size(max = 32, message = "用途分类长度非法")
    private String purposeType;

    private Long datasourceId;

    @NotNull(message = "数据开始日期不能为空", groups = ValidationGroups.Create.class)
    private LocalDate dateStart;

    @NotNull(message = "数据结束日期不能为空", groups = ValidationGroups.Create.class)
    private LocalDate dateEnd;

    private String objectDesc;

    @NotBlank(message = "需求字段与口径说明不能为空", groups = ValidationGroups.Create.class)
    private String fieldDesc;

    /** 敏感级别：PLAIN/MASKED/NONE */
    private String sensitiveLevel;

    /** 期望导出格式：XLSX/CSV */
    private String exportFormat;

    private LocalDate expectDate;

    /** 动态扩展表单字段值 JSON */
    private JsonNode extraForm;

    /** 绑定的受控附件 ID 列表 */
    private List<Long> attachmentIds;

    /** 发起人自选节点审批人映射：nodeId -> userIds */
    private Map<String, List<Long>> selectedAssignees;

    /** 是否创建后直接提交审批（默认 false 仅存草稿） */
    private Boolean submit;

    public Long getDefinitionId() {
        return definitionId;
    }

    public void setDefinitionId(Long definitionId) {
        this.definitionId = definitionId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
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

    public JsonNode getExtraForm() {
        return extraForm;
    }

    public void setExtraForm(JsonNode extraForm) {
        this.extraForm = extraForm;
    }

    public List<Long> getAttachmentIds() {
        return attachmentIds;
    }

    public void setAttachmentIds(List<Long> attachmentIds) {
        this.attachmentIds = attachmentIds;
    }

    public Map<String, List<Long>> getSelectedAssignees() {
        return selectedAssignees;
    }

    public void setSelectedAssignees(Map<String, List<Long>> selectedAssignees) {
        this.selectedAssignees = selectedAssignees;
    }

    public Boolean getSubmit() {
        return submit;
    }

    public void setSubmit(Boolean submit) {
        this.submit = submit;
    }
}
