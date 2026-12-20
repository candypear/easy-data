package com.easydata.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;

/**
 * 审批流操作审计轨迹实体（禁止物理删除）
 *
 * @author wzq
 * @date 2026-12-20
 */
@TableName("wf_action_log")
public class WfActionLog extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 流程实例ID */
    @TableField("instance_id")
    private Long instanceId;

    /** 轮次 */
    @TableField("round_no")
    private Integer roundNo;

    /** 关联任务ID */
    @TableField("task_id")
    private Long taskId;

    /** 当前节点ID */
    @TableField("node_id")
    private String nodeId;

    /** 目标节点ID（退回/跳转用） */
    @TableField("target_node_id")
    private String targetNodeId;

    /** 操作人ID */
    @TableField("operator_id")
    private Long operatorId;

    /** 动作类型 */
    @TableField("action")
    private String action;

    /** 变更前状态 */
    @TableField("from_status")
    private String fromStatus;

    /** 变更后状态 */
    @TableField("to_status")
    private String toStatus;

    /** 意见/说明 */
    @TableField("comment")
    private String comment;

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

    public Long getTaskId() {
        return taskId;
    }

    public void setTaskId(Long taskId) {
        this.taskId = taskId;
    }

    public String getNodeId() {
        return nodeId;
    }

    public void setNodeId(String nodeId) {
        this.nodeId = nodeId;
    }

    public String getTargetNodeId() {
        return targetNodeId;
    }

    public void setTargetNodeId(String targetNodeId) {
        this.targetNodeId = targetNodeId;
    }

    public Long getOperatorId() {
        return operatorId;
    }

    public void setOperatorId(Long operatorId) {
        this.operatorId = operatorId;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public String getFromStatus() {
        return fromStatus;
    }

    public void setFromStatus(String fromStatus) {
        this.fromStatus = fromStatus;
    }

    public String getToStatus() {
        return toStatus;
    }

    public void setToStatus(String toStatus) {
        this.toStatus = toStatus;
    }

    public String getComment() {
        return comment;
    }

    public void setComment(String comment) {
        this.comment = comment;
    }

    @Override
    public String toString() {
        return "WfActionLog{" +
                "id=" + getId() +
                ", instanceId=" + instanceId +
                ", roundNo=" + roundNo +
                ", nodeId='" + nodeId + '\'' +
                ", targetNodeId='" + targetNodeId + '\'' +
                ", operatorId=" + operatorId +
                ", action='" + action + '\'' +
                '}';
    }
}
