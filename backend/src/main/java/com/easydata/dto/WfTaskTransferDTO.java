package com.easydata.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.io.Serializable;

/**
 * 转交审批/导出任务入参
 *
 * @author wzq
 * @date 2026-12-20
 */
public class WfTaskTransferDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotNull(message = "目标处理人不能为空")
    private Long targetUserId;

    @Size(max = 1000, message = "转交说明长度不能超过1000")
    private String comment;

    public Long getTargetUserId() {
        return targetUserId;
    }

    public void setTargetUserId(Long targetUserId) {
        this.targetUserId = targetUserId;
    }

    public String getComment() {
        return comment;
    }

    public void setComment(String comment) {
        this.comment = comment;
    }
}
