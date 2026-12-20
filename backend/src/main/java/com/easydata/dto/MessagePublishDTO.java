package com.easydata.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.io.Serializable;
import java.util.List;

/**
 * 发布站内消息入参
 *
 * @author wzq
 * @date 2026-12-20
 */
public class MessagePublishDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 消息标题 */
    @NotBlank(message = "消息标题不能为空")
    @Size(max = 200, message = "消息标题不能超过 200 字")
    private String title;

    /** 消息正文 */
    @NotBlank(message = "消息正文不能为空")
    private String content;

    /** 分类：notice/todo/announcement */
    private String category = "notice";

    /** 目标类型：all/dept/role/user */
    private String targetType = "all";

    /** 目标ID列表（targetType != all 时使用） */
    private List<Long> targetIds;

    /** 目标中文描述 */
    private String targetLabel;

    /** 点击跳转路径 */
    private String actionPath;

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

    public List<Long> getTargetIds() {
        return targetIds;
    }

    public void setTargetIds(List<Long> targetIds) {
        this.targetIds = targetIds;
    }

    public String getTargetLabel() {
        return targetLabel;
    }

    public void setTargetLabel(String targetLabel) {
        this.targetLabel = targetLabel;
    }

    public String getActionPath() {
        return actionPath;
    }

    public void setActionPath(String actionPath) {
        this.actionPath = actionPath;
    }
}
