package com.easydata.vo;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 个人消息通知项视图对象（对齐前端 UserNoticeItem）
 *
 * @author wzq
 * @date 2026-12-20
 */
public class UserNoticeVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 消息ID */
    private Long id;

    /** 标题 */
    private String title;

    /** 摘要/正文 */
    private String summary;

    /** 完整正文 */
    private String content;

    /** 分类：notice/todo/announcement */
    private String category;

    /** 发送人姓名 */
    private String senderName;

    /** 发送时间 */
    private LocalDateTime createTime;

    /** 是否已读 */
    private Boolean read;

    /** 跳转前端路由路径 */
    private String actionPath;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary;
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

    public String getSenderName() {
        return senderName;
    }

    public void setSenderName(String senderName) {
        this.senderName = senderName;
    }

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }

    public Boolean getRead() {
        return read;
    }

    public void setRead(Boolean read) {
        this.read = read;
    }

    public String getActionPath() {
        return actionPath;
    }

    public void setActionPath(String actionPath) {
        this.actionPath = actionPath;
    }
}
