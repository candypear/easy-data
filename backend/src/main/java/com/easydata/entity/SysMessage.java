package com.easydata.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;

/**
 * 站内消息主实体
 *
 * @author wzq
 * @date 2026-12-20
 */
@TableName("sys_message")
public class SysMessage extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 消息标题 */
    @TableField("title")
    private String title;

    /** 消息正文 */
    @TableField("content")
    private String content;

    /** 分类：notice/todo/announcement */
    @TableField("category")
    private String category;

    /** 对象类型：all/dept/role/user */
    @TableField("target_type")
    private String targetType;

    /** 目标ID列表JSON */
    @TableField("target_ids")
    private String targetIds;

    /** 目标中文描述 */
    @TableField("target_label")
    private String targetLabel;

    /** 发送人ID（0-系统） */
    @TableField("sender_id")
    private Long senderId;

    /** 发送人名称 */
    @TableField("sender_name")
    private String senderName;

    /** 点击跳转前端路径 */
    @TableField("action_path")
    private String actionPath;

    /** 状态：sent-已发送 withdrawn-已撤回 */
    @TableField("status")
    private String status;

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getTargetType() {
        return targetType;
    }

    public void setTargetType(String targetType) {
        this.targetType = targetType;
    }

    public String getTargetIds() {
        return targetIds;
    }

    public void setTargetIds(String targetIds) {
        this.targetIds = targetIds;
    }

    public String getTargetLabel() {
        return targetLabel;
    }

    public void setTargetLabel(String targetLabel) {
        this.targetLabel = targetLabel;
    }

    public Long getSenderId() {
        return senderId;
    }

    public void setSenderId(Long senderId) {
        this.senderId = senderId;
    }

    public String getSenderName() {
        return senderName;
    }

    public void setSenderName(String senderName) {
        this.senderName = senderName;
    }

    public String getActionPath() {
        return actionPath;
    }

    public void setActionPath(String actionPath) {
        this.actionPath = actionPath;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    @Override
    public String toString() {
        return "SysMessage{" +
                "id=" + getId() +
                ", title='" + title + '\'' +
                ", category='" + category + '\'' +
                ", targetType='" + targetType + '\'' +
                ", targetLabel='" + targetLabel + '\'' +
                ", senderId=" + senderId +
                ", status='" + status + '\'' +
                ", createTime=" + getCreateTime() +
                ", updateTime=" + getUpdateTime() +
                '}';
    }
}
