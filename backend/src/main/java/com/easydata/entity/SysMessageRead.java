package com.easydata.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;

/**
 * 用户消息阅读状态实体
 *
 * @author wzq
 * @date 2026-12-20
 */
@TableName("sys_message_read")
public class SysMessageRead extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 消息ID */
    @TableField("message_id")
    private Long messageId;

    /** 接收用户ID */
    @TableField("user_id")
    private Long userId;

    /** 是否已读：0-未读 1-已读 */
    @TableField("is_read")
    private Integer isRead;

    /** 阅读时间 */
    @TableField("read_time")
    private LocalDateTime readTime;

    /** 是否从个人列表清空：0-否 1-是 */
    @TableField("is_cleared")
    private Integer isCleared;

    public Long getMessageId() {
        return messageId;
    }

    public void setMessageId(Long messageId) {
        this.messageId = messageId;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public Integer getIsRead() {
        return isRead;
    }

    public void setIsRead(Integer isRead) {
        this.isRead = isRead;
    }

    public LocalDateTime getReadTime() {
        return readTime;
    }

    public void setReadTime(LocalDateTime readTime) {
        this.readTime = readTime;
    }

    public Integer getIsCleared() {
        return isCleared;
    }

    public void setIsCleared(Integer isCleared) {
        this.isCleared = isCleared;
    }

    @Override
    public String toString() {
        return "SysMessageRead{" +
                "id=" + getId() +
                ", messageId=" + messageId +
                ", userId=" + userId +
                ", isRead=" + isRead +
                ", isCleared=" + isCleared +
                ", createTime=" + getCreateTime() +
                ", updateTime=" + getUpdateTime() +
                '}';
    }
}
