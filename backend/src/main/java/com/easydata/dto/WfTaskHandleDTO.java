package com.easydata.dto;

import jakarta.validation.constraints.Size;

import java.io.Serializable;

/**
 * 审批同意 / 驳回操作入参
 *
 * @author wzq
 * @date 2026-12-20
 */
public class WfTaskHandleDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Size(max = 1000, message = "审批意见长度不能超过1000")
    private String comment;

    public String getComment() {
        return comment;
    }

    public void setComment(String comment) {
        this.comment = comment;
    }
}
