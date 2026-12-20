package com.easydata.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;

/**
 * 审批与导出节点任务实体
 *
 * @author wzq
 * @date 2026-12-20
 */
@TableName("wf_task")
public class WfTask extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 流程实例ID */
    @TableField("instance_id")
    private Long instanceId;

    /** 审批轮次 */
    @TableField("round_no")
    private Integer roundNo;

    /** 流程树节点ID */
    @TableField("node_id")
    private String nodeId;

    /** 节点名称 */
    @TableField("node_name")
    private String nodeName;

    /** 类型：APPROVER/EXPORT */
    @TableField("node_type")
    private String nodeType;

    /** 执行人ID（EXPORT 认领池未认领前为空） */
    @TableField("assignee_id")
    private Long assigneeId;

    /** 认领池候选角色ID JSON */
    @TableField("candidate_role_ids")
    private String candidateRoleIds;

    /** 多人方式：OR/AND/SEQ */
    @TableField("multi_mode")
    private String multiMode;

    /** 依次审批/加签序号 */
    @TableField("seq_no")
    private Integer seqNo;

    /** 加签父任务ID */
    @TableField("parent_task_id")
    private Long parentTaskId;

    /** 转交来源用户ID */
    @TableField("from_user_id")
    private Long fromUserId;

    /** 状态：WAITING/PENDING/APPROVED/REJECTED/RETURNED/TRANSFERRED/CANCELED/DONE/SKIPPED */
    @TableField("status")
    private String status;

    /** 审批或处理意见 */
    @TableField("comment")
    private String comment;

    /** 处理时间 */
    @TableField("handle_time")
    private LocalDateTime handleTime;

    /** 超时提醒时间 */
    @TableField("due_time")
    private LocalDateTime dueTime;

    /** EXPORT 节点锁定的数据源ID */
    @TableField("locked_ds_id")
    private Long lockedDsId;

    /** EXPORT 节点锁定的原始SQL */
    @TableField("locked_sql_text")
    private String lockedSqlText;

    /** EXPORT 节点锁定的预览日志ID */
    @TableField("locked_exec_log_id")
    private Long lockedExecLogId;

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

    public String getNodeType() {
        return nodeType;
    }

    public void setNodeType(String nodeType) {
        this.nodeType = nodeType;
    }

    public Long getAssigneeId() {
        return assigneeId;
    }

    public void setAssigneeId(Long assigneeId) {
        this.assigneeId = assigneeId;
    }

    public String getCandidateRoleIds() {
        return candidateRoleIds;
    }

    public void setCandidateRoleIds(String candidateRoleIds) {
        this.candidateRoleIds = candidateRoleIds;
    }

    public String getMultiMode() {
        return multiMode;
    }

    public void setMultiMode(String multiMode) {
        this.multiMode = multiMode;
    }

    public Integer getSeqNo() {
        return seqNo;
    }

    public void setSeqNo(Integer seqNo) {
        this.seqNo = seqNo;
    }

    public Long getParentTaskId() {
        return parentTaskId;
    }

    public void setParentTaskId(Long parentTaskId) {
        this.parentTaskId = parentTaskId;
    }

    public Long getFromUserId() {
        return fromUserId;
    }

    public void setFromUserId(Long fromUserId) {
        this.fromUserId = fromUserId;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getComment() {
        return comment;
    }

    public void setComment(String comment) {
        this.comment = comment;
    }

    public LocalDateTime getHandleTime() {
        return handleTime;
    }

    public void setHandleTime(LocalDateTime handleTime) {
        this.handleTime = handleTime;
    }

    public LocalDateTime getDueTime() {
        return dueTime;
    }

    public void setDueTime(LocalDateTime dueTime) {
        this.dueTime = dueTime;
    }

    public Long getLockedDsId() {
        return lockedDsId;
    }

    public void setLockedDsId(Long lockedDsId) {
        this.lockedDsId = lockedDsId;
    }

    public String getLockedSqlText() {
        return lockedSqlText;
    }

    public void setLockedSqlText(String lockedSqlText) {
        this.lockedSqlText = lockedSqlText;
    }

    public Long getLockedExecLogId() {
        return lockedExecLogId;
    }

    public void setLockedExecLogId(Long lockedExecLogId) {
        this.lockedExecLogId = lockedExecLogId;
    }

    @Override
    public String toString() {
        return "WfTask{" +
                "id=" + getId() +
                ", instanceId=" + instanceId +
                ", roundNo=" + roundNo +
                ", nodeId='" + nodeId + '\'' +
                ", nodeType='" + nodeType + '\'' +
                ", assigneeId=" + assigneeId +
                ", status='" + status + '\'' +
                ", createTime=" + getCreateTime() +
                ", updateTime=" + getUpdateTime() +
                '}';
    }
}
