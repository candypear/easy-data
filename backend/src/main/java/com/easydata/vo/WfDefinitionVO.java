package com.easydata.vo;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 流程定义视图对象（列表与 4 步设计器详情复用）
 *
 * @author wzq
 * @date 2026-12-20
 */
public class WfDefinitionVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String code;
    private String name;
    private String groupName;
    private String icon;
    private String description;
    private String starterScopeJson;
    private String adminUserIds;
    private Long publishedVersionId;
    private Integer publishedVersionNo;
    private Long draftVersionId;
    private Integer latestVersionNo;
    private Boolean hasUnpublishedChanges;
    private Integer status;
    private String baseConfigJson;
    private String formJson;
    private String flowJson;
    private String advancedConfigJson;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getGroupName() {
        return groupName;
    }

    public void setGroupName(String groupName) {
        this.groupName = groupName;
    }

    public String getIcon() {
        return icon;
    }

    public void setIcon(String icon) {
        this.icon = icon;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getStarterScopeJson() {
        return starterScopeJson;
    }

    public void setStarterScopeJson(String starterScopeJson) {
        this.starterScopeJson = starterScopeJson;
    }

    public String getAdminUserIds() {
        return adminUserIds;
    }

    public void setAdminUserIds(String adminUserIds) {
        this.adminUserIds = adminUserIds;
    }

    public Long getPublishedVersionId() {
        return publishedVersionId;
    }

    public void setPublishedVersionId(Long publishedVersionId) {
        this.publishedVersionId = publishedVersionId;
    }

    public Integer getPublishedVersionNo() {
        return publishedVersionNo;
    }

    public void setPublishedVersionNo(Integer publishedVersionNo) {
        this.publishedVersionNo = publishedVersionNo;
    }

    public Long getDraftVersionId() {
        return draftVersionId;
    }

    public void setDraftVersionId(Long draftVersionId) {
        this.draftVersionId = draftVersionId;
    }

    public Integer getLatestVersionNo() {
        return latestVersionNo;
    }

    public void setLatestVersionNo(Integer latestVersionNo) {
        this.latestVersionNo = latestVersionNo;
    }

    public Boolean getHasUnpublishedChanges() {
        return hasUnpublishedChanges;
    }

    public void setHasUnpublishedChanges(Boolean hasUnpublishedChanges) {
        this.hasUnpublishedChanges = hasUnpublishedChanges;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public String getBaseConfigJson() {
        return baseConfigJson;
    }

    public void setBaseConfigJson(String baseConfigJson) {
        this.baseConfigJson = baseConfigJson;
    }

    public String getFormJson() {
        return formJson;
    }

    public void setFormJson(String formJson) {
        this.formJson = formJson;
    }

    public String getFlowJson() {
        return flowJson;
    }

    public void setFlowJson(String flowJson) {
        this.flowJson = flowJson;
    }

    public String getAdvancedConfigJson() {
        return advancedConfigJson;
    }

    public void setAdvancedConfigJson(String advancedConfigJson) {
        this.advancedConfigJson = advancedConfigJson;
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
}
