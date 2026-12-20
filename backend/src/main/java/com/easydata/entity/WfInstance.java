package com.easydata.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;

/**
 * 审批流实例实体
 *
 * @author wzq
 * @date 2026-12-20
 */
@TableName("wf_instance")
public class WfInstance extends BaseEntity {

    private static final long serialVersionUID = 1L;

    /** 关联提数工单ID */
    @TableField("request_id")
    private Long requestId;

    /** 流程定义ID */
    @TableField("definition_id")
    private Long definitionId;

    /** 锁定版本快照ID */
    @TableField("version_id")
    private Long versionId;

    /** 当前停留节点ID */
    @TableField("current_node_id")
    private String currentNodeId;

    /** 当前审批轮次（退回/重提递增） */
    @TableField("round_no")
    private Integer roundNo;

    /** 状态：RUNNING/RETURNED/REJECTED/WITHDRAWN/COMPLETED */
    @TableField("status")
    private String status;

    /** 发起人ID */
    @TableField("starter_id")
    private Long starterId;

    /** 发起人科室ID */
    @TableField("starter_dept_id")
    private Long starterDeptId;

    /** 发起人自选节点审批人快照JSON */
    @TableField("selected_assignees_json")
    private String selectedAssigneesJson;

    /** RETURN_TO_CURRENT 模式回跳目标节点ID */
    @TableField(value = "return_resume_node_id", updateStrategy = FieldStrategy.ALWAYS)
    private String returnResumeNodeId;

    /** 提单时表单快照JSON */
    @TableField("form_snapshot_json")
    private String formSnapshotJson;

    /** 流程办结时间 */
    @TableField(value = "finish_time", updateStrategy = FieldStrategy.ALWAYS)
    private LocalDateTime finishTime;

    public Long getRequestId() {
        return requestId;
    }

    public void setRequestId(Long requestId) {
        this.requestId = requestId;
    }

    public Long getDefinitionId() {
        return definitionId;
    }

    public void setDefinitionId(Long definitionId) {
        this.definitionId = definitionId;
    }

    public Long getVersionId() {
        return versionId;
    }

    public void setVersionId(Long versionId) {
        this.versionId = versionId;
    }

    public String getCurrentNodeId() {
        return currentNodeId;
    }

    public void setCurrentNodeId(String currentNodeId) {
        this.currentNodeId = currentNodeId;
    }

    public Integer getRoundNo() {
        return roundNo;
    }

    public void setRoundNo(Integer roundNo) {
        this.roundNo = roundNo;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Long getStarterId() {
        return starterId;
    }

    public void setStarterId(Long starterId) {
        this.starterId = starterId;
    }

    public Long getStarterDeptId() {
        return starterDeptId;
    }

    public void setStarterDeptId(Long starterDeptId) {
        this.starterDeptId = starterDeptId;
    }

    public String getSelectedAssigneesJson() {
        return selectedAssigneesJson;
    }

    public void setSelectedAssigneesJson(String selectedAssigneesJson) {
        this.selectedAssigneesJson = selectedAssigneesJson;
    }

    public String getReturnResumeNodeId() {
        return returnResumeNodeId;
    }

    public void setReturnResumeNodeId(String returnResumeNodeId) {
        this.returnResumeNodeId = returnResumeNodeId;
    }

    public String getFormSnapshotJson() {
        return formSnapshotJson;
    }

    public void setFormSnapshotJson(String formSnapshotJson) {
        this.formSnapshotJson = formSnapshotJson;
    }

    public LocalDateTime getFinishTime() {
        return finishTime;
    }

    public void setFinishTime(LocalDateTime finishTime) {
        this.finishTime = finishTime;
    }

    @Override
    public String toString() {
        return "WfInstance{" +
                "id=" + getId() +
                ", requestId=" + requestId +
                ", definitionId=" + definitionId +
                ", versionId=" + versionId +
                ", currentNodeId='" + currentNodeId + '\'' +
                ", roundNo=" + roundNo +
                ", status='" + status + '\'' +
                '}';
    }
}
