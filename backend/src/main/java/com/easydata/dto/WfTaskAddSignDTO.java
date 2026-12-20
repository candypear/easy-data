package com.easydata.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.io.Serializable;
import java.util.List;

/**
 * 审批加签入参（支持 BEFORE 前加签 / AFTER 后加签）
 *
 * @author wzq
 * @date 2026-12-20
 */
public class WfTaskAddSignDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 加签方式：BEFORE-前加签 / AFTER-后加签（默认 BEFORE） */
    private String mode = "BEFORE";

    @NotEmpty(message = "加签人员不能为空")
    private List<Long> targetUserIds;

    @Size(max = 1000, message = "加签说明长度不能超过1000")
    private String comment;

    public String getMode() {
        return mode;
    }

    public void setMode(String mode) {
        this.mode = mode;
    }

    public List<Long> getTargetUserIds() {
        return targetUserIds;
    }

    public void setTargetUserIds(List<Long> targetUserIds) {
        this.targetUserIds = targetUserIds;
    }

    public String getComment() {
        return comment;
    }

    public void setComment(String comment) {
        this.comment = comment;
    }
}
