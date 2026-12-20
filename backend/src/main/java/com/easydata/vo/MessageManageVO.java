package com.easydata.vo;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 消息管理列表视图对象
 *
 * @author wzq
 * @date 2026-12-20
 */
public class MessageManageVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 消息ID */
    private Long id;

    /** 标题 */
    private String title;

    /** 正文 */
    private String content;

    /** 分类 */
    private String category;

    /** 目标类型 */
    private String targetType;

    /** 目标描述 */
    private String targetLabel;

    /** 已读人数 */
    private Integer readCount;

    /** 总发送人数 */
    private Integer totalCount;

    /** 状态：sent / withdrawn */
    private String status;

    /** 发送人姓名 */
    private String senderName;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 未读人员样本列表 */
    private List<UnreadUserVO> unreadUsers;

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

    public String getTargetLabel() {
        return targetLabel;
    }

    public void setTargetLabel(String targetLabel) {
        this.targetLabel = targetLabel;
    }

    public Integer getReadCount() {
        return readCount;
    }

    public void setReadCount(Integer readCount) {
        this.readCount = readCount;
    }

    public Integer getTotalCount() {
        return totalCount;
    }

    public void setTotalCount(Integer totalCount) {
        this.totalCount = totalCount;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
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

    public List<UnreadUserVO> getUnreadUsers() {
        return unreadUsers;
    }

    public void setUnreadUsers(List<UnreadUserVO> unreadUsers) {
        this.unreadUsers = unreadUsers;
    }

    /**
     * 未读人员简报
     */
    public static class UnreadUserVO implements Serializable {

        private static final long serialVersionUID = 1L;

        private Long id;
        private String name;
        private String deptName;

        public Long getId() {
            return id;
        }

        public void setId(Long id) {
            this.id = id;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getDeptName() {
            return deptName;
        }

        public void setDeptName(String deptName) {
            this.deptName = deptName;
        }
    }
}
