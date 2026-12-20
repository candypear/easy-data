package com.easydata.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;

/**
 * 审批流定义主表实体
 *
 * @author wzq
 * @date 2026-12-20
 */
@TableName("wf_definition")
public class WfDefinition extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 流程唯一编码 */
    @TableField("code")
    private String code;

    /** 流程名称 */
    @TableField("name")
    private String name;

    /** 所属分组 */
    @TableField("group_name")
    private String groupName;

    /** 图标及色标配置 */
    @TableField("icon")
    private String icon;

    /** 审批说明 */
    @TableField("description")
    private String description;

    /** 谁可以发起（ALL/DEPT/ROLE/USERS）JSON */
    @TableField("starter_scope_json")
    private String starterScopeJson;

    /** 流程管理员ID列表JSON */
    @TableField("admin_user_ids")
    private String adminUserIds;

    /** 当前已发布版本ID */
    @TableField("published_version_id")
    private Long publishedVersionId;

    /** 状态：0-停用 1-启用 */
    @TableField("status")
    private Integer status;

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

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    @Override
    public String toString() {
        return "WfDefinition{" +
                "id=" + getId() +
                ", code='" + code + '\'' +
                ", name='" + name + '\'' +
                ", groupName='" + groupName + '\'' +
                ", publishedVersionId=" + publishedVersionId +
                ", status=" + status +
                '}';
    }
}
