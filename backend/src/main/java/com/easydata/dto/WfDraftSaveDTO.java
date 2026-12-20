package com.easydata.dto;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.Size;

import java.io.Serializable;

/**
 * 保存 4 步流程草稿入参（草稿阶段允许未完全配置）
 *
 * @author wzq
 * @date 2026-12-20
 */
public class WfDraftSaveDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Size(max = 128, message = "流程名称长度不能超过128")
    private String name;

    @Size(max = 64, message = "分组名称长度不能超过64")
    private String groupName;

    @Size(max = 64, message = "图标配置长度不能超过64")
    private String icon;

    @Size(max = 255, message = "审批说明长度不能超过255")
    private String description;

    private JsonNode starterScope;
    private JsonNode adminUserIds;
    private JsonNode baseConfig;
    private JsonNode formJson;
    private JsonNode flowJson;
    private JsonNode advancedConfig;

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

    public JsonNode getStarterScope() {
        return starterScope;
    }

    public void setStarterScope(JsonNode starterScope) {
        this.starterScope = starterScope;
    }

    public JsonNode getAdminUserIds() {
        return adminUserIds;
    }

    public void setAdminUserIds(JsonNode adminUserIds) {
        this.adminUserIds = adminUserIds;
    }

    public JsonNode getBaseConfig() {
        return baseConfig;
    }

    public void setBaseConfig(JsonNode baseConfig) {
        this.baseConfig = baseConfig;
    }

    public JsonNode getFormJson() {
        return formJson;
    }

    public void setFormJson(JsonNode formJson) {
        this.formJson = formJson;
    }

    public JsonNode getFlowJson() {
        return flowJson;
    }

    public void setFlowJson(JsonNode flowJson) {
        this.flowJson = flowJson;
    }

    public JsonNode getAdvancedConfig() {
        return advancedConfig;
    }

    public void setAdvancedConfig(JsonNode advancedConfig) {
        this.advancedConfig = advancedConfig;
    }
}
