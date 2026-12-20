package com.easydata.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;

/**
 * 审批流抄送记录实体
 *
 * @author wzq
 * @date 2026-12-20
 */
@TableName("wf_cc_record")
public class WfCcRecord extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 流程实例ID */
    @TableField("instance_id")
    private Long instanceId;

    /** 轮次 */
    @TableField("round_no")
    private Integer roundNo;

    /** 节点ID */
    @TableField("node_id")
    private String nodeId;

    /** 节点名称 */
    @TableField("node_name")
    private String nodeName;

    /** 抄送人ID */
    @TableField("user_id")
    private Long userId;

    /** 是否已读：0-未读 1-已读 */
    @TableField("is_read")
    private Integer isRead;

    /** 阅读时间 */
    @TableField("read_time")
    private LocalDateTime readTime;

    public Long getInstanceId() {
        return instanceId;
    }

    public void setInstanceId(Long instanceId) {
        this.instanceId = instanceId;
    }

    public Integer getRoundNo() {
        return roundNo;
    }

    public void setRoundNo(Integer roundNo) {
        this.roundNo = roundNo;
    }

    public String getNodeId() {
        return nodeId;
    }

    public void setNodeId(String nodeId) {
        this.nodeId = nodeId;
    }

    public String getNodeName() {
        return nodeName;
    }

    public void setNodeName(String nodeName) {
        this.nodeName = nodeName;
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

    @Override
    public String toString() {
        return "WfCcRecord{" +
                "id=" + getId() +
                ", instanceId=" + instanceId +
                ", roundNo=" + roundNo +
                ", nodeId='" + nodeId + '\'' +
                ", userId=" + userId +
                ", isRead=" + isRead +
                '}';
    }
}
