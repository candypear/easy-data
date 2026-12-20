package com.easydata.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.io.Serializable;

/**
 * 审批/导出节点退回至 START 或任意历史已通过节点入参
 *
 * @author wzq
 * @date 2026-12-20
 */
public class WfTaskReturnDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotBlank(message = "退回目标节点ID不能为空")
    private String targetNodeId;

    @NotBlank(message = "退回说明不能为空")
    @Size(max = 1000, message = "退回说明长度不能超过1000")
    private String comment;

    public String getTargetNodeId() {
        return targetNodeId;
    }

    public void setTargetNodeId(String targetNodeId) {
        this.targetNodeId = targetNodeId;
    }

    public String getComment() {
        return comment;
    }

    public void setComment(String comment) {
        this.comment = comment;
    }
}
